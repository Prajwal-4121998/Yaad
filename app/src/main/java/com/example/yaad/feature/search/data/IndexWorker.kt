package com.example.yaad.feature.search.data

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.yaad.feature.search.domain.NoteIndexer
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlin.coroutines.cancellation.CancellationException

@HiltWorker
class IndexWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val indexer: NoteIndexer
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val result = indexer.catchUp()
            Log.d(
                "YaadIndex",
                "indexed=${result.indexed}, failed=${result.failed}, modelMissing=${result.modelMissing}"
            )
            if (result.modelMissing) {
                Result.success()
            } else if (result.failed > 0 && runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.success()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
}
