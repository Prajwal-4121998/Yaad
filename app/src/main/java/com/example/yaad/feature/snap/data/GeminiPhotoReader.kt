package com.example.yaad.feature.snap.data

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
