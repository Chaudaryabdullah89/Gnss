package com.surveyx.gnss3.data

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.settingsStore by preferencesDataStore(name = "surveyx_settings")

@Module @InstallIn(SingletonComponent::class)
object DataModule {
    @Provides @Singleton fun database(@ApplicationContext c: Context): SurveyDatabase = Room.databaseBuilder(c, SurveyDatabase::class.java, "surveyx.db").build()
    @Provides @Singleton fun settings(@ApplicationContext c: Context): SettingsStore = SettingsStore(c.settingsStore)
    @Provides @Singleton fun projects(db: SurveyDatabase, s: SettingsStore): ProjectRepository = ProjectRepository(db, s)
    @Provides @Singleton fun position(): PositionSource = NoPositionSource()
}
