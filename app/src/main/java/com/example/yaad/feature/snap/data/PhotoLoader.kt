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

        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(parsedUri)?.use { inputStream ->
            BitmapFactory.decodeStream(inputStream, null, options)
        } ?: throw IllegalArgumentException("Cannot open stream for URI: $uri")

        val rawWidth = options.outWidth
        val rawHeight = options.outHeight

        var inSampleSize = 1
        val maxRawSide = maxOf(rawWidth, rawHeight)
        while (maxRawSide / (inSampleSize * 2) >= maxSide) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
        }
        val decodedBitmap = context.contentResolver.openInputStream(parsedUri)?.use { inputStream ->
            BitmapFactory.decodeStream(inputStream, null, decodeOptions)
        } ?: throw IllegalArgumentException("Cannot decode bitmap for URI: $uri")

        val (targetWidth, targetHeight) = fitWithin(decodedBitmap.width, decodedBitmap.height, maxSide)
        val fittedBitmap = if (decodedBitmap.width != targetWidth || decodedBitmap.height != targetHeight) {
            val scaled = Bitmap.createScaledBitmap(decodedBitmap, targetWidth, targetHeight, true)
            if (scaled != decodedBitmap) {
                decodedBitmap.recycle()
            }
            scaled
        } else {
            decodedBitmap
        }

        val rotationDegrees = context.contentResolver.openInputStream(parsedUri)?.use { inputStream ->
            val exifInterface = ExifInterface(inputStream)
            val orientation = exifInterface.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0

        if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            val rotatedBitmap = Bitmap.createBitmap(
                fittedBitmap, 0, 0, fittedBitmap.width, fittedBitmap.height, matrix, true
            )
            if (rotatedBitmap != fittedBitmap) {
                fittedBitmap.recycle()
            }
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
}
