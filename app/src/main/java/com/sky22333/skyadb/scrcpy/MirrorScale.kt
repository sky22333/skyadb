package com.sky22333.skyadb.scrcpy

import androidx.annotation.StringRes
import com.sky22333.skyadb.R

/** 镜像画面相对可显示区域的缩放比例，默认 80%，留出黑边以避开本机系统边缘手势。 */
enum class MirrorScale(@param:StringRes val labelRes: Int, val percent: Int) {
    Percent100(R.string.mirror_scale_100, 100),
    Percent90(R.string.mirror_scale_90, 90),
    Percent80(R.string.mirror_scale_80, 80),
    Percent70(R.string.mirror_scale_70, 70),
    Percent60(R.string.mirror_scale_60, 60);

    companion object {
        fun fromName(name: String?): MirrorScale {
            return entries.firstOrNull { it.name == name } ?: Percent80
        }
    }
}
