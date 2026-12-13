package com.surveyx.gnss3.data

import com.surveyx.gnss3.model.DEFAULT_CODES
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The current project and what is in it, for every screen */
data class ProjectSummary(val project: ProjectEntity, val points: Int, val targets: Int)

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectRepository(private val db: SurveyDatabase, private val settings: SettingsStore, private val clock: () -> Long = System::currentTimeMillis) {
    val projects: Flow<List<ProjectEntity>> = db.projects().all()

    val current: Flow<ProjectEntity?> = settings.settings.map { it.currentProjectId }.flatMapLatest { id -> if (id == null) flowOf(null) else db.projects().byId(id) }

    val summary: Flow<ProjectSummary?> = current.flatMapLatest { p ->
        if (p == null) flowOf(null)
        else kotlinx.coroutines.flow.combine(db.points().count(p.id), db.targets().count(p.id)) { pts, tg -> ProjectSummary(p, pts, tg) }
    }

    fun codes(projectId: Long) = db.codes().inProject(projectId)
    fun points(projectId: Long) = db.points().inProject(projectId)
    fun targets(projectId: Long) = db.targets().inProject(projectId)

    /** A new project with the road codes, made current. A name already used gets " 2", " 3"… */
    suspend fun create(name: String, crs: String? = null): Long {
        val base = name.trim().ifEmpty { "Project" }.take(60)
        val used = db.projects().all().first().map { it.name }.toSet()
        var n = base; var k = 2
        while (n in used) n = "$base ${k++}"
        val now = clock()
        val id = db.projects().insert(ProjectEntity(name = n, crs = crs, createdAt = now, updatedAt = now))
        db.codes().upsertAll(DEFAULT_CODES.mapIndexed { i, c -> CodeEntity(id, c.code, c.name, c.isLine, c.aci, i) })
        settings.setCurrentProject(id)
        return id
    }

    suspend fun open(id: Long) { db.projects().touch(id, clock()); settings.setCurrentProject(id) }

    suspend fun rename(id: Long, name: String) { val p = db.projects().get(id) ?: return; db.projects().update(p.copy(name = name.trim().take(60).ifEmpty { p.name }, updatedAt = clock())) }

    suspend fun setCrs(id: Long, crs: String) { val p = db.projects().get(id) ?: return; db.projects().update(p.copy(crs = crs, updatedAt = clock())) }

    /** The current project, or the most recent one, or a new "My first project" */
    suspend fun ensureCurrent(): Long {
        settings.settings.first().currentProjectId?.let { id -> if (db.projects().get(id) != null) return id }
        db.projects().latest()?.let { settings.setCurrentProject(it.id); return it.id }
        return create("My first project")
    }
}
