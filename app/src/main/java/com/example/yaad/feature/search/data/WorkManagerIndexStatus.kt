package com.example.yaad.feature.search.data

import android.content.Context
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.yaad.feature.search.domain.IndexStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class WorkManagerIndexStatus @Inject constructor(
    @ApplicationContext private val context: Context
) : IndexStatus {
    override val isIndexing: Flow<Boolean> =
        WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow(IndexScheduler.WORK_NAME)
            .map { list ->
                list.any { info ->
                    info.state == WorkInfo.State.ENQUEUED || info.state == WorkInfo.State.RUNNING
                }
            }
}
