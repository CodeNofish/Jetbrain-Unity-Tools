package cool.nofish.unitytools.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.ide.AppLifecycleListener
import cool.nofish.unitytools.UnityToolsMessageBundle

class UnityToolsStartupListener : AppLifecycleListener {
    override fun appStarted() {
        SettingAutoDetection.run()
        ApplicationManager.getApplication().invokeLater {
            UnityToolsMessageBundle.applyPresentations()
        }
    }
}
