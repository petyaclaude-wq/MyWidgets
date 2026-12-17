package com.petya.mywidgets

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** Safe bounded decoding for restored and user-selected images. */
object SafeBitmap {
    fun decodeSampled(file: File, maxSide: Int = 1600): Bitmap? {
        if (!file.isFile || maxSide <= 0) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            BitmapFactory.decodeFile(file.absolutePath, bounds)
        } catch (_: OutOfMemoryError) {
            return null
        } catch (_: Exception) {
            return null
        }
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0 || width > 100_000 || height > 100_000 ||
            width.toLong() * height.toLong() > 4_000_000_000L) return null

        val largestSide = maxOf(width, height)
        var sampleSize = 1
        while (largestSide / sampleSize > maxSide && sampleSize <= (1 shl 29)) sampleSize *= 2
        repeat(4) {
            try {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                return BitmapFactory.decodeFile(file.absolutePath, options)
            } catch (_: OutOfMemoryError) {
                if (sampleSize > (1 shl 28)) return null
                sampleSize *= 2
            } catch (_: Exception) {
                return null
            }
        }
        return null
    }
}
