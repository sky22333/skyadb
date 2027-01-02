package com.sky22333.skyadb.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * Registry for in-place glass popups that must be drawn outside the page backdrop recording.
 *
 * A glass surface samples the page layer behind it. Rendering it inside that same recorded
 * layer makes it sample a layer it is being drawn into, so the panel loses its blur and fill.
 * Pages therefore register popups here and the root Scaffold hosts them next to the overlay
 * host, outside the recording, where they can sample the page normally.
 */
@Stable
class AppOverlayHostState {
    internal class Entry(val key: Any, val content: @Composable BoxScope.() -> Unit)

    private val entries = mutableStateListOf<Entry>()

    internal val current: List<Entry> get() = entries

    internal fun put(key: Any, content: @Composable BoxScope.() -> Unit) {
        val index = entries.indexOfFirst { it.key == key }
        if (index >= 0) {
            entries[index] = Entry(key, content)
        } else {
            entries.add(Entry(key, content))
        }
    }

    internal fun remove(key: Any) {
        entries.removeAll { it.key == key }
    }
}

/** Root overlay host provided by the app shell; `null` in previews and isolated tests. */
val LocalAppOverlayHost = staticCompositionLocalOf<AppOverlayHostState?> { null }

/** Renders the registered popups from the root Scaffold popup host. */
@Composable
fun AppOverlayHost(state: AppOverlayHostState) {
    Box(modifier = Modifier.fillMaxSize()) {
        state.current.forEach { entry ->
            key(entry.key) {
                entry.content.invoke(this)
            }
        }
    }
}

/**
 * Hosts [content] in [LocalAppOverlayHost] when available; otherwise falls back to a full-size
 * in-place Box so previews and isolated screen tests still render the popup.
 */
@Composable
fun AppRootOverlay(key: Any, content: @Composable BoxScope.() -> Unit) {
    val host = LocalAppOverlayHost.current
    if (host == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
        return
    }
    val latest = rememberUpdatedState(content)
    DisposableEffect(host, key) {
        host.put(key) { latest.value.invoke(this) }
        onDispose { host.remove(key) }
    }
}
