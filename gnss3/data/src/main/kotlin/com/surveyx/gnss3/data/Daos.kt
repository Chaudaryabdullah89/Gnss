package com.surveyx.gnss3.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao interface ProjectDao {
    @Insert suspend fun insert(p: ProjectEntity): Long
    @Update suspend fun update(p: ProjectEntity)
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC") fun all(): Flow<List<ProjectEntity>>
    @Query("SELECT * FROM projects WHERE id = :id") fun byId(id: Long): Flow<ProjectEntity?>
    @Query("SELECT * FROM projects WHERE id = :id") suspend fun get(id: Long): ProjectEntity?
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC LIMIT 1") suspend fun latest(): ProjectEntity?
    @Query("UPDATE projects SET updatedAt = :at WHERE id = :id") suspend fun touch(id: Long, at: Long)
    @Delete suspend fun delete(p: ProjectEntity)
}

@Dao interface PointDao {
    @Insert suspend fun insert(p: PointEntity): Long
    @Update suspend fun update(p: PointEntity)
    @Delete suspend fun delete(p: PointEntity)
    @Query("SELECT * FROM points WHERE projectId = :projectId ORDER BY recordedAt, id") fun inProject(projectId: Long): Flow<List<PointEntity>>
    @Query("SELECT COUNT(*) FROM points WHERE projectId = :projectId") fun count(projectId: Long): Flow<Int>
    @Query("SELECT name FROM points WHERE projectId = :projectId") suspend fun names(projectId: Long): List<String>
}

@Dao interface CodeDao {
    @Upsert suspend fun upsert(c: CodeEntity)
    @Upsert suspend fun upsertAll(c: List<CodeEntity>)
    @Delete suspend fun delete(c: CodeEntity)
    @Query("SELECT * FROM codes WHERE projectId = :projectId ORDER BY sort, code") fun inProject(projectId: Long): Flow<List<CodeEntity>>
}

@Dao interface TargetDao {
    @Insert suspend fun insertAll(t: List<TargetEntity>): List<Long>
    @Delete suspend fun delete(t: TargetEntity)
    @Query("SELECT * FROM targets WHERE projectId = :projectId ORDER BY sort, id") fun inProject(projectId: Long): Flow<List<TargetEntity>>
    @Query("SELECT COUNT(*) FROM targets WHERE projectId = :projectId") fun count(projectId: Long): Flow<Int>
}
