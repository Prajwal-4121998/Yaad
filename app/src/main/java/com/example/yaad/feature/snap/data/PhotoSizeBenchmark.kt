package com.example.yaad.feature.snap.data

import android.graphics.Bitmap
import com.example.yaad.feature.snap.domain.PhotoPrompt
import com.example.yaad.feature.snap.domain.PhotoReadException
import com.example.yaad.feature.snap.domain.PhotoReadFailure
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayOutputStream
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.measureTimeMillis

data class SizeResult(
    val maxSide: Int,
    val kb: Int,
    val imageTokens: Int?,
    val ms: Long,
    val json: String
)

@Singleton
class PhotoSizeBenchmark @Inject constructor(
    private val photoLoader: PhotoLoader,
    private val photoModel: PhotoModel,
    private val clock: Clock
) {
    suspend fun compare(uri: String): List<SizeResult> {
        return try {
            val sizes = listOf(384, 1024, 2048)
            val results = mutableListOf<SizeResult>()
            val userText = PhotoPrompt.userText(LocalDate.now(clock))

            for (size in sizes) {
                val bitmap = photoLoader.load(uri, size)
                val outputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream)
                val kb = outputStream.toByteArray().size / 1024

                var reply: ModelReply
                val ms = measureTimeMillis {
                    reply = photoModel.generate(bitmap, userText)
                }

                results.add(
                    SizeResult(
                        maxSide = size,
                        kb = kb,
                        imageTokens = reply.imageTokens,
                        ms = ms,
                        json = reply.text
                    )
                )
            }
            results
        } catch (e: CancellationException) {
            throw e
        } catch (e: PhotoReadException) {
            throw e
        } catch (e: Exception) {
            if (e.isNetworkError()) {
                throw PhotoReadException(PhotoReadFailure.NETWORK, e)
            } else {
                throw PhotoReadException(PhotoReadFailure.UNKNOWN, e)
            }
        }
    }
}
