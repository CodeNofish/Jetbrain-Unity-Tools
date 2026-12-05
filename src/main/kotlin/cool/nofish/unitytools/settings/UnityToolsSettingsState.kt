package cool.nofish.unitytools.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(name = "UnityToolsSettings", storages = [Storage("unity-tools.xml")])
class UnityToolsSettingsState : PersistentStateComponent<UnityToolsSettingsState> {
    var removeMetaActionEnabled: Boolean = true
    var clocActionEnabled: Boolean = true
    var typoraPath: String = ""
    var unityDataToolsAutoDownload: Boolean = true
    var unityDataToolsDirectory: String = ""
    var languageMode: String = "ENGLISH"
    var autoDetectOnStartup: Boolean = true
    var clocDefaultMetric: String = "LINES"
    var clocAnimationEnabled: Boolean = true

    override fun getState(): UnityToolsSettingsState = this

    override fun loadState(state: UnityToolsSettingsState) {
        removeMetaActionEnabled = state.removeMetaActionEnabled
        clocActionEnabled = state.clocActionEnabled
        typoraPath = state.typoraPath
        unityDataToolsAutoDownload = state.unityDataToolsAutoDownload
        unityDataToolsDirectory = state.unityDataToolsDirectory
        languageMode = state.languageMode
        autoDetectOnStartup = state.autoDetectOnStartup
        clocDefaultMetric = state.clocDefaultMetric
        clocAnimationEnabled = state.clocAnimationEnabled
    }

    companion object {
        @JvmStatic
        fun getInstance(): UnityToolsSettingsState =
            ApplicationManager.getApplication().getService(UnityToolsSettingsState::class.java)
    }
}
