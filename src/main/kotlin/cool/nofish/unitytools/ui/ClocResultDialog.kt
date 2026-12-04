package cool.nofish.unitytools.ui

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.cloc.ClocIcons
import cool.nofish.unitytools.cloc.ClocResult
import cool.nofish.unitytools.cloc.LanguageStat
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.GridLayout
import java.awt.RenderingHints
import java.awt.datatransfer.StringSelection
import java.awt.geom.RoundRectangle2D
import java.text.NumberFormat
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.SwingConstants
import javax.swing.table.AbstractTableModel
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.TableRowSorter
import javax.swing.Timer

private val CODE_COLOR = JBColor(0x4C9AFF, 0x5FA8FF)
private val COMMENT_COLOR = JBColor(0x59A869, 0x6DBA7C)
private val BLANK_COLOR = JBColor(0xA8AFB8, 0x7A828C)
private val NUMBER = NumberFormat.getIntegerInstance()

private fun msg(key: String): String = UnityToolsMessageBundle.message(key)

private fun constraints(
    x: Int,
    y: Int,
    weightX: Double = 1.0,
    fill: Int = GridBagConstraints.HORIZONTAL
): GridBagConstraints = GridBagConstraints(
    x, y, 1, 1, weightX, 0.0,
    GridBagConstraints.WEST, fill, JBUI.insets(2), 0, 0
)

class ClocResultDialog(private val project: Project?, private val result: ClocResult) : DialogWrapper(project) {
    private val copyButton = JButton(msg("cloc.copy"))

    init {
        title = msg("cloc.dialog.title")
        setSize(JBUI.scale(960), JBUI.scale(640))
        init()
    }

    override fun createCenterPanel(): JComponent {
        val root = JBPanel<JBPanel<*>>(BorderLayout(JBUI.scale(8), JBUI.scale(8))).apply {
            border = JBUI.Borders.empty(12)
        }

        root.add(createSummaryPanel(), BorderLayout.NORTH)

        val tabs = JBTabbedPane()
        tabs.addTab(msg("cloc.tab.languages"), createLanguagePanel())
        tabs.addTab(msg("cloc.tab.files"), createFilePanel())
        root.add(tabs, BorderLayout.CENTER)

        copyButton.addActionListener { copySummary() }
        root.add(
            JPanel(FlowLayout(FlowLayout.RIGHT, 0, 0)).apply { add(copyButton) },
            BorderLayout.SOUTH
        )
        return root
    }

    private fun createSummaryPanel(): JComponent {
        val cards = listOf(
            msg("cloc.summary.files") to result.totalFiles,
            msg("cloc.summary.lines") to result.totalLines,
            msg("cloc.summary.code") to result.totalCode,
            msg("cloc.summary.comments") to result.totalComments,
            msg("cloc.summary.blanks") to result.totalBlanks
        )
        return JBPanel<JBPanel<*>>(GridLayout(1, cards.size, JBUI.scale(8), 0)).apply {
            cards.forEach { (label, value) -> add(createCard(label, value)) }
        }
    }

    private fun createCard(label: String, value: Int): JComponent =
        JBPanel<JBPanel<*>>(BorderLayout()).apply {
            border = BorderFactory.createCompoundBorder(
                JBUI.Borders.customLine(JBColor.border(), 1, 1, 1, 1),
                JBUI.Borders.empty(10, 4)
            )
            add(
                JBLabel(NUMBER.format(value)).apply {
                    horizontalAlignment = SwingConstants.CENTER
                    font = font.deriveFont(Font.BOLD, JBUI.scale(18).toFloat())
                    foreground = JBColor(0x3574F0, 0x6E9EFF)
                },
                BorderLayout.CENTER
            )
            add(
                JBLabel(label).apply { horizontalAlignment = SwingConstants.CENTER },
                BorderLayout.SOUTH
            )
        }

    private fun createLanguagePanel(): JComponent {
        val rows = JBPanel<JBPanel<*>>(GridBagLayout()).apply {
            border = JBUI.Borders.empty(8)
            result.languages.forEachIndexed { index, stat ->
                add(LanguageBar(stat), constraints(0, index))
            }
        }
        return JBPanel<JBPanel<*>>(BorderLayout()).apply {
            add(JBScrollPane(rows), BorderLayout.CENTER)
            add(createLegend(), BorderLayout.SOUTH)
        }
    }

