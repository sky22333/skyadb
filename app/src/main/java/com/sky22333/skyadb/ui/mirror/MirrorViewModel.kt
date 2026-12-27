package com.sky22333.skyadb.ui.mirror

import android.view.MotionEvent
import android.view.Surface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sky22333.skyadb.AppServices
import com.sky22333.skyadb.R
import com.sky22333.skyadb.data.AppSettingsStore
import com.sky22333.skyadb.i18n.appString
import com.sky22333.skyadb.model.AdbOperationResult
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.scrcpy.MirrorNavigationMode
import com.sky22333.skyadb.scrcpy.MirrorScale
import com.sky22333.skyadb.scrcpy.MirrorTouchEvent
import com.sky22333.skyadb.scrcpy.ScrcpyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class MirrorUiState(
    val status: OperationStatus = OperationStatus.Idle,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val audioError: String? = null,
    val navigationMode: MirrorNavigationMode = MirrorNavigationMode.Gesture,
    val scale: MirrorScale = MirrorScale.Percent80,
)

class MirrorViewModel(
    private val repository: ScrcpyRepository = AppServices.scrcpyRepository,
    private val settingsStore: AppSettingsStore = AppServices.settingsStore,
) : ViewModel() {
    private val state = MutableStateFlow(MirrorUiState())
    val uiState: StateFlow<MirrorUiState> = state.asStateFlow()

    /** 控制指令串行发送；与 stop 解耦，避免 onCleared 取消正在释放的会话。 */
    private val controlScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val controlCommands = Channel<ControlCommand>(Channel.UNLIMITED)
    private val controlLock = Any()
    private var pendingMoves: ControlCommand.Moves? = null
    @Volatile private var started = false
    private var startJob: Job? = null
    private var latestSurface: Surface? = null
    @Volatile private var inForeground = true
    @Volatile private var hasConnected = false
    private val reconnectLock = Any()
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0
    /** 每次 start 递增，忽略旧会话迟到的音视频回调，避免污染新会话状态。 */
    private val sessionEpoch = AtomicLong()

    init {
        controlScope.launch { processControlCommands() }
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                state.update { snapshot ->
                    snapshot.copy(
                        navigationMode = settings.mirrorNavigationMode,
                        scale = settings.mirrorScale,
                    )
                }
            }
        }
    }

    fun onSurfaceCreated(surface: Surface) {
        latestSurface = surface
        if (repository.isRunning()) {
            repository.setSurface(surface)
            return
        }
        if (started) return
        if (hasConnected) {
            scheduleReconnect()
        } else {
            start(surface)
        }
    }

    fun onSurfaceDestroyed() {
        latestSurface = null
        repository.clearSurface()
    }

    /** 由 MirrorScreen 的生命周期监听调用：仅在回到前台且断连时触发有限次自动重连。 */
    fun setForeground(foreground: Boolean) {
        inForeground = foreground
        if (foreground) scheduleReconnect()
    }

    private fun start(surface: Surface) {
        if (started) return
        started = true
        val epoch = sessionEpoch.incrementAndGet()
        state.update { snapshot ->
            snapshot.copy(
                status = OperationStatus.Running(appString(R.string.mirror_starting)),
                audioError = null,
            )
        }
        startJob = viewModelScope.launch {
            val qualityPreset = settingsStore.settings.first().mirrorQualityPreset
            if (!started || epoch != sessionEpoch.get()) return@launch
            val launchSurface = latestSurface?.takeIf { it.isValid } ?: surface
            if (!launchSurface.isValid) {
                started = false
                state.update { snapshot ->
                    snapshot.copy(
                        status =
                            OperationStatus.Failed(
                                appString(R.string.scrcpy_start_failed),
                                appString(R.string.mirror_invalid_surface),
                            )
                    )
                }
                return@launch
            }
            when (
                val result =
                    repository.start(
                        surface = launchSurface,
                        qualityPreset = qualityPreset,
                        onVideoSize = { width, height ->
                            if (epoch == sessionEpoch.get()) {
                                state.update { snapshot ->
                                    snapshot.copy(videoWidth = width, videoHeight = height)
                                }
                            }
                        },
                        onStreamError = { error ->
                            if (epoch == sessionEpoch.get()) {
                                started = false
                                state.update { snapshot ->
                                    snapshot.copy(
                                        status =
                                            OperationStatus.Failed(
                                                text = appString(R.string.mirror_disconnected),
                                                suggestion =
                                                    error.message
                                                        ?: appString(R.string.mirror_reenter_hint),
                                            )
                                    )
                                }
                                // 回前台时段内断连，走限次退避重连；后台不重连，等 setForeground(true) 触发。
                                scheduleReconnect()
                            }
                        },
                        onAudioError = {
                            if (epoch == sessionEpoch.get()) {
                                state.update { it.copy(audioError = appString(R.string.scrcpy_audio_stream_error)) }
                            }
                        },
                    )
            ) {
                is AdbOperationResult.Success -> {
                    if (epoch != sessionEpoch.get()) return@launch
                    hasConnected = true
                    reconnectAttempts = 0
                    latestSurface?.takeIf { it.isValid }?.let { repository.setSurface(it) }
                    state.update { snapshot ->
                        snapshot.copy(
                            status = OperationStatus.Success(appString(R.string.mirror_active))
                        )
                    }
                }
                is AdbOperationResult.Failure -> {
                    if (epoch != sessionEpoch.get()) return@launch
                    started = false
                    state.update { snapshot ->
                        snapshot.copy(
                            status = OperationStatus.Failed(result.message, result.suggestion)
                        )
                    }
                    scheduleReconnect()
                }
            }
        }
    }

    /**
     * 有限次退避重连：仅在前台、此前成功连接过、当前确实断连且未主动退出时触发。
     * 后台不重连（避免耗电），等回到前台 setForeground(true) 时再尝试。
     */
    private fun scheduleReconnect() {
        synchronized(reconnectLock) {
            if (!inForeground || !hasConnected || started) return
            if (reconnectJob?.isActive == true) return
            if (reconnectAttempts >= MaxReconnectAttempts) return
            val surface = latestSurface?.takeIf { it.isValid } ?: return
            reconnectAttempts++
            val attempt = reconnectAttempts
            reconnectJob =
                viewModelScope.launch {
                    delay(ReconnectDelayMillis * attempt)
                    if (!inForeground || !hasConnected || started) return@launch
                    val current = latestSurface?.takeIf { it.isValid } ?: return@launch
                    state.update { it.copy(status = OperationStatus.Running(appString(R.string.mirror_starting))) }
                    start(current)
                }
        }
    }

    fun sendTouch(
        event: MotionEvent,
        width: Int,
        height: Int,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
    ) {
        if (
            event.actionMasked == MotionEvent.ACTION_MOVE ||
                event.actionMasked == MotionEvent.ACTION_CANCEL
        ) {
            for (index in 0 until event.pointerCount) {
                MirrorTouchEvent.from(event, width, height, index, offsetX, offsetY)?.let { enqueueTouch(it) }
            }
        } else {
            val touch = MirrorTouchEvent.from(event, width, height, offsetX = offsetX, offsetY = offsetY) ?: return
            enqueueTouch(touch)
        }
    }

    fun sendKey(keyCode: Int) {
        enqueue(ControlCommand.Key(keyCode))
    }

    fun sendText(text: String) {
        if (text.isEmpty()) return
        enqueue(ControlCommand.Text(text))
    }

    fun stop() {
        sessionEpoch.incrementAndGet()
        reconnectJob?.cancel()
        reconnectAttempts = 0
        hasConnected = false
        startJob?.cancel()
        started = false
        latestSurface = null
        val current = state.value
        state.value = MirrorUiState(
            navigationMode = current.navigationMode,
            scale = current.scale,
        )
        repository.requestStop()
    }

    override fun onCleared() {
        sessionEpoch.incrementAndGet()
        reconnectJob?.cancel()
        reconnectAttempts = 0
        hasConnected = false
        startJob?.cancel()
        started = false
        latestSurface = null
        controlCommands.close()
        controlScope.cancel()
        repository.requestStop()
        super.onCleared()
    }

    private suspend fun processControlCommands() {
        for (command in controlCommands) {
            dispatchControl(command)
        }
    }

    private fun enqueueTouch(touch: MirrorTouchEvent) =
        synchronized(controlLock) {
            if (touch.isMove) {
                val batch =
                    pendingMoves
                        ?: ControlCommand.Moves(linkedMapOf()).also {
                            pendingMoves = it
                            controlCommands.trySend(it)
                        }
                batch.events[touch.pointerId] = touch
            } else {
                pendingMoves = null
                controlCommands.trySend(ControlCommand.Touch(touch))
            }
        }

    private fun enqueue(command: ControlCommand) =
        synchronized(controlLock) {
            pendingMoves = null
            controlCommands.trySend(command)
        }

    private fun dispatchControl(command: ControlCommand) {
        when (command) {
            is ControlCommand.Moves -> {
                val events =
                    synchronized(controlLock) {
                        if (pendingMoves === command) pendingMoves = null
                        command.events.values.toList()
                    }
                events.forEach(repository::sendTouch)
            }
            is ControlCommand.Touch -> repository.sendTouch(command.event)
            is ControlCommand.Key -> repository.sendKey(command.keyCode)
            is ControlCommand.Text -> repository.sendText(command.text)
        }
    }

    private sealed interface ControlCommand {
        data class Moves(val events: MutableMap<Int, MirrorTouchEvent>) : ControlCommand

        data class Touch(val event: MirrorTouchEvent) : ControlCommand

        data class Key(val keyCode: Int) : ControlCommand

        data class Text(val text: String) : ControlCommand
    }

    private companion object {
        const val MaxReconnectAttempts = 3
        const val ReconnectDelayMillis = 800L
    }
}
