package cool.nofish.unitytools.unitydatatool

import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.Font
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.datatransfer.StringSelection
import java.io.File
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JFileChooser

private fun msg(key: String): String = UnityToolsMessageBundle.message(key)

private fun row(index: Int): GridBagConstraints = GridBagConstraints(
    0, index, 1, 1, 1.0, 0.0,
    GridBagConstraints.WEST, GridBagConstraints.HORIZONTAL, JBUI.insetsBottom(6), 0, 0
)

private fun fieldWithBrowse(text: String, directoriesOnly: Boolean): Pair<JBTextField, JButton> {
    val field = JBTextField(text).apply { preferredSize = Dimension(JBUI.scale(360), preferredSize.height) }
    val button = JButton(msg("unitydatatool.browse"))
    button.addActionListener {
        val chooser = JFileChooser().apply {
            fileSelectionMode = if (directoriesOnly) JFileChooser.DIRECTORIES_ONLY else JFileChooser.FILES_ONLY
            if (!field.text.isBlank()) selectedFile = File(field.text)
        }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            field.text = chooser.selectedFile.absolutePath
        }
    }
    return field to button
}

private fun fieldPanel(field: JBTextField, button: JButton): JComponent =
    JBPanel<JBPanel<*>>(java.awt.FlowLayout(java.awt.FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
        add(field)
        add(button)
    }

class UnityDataToolAnalyzeDialog(project: Project?, paths: List<VirtualFile>) : DialogWrapper(project) {
    private val defaultOutput = run {
        val first = paths.firstOrNull()
        val base = if (first != null && first.isDirectory) first.path else first?.parent?.path
        File(base ?: System.getProperty("user.home"), "unitydatatool.db").absolutePath
    }
    private val outputPair = fieldWithBrowse(defaultOutput, false)
    private val patternField = JBTextField("*")
    private val verboseBox = JBCheckBox(msg("unitydatatool.analyze.verbose"))
    private val skipRefsBox = JBCheckBox(msg("unitydatatool.analyze.skipRefs"))
    private val skipCrcBox = JBCheckBox(msg("unitydatatool.analyze.skipCrc"))
    private val noRecurseBox = JBCheckBox(msg("unitydatatool.analyze.noRecurse"))

    init {
        title = msg("unitydatatool.analyze.title")
        init()
    }

    override fun createCenterPanel(): JComponent = JBPanel<JBPanel<*>>(GridBagLayout()).apply {
        border = JBUI.Borders.empty(10)
        add(JBLabel(msg("unitydatatool.analyze.output")), row(0))
        add(fieldPanel(outputPair.first, outputPair.second), row(1))
        add(JBLabel(msg("unitydatatool.analyze.pattern")), row(2))
        add(patternField, row(3))
        add(verboseBox, row(4))
        add(skipRefsBox, row(5))
        add(skipCrcBox, row(6))
        add(noRecurseBox, row(7))
    }

    fun options(): UnityDataToolCommands.AnalyzeOptions? =
        if (showAndGet()) {
            UnityDataToolCommands.AnalyzeOptions(
                output = outputPair.first.text.trim(),
                searchPattern = patternField.text.trim().ifBlank { "*" },
                verbose = verboseBox.isSelected,
                skipReferences = skipRefsBox.isSelected,
                skipCrc = skipCrcBox.isSelected,
                noRecurse = noRecurseBox.isSelected
            )
        } else {
            null
        }
}

class UnityDataToolSerializedFileDialog(project: Project?) : DialogWrapper(project) {
    private val commandBox = JComboBox(arrayOf("header", "metadata", "objectlist", "externalrefs"))
    private val formatBox = JComboBox(arrayOf("Text", "Json"))
    private val entryField = JBTextField()

    init {
        title = msg("unitydatatool.serialized.title")
        init()
    }

    override fun createCenterPanel(): JComponent = JBPanel<JBPanel<*>>(GridBagLayout()).apply {
        border = JBUI.Borders.empty(10)
        add(JBLabel(msg("unitydatatool.serialized.command")), row(0))
        add(commandBox, row(1))
        add(JBLabel(msg("unitydatatool.serialized.format")), row(2))
        add(formatBox, row(3))
        add(JBLabel(msg("unitydatatool.serialized.entry")), row(4))
        add(entryField, row(5))
    }

    fun selection(): Triple<String, String, String?>? =
        if (showAndGet()) {
            Triple(
                commandBox.selectedItem as String,
                formatBox.selectedItem as String,
                entryField.text.trim().ifBlank { null }
            )
        } else {
            null
        }
}

class UnityDataToolFindRefsDialog(project: Project?) : DialogWrapper(project) {
    private val databasePair = fieldWithBrowse("", false)
    private val nameField = JBTextField()
    private val typeField = JBTextField()
    private val idField = JBTextField()
    private val allBox = JBCheckBox(msg("unitydatatool.findrefs.all"))

    init {
        title = msg("unitydatatool.findrefs.title")
        init()
    }

    override fun createCenterPanel(): JComponent = JBPanel<JBPanel<*>>(GridBagLayout()).apply {
        border = JBUI.Borders.empty(10)
        add(JBLabel(msg("unitydatatool.findrefs.database")), row(0))
        add(fieldPanel(databasePair.first, databasePair.second), row(1))
        add(JBLabel(msg("unitydatatool.findrefs.name")), row(2))
        add(nameField, row(3))
        add(JBLabel(msg("unitydatatool.findrefs.type")), row(4))
        add(typeField, row(5))
        add(JBLabel(msg("unitydatatool.findrefs.id")), row(6))
        add(idField, row(7))
        add(allBox, row(8))
    }

    fun selection(): Args? {
        if (!showAndGet()) return null
        val database = databasePair.first.text.trim()
        if (database.isEmpty()) return null
        return Args(database, nameField.text, typeField.text, idField.text, allBox.isSelected)
    }

    data class Args(
        val database: String,
        val name: String,
        val type: String,
        val objectId: String,
        val all: Boolean
    )
}

class UnityDataToolResultDialog(project: Project?, title: String, private val result: CommandResult) : DialogWrapper(project) {
    private val databaseFile: File? = run {
        val index = result.args.indexOf("-o")
        if (index >= 0 && index + 1 < result.args.size) File(result.args[index + 1]) else null
    }
    private val output = JBTextArea(result.output).apply {
        isEditable = false
        font = Font(Font.MONOSPACED, Font.PLAIN, JBUI.scale(13))
        caretPosition = 0
    }

    init {
        setTitle("$title (${result.exitCode})")
        setSize(JBUI.scale(880), JBUI.scale(620))
        init()
    }

    override fun createCenterPanel(): JComponent = JBPanel<JBPanel<*>>(BorderLayout(JBUI.scale(6), JBUI.scale(6))).apply {
        border = JBUI.Borders.empty(10)
        add(JBLabel(result.commandLine).apply { font = font.deriveFont(Font.BOLD) }, BorderLayout.NORTH)
        add(JBScrollPane(output), BorderLayout.CENTER)
        add(
            JBPanel<JBPanel<*>>(java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, JBUI.scale(4), 0)).apply {
                add(JButton(msg("unitydatatool.result.copy")).apply {
                    addActionListener { CopyPasteManager.getInstance().setContents(StringSelection(output.text)) }
                })
                add(JButton(msg("unitydatatool.result.save")).apply {
                    addActionListener { saveOutput() }
                })
                if (databaseFile?.exists() == true) {
                    add(JButton(msg("unitydatatool.result.reveal")).apply {
                        addActionListener { java.awt.Desktop.getDesktop().open(databaseFile.parentFile ?: databaseFile) }
                    })
                }
            },
            BorderLayout.SOUTH
        )
    }

    private fun saveOutput() {
        val chooser = JFileChooser().apply { dialogTitle = msg("unitydatatool.result.save") }
        if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            chooser.selectedFile.writeText(output.text, Charsets.UTF_8)
        }
    }
}
