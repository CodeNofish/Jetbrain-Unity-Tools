package cool.nofish.unitytools.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.unitydatatool.UnityDataToolManager
import java.awt.Desktop
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JFileChooser

class UnityDataToolsSettingsConfigurable : Configurable {
    private var autoDownloadBox: JBCheckBox? = null
    private var directoryField: JBTextField? = null
    private var statusLabel: JBLabel? = null

    override fun getDisplayName(): String = msg("settings.UnityTools.unityDataTools.displayName")

    override fun getHelpTopic(): String? = null

    override fun createComponent(): JComponent {
        val state = UnityToolsSettingsState.getInstance()
        autoDownloadBox = JBCheckBox(msg("settings.UnityTools.unityDataTools.autoDownload"), state.unityDataToolsAutoDownload)

        val field = JBTextField(state.unityDataToolsDirectory).apply {
            preferredSize = Dimension(JBUI.scale(340), preferredSize.height)
        }
        directoryField = field
        statusLabel = JBLabel().apply { updateStatus() }

        val browse = JButton("...").apply {
            toolTipText = msg("settings.UnityTools.unityDataTools.directory")
            addActionListener {
                val chooser = JFileChooser().apply { fileSelectionMode = JFileChooser.DIRECTORIES_ONLY }
                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                    field.text = chooser.selectedFile.absolutePath
                }
            }
        }

        return JBPanel<JBPanel<*>>(GridBagLayout()).apply {
            border = JBUI.Borders.empty(12)
            add(autoDownloadBox!!, row(0))
            add(JBLabel(msg("settings.UnityTools.unityDataTools.autoDownload.comment")), row(1))
            add(JBLabel(msg("settings.UnityTools.unityDataTools.directory")), row(2))
            add(JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
                add(field)
                add(browse)
                add(JButton(msg("settings.UnityTools.unityDataTools.download")).apply { addActionListener { download() } })
                add(JButton(msg("settings.UnityTools.unityDataTools.openFolder")).apply {
                    addActionListener {
                        val dir = UnityDataToolManager.getInstance().installDir()
                        if (dir.isDirectory) {
                            Desktop.getDesktop().open(dir)
                        } else {
                            Messages.showWarningDialog(
                                msg("settings.UnityTools.unityDataTools.notInstalled"),
                                msg("settings.UnityTools.unityDataTools.displayName")
                            )
                        }
                    }
                })
            }, row(3))
            add(JBLabel(msg("settings.UnityTools.unityDataTools.directory.comment", UnityDataToolManager.getInstance().installDir().absolutePath)), row(4))
            add(statusLabel!!, row(5))
            add(JBLabel(""), fillerRow(6))
        }
    }

    override fun isModified(): Boolean {
        val state = UnityToolsSettingsState.getInstance()
        return autoDownloadBox?.isSelected != state.unityDataToolsAutoDownload ||
            directoryField?.text?.trim() != state.unityDataToolsDirectory
    }

    override fun apply() {
        val state = UnityToolsSettingsState.getInstance()
        autoDownloadBox?.let { state.unityDataToolsAutoDownload = it.isSelected }
        state.unityDataToolsDirectory = directoryField?.text?.trim() ?: ""
        updateStatus()
    }

    override fun reset() {
        val state = UnityToolsSettingsState.getInstance()
        autoDownloadBox?.isSelected = state.unityDataToolsAutoDownload
        directoryField?.text = state.unityDataToolsDirectory
        updateStatus()
    }

    override fun disposeUIResources() {
        autoDownloadBox = null
        directoryField = null
        statusLabel = null
    }

    private fun updateStatus() {
        val executable = UnityDataToolManager.getInstance().findExecutable()
        statusLabel?.text = if (executable != null) {
            msg("settings.UnityTools.unityDataTools.installed", executable.absolutePath)
        } else {
            msg("settings.UnityTools.unityDataTools.notInstalled")
        }
    }

    private fun download() {
        apply()
        ProgressManager.getInstance().run(object : Task.Modal(null, msg("settings.UnityTools.unityDataTools.displayName"), false) {
            override fun run(indicator: ProgressIndicator) {
                try {
                    UnityDataToolManager.getInstance().download(indicator)
                    val executable = UnityDataToolManager.getInstance().findExecutable()
                    val version = executable?.let { UnityDataToolManager.getInstance().version(it) } ?: "-"
                    ApplicationManager.getApplication().invokeLater {
                        Messages.showInfoMessage(
                            msg("settings.UnityTools.unityDataTools.downloadSuccess", version),
                            msg("settings.UnityTools.unityDataTools.displayName")
                        )
                        updateStatus()
                    }
                } catch (ex: Exception) {
                    ApplicationManager.getApplication().invokeLater {
                        Messages.showErrorDialog(
                            msg("settings.UnityTools.unityDataTools.downloadFailed", ex.message ?: ex.toString()),
                            msg("settings.UnityTools.unityDataTools.displayName")
                        )
                    }
                }
            }
        })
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
