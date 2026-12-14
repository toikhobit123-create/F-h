package com.example

import android.graphics.Bitmap
import com.example.ui.components.calculateInSampleSize
import com.example.ui.components.preferredBitmapConfigForMime
import com.example.ui.components.quantizeTargetDim
import org.junit.Assert.assertEquals
import org.junit.Test

class AsyncDrawableImageUnitTest {

    @Test
    fun `calculateInSampleSize downsamples oversized images to power of two`() {
        // 2048x2048 portrait rendered inside a 256x256 grid tile -> sampleSize 8 (256x256 == 256x256)
        assertEquals(8, calculateInSampleSize(2048, 2048, 256, 256))
        // 4096x2304 arena background inside 1080x600 viewport -> sampleSize 2 (2048x1152 >= 1080x600)
        assertEquals(2, calculateInSampleSize(4096, 2304, 1080, 600))
        // Smaller than target -> 1 (never upsample)
        assertEquals(1, calculateInSampleSize(200, 200, 512, 512))
        // Guard invalid bounds
        assertEquals(1, calculateInSampleSize(0, 0, 256, 256))
        assertEquals(1, calculateInSampleSize(1024, 1024, 0, 256))
    }

    @Test
    fun `quantizeTargetDim buckets dimensions and clamps extreme bounds`() {
        assertEquals(64, quantizeTargetDim(0))
        assertEquals(64, quantizeTargetDim(40))
        assertEquals(192, quantizeTargetDim(145))
        assertEquals(256, quantizeTargetDim(256))
        assertEquals(1440, quantizeTargetDim(4000))
    }

    @Test
    fun `preferredBitmapConfigForMime uses RGB_565 for opaque jpegs and ARGB_8888 otherwise`() {
        assertEquals(Bitmap.Config.RGB_565, preferredBitmapConfigForMime("image/jpeg"))
        assertEquals(Bitmap.Config.RGB_565, preferredBitmapConfigForMime("IMAGE/JPEG"))
        assertEquals(Bitmap.Config.ARGB_8888, preferredBitmapConfigForMime("image/png"))
        assertEquals(Bitmap.Config.ARGB_8888, preferredBitmapConfigForMime("image/webp"))
        assertEquals(Bitmap.Config.ARGB_8888, preferredBitmapConfigForMime(null))
    }
}
