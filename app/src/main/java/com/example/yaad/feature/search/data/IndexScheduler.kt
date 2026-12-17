package com.example.yaad.feature.search.data

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.yaad.feature.search.domain.IndexRequester
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IndexScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) : IndexRequester {
    fun schedule() {
        val request = OneTimeWorkRequestBuilder<IndexWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    override fun requestIndex() {
        schedule()
    }

    companion object {
        const val WORK_NAME = "index"
    }
}
