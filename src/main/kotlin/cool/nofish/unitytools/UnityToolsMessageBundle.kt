package cool.nofish.unitytools

import com.intellij.DynamicBundle
import com.intellij.openapi.actionSystem.ActionManager
import cool.nofish.unitytools.settings.UnityToolsSettingsState
import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle
import java.util.concurrent.ConcurrentHashMap

private const val BUNDLE_NAME = "messages.UnityToolsMessageBundle"

enum class UnityToolsLanguage(val id: String, val labelKey: String) {
    ENGLISH("ENGLISH", "settings.UnityTools.language.english"),
    CHINESE("CHINESE", "settings.UnityTools.language.chinese"),
    FOLLOW_IDE("FOLLOW_IDE", "settings.UnityTools.language.followIde");

    companion object {
        fun fromId(id: String?): UnityToolsLanguage = entries.find { it.id == id } ?: ENGLISH
    }
}

internal fun messageLocale(language: UnityToolsLanguage, ideLocale: Locale): Locale = when (language) {
    UnityToolsLanguage.ENGLISH -> Locale.ROOT
    UnityToolsLanguage.CHINESE -> Locale.SIMPLIFIED_CHINESE
    UnityToolsLanguage.FOLLOW_IDE ->
        if (ideLocale.language.equals("zh", ignoreCase = true)) Locale.SIMPLIFIED_CHINESE else Locale.ROOT
}

object UnityToolsMessageBundle {
    private val classLoader: ClassLoader = UnityToolsMessageBundle::class.java.classLoader
    private val bundles = ConcurrentHashMap<Locale, ResourceBundle>()

    fun currentLanguage(): UnityToolsLanguage =
        UnityToolsLanguage.fromId(UnityToolsSettingsState.getInstance().languageMode)

    fun currentLocale(): Locale = messageLocale(currentLanguage(), DynamicBundle.getLocale())

    fun message(key: String, vararg params: Any): String {
        val locale = currentLocale()
        val bundle = bundles.getOrPut(locale) { ResourceBundle.getBundle(BUNDLE_NAME, locale, classLoader) }
        val pattern = bundle.getString(key)
        return if (params.isEmpty()) pattern else MessageFormat.format(pattern, *params.map { it.toString() }.toTypedArray())
    }

    fun invalidateLocaleCache() = bundles.clear()

    fun applyPresentations() {
        val manager = ActionManager.getInstance()
        ACTION_KEYS.forEach { (id, key) ->
            val presentation = manager.getAction(id)?.templatePresentation ?: return@forEach
            presentation.text = message("$key.text")
            presentation.description = message("$key.description")
        }
        manager.getAction("UnityTools")?.templatePresentation?.text = message("group.UnityTools.text")
        manager.getAction("UnityTools.Rider")?.templatePresentation?.text = message("group.UnityTools.text")
        manager.getAction("UnityTools.UnityDataTools")?.templatePresentation?.text =
            message("group.UnityDataTools.text")
    }

    private val ACTION_KEYS = listOf(
        "UnityTools.RemoveMetaFile" to "action.UnityTools.RemoveMetaFile",
        "UnityTools.OpenWithTypora" to "action.UnityTools.OpenWithTypora",
        "UnityTools.Cloc" to "action.UnityTools.Cloc",
        "UnityTools.UnityDataTools.Analyze" to "action.UnityTools.UnityDataTools.Analyze",
        "UnityTools.UnityDataTools.Dump" to "action.UnityTools.UnityDataTools.Dump",
        "UnityTools.UnityDataTools.ArchiveInfo" to "action.UnityTools.UnityDataTools.ArchiveInfo",
        "UnityTools.UnityDataTools.ArchiveList" to "action.UnityTools.UnityDataTools.ArchiveList",
        "UnityTools.UnityDataTools.SerializedFile" to "action.UnityTools.UnityDataTools.SerializedFile",
        "UnityTools.UnityDataTools.FindRefs" to "action.UnityTools.UnityDataTools.FindRefs"
    )
}
