package com.example.yaad.feature.snap.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.yaad.core.dispatchers.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun load(uri: String, maxSide: Int): Bitmap = withContext(ioDispatcher) {
        val parsedUri = Uri.parse(uri)

        // 1. Read only the size. With inJustDecodeBounds the decode returns null on purpose.
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = context.contentResolver.openInputStream(parsedUri)
            ?: throw IllegalArgumentException("Cannot open the photo")
        boundsStream.use { BitmapFactory.decodeStream(it, null, boundsOptions) }

        val rawWidth = boundsOptions.outWidth
        val rawHeight = boundsOptions.outHeight
        if (rawWidth <= 0 || rawHeight <= 0) {
            throw IllegalArgumentException("Not a readable image")
        }

        // 2. Decode a smaller copy (power-of-two sample size) to save memory.
        var inSampleSize = 1
        val maxRawSide = maxOf(rawWidth, rawHeight)
        while (maxRawSide / (inSampleSize * 2) >= maxSide) {
            inSampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        val decodeStream = context.contentResolver.openInputStream(parsedUri)
            ?: throw IllegalArgumentException("Cannot open the photo")
        val decodedBitmap = decodeStream.use { BitmapFactory.decodeStream(it, null, decodeOptions) }
            ?: throw IllegalArgumentException("Cannot decode the photo")

        // 3. Fit inside maxSide (never upscale).
        val (targetWidth, targetHeight) = fitWithin(decodedBitmap.width, decodedBitmap.height, maxSide)
        val fittedBitmap =
            if (decodedBitmap.width != targetWidth || decodedBitmap.height != targetHeight) {
                val scaled = Bitmap.createScaledBitmap(decodedBitmap, targetWidth, targetHeight, true)
                if (scaled != decodedBitmap) decodedBitmap.recycle()
                scaled
            } else {
                decodedBitmap
            }

        // 4. Rotate by the EXIF value. If EXIF cannot be read, keep the photo as it is.
        val rotationDegrees = readRotationDegrees(parsedUri)
        if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            val rotatedBitmap = Bitmap.createBitmap(
                fittedBitmap, 0, 0, fittedBitmap.width, fittedBitmap.height, matrix, true
            )
            if (rotatedBitmap != fittedBitmap) fittedBitmap.recycle()
            rotatedBitmap
        } else {
            fittedBitmap
        }
    }

    suspend fun save(bitmap: Bitmap): String = withContext(ioDispatcher) {
        val photosDir = File(context.filesDir, "photos")
        if (!photosDir.exists()) {
            photosDir.mkdirs()
        }
        val photoFile = File(photosDir, "${UUID.randomUUID()}.jpg")
        FileOutputStream(photoFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        photoFile.absolutePath
    }

    private fun readRotationDegrees(uri: Uri): Int {
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return 0
            stream.use {
                when (
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }
        } catch (e: IOException) {
            0
        }
    }
}