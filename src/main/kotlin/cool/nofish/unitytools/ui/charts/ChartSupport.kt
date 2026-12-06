package cool.nofish.unitytools.ui.charts

import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.cloc.ClocIcons
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridLayout
import java.text.NumberFormat
import javax.swing.BorderFactory
import javax.swing.JComponent
import javax.swing.JPanel

private val NUMBER = NumberFormat.getIntegerInstance()
private val PERCENT = NumberFormat.getPercentInstance().apply { maximumFractionDigits = 1 }
private fun msg(key: String): String = UnityToolsMessageBundle.message(key)

class ChartLegendPanel : JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(12), JBUI.scale(2))) {
    init {
        border = JBUI.Borders.empty(2, 8)
        add(legendItem(ChartPalette.CODE, "cloc.legend.code"))
        add(legendItem(ChartPalette.COMMENTS, "cloc.legend.comments"))
        add(legendItem(ChartPalette.BLANK, "cloc.legend.blanks"))
    }

    private fun legendItem(color: Color, key: String): JComponent =
        JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
            add(JPanel().apply {
                background = color
                preferredSize = Dimension(JBUI.scale(10), JBUI.scale(10))
            })
            add(JBLabel(msg(key)))
        }
}

class ChartDetailPanel : JBPanel<JBPanel<*>>(BorderLayout(JBUI.scale(8), 0)) {
    private val iconLabel = JBLabel()
    private val titleLabel = JBLabel(msg("cloc.selection.none"))
    private val statsLabel = JBLabel()

    init {
        border = BorderFactory.createCompoundBorder(
            JBUI.Borders.customLine(JBColor.border(), 1, 1, 1, 1),
            JBUI.Borders.empty(6, 10)
        )
        add(iconLabel, BorderLayout.WEST)
        add(JBPanel<JBPanel<*>>(GridLayout(2, 1, 0, JBUI.scale(2))).apply {
            add(titleLabel)
            add(statsLabel.apply { foreground = JBColor(0x6B737C, 0xA8AFB8) })
        }, BorderLayout.CENTER)
        showEntry(null)
    }

    fun showEntry(entry: ChartEntry?, series: Int = -1) {
        if (entry == null) {
            iconLabel.icon = null
            titleLabel.text = msg("cloc.selection.none")
            titleLabel.font = titleLabel.font.deriveFont(Font.PLAIN, JBUI.scale(12).toFloat())
            statsLabel.text = msg("cloc.hint")
            return
        }
        iconLabel.icon = ClocIcons.forLanguage(entry.label)
        titleLabel.font = titleLabel.font.deriveFont(Font.BOLD, JBUI.scale(13).toFloat())
        val seriesMetric = CHART_SERIES_METRICS.getOrNull(series)
        if (seriesMetric == null) {
            titleLabel.text = entry.label
            statsLabel.text = listOf(
                "${msg("cloc.selection.files")}: ${entry.files}",
                "${msg("cloc.summary.code")}: ${NUMBER.format(entry.code)}",
                "${msg("cloc.summary.comments")}: ${NUMBER.format(entry.comments)}",
                "${msg("cloc.summary.blanks")}: ${NUMBER.format(entry.blanks)}",
                "${msg("cloc.summary.lines")}: ${NUMBER.format(entry.total)}"
            ).joinToString("   ")
            return
        }
        val value = seriesMetric.value(entry)
        val percent = PERCENT.format(value.toDouble() / entry.total.coerceAtLeast(1))
        titleLabel.text = "${entry.label} · ${msg(seriesMetric.labelKey)}"
        statsLabel.text = listOf(
            "${msg(seriesMetric.labelKey)}: ${NUMBER.format(value)} ($percent)",
            "${msg("cloc.selection.files")}: ${entry.files}",
            "${msg("cloc.summary.lines")}: ${NUMBER.format(entry.total)}"
        ).joinToString("   ")
    }
}
