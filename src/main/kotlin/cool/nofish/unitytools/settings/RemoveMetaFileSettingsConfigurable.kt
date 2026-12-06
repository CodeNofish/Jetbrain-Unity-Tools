package cool.nofish.unitytools.settings

import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.JComponent

class RemoveMetaFileSettingsConfigurable : Configurable {
    private var enabledBox: JBCheckBox? = null

    override fun getDisplayName(): String = msg("settings.UnityTools.removeMeta.displayName")

    override fun getHelpTopic(): String? = null

    override fun createComponent(): JComponent {
        enabledBox = JBCheckBox(
            msg("settings.UnityTools.enableRemoveMeta"),
            UnityToolsSettingsState.getInstance().removeMetaActionEnabled
        )
        return JBPanel<JBPanel<*>>(GridBagLayout()).apply {
            border = JBUI.Borders.empty(12)
            add(enabledBox!!, row(0))
            add(JBLabel(msg("settings.UnityTools.enableRemoveMeta.comment")), row(1))
            add(JBLabel(""), fillerRow(2))
        }
    }

    override fun isModified(): Boolean =
        enabledBox?.isSelected != UnityToolsSettingsState.getInstance().removeMetaActionEnabled

    override fun apply() {
        enabledBox?.let { UnityToolsSettingsState.getInstance().removeMetaActionEnabled = it.isSelected }
    }

    override fun reset() {
        enabledBox?.isSelected = UnityToolsSettingsState.getInstance().removeMetaActionEnabled
    }

    override fun disposeUIResources() {
        enabledBox = null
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
