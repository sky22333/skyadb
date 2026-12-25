package com.sky22333.skyadb.scrcpy

import androidx.annotation.StringRes
import com.sky22333.skyadb.R

/** 镜像页导航方式：手势模式默认隐藏控制区，三键模式显示虚拟导航键控制区。 */
enum class MirrorNavigationMode(@param:StringRes val labelRes: Int) {
    Gesture(R.string.mirror_navigation_gesture),
    ThreeButton(R.string.mirror_navigation_three_button);

    companion object {
        fun fromName(name: String?): MirrorNavigationMode {
            return entries.firstOrNull { it.name == name } ?: Gesture
        }
    }
}
