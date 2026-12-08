package com.surveyx.gnss.v3
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.surveyx.gnss.v3.core.*
import com.surveyx.gnss.v3.data.SurveyJson
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class StorageTest {
 @Test fun backupPreservesUnknownAndTrash(){
    val p=SurveyPoint("id","P1","ROAD",500000.0,3600000.0,null,null,"EPSG:32643",0,0,true,"Imported","UNVERIFIED","Unknown (imported)")
    val project=LocalProject("site","Test",crs=p.crs,points=listOf(p))
    val original=LocalSurvey(listOf(project),project.key)
    assertEquals(original,SurveyJson.decode(SurveyJson.encode(original)))
 }
 @Test fun restoreDoesNotOverwrite(){
    val p=LocalProject("site","Test")
    val s=LocalSurvey(listOf(p),p.key)
    val restored=Interchange.mergeCopies(s,s)
    assertEquals(p,restored.projects.first())
    assertNotEquals(p.key,restored.activeKey)
 }
}
