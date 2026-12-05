package cool.nofish.unitytools.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import cool.nofish.unitytools.unitydatatool.UnityDataToolAnalyzeAction
import cool.nofish.unitytools.unitydatatool.UnityDataToolArchiveInfoAction
import cool.nofish.unitytools.unitydatatool.UnityDataToolArchiveListAction
import cool.nofish.unitytools.unitydatatool.UnityDataToolDumpAction
import cool.nofish.unitytools.unitydatatool.UnityDataToolFindRefsAction
import cool.nofish.unitytools.unitydatatool.UnityDataToolSerializedFileAction
import org.junit.Assert.assertEquals
import org.junit.Test

class ActionUpdateThreadTest {
    @Test
    fun `context actions read virtual files on background thread`() {
        assertEquals(ActionUpdateThread.BGT, RemoveMetaFileAction().getActionUpdateThread())
        assertEquals(ActionUpdateThread.BGT, OpenWithTyporaAction().getActionUpdateThread())
        assertEquals(ActionUpdateThread.BGT, ClocAction().getActionUpdateThread())
    }

    @Test
    fun `unity data tool actions read virtual files on background thread`() {
        val actions = listOf(
            UnityDataToolAnalyzeAction(),
            UnityDataToolDumpAction(),
            UnityDataToolArchiveInfoAction(),
            UnityDataToolArchiveListAction(),
            UnityDataToolSerializedFileAction(),
            UnityDataToolFindRefsAction()
        )
        actions.forEach { assertEquals(ActionUpdateThread.BGT, it.getActionUpdateThread()) }
    }
}
