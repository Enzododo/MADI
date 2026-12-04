package com.noteflow.app

import android.app.Application
import androidx.room.Room
import com.noteflow.app.data.AppDatabase
import com.noteflow.app.data.MIGRATION_1_2
import com.noteflow.app.data.NoteRepository
import com.noteflow.app.data.SettingsRepository

class NoteFlowApp : Application() {
    val repository by lazy {
        NoteRepository(
            Room.databaseBuilder(this, AppDatabase::class.java, "noteflow.db")
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()
                .build()
        )
    }
    val settingsRepository by lazy { SettingsRepository(this) }
}
