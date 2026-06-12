package com.agenda.di

import com.agenda.data.backup.BackupRepository
import com.agenda.data.backup.BackupRepositoryImpl
import com.agenda.data.repository.DrawingRepository
import com.agenda.data.repository.DrawingRepositoryImpl
import com.agenda.data.repository.EventRepository
import com.agenda.data.repository.EventRepositoryImpl
import com.agenda.data.repository.GlobalNoteRepository
import com.agenda.data.repository.GlobalNoteRepositoryImpl
import com.agenda.data.repository.NotepadStrokeRepository
import com.agenda.data.repository.NotepadStrokeRepositoryImpl
import com.agenda.data.repository.TaskRepository
import com.agenda.data.repository.TaskRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindDrawingRepository(impl: DrawingRepositoryImpl): DrawingRepository

    @Binds
    @Singleton
    abstract fun bindGlobalNoteRepository(impl: GlobalNoteRepositoryImpl): GlobalNoteRepository

    @Binds
    @Singleton
    abstract fun bindNotepadStrokeRepository(impl: NotepadStrokeRepositoryImpl): NotepadStrokeRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    @Singleton
    abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository
}
