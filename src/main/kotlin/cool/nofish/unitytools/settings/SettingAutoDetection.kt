package cool.nofish.unitytools.settings

import cool.nofish.unitytools.unitydatatool.UnityDataToolManager

internal interface PathDetector {
    val displayName: String
    fun isNeeded(state: UnityToolsSettingsState): Boolean
    fun detect(): String?
    fun apply(state: UnityToolsSettingsState, value: String)
}

internal object TyporaPathDetector : PathDetector {
    override val displayName: String get() = "Typora"

    override fun isNeeded(state: UnityToolsSettingsState): Boolean = state.typoraPath.isBlank()

    override fun detect(): String? = TyporaLocator.detect()

    override fun apply(state: UnityToolsSettingsState, value: String) {
        state.typoraPath = value
    }
}

internal object UnityDataToolsPathDetector : PathDetector {
    override val displayName: String get() = "UnityDataTools"

    override fun isNeeded(state: UnityToolsSettingsState): Boolean = state.unityDataToolsDirectory.isBlank()

    override fun detect(): String? =
        UnityDataToolManager.getInstance().findExecutable()?.parentFile?.absolutePath

    override fun apply(state: UnityToolsSettingsState, value: String) {
        state.unityDataToolsDirectory = value
    }
}

internal fun applyDetections(state: UnityToolsSettingsState, detectors: List<PathDetector>): Boolean {
    if (!state.autoDetectOnStartup) return false
    var changed = false
    detectors.forEach { detector ->
        if (!detector.isNeeded(state)) return@forEach
        val detected = try {
            detector.detect()
        } catch (_: Exception) {
            null
        }
        if (!detected.isNullOrBlank()) {
            detector.apply(state, detected.trim())
            changed = true
        }
    }
    return changed
}

object SettingAutoDetection {
    private val detectors = listOf(TyporaPathDetector, UnityDataToolsPathDetector)

    fun run(): Boolean = applyDetections(UnityToolsSettingsState.getInstance(), detectors)
}
