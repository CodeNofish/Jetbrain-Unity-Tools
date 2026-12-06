package cool.nofish.unitytools.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JFileChooser

class TyporaSettingsConfigurable : Configurable {
    private var pathField: JBTextField? = null

    override fun getDisplayName(): String = msg("settings.UnityTools.typora.displayName")

    override fun getHelpTopic(): String? = null

    override fun createComponent(): JComponent {
        val field = JBTextField(UnityToolsSettingsState.getInstance().typoraPath).apply {
            preferredSize = Dimension(JBUI.scale(340), preferredSize.height)
        }
        pathField = field

        val browse = JButton("...").apply {
            toolTipText = msg("settings.UnityTools.typoraPath")
            addActionListener {
                val chooser = JFileChooser().apply { fileSelectionMode = JFileChooser.FILES_ONLY }
                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                    field.text = chooser.selectedFile.absolutePath
                }
            }
        }
        val detect = JButton(msg("settings.UnityTools.detectTypora")).apply {
            addActionListener {
                val detected = TyporaLocator.detect()
                if (detected == null) {
                    Messages.showWarningDialog(
                        msg("settings.UnityTools.detectTypora.notFound.message"),
                        msg("settings.UnityTools.detectTypora.notFound.title")
                    )
                } else {
                    field.text = detected
                    Messages.showInfoMessage(
                        msg("settings.UnityTools.detectTypora.success", detected),
                        msg("settings.UnityTools.detectTypora.success.title")
                    )
                }
            }
        }

        return JBPanel<JBPanel<*>>(GridBagLayout()).apply {
            border = JBUI.Borders.empty(12)
            add(JBLabel(msg("settings.UnityTools.typoraPath")), row(0))
            add(JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
                add(field)
                add(browse)
                add(detect)
            }, row(1))
            add(JBLabel(msg("settings.UnityTools.typoraPath.comment")), row(2))
            add(JBLabel(""), fillerRow(3))
        }
    }

    override fun isModified(): Boolean =
        pathField?.text?.trim() != UnityToolsSettingsState.getInstance().typoraPath

    override fun apply() {
        UnityToolsSettingsState.getInstance().typoraPath = pathField?.text?.trim() ?: ""
    }

    override fun reset() {
        pathField?.text = UnityToolsSettingsState.getInstance().typoraPath
    }

    override fun disposeUIResources() {
        pathField = null
    }

    private fun row(index: Int): GridBagConstraints = GridBagConstraints(
        0, index, 1, 1, 1.0, 0.0,
        GridBagConstraints.WEST, GridBagConstraints.HORIZONTAL, JBUI.insetsBottom(8), 0, 0
    )

    private fun fillerRow(index: Int): GridBagConstraints = GridBagConstraints(
        0, index, 1, 1, 1.0, 1.0,
        GridBagConstraints.CENTER, GridBagConstraints.BOTH, JBUI.emptyInsets(), 0, 0
    )

    private fun msg(key: String, vararg params: Any): String = UnityToolsMessageBundle.message(key, *params)
}
