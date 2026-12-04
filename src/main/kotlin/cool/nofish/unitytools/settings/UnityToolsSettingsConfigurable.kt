package cool.nofish.unitytools.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBCheckBox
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

class UnityToolsSettingsConfigurable : Configurable {
    private var removeMetaCheckBox: JBCheckBox? = null
    private var clocCheckBox: JBCheckBox? = null
    private var typoraField: JBTextField? = null

    override fun getDisplayName(): String = UnityToolsMessageBundle.message("settings.UnityTools.displayName")

    override fun getHelpTopic(): String? = null

    override fun createComponent(): JComponent {
        val state = UnityToolsSettingsState.getInstance()
        removeMetaCheckBox = JBCheckBox(
            UnityToolsMessageBundle.message("settings.UnityTools.enableRemoveMeta"),
            state.removeMetaActionEnabled
        )
        clocCheckBox = JBCheckBox(
            UnityToolsMessageBundle.message("settings.UnityTools.enableCloc"),
            state.clocActionEnabled
        )

        val field = JBTextField(state.typoraPath).apply {
            preferredSize = Dimension(JBUI.scale(340), preferredSize.height)
        }
        typoraField = field

        val browseButton = JButton("...").apply {
            toolTipText = UnityToolsMessageBundle.message("settings.UnityTools.typoraPath")
            addActionListener {
                val chooser = JFileChooser().apply { fileSelectionMode = JFileChooser.FILES_ONLY }
                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                    field.text = chooser.selectedFile.absolutePath
                }
            }
        }
        val detectButton = JButton(UnityToolsMessageBundle.message("settings.UnityTools.detectTypora")).apply {
            addActionListener {
                val detected = TyporaLocator.detect()
                if (detected == null) {
                    Messages.showWarningDialog(
                        UnityToolsMessageBundle.message("settings.UnityTools.detectTypora.notFound.message"),
                        UnityToolsMessageBundle.message("settings.UnityTools.detectTypora.notFound.title")
                    )
                } else {
                    field.text = detected
                    Messages.showInfoMessage(
                        UnityToolsMessageBundle.message("settings.UnityTools.detectTypora.success", detected),
                        UnityToolsMessageBundle.message("settings.UnityTools.detectTypora.success.title")
                    )
                }
            }
        }

        return JBPanel<JBPanel<*>>(GridBagLayout()).apply {
            border = JBUI.Borders.empty(12)
            add(removeMetaCheckBox, row(0))
            add(
                JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.enableRemoveMeta.comment")),
                row(1)
            )
            add(clocCheckBox, row(2))
            add(
                JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.enableCloc.comment")),
                row(3)
            )
            add(JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.typoraPath")), row(4))
            add(
                JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
                    add(field)
                    add(browseButton)
                    add(detectButton)
                },
                row(5)
            )
            add(
                JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.typoraPath.comment")),
                row(6)
            )
        }
    }

    override fun isModified(): Boolean {
        val state = UnityToolsSettingsState.getInstance()
        return removeMetaCheckBox?.isSelected != state.removeMetaActionEnabled ||
            clocCheckBox?.isSelected != state.clocActionEnabled ||
            typoraField?.text?.trim() != state.typoraPath
    }

    override fun apply() {
        val state = UnityToolsSettingsState.getInstance()
        removeMetaCheckBox?.let { state.removeMetaActionEnabled = it.isSelected }
        clocCheckBox?.let { state.clocActionEnabled = it.isSelected }
        state.typoraPath = typoraField?.text?.trim() ?: ""
    }

    override fun reset() {
        val state = UnityToolsSettingsState.getInstance()
        removeMetaCheckBox?.isSelected = state.removeMetaActionEnabled
        clocCheckBox?.isSelected = state.clocActionEnabled
        typoraField?.text = state.typoraPath
    }

    override fun disposeUIResources() {
        removeMetaCheckBox = null
        clocCheckBox = null
        typoraField = null
    }

    private fun row(index: Int): GridBagConstraints = GridBagConstraints(
        0, index, 1, 1, 1.0, 0.0,
        GridBagConstraints.WEST, GridBagConstraints.HORIZONTAL, JBUI.insetsBottom(8), 0, 0
    )
}
