package com.example.yaad.feature.snap.data

import android.util.Log
import com.example.yaad.feature.snap.domain.PhotoPrompt
import com.example.yaad.feature.snap.domain.PhotoReadException
import com.example.yaad.feature.snap.domain.PhotoReadFailure
import com.example.yaad.feature.snap.domain.PhotoReader
import com.example.yaad.feature.snap.domain.PhotoResult
import com.example.yaad.feature.snap.domain.toPhotoResult
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeminiPhotoReader @Inject constructor(
    private val photoLoader: PhotoLoader,
    private val photoModel: PhotoModel,
    private val clock: Clock
) : PhotoReader {

    override suspend fun read(photoUri: String): PhotoResult {
        return try {
            val bitmap = photoLoader.load(photoUri, MAX_SIDE)
            val userText = PhotoPrompt.userText(LocalDate.now(clock))
            val modelReply = photoModel.generate(bitmap, userText)
            val raw = parseReply(modelReply.text)
            val unreadableResult = raw.toPhotoResult(null)
            if (unreadableResult is PhotoResult.Unreadable) {
                return unreadableResult
            }
            val savedPath = photoLoader.save(bitmap)
            raw.toPhotoResult(savedPath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PhotoReadException) {
//            Log.w("YaadReader", "${e.javaClass.simpleName} ${e.reason}")
            // TEMP debug line. Remove before the final commit of the day.
            Log.w(
                "YaadReader",
                e.javaClass.simpleName +
                        " | " + (e.message ?: "no message").replace('\n', ' ').take(300) +
                        " | " + e.stackTrace.take(3).joinToString(" < ") {
                    it.className.substringAfterLast('.') + "." + it.methodName + ":" + it.lineNumber
                }
            )
            throw e
        } catch (e: Exception) {
            val failure = if (e.isNetworkError()) PhotoReadFailure.NETWORK else PhotoReadFailure.UNKNOWN
//            Log.w("YaadReader", "${e.javaClass.simpleName} $failure")
            // TEMP debug line. Remove before the final commit of the day.
            Log.w(
                "YaadReader",
                e.javaClass.simpleName +
                        " | " + (e.message ?: "no message").replace('\n', ' ').take(300) +
                        " | " + e.stackTrace.take(3).joinToString(" < ") {
                    it.className.substringAfterLast('.') + "." + it.methodName + ":" + it.lineNumber
                }
            )
            throw PhotoReadException(failure, e)
        }
    }
}
