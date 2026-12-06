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
import cool.nofish.unitytools.settings.UnityToolsSettingsState
import cool.nofish.unitytools.ui.charts.AnimatedChartPanel
import cool.nofish.unitytools.ui.charts.ChartDataset
import cool.nofish.unitytools.ui.charts.ChartDetailPanel
import cool.nofish.unitytools.ui.charts.ChartLegendPanel
import cool.nofish.unitytools.ui.charts.ChartMetric
import cool.nofish.unitytools.ui.charts.ChartPalette
import cool.nofish.unitytools.ui.charts.ColumnChart
import cool.nofish.unitytools.ui.charts.GroupedBarChart
import cool.nofish.unitytools.ui.charts.HorizontalStackedBarChart
import cool.nofish.unitytools.ui.charts.PieChart
import java.awt.BorderLayout
import java.awt.Component
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridLayout
import java.awt.datatransfer.StringSelection
import javax.swing.BorderFactory
import javax.swing.DefaultListCellRenderer
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.SwingConstants
import javax.swing.Timer
import javax.swing.table.AbstractTableModel
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.TableRowSorter

private val NUMBER = java.text.NumberFormat.getIntegerInstance()
private fun msg(key: String): String = UnityToolsMessageBundle.message(key)

class ClocResultDialog(private val project: Project?, private val result: ClocResult) : DialogWrapper(project) {
    private val copyButton = JButton(msg("cloc.copy"))
    private val dataset = ChartDataset.from(result)
    private val metricBox = JComboBox(ChartMetric.entries.toTypedArray()).apply {
        selectedItem = ChartMetric.fromId(UnityToolsSettingsState.getInstance().clocDefaultMetric)
    }
    private val detailPanel = ChartDetailPanel()
    private val charts = mutableListOf<AnimatedChartPanel>()

    init {
        AnimatedChartPanel.animationsEnabled = UnityToolsSettingsState.getInstance().clocAnimationEnabled
        title = msg("cloc.dialog.title")
        setSize(JBUI.scale(980), JBUI.scale(680))
        init()
    }

    override fun createCenterPanel(): JComponent {
        val root = JBPanel<JBPanel<*>>(BorderLayout(JBUI.scale(8), JBUI.scale(8))).apply {
            border = JBUI.Borders.empty(12)
        }

        root.add(JBPanel<JBPanel<*>>(BorderLayout(0, JBUI.scale(8))).apply {
            add(createSummaryPanel(), BorderLayout.CENTER)
            add(createToolbar(), BorderLayout.SOUTH)
        }, BorderLayout.NORTH)

        val tabs = JBTabbedPane()
        addChartTab(tabs, msg("cloc.tab.languages"), HorizontalStackedBarChart(dataset, currentMetric()))
        addChartTab(tabs, msg("cloc.tab.bar"), GroupedBarChart(dataset, currentMetric()))
        addChartTab(tabs, msg("cloc.tab.column"), ColumnChart(dataset, currentMetric()))
        addChartTab(tabs, msg("cloc.tab.pie"), PieChart(dataset, currentMetric()))
        tabs.addTab(msg("cloc.tab.files"), createFilePanel())
        root.add(tabs, BorderLayout.CENTER)

        root.add(JBPanel<JBPanel<*>>(BorderLayout(JBUI.scale(12), 0)).apply {
            add(detailPanel, BorderLayout.CENTER)
            add(JPanel(FlowLayout(FlowLayout.RIGHT, 0, 0)).apply { add(copyButton) }, BorderLayout.EAST)
        }, BorderLayout.SOUTH)

        copyButton.addActionListener { copySummary() }
        return root
    }

    private fun currentMetric(): ChartMetric =
        metricBox.selectedItem as? ChartMetric ?: ChartMetric.LINES

    private fun createToolbar(): JComponent {
        metricBox.renderer = object : DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: JList<*>?,
                value: Any?,
                index: Int,
                isSelected: Boolean,
                hasFocus: Boolean
            ): Component {
                super.getListCellRendererComponent(list, value, index, isSelected, hasFocus)
                text = (value as? ChartMetric)?.let { msg(it.labelKey) } ?: ""
                return this
            }
        }
        metricBox.addActionListener { charts.forEach { it.setMetric(currentMetric()) } }
        return JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(10), 0)).apply {
            add(JBLabel(msg("cloc.metric")))
            add(metricBox)
            add(ChartLegendPanel())
            add(JBLabel(msg("cloc.hint")))
        }
    }

    private fun addChartTab(tabs: JBTabbedPane, title: String, chart: AnimatedChartPanel) {
        chart.onSelectionChanged = { label, source ->
            detailPanel.showEntry(label?.let { name -> dataset.entries.firstOrNull { it.label == name } })
            charts.filter { it !== source }.forEach { it.selectLabel(label, notify = false) }
        }
        chart.onHoverChanged = { entry, series, source ->
            detailPanel.showEntry(entry ?: source.selectedEntry(), series)
        }
        charts.add(chart)
        tabs.addTab(title, JBScrollPane(chart))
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
                    foreground = ChartPalette.ACCENT
                },
                BorderLayout.CENTER
            )
            add(JBLabel(label).apply { horizontalAlignment = SwingConstants.CENTER }, BorderLayout.SOUTH)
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
                appendLine("${stat.name}: ${stat.code} / ${stat.comments} / ${stat.blanks} (${stat.files} files)")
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
