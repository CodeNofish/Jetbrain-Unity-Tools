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
import cool.nofish.unitytools.UnityToolsLanguage
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.unitydatatool.UnityDataToolManager
import java.awt.Component
import java.awt.Desktop
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.io.File
import javax.swing.DefaultListCellRenderer
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JFileChooser
import javax.swing.JList

class UnityToolsSettingsConfigurable : Configurable {
    private var removeMetaCheckBox: JBCheckBox? = null
    private var clocCheckBox: JBCheckBox? = null
    private var typoraField: JBTextField? = null
    private var unityDataToolsAutoDownloadBox: JBCheckBox? = null
    private var unityDataToolsField: JBTextField? = null
    private var unityDataToolsStatus: JBLabel? = null
    private var languageBox: JComboBox<UnityToolsLanguage>? = null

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
        unityDataToolsAutoDownloadBox = JBCheckBox(
            UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.autoDownload"),
            state.unityDataToolsAutoDownload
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

        val dataToolsDir = JBTextField(state.unityDataToolsDirectory).apply {
            preferredSize = Dimension(JBUI.scale(340), preferredSize.height)
        }
        unityDataToolsField = dataToolsDir
        val dataToolsBrowse = JButton("...").apply {
            toolTipText = UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.directory")
            addActionListener {
                val chooser = JFileChooser().apply { fileSelectionMode = JFileChooser.DIRECTORIES_ONLY }
                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                    dataToolsDir.text = chooser.selectedFile.absolutePath
                }
            }
        }
        unityDataToolsStatus = JBLabel().apply { updateStatus() }

        val languageCombo = JComboBox(UnityToolsLanguage.entries.toTypedArray()).apply {
            renderer = object : DefaultListCellRenderer() {
                override fun getListCellRendererComponent(
                    list: JList<*>?,
                    value: Any?,
                    index: Int,
                    isSelected: Boolean,
                    hasFocus: Boolean
                ): Component {
                    super.getListCellRendererComponent(list, value, index, isSelected, hasFocus)
                    if (value is UnityToolsLanguage) text = UnityToolsMessageBundle.message(value.labelKey)
                    return this
                }
            }
            selectedItem = UnityToolsLanguage.fromId(state.languageMode)
        }
        languageBox = languageCombo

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

            add(
                JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools")).apply {
                    font = font.deriveFont(font.style or java.awt.Font.BOLD)
                },
                row(7)
            )
            add(unityDataToolsAutoDownloadBox, row(8))
            add(
                JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.autoDownload.comment")),
                row(9)
            )
            add(JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.directory")), row(10))
            add(
                JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
                    add(dataToolsDir)
                    add(dataToolsBrowse)
                    add(
                        JButton(UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.download")).apply {
                            addActionListener { download() }
                        }
                    )
                    add(
                        JButton(UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.openFolder")).apply {
                            addActionListener {
                                val dir = UnityDataToolManager.getInstance().installDir()
                                if (dir.isDirectory) {
                                    Desktop.getDesktop().open(dir)
                                } else {
                                    Messages.showWarningDialog(
                                        UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.notInstalled"),
                                        UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools")
                                    )
                                }
                            }
                        }
                    )
                },
                row(11)
            )
            add(
                JBLabel(
                    UnityToolsMessageBundle.message(
                        "settings.UnityTools.unityDataTools.directory.comment",
                        UnityDataToolManager.getInstance().installDir().absolutePath
                    )
                ),
                row(12)
            )
            add(unityDataToolsStatus, row(13))
            add(JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.language")), row(14))
            add(languageCombo, row(15))
            add(JBLabel(UnityToolsMessageBundle.message("settings.UnityTools.language.comment")), row(16))
        }
    }

    override fun isModified(): Boolean {
        val state = UnityToolsSettingsState.getInstance()
        return removeMetaCheckBox?.isSelected != state.removeMetaActionEnabled ||
            clocCheckBox?.isSelected != state.clocActionEnabled ||
            typoraField?.text?.trim() != state.typoraPath ||
            unityDataToolsAutoDownloadBox?.isSelected != state.unityDataToolsAutoDownload ||
            unityDataToolsField?.text?.trim() != state.unityDataToolsDirectory ||
            (languageBox?.selectedItem as? UnityToolsLanguage)?.id != state.languageMode
    }

    override fun apply() {
        val state = UnityToolsSettingsState.getInstance()
        removeMetaCheckBox?.let { state.removeMetaActionEnabled = it.isSelected }
        clocCheckBox?.let { state.clocActionEnabled = it.isSelected }
        state.typoraPath = typoraField?.text?.trim() ?: ""
        unityDataToolsAutoDownloadBox?.let { state.unityDataToolsAutoDownload = it.isSelected }
        state.unityDataToolsDirectory = unityDataToolsField?.text?.trim() ?: ""
        (languageBox?.selectedItem as? UnityToolsLanguage)?.let { state.languageMode = it.id }
        UnityToolsMessageBundle.invalidateLocaleCache()
        UnityToolsMessageBundle.applyPresentations()
        updateStatus()
    }

    override fun reset() {
        val state = UnityToolsSettingsState.getInstance()
        removeMetaCheckBox?.isSelected = state.removeMetaActionEnabled
        clocCheckBox?.isSelected = state.clocActionEnabled
        typoraField?.text = state.typoraPath
        unityDataToolsAutoDownloadBox?.isSelected = state.unityDataToolsAutoDownload
        unityDataToolsField?.text = state.unityDataToolsDirectory
        languageBox?.selectedItem = UnityToolsLanguage.fromId(state.languageMode)
        updateStatus()
    }

    override fun disposeUIResources() {
        removeMetaCheckBox = null
        clocCheckBox = null
        typoraField = null
        unityDataToolsAutoDownloadBox = null
        unityDataToolsField = null
        unityDataToolsStatus = null
        languageBox = null
    }

    private fun updateStatus() {
        val executable = UnityDataToolManager.getInstance().findExecutable()
        unityDataToolsStatus?.text = if (executable != null) {
            UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.installed", executable.absolutePath)
        } else {
            UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.notInstalled")
        }
    }

    private fun download() {
        apply()
        ProgressManager.getInstance().run(object : Task.Modal(null, "UnityDataTools", false) {
            override fun run(indicator: ProgressIndicator) {
                try {
                    UnityDataToolManager.getInstance().download(indicator)
                    val executable = UnityDataToolManager.getInstance().findExecutable()
                    val version = executable?.let { UnityDataToolManager.getInstance().version(it) } ?: "-"
                    ApplicationManager.getApplication().invokeLater {
                        Messages.showInfoMessage(
                            UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.downloadSuccess", version),
                            UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools")
                        )
                        updateStatus()
                    }
                } catch (ex: Exception) {
                    ApplicationManager.getApplication().invokeLater {
                        Messages.showErrorDialog(
                            UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools.downloadFailed", ex.message ?: ex.toString()),
                            UnityToolsMessageBundle.message("settings.UnityTools.unityDataTools")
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
}
