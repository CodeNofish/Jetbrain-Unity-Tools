package cool.nofish.unitytools.settings

import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import java.awt.BorderLayout
import javax.swing.JComponent

class UnityToolsSettingsConfigurable : Configurable {
    private var checkBox: JBCheckBox? = null

    override fun getDisplayName(): String = UnityToolsMessageBundle.message("settings.UnityTools.displayName")

    override fun getHelpTopic(): String? = null

    override fun createComponent(): JComponent {
        val state = UnityToolsSettingsState.getInstance()
        checkBox = JBCheckBox(
            UnityToolsMessageBundle.message("settings.UnityTools.enableRemoveMeta"),
            state.removeMetaActionEnabled
        )

        return JBPanel<JBPanel<*>>(BorderLayout()).apply {
            border = JBUI.Borders.empty(12)
            add(checkBox, BorderLayout.NORTH)
            add(
                JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.enableRemoveMeta.comment")),
                BorderLayout.CENTER
            )
        }
    }

    override fun isModified(): Boolean =
        checkBox?.isSelected != UnityToolsSettingsState.getInstance().removeMetaActionEnabled

    override fun apply() {
        checkBox?.let { UnityToolsSettingsState.getInstance().removeMetaActionEnabled = it.isSelected }
    }

    override fun reset() {
        checkBox?.isSelected = UnityToolsSettingsState.getInstance().removeMetaActionEnabled
    }

    override fun disposeUIResources() {
        checkBox = null
    }
}
