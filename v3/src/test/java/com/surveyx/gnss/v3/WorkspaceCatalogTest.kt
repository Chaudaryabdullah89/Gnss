package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.Destination
import com.surveyx.gnss.v3.ui.Workspace
import org.junit.Assert.*
import org.junit.Test
class WorkspaceCatalogTest {
    @Test fun everyWorkspaceHasAnExplicitImplementationPhase() {
        assertEquals(23,Workspace.entries.size)
        assertEquals(23,Workspace.entries.map{it.title}.toSet().size)
        assertTrue(Workspace.entries.all{it.phase in 3..10 && it.action.isNotBlank()})
    }
    @Test fun searchIsCaseInsensitiveAndScoped() {
        assertEquals(listOf(Workspace.NTRIP),Workspace.forTab(Destination.SURVEY," NTRIP "))
        assertTrue(Workspace.forTab(Destination.MAP,"NTRIP").isEmpty())
        assertTrue(Workspace.forTab(Destination.PROJECTS,"").contains(Workspace.NEW_PROJECT))
    }
}
