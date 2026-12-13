package com.surveyx.gnss3.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ProjectRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var db: SurveyDatabase
    private lateinit var repo: ProjectRepository
    private lateinit var settings: SettingsStore
    private var now = 1_000L
    private val scope = TestScope(UnconfinedTestDispatcher())

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SurveyDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsStore(PreferenceDataStoreFactory.create(scope = scope.backgroundScope) { File(tmp.root, "s.preferences_pb") })
        repo = ProjectRepository(db, settings) { now++ }
    }
    @After fun tearDown() = db.close()

    @Test fun firstStartMakesAProjectWithTheRoadCodes() = scope.runTest {
        val id = repo.ensureCurrent()
        assertEquals(id, settings.settings.first().currentProjectId)
        assertEquals("My first project", repo.current.first()?.name)
        val codes = repo.codes(id).first()
        assertEquals(12, codes.size)
        assertEquals("CL", codes.first().code)
        assertEquals(id, repo.ensureCurrent()) // stays on it
    }

    @Test fun namesAreUniqueAndSwitchingWorks() = scope.runTest {
        val a = repo.create("Canal road")
        val b = repo.create("Canal road")
        assertEquals("Canal road 2", db.projects().get(b)?.name)
        assertEquals(b, settings.settings.first().currentProjectId)
        repo.open(a)
        assertEquals(a, repo.current.first()?.id)
        repo.rename(a, "  Canal road, phase 1  ")
        assertEquals("Canal road, phase 1", db.projects().get(a)?.name)
        repo.setCrs(a, "UTM 43N")
        assertEquals("UTM 43N", db.projects().get(a)?.crs)
    }

    @Test fun summaryCountsPointsAndTargets() = scope.runTest {
        val id = repo.create("Bridge")
        db.points().insert(PointEntity(projectId = id, name = "P001", e = 1.0, n = 2.0, z = 3.0, source = "phone", quality = "PHONE", recordedAt = 5))
        db.points().insert(PointEntity(projectId = id, name = "P002", e = 1.0, n = 2.0, z = null, code = "CL", line = "CL#1", source = "phone", quality = "PHONE", recordedAt = 6))
        db.targets().insertAll(listOf(TargetEntity(projectId = id, name = "PA1", e = 0.0, n = 0.0, z = null, source = "grid", sort = 0)))
        val s = repo.summary.first()
        assertNotNull(s); assertEquals(2, s!!.points); assertEquals(1, s.targets)
        assertEquals(listOf("P001", "P002"), repo.points(id).first().map { it.name })
    }

    @Test fun deletingAProjectDeletesItsData() = scope.runTest {
        val id = repo.create("Temp")
        db.points().insert(PointEntity(projectId = id, name = "P1", e = 0.0, n = 0.0, z = null, source = "phone", quality = "PHONE", recordedAt = 1))
        db.projects().delete(db.projects().get(id)!!)
        assertTrue(repo.points(id).first().isEmpty())
        assertTrue(repo.codes(id).first().isEmpty())
    }

    @Test fun settingsRemember() = scope.runTest {
        settings.setAppearance("dark"); settings.setGloveMode(true); settings.setFirstStartDone(true); settings.setLastTab("stake")
        val s = settings.settings.first()
        assertEquals("dark", s.appearance); assertTrue(s.gloveMode); assertTrue(s.firstStartDone); assertEquals("stake", s.lastTab)
    }
}
