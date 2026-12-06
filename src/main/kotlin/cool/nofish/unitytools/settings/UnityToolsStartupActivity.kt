package cool.nofish.unitytools.settings

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.application.ApplicationInfo
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import cool.nofish.unitytools.UnityToolsMessageBundle
import java.util.concurrent.atomic.AtomicBoolean

class UnityToolsStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        if (!started.compareAndSet(false, true)) return
        SettingAutoDetection.run()
        ApplicationManager.getApplication().invokeLater {
            removeRiderToolsDuplicate()
            UnityToolsMessageBundle.applyPresentations()
        }
    }

    private fun removeRiderToolsDuplicate() {
        if (ApplicationInfo.getInstance().build.productCode != "RD") return
        // Rider embeds ProjectViewPopupMenu under its Tools submenu, while rider-actions.xml
        // already adds a root-level Unity Tools group. Drop the embedded copy to avoid duplicates.
        val manager = ActionManager.getInstance()
        val projectViewMenu = manager.getAction("ProjectViewPopupMenu") as? DefaultActionGroup ?: return
        val unityTools = manager.getAction("UnityTools") ?: return
        projectViewMenu.remove(unityTools)
    }

    private companion object {
        private val started = AtomicBoolean(false)
    }
}
