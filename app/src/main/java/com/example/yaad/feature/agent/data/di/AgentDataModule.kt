package com.example.yaad.feature.agent.data.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.agent.data.DefaultAgentFactory
import com.example.yaad.feature.agent.data.GeminiAgentAssistant
import com.example.yaad.feature.agent.data.NoteFinderAdapter
import com.example.yaad.feature.agent.data.RoomTaskStore
import com.example.yaad.feature.agent.data.WorkManagerReminderScheduler
import com.example.yaad.feature.agent.data.db.TaskDao
import com.example.yaad.feature.agent.data.db.TasksDb
import com.example.yaad.feature.agent.domain.AgentAssistant
import com.example.yaad.feature.agent.domain.AgentFactory
import com.example.yaad.feature.agent.domain.AgentTool
import com.example.yaad.feature.agent.domain.CreateTaskTool
import com.example.yaad.feature.agent.domain.ListTasksTool
import com.example.yaad.feature.agent.domain.MakePlanTool
import com.example.yaad.feature.agent.domain.NoteFinder
import com.example.yaad.feature.agent.domain.ReminderScheduler
import com.example.yaad.feature.agent.domain.SearchNotesTool
import com.example.yaad.feature.agent.domain.SetReminderTool
import com.example.yaad.feature.agent.domain.TaskStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AgentDataModule {

    @Binds
    @Singleton
    abstract fun bindTaskStore(impl: RoomTaskStore): TaskStore

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: WorkManagerReminderScheduler): ReminderScheduler

    @Binds
    @Singleton
    abstract fun bindNoteFinder(impl: NoteFinderAdapter): NoteFinder

    @Binds
    @Singleton
    abstract fun bindAgentFactory(impl: DefaultAgentFactory): AgentFactory

    companion object {
        @Provides
        @Singleton
        fun provideTasksDb(
            @ApplicationContext context: Context
        ): TasksDb {
            val dbFile = context.getDatabasePath("tasks.db")
            return Room.databaseBuilder<TasksDb>(
                context = context,
                name = dbFile.absolutePath
            )
                .setDriver(AndroidSQLiteDriver())
                .build()
        }

        @Provides
        fun provideTaskDao(db: TasksDb): TaskDao = db.taskDao()

        @Provides
        @Singleton
        fun provideCreateTaskTool(taskStore: TaskStore): CreateTaskTool = CreateTaskTool(taskStore)

        @Provides
        @Singleton
        fun provideSearchNotesTool(noteFinder: NoteFinder, clock: Clock): SearchNotesTool = SearchNotesTool(noteFinder, clock)

        @Provides
        @Singleton
        fun provideSetReminderTool(
            scheduler: ReminderScheduler,
            clock: Clock
        ): SetReminderTool = SetReminderTool(scheduler, clock)

        @Provides
        @Singleton
        fun provideListTasksTool(taskStore: TaskStore): ListTasksTool = ListTasksTool(taskStore)

        @Provides
        @Singleton
        fun provideMakePlanTool(): MakePlanTool = MakePlanTool()

        @Provides
        @Singleton
        fun provideAgentTools(
            createTaskTool: CreateTaskTool,
            searchNotesTool: SearchNotesTool,
            setReminderTool: SetReminderTool,
            listTasksTool: ListTasksTool,
            makePlanTool: MakePlanTool
        ): List<AgentTool> = listOf(createTaskTool, searchNotesTool, setReminderTool, listTasksTool, makePlanTool)

        @Provides
        @Singleton
        fun provideAgentAssistant(
            @IoDispatcher ioDispatcher: CoroutineDispatcher,
            clock: Clock,
            tools: @JvmSuppressWildcards List<AgentTool>
        ): AgentAssistant = GeminiAgentAssistant(
            ioDispatcher = ioDispatcher,
            clock = clock,
            tools = tools
        )
    }
}