    private fun createLegend(): JComponent =
        JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(10), JBUI.scale(4))).apply {
            border = JBUI.Borders.empty(4, 8)
            add(legendItem(CODE_COLOR, "cloc.legend.code"))
            add(legendItem(COMMENT_COLOR, "cloc.legend.comments"))
            add(legendItem(BLANK_COLOR, "cloc.legend.blanks"))
        }

    private fun legendItem(color: Color, key: String): JComponent =
        JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
            add(JPanel().apply {
                background = color
                preferredSize = Dimension(JBUI.scale(10), JBUI.scale(10))
            })
            add(JBLabel(msg(key)))
        }

    private fun createFilePanel(): JComponent {
        val model = FileTableModel(result)
        val table = JBTable(model).apply {
            rowSorter = TableRowSorter(model)
            columnModel.getColumn(0).preferredWidth = JBUI.scale(150)
            columnModel.getColumn(1).preferredWidth = JBUI.scale(460)
            for (i in 2 until columnCount) columnModel.getColumn(i).preferredWidth = JBUI.scale(90)
            columnModel.getColumn(0).cellRenderer = object : DefaultTableCellRenderer() {
                override fun getTableCellRendererComponent(
                    table: JTable?,
                    value: Any?,
                    isSelected: Boolean,
                    hasFocus: Boolean,
                    row: Int,
                    column: Int
                ): Component {
                    super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
                    val language = value as? String
                    icon = if (language == null) null else ClocIcons.forLanguage(language)
                    return this
                }
            }
            for (i in 2 until columnCount) {
                columnModel.getColumn(i).cellRenderer = object : DefaultTableCellRenderer() {
                    override fun getTableCellRendererComponent(
                        table: JTable?,
                        value: Any?,
                        isSelected: Boolean,
                        hasFocus: Boolean,
                        row: Int,
                        column: Int
                    ): Component {
                        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
                        horizontalAlignment = SwingConstants.RIGHT
                        text = value?.let { NUMBER.format(it) } ?: ""
                        return this
                    }
                }
            }
        }
        return JBPanel<JBPanel<*>>(BorderLayout()).apply { add(JBScrollPane(table), BorderLayout.CENTER) }
    }

    private fun copySummary() {
        val text = buildString {
            appendLine("${msg("cloc.summary.files")}: ${result.totalFiles}")
            appendLine("${msg("cloc.summary.lines")}: ${result.totalLines}")
            appendLine("${msg("cloc.summary.code")}: ${result.totalCode}")
            appendLine("${msg("cloc.summary.comments")}: ${result.totalComments}")
            appendLine("${msg("cloc.summary.blanks")}: ${result.totalBlanks}")
            appendLine()
            result.languages.forEach { stat ->
                appendLine(
                    "${stat.name}: ${stat.code} / ${stat.comments} / ${stat.blanks} " +
                        "(${stat.files} files)"
                )
            }
        }
        CopyPasteManager.getInstance().setContents(StringSelection(text))
        copyButton.text = msg("cloc.copied")
        Timer(1500) { if (copyButton.isShowing) copyButton.text = msg("cloc.copy") }
            .apply { isRepeats = false }
            .start()
        NotificationGroupManager.getInstance()
            .getNotificationGroup("Unity Tools")
            .createNotification(msg("cloc.copied"), "", NotificationType.INFORMATION)
            .notify(project)
    }

    private class LanguageBar(stat: LanguageStat) : JBPanel<JBPanel<*>>(GridBagLayout()) {
        init {
            border = JBUI.Borders.empty(4, 6)
            add(JBLabel(ClocIcons.forLanguage(stat.name)), constraints(0, 0, 0.0, GridBagConstraints.NONE))

            val nameLabel = JBLabel(stat.name).apply {
                toolTipText = stat.name
                preferredSize = Dimension(JBUI.scale(140), preferredSize.height)
            }
            add(nameLabel, constraints(1, 0, 0.0, GridBagConstraints.NONE))

            add(BarPanel(stat), constraints(2, 0, 1.0, GridBagConstraints.BOTH))

            val countLabel = JBLabel("${NUMBER.format(stat.code)} / ${NUMBER.format(stat.total)}").apply {
                toolTipText = msg("cloc.legend.code") + " / " + msg("cloc.summary.lines")
            }
            add(countLabel, constraints(3, 0, 0.0, GridBagConstraints.NONE))
        }
    }

    private class BarPanel(private val stat: LanguageStat) : JBPanel<JBPanel<*>>() {
        init {
            preferredSize = Dimension(JBUI.scale(280), JBUI.scale(16))
            toolTipText = "${NUMBER.format(stat.code)} / ${NUMBER.format(stat.comments)} / ${NUMBER.format(stat.blanks)}"
        }

        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g.create() as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

            val width = width - 4
            val height = height - 4
            val track = RoundRectangle2D.Float(2f, 2f, width.toFloat(), height.toFloat(), height.toFloat(), height.toFloat())
            g2.clip = track
            g2.color = JBColor(0xE6E9ED, 0x3C4148)
            g2.fill(track)

            val total = stat.total.coerceAtLeast(1)
            var x = 2
            for ((count, color) in listOf(
                stat.code to CODE_COLOR,
                stat.comments to COMMENT_COLOR,
                stat.blanks to BLANK_COLOR
            )) {
                val segment = (width.toLong() * count / total).toInt()
                if (segment <= 0) continue
                g2.color = color
                g2.fillRect(x, 2, segment, height)
                x += segment
            }
            g2.dispose()
        }
    }

    private class FileTableModel(private val result: ClocResult) : AbstractTableModel() {
        private val rows = result.files.sortedByDescending { it.code }
        private val columns = listOf(
            msg("cloc.column.language"),
            msg("cloc.column.file"),
            msg("cloc.column.code"),
            msg("cloc.column.comments"),
            msg("cloc.column.blanks"),
            msg("cloc.column.total")
        )

        override fun getRowCount(): Int = rows.size
        override fun getColumnCount(): Int = columns.size
        override fun getColumnName(column: Int): String = columns[column]
        override fun getColumnClass(column: Int): Class<*> =
            if (column >= 2) Int::class.javaObjectType else String::class.javaObjectType

        override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
            val file = rows[rowIndex]
            return when (columnIndex) {
                0 -> file.language
                1 -> file.path
                2 -> file.code
                3 -> file.comments
                4 -> file.blanks
                else -> file.total
            }
        }
    }

}
