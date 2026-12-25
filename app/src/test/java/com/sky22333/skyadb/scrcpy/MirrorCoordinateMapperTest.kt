package com.sky22333.skyadb.scrcpy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MirrorCoordinateMapperTest {
    @Test
    fun insideViewport_mapsLinearly() {
        // surface 与 video 同比例，viewport 覆盖整个 surface
        val point = MirrorCoordinateMapper.map(
            x = 320f,
            y = 468f,
            surfaceWidth = 837,
            surfaceHeight = 1872,
            videoWidth = 572,
            videoHeight = 1280,
        )
        assertEquals(219, point?.x)
        assertEquals(320, point?.y)
    }

    @Test
    fun map_rejectsLetterbox() {
        // 保留原契约：视口外坐标返回 null
        assertNull(
            MirrorCoordinateMapper.map(
                x = 10f,
                y = 10f,
                surfaceWidth = 390,
                surfaceHeight = 844,
                videoWidth = 1920,
                videoHeight = 1080,
            )
        )
    }

    @Test
    fun blackBarLeft_clampsToLeftEdge() {
        // 黑边坐标（x 为负）clamp 到画面左边缘，避免点空
        val point = MirrorCoordinateMapper.mapClamped(
            x = -120f,
            y = 936f,
            surfaceWidth = 837,
            surfaceHeight = 1872,
            videoWidth = 572,
            videoHeight = 1280,
        )
        assertEquals(0, point?.x)
        assertEquals(640, point?.y)
    }

    @Test
    fun blackBarRight_clampsToRightEdge() {
        val point = MirrorCoordinateMapper.mapClamped(
            x = 1000f,
            y = 936f,
            surfaceWidth = 837,
            surfaceHeight = 1872,
            videoWidth = 572,
            videoHeight = 1280,
        )
        assertEquals(571, point?.x)
        assertEquals(640, point?.y)
    }

    @Test
    fun blackBarTopAndBottom_clampToEdges() {
        val top = MirrorCoordinateMapper.mapClamped(
            x = 418f,
            y = -50f,
            surfaceWidth = 837,
            surfaceHeight = 1872,
            videoWidth = 572,
            videoHeight = 1280,
        )
        assertEquals(0, top?.y)

        val bottom = MirrorCoordinateMapper.mapClamped(
            x = 418f,
            y = 2000f,
            surfaceWidth = 837,
            surfaceHeight = 1872,
            videoWidth = 572,
            videoHeight = 1280,
        )
        assertEquals(1279, bottom?.y)
    }

    @Test
    fun invalidDimensions_reject() {
        val point = MirrorCoordinateMapper.map(
            x = 10f,
            y = 10f,
            surfaceWidth = 0,
            surfaceHeight = 1872,
            videoWidth = 572,
            videoHeight = 1280,
        )
        assertNull(point)
    }
}
