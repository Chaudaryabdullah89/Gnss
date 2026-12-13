package com.surveyx.gnss3.data

import androidx.room.Database
import androidx.room.RoomDatabase

/** Version 1 of the 3.0 database. Every change gets a migration and its schema in gnss3/data/schemas. */
@Database(entities = [ProjectEntity::class, PointEntity::class, CodeEntity::class, TargetEntity::class], version = 1, exportSchema = true)
abstract class SurveyDatabase : RoomDatabase() {
    abstract fun projects(): ProjectDao
    abstract fun points(): PointDao
    abstract fun codes(): CodeDao
    abstract fun targets(): TargetDao
}
