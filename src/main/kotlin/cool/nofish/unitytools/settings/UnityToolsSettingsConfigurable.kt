package cool.nofish.unitytools.settings

import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsLanguage
import cool.nofish.unitytools.UnityToolsMessageBundle
import java.awt.Component
import java.awt.Font
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.DefaultListCellRenderer
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JList

class UnityToolsSettingsConfigurable : Configurable {
    private var autoDetectBox: JBCheckBox? = null
    private var languageBox: JComboBox<UnityToolsLanguage>? = null

    override fun getDisplayName(): String = msg("settings.UnityTools.displayName")

    override fun getHelpTopic(): String? = null

    override fun createComponent(): JComponent {
        val state = UnityToolsSettingsState.getInstance()
        autoDetectBox = JBCheckBox(msg("settings.UnityTools.autoDetect"), state.autoDetectOnStartup)
        languageBox = JComboBox(UnityToolsLanguage.entries.toTypedArray()).apply {
            renderer = object : DefaultListCellRenderer() {
                override fun getListCellRendererComponent(
                    list: JList<*>?,
                    value: Any?,
                    index: Int,
                    isSelected: Boolean,
                    hasFocus: Boolean
                ): Component {
                    super.getListCellRendererComponent(list, value, index, isSelected, hasFocus)
                    if (value is UnityToolsLanguage) text = msg(value.labelKey)
                    return this
                }
            }
            selectedItem = UnityToolsLanguage.fromId(state.languageMode)
        }

        return JBPanel<JBPanel<*>>(GridBagLayout()).apply {
            border = JBUI.Borders.empty(12)
            add(JBLabel(msg("settings.UnityTools.page.general")).apply {
                font = font.deriveFont(Font.BOLD, font.size2D + 2f)
            }, row(0))
            add(autoDetectBox!!, row(1))
            add(JBLabel(msg("settings.UnityTools.autoDetect.comment")), row(2))
            add(JBLabel(msg("settings.UnityTools.language")), row(3))
            add(languageBox!!, row(4))
            add(JBLabel(msg("settings.UnityTools.language.comment")), row(5))
            add(JBLabel(""), fillerRow(6))
        }
    }

    override fun isModified(): Boolean {
        val state = UnityToolsSettingsState.getInstance()
        return autoDetectBox?.isSelected != state.autoDetectOnStartup ||
            (languageBox?.selectedItem as? UnityToolsLanguage)?.id != state.languageMode
    }

    override fun apply() {
        val state = UnityToolsSettingsState.getInstance()
        autoDetectBox?.let { state.autoDetectOnStartup = it.isSelected }
        (languageBox?.selectedItem as? UnityToolsLanguage)?.let { state.languageMode = it.id }
        UnityToolsMessageBundle.invalidateLocaleCache()
        UnityToolsMessageBundle.applyPresentations()
    }

    override fun reset() {
        val state = UnityToolsSettingsState.getInstance()
        autoDetectBox?.isSelected = state.autoDetectOnStartup
        languageBox?.selectedItem = UnityToolsLanguage.fromId(state.languageMode)
    }

    override fun disposeUIResources() {
        autoDetectBox = null
        languageBox = null
    }

    private fun row(index: Int): GridBagConstraints = GridBagConstraints(
        0, index, 1, 1, 1.0, 0.0,
        GridBagConstraints.WEST, GridBagConstraints.HORIZONTAL, JBUI.insetsBottom(8), 0, 0
    )

    private fun fillerRow(index: Int): GridBagConstraints = GridBagConstraints(
        0, index, 1, 1, 1.0, 1.0,
        GridBagConstraints.CENTER, GridBagConstraints.BOTH, JBUI.emptyInsets(), 0, 0
    )

    private fun msg(key: String): String = UnityToolsMessageBundle.message(key)
}
