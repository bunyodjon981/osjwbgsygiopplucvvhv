package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Zero-permission helper that copies images selected via Android Photo Picker
 * into app-private storage (compressed JPEG) so they survive restarts and
 * never rely on expiring content:// URI grants.
 */
object ImageStorageHelper {
    private const val MAX_DIM_PX = 1280
    private const val JPEG_QUALITY = 84

    suspend fun persistPickedImage(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val outFile = File(mediaDir, "img_${UUID.randomUUID().toString().take(12)}.jpg")

            // First pass: decode bounds only to compute safe sample size
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                return@withContext null
            }

            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > MAX_DIM_PX * 2 ||
                boundsOpts.outHeight / sampleSize > MAX_DIM_PX * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val scaled = scaleDownIfNeeded(rawBitmap, MAX_DIM_PX)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            }
            if (scaled !== rawBitmap) {
                rawBitmap.recycle()
            }
            scaled.recycle()

            outFile.toURI().toString()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun persistPickedImages(context: Context, uris: List<Uri>, maxCount: Int = 6): List<String> =
        withContext(Dispatchers.IO) {
            uris.take(maxCount).mapNotNull { uri -> persistPickedImage(context, uri) }
        }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = if (w >= h) maxDim.toFloat() / w else maxDim.toFloat() / h
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
