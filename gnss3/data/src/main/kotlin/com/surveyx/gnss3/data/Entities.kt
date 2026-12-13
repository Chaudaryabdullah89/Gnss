package com.surveyx.gnss3.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A job: its own points, codes, road, drawing and targets, in one coordinate system */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** e.g. "UTM 43N", "EPSG:24313"; null until chosen */
    val crs: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

/** A surveyed point. Coordinates are grid metres in the project's coordinate system. */
@Entity(tableName = "points", foreignKeys = [ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId"), Index(value = ["projectId", "name"], unique = true)])
data class PointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val e: Double, val n: Double, val z: Double?,
    val code: String = "",
    /** feature line it belongs to, e.g. "EP-L#2"; null for a lone point */
    val line: String? = null,
    val closesLine: Boolean = false,
    /** "phone", "receiver", "import" */
    val source: String,
    /** FixQuality name */
    val quality: String,
    val accuracyM: Double? = null,
    val lat: Double? = null, val lon: Double? = null,
    val note: String? = null,
    val photoUri: String? = null,
    val recordedAt: Long,
)

/** A field code of a project */
@Entity(tableName = "codes", primaryKeys = ["projectId", "code"], foreignKeys = [ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = ForeignKey.CASCADE)])
data class CodeEntity(val projectId: Long, val code: String, val name: String, val isLine: Boolean, val aci: Int, val sort: Int)

/** A point to set out */
@Entity(tableName = "targets", foreignKeys = [ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = ForeignKey.CASCADE)], indices = [Index("projectId")])
data class TargetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val e: Double, val n: Double, val z: Double?,
    val code: String = "",
    /** where it came from: "typed", "file", "grid", "structure", "drawing", "survey" */
    val source: String,
    val sort: Int,
)
