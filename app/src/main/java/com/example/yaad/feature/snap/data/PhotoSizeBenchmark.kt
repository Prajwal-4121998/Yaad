package com.example.yaad.feature.snap.data

import android.graphics.Bitmap
import com.example.yaad.feature.snap.domain.PhotoPrompt
import com.example.yaad.feature.snap.domain.PhotoReadException
import com.example.yaad.feature.snap.domain.PhotoReadFailure
import com.example.yaad.feature.snap.domain.SizeBenchmark
import com.example.yaad.feature.snap.domain.SizeResult
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayOutputStream
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.measureTimeMillis

@Singleton
class PhotoSizeBenchmark @Inject constructor(
    private val photoLoader: PhotoLoader,
    private val photoModel: PhotoModel,
    private val clock: Clock
) : SizeBenchmark {
    override suspend fun compare(photoUri: String): List<SizeResult> {
        return try {
            val sizes = listOf(384, 1024, 2048)
            val results = mutableListOf<SizeResult>()
            val userText = PhotoPrompt.userText(LocalDate.now(clock))

            for (size in sizes) {
                var kb = 0
                var ms = 0L
                try {
                    val bitmap = photoLoader.load(photoUri, size)
                    val outputStream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
                    kb = outputStream.toByteArray().size / 1024

                    var reply: ModelReply
                    ms = measureTimeMillis {
                        reply = photoModel.generate(bitmap, userText)
                    }
                    val raw = parseReply(reply.text)

                    results.add(
                        SizeResult(
                            maxSide = size,
                            kb = kb,
                            imageTokens = reply.imageTokens,
                            ms = ms,
                            readable = raw.readable,
                            title = raw.title,
                            text = raw.text,
                            date = raw.date,
                            amount = raw.amount,
                            failed = false
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    results.add(
                        SizeResult(
                            maxSide = size,
                            kb = kb,
                            imageTokens = null,
                            ms = ms,
                            readable = false,
                            title = "",
                            text = "",
                            date = null,
                            amount = null,
                            failed = true
                        )
                    )
                }
            }
            results
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw PhotoReadException(PhotoReadFailure.UNKNOWN, e)
        }
    }
}
