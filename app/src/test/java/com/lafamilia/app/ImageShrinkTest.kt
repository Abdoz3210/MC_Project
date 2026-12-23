package com.lafamilia.app

import com.lafamilia.app.util.ImageShrink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The size maths used before a photo is sent or set as a profile photo. */
class ImageShrinkTest {

    @Test
    fun bigCameraPhotoIsReadAtHalfSize() {
        // 4000 x 3000 for a 1600 px photo: halving once leaves 2000 px (enough), twice would be too small.
        assertEquals(2, ImageShrink.sampleSize(4000, 3000, 1600))
    }

    @Test
    fun smallPictureIsReadWhole() {
        assertEquals(1, ImageShrink.sampleSize(800, 600, 1600))
    }

    @Test
    fun longSideIsScaledDownKeepingTheShape() {
        assertEquals(1600 to 1200, ImageShrink.fitInside(2000, 1500, 1600))
        assertEquals(900 to 1600, ImageShrink.fitInside(1800, 3200, 1600))
    }

    @Test
    fun smallPictureKeepsItsSize() {
        assertEquals(300 to 200, ImageShrink.fitInside(300, 200, 1600))
    }

    @Test
    fun budgetsFitInOneFirestoreDocument() {
        assertTrue(ImageShrink.PHOTO_MAX_BYTES < 1_000_000)
        assertTrue(ImageShrink.AVATAR_MAX_BYTES <= 64 * 1024)
    }
}
