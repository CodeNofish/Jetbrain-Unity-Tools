package cool.nofish.unitytools.settings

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
            UnityToolsMessageBundle.applyPresentations()
        }
    }

    private companion object {
        private val started = AtomicBoolean(false)
    }
}
