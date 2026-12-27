package com.example.yaad.feature.agent.data

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.agent.domain.ReminderScheduler
import com.example.yaad.feature.agent.domain.ScheduleResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class WorkManagerReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ReminderScheduler {

    override suspend fun schedule(at: ZonedDateTime, message: String): ScheduleResult = withContext(ioDispatcher) {
        val workManager = WorkManager.getInstance(context)
        val workName = computeWorkName(at, message)

        val existingWork = workManager.getWorkInfosForUniqueWork(workName).get()
        if (existingWork.any { !it.state.isFinished }) {
            return@withContext ScheduleResult.AlreadySet
        }

        val now = ZonedDateTime.now(clock)
        val delayMillis = Duration.between(now, at).toMillis().coerceAtLeast(0)

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("message" to message))
            .build()

        workManager.enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.KEEP,
            request
        )

        ScheduleResult.Set
    }

    private fun computeWorkName(at: ZonedDateTime, message: String): String {
        val tokens = com.example.yaad.feature.agent.domain.TaskTitles.tokens(message).sorted().joinToString(" ")
        val raw = "${at.toInstant().toEpochMilli()}_$tokens"
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(raw.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "reminder_$hex"
    }
}
