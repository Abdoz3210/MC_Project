package com.lafamilia.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Makes photos small enough to keep in Firestore (a document holds at most 1 MB): the picture
 * is turned the right way up, scaled down and saved as JPEG, lowering the quality until it fits.
 */
object ImageShrink {

    /** Chat photos: long side and size budget. */
    const val PHOTO_SIDE = 1600
    const val PHOTO_MAX_BYTES = 450 * 1024

    /** Profile photos: a small square. */
    const val AVATAR_SIDE = 256
    const val AVATAR_MAX_BYTES = 40 * 1024

    /** The largest power of two that keeps both sides at least [maxSide] after decoding. */
    fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
        var sample = 1
        while (max(width, height) / (sample * 2) >= maxSide) sample *= 2
        return sample
    }

    /** Width and height scaled so the long side is at most [maxSide]; small pictures stay as they are. */
    fun fitInside(width: Int, height: Int, maxSide: Int): Pair<Int, Int> {
        val long = max(width, height)
        if (long <= maxSide || long == 0) return width to height
        val scale = maxSide.toFloat() / long
        return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
    }

    /** Reads a picture from the gallery or camera, upright and no larger than [maxSide]. */
    fun load(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSide) }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val rotation = resolver.openInputStream(uri)?.use { rotationOf(ExifInterface(it)) } ?: 0
        val (w, h) = fitInside(decoded.width, decoded.height, maxSide)
        val matrix = Matrix().apply {
            postScale(w.toFloat() / decoded.width, h.toFloat() / decoded.height)
            if (rotation != 0) postRotate(rotation.toFloat())
        }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    }

    /** The middle square of a picture, scaled to [side]: what a round profile photo shows. */
    fun squareCrop(bitmap: Bitmap, side: Int): Bitmap {
        val edge = minOf(bitmap.width, bitmap.height)
        val square = Bitmap.createBitmap(bitmap, (bitmap.width - edge) / 2, (bitmap.height - edge) / 2, edge, edge)
        return Bitmap.createScaledBitmap(square, side, side, true)
    }

    /** JPEG bytes no larger than [maxBytes] (quality goes down step by step; never below 40). */
    fun jpeg(bitmap: Bitmap, maxBytes: Int): ByteArray {
        var quality = 85
        while (true) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (out.size() <= maxBytes || quality <= 40) return out.toByteArray()
            quality -= 10
        }
    }

    private fun rotationOf(exif: ExifInterface): Int =
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
}
