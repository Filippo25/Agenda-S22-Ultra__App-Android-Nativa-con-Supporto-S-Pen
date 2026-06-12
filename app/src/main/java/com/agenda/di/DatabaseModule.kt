package com.agenda.di

import android.content.Context
import com.agenda.data.db.AppDatabase
import com.agenda.data.db.DrawingDao
import com.agenda.data.db.EventDao
import com.agenda.data.db.EventOverrideDao
import com.agenda.data.db.GlobalNoteDao
import com.agenda.data.db.NotepadStrokeDao
import com.agenda.data.db.RecurrenceOverrideDao
import com.agenda.data.db.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        AppDatabase.getInstance(context)

    @Provides
    fun provideTaskDao(db: AppDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideDrawingDao(db: AppDatabase): DrawingDao = db.drawingDao()

    @Provides
    fun provideGlobalNoteDao(db: AppDatabase): GlobalNoteDao = db.globalNoteDao()

    @Provides
    fun provideNotepadStrokeDao(db: AppDatabase): NotepadStrokeDao = db.notepadStrokeDao()

    @Provides
    fun provideRecurrenceOverrideDao(db: AppDatabase): RecurrenceOverrideDao = db.recurrenceOverrideDao()

    @Provides
    fun provideEventDao(db: AppDatabase): EventDao = db.eventDao()

    @Provides
    fun provideEventOverrideDao(db: AppDatabase): EventOverrideDao = db.eventOverrideDao()
}
