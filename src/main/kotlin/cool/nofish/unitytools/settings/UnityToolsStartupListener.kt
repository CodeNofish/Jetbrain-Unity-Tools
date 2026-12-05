package cool.nofish.unitytools.settings

import com.intellij.ide.AppLifecycleListener
import cool.nofish.unitytools.UnityToolsMessageBundle

class UnityToolsStartupListener : AppLifecycleListener {
    override fun appStarted() {
        SettingAutoDetection.run()
        UnityToolsMessageBundle.applyPresentations()
    }
}
