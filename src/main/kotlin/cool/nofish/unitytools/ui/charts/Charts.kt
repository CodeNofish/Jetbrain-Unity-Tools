package cool.nofish.unitytools.ui.charts

import com.intellij.ui.JBColor
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.cloc.ClocIcons
import java.awt.AlphaComposite
import java.awt.Font
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.geom.Arc2D
import java.awt.geom.RoundRectangle2D
import java.text.NumberFormat
import javax.swing.JComponent
import javax.swing.SwingConstants
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val NUMBER = NumberFormat.getIntegerInstance()
private fun msg(key: String): String = UnityToolsMessageBundle.message(key)

private fun fitText(g2: Graphics2D, text: String, maxWidth: Int): String {
    if (g2.fontMetrics.stringWidth(text) <= maxWidth) return text
    val ellipsis = "…"
    var result = text
    while (result.length > 1 && g2.fontMetrics.stringWidth(result + ellipsis) > maxWidth) {
        result = result.dropLast(1)
    }
    return result + ellipsis
}

private fun drawText(
    g2: Graphics2D,
    text: String,
    x: Int,
    y: Int,
    maxWidth: Int,
    align: Int = SwingConstants.LEFT
) {
    val fitted = fitText(g2, text, maxWidth)
    val width = g2.fontMetrics.stringWidth(fitted)
    val drawX = when (align) {
        SwingConstants.CENTER -> x - width / 2
        SwingConstants.RIGHT -> x - width
        else -> x
    }
    g2.drawString(fitted, drawX, y)
}

private fun paintLanguageIcon(
    g2: Graphics2D,
    component: JComponent,
    label: String,
    x: Int,
    y: Int,
    size: Int
) {
    val icon = ClocIcons.forLanguage(label)
    val iconGraphics = g2.create() as Graphics2D
    iconGraphics.translate(x.toDouble(), y.toDouble())
    iconGraphics.scale(size.toDouble() / icon.iconWidth, size.toDouble() / icon.iconHeight)
    icon.paintIcon(component, iconGraphics, 0, 0)
    iconGraphics.dispose()
}

private fun rounded(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    radius: Float = min(height / 2f, 8f)
): RoundRectangle2D.Float = RoundRectangle2D.Float(x, y, width, height, radius, radius)

private fun fillHighlight(g2: Graphics2D, shape: RoundRectangle2D.Float, amount: Float, color: java.awt.Color) {
    if (amount <= 0f) return
    g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.16f * amount)
    g2.color = color
    g2.fill(shape)
    g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
}

class HorizontalStackedBarChart(dataset: ChartDataset, metric: ChartMetric = ChartMetric.LINES) :
    AnimatedChartPanel(dataset, metric) {

    private val rowHeight = JBUI.scale(34)
    private val barHeight = JBUI.scale(14)
    private val iconSize = JBUI.scale(18)

    init {
        preferredSize = JBUI.size(560, dataset.entries.size * rowHeight + JBUI.scale(16))
    }

    override fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float) {
        val labelWidth = JBUI.scale(126)
        val valueWidth = JBUI.scale(104)
        val barX = iconSize + labelWidth + JBUI.scale(16)
        val barWidth = (width - barX - valueWidth - JBUI.scale(12)).coerceAtLeast(JBUI.scale(24))
        val max = dataset.max(metric).coerceAtLeast(1)
        val fontY = JBUI.scale(4)

        dataset.entries.forEachIndexed { index, entry ->
            val y = index * rowHeight
            val row = rounded(2f, y + 1f, (width - 4).toFloat(), (rowHeight - 2).toFloat())
            if (index == hoveredIndex) fillHighlight(g2, row, hover, ChartPalette.HOVER)
            if (index == selectedIndex) fillHighlight(g2, row, selection, ChartPalette.SELECTED)

            paintLanguageIcon(g2, this, entry.label, JBUI.scale(6), y + (rowHeight - iconSize) / 2, iconSize)
            g2.color = JBColor.foreground()
            g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(12).toFloat())
            drawText(g2, entry.label, iconSize + JBUI.scale(8), y + rowHeight / 2 + fontY, labelWidth)

            val track = rounded(barX.toFloat(), y + (rowHeight - barHeight) / 2f, barWidth.toFloat(), barHeight.toFloat())
            g2.color = ChartPalette.TRACK
            g2.fill(track)

            val metricValue = entry.value(metric)
            val targetWidth = barWidth.toFloat() * metricValue / max * reveal
            val total = entry.total.coerceAtLeast(1)
            var offset = barX.toFloat()
            g2.clip = track
            ChartPalette.SERIES.forEachIndexed { seriesIndex, color ->
                val count = when (seriesIndex) {
                    0 -> entry.code
                    1 -> entry.comments
                    else -> entry.blanks
                }
                val segment = targetWidth * count / total
                if (segment <= 0f) return@forEachIndexed
                val emphasize = metric == ChartMetric.LINES || seriesOf(metric) == seriesIndex
                g2.composite = AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER,
                    if (emphasize) 1f else 0.55f
                )
                g2.color = color
                g2.fillRect(offset.toInt(), y + (rowHeight - barHeight) / 2, (segment + 0.5f).toInt(), barHeight)
                offset += segment
            }
            g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
            g2.clip = null

            g2.color = ChartPalette.ACCENT
            g2.font = g2.font.deriveFont(Font.BOLD, JBUI.scale(12).toFloat())
            drawText(
                g2,
                "${NUMBER.format(metricValue)} / ${NUMBER.format(entry.total)}",
                width - JBUI.scale(6),
                y + rowHeight / 2 + fontY,
                valueWidth,
                SwingConstants.RIGHT
            )
        }
    }

    override fun hitTest(x: Int, y: Int): Int? {
        val index = y / rowHeight
        return index.takeIf { it in dataset.entries.indices && x in 0..width }
    }

    private fun seriesOf(metric: ChartMetric): Int = when (metric) {
        ChartMetric.CODE -> 0
        ChartMetric.COMMENTS -> 1
        ChartMetric.BLANKS -> 2
        else -> -1
    }
}

class GroupedBarChart(dataset: ChartDataset, metric: ChartMetric = ChartMetric.LINES) :
    AnimatedChartPanel(dataset, metric) {

    private val rowHeight = JBUI.scale(46)
    private val barHeight = JBUI.scale(7)
    private val iconSize = JBUI.scale(18)

    init {
        preferredSize = JBUI.size(560, dataset.entries.size * rowHeight + JBUI.scale(16))
    }

    override fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float) {
        val labelWidth = JBUI.scale(126)
        val valueWidth = JBUI.scale(80)
        val barX = iconSize + labelWidth + JBUI.scale(16)
        val barWidth = (width - barX - valueWidth - JBUI.scale(12)).coerceAtLeast(JBUI.scale(24))
        val maxima = listOf(
            dataset.max(ChartMetric.CODE),
            dataset.max(ChartMetric.COMMENTS),
            dataset.max(ChartMetric.BLANKS)
        ).map { it.coerceAtLeast(1) }

        dataset.entries.forEachIndexed { index, entry ->
            val y = index * rowHeight
            val row = rounded(2f, y + 1f, (width - 4).toFloat(), (rowHeight - 2).toFloat())
            if (index == hoveredIndex) fillHighlight(g2, row, hover, ChartPalette.HOVER)
            if (index == selectedIndex) fillHighlight(g2, row, selection, ChartPalette.SELECTED)

            paintLanguageIcon(g2, this, entry.label, JBUI.scale(6), y + (rowHeight - iconSize) / 2, iconSize)
            g2.color = JBColor.foreground()
            g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(12).toFloat())
            drawText(g2, entry.label, iconSize + JBUI.scale(8), y + rowHeight / 2 + 3, labelWidth)

            val counts = listOf(entry.code, entry.comments, entry.blanks)
            counts.forEachIndexed { seriesIndex, count ->
                val staggered = (reveal * 3f - seriesIndex).coerceIn(0f, 1f)
                val barY = y + JBUI.scale(8) + seriesIndex * (barHeight + JBUI.scale(5))
                g2.color = ChartPalette.TRACK
                g2.fill(rounded(barX.toFloat(), barY.toFloat(), barWidth.toFloat(), barHeight.toFloat()))
                val barW = barWidth.toFloat() * count / maxima[seriesIndex] * staggered
                if (barW > 0f) {
                    g2.color = ChartPalette.SERIES[seriesIndex]
                    g2.fill(rounded(barX.toFloat(), barY.toFloat(), barW, barHeight.toFloat()))
                }
            }

            g2.color = ChartPalette.ACCENT
            g2.font = g2.font.deriveFont(Font.BOLD, JBUI.scale(12).toFloat())
            drawText(
                g2,
                NUMBER.format(entry.total),
                width - JBUI.scale(6),
                y + rowHeight / 2 + 3,
                valueWidth,
                SwingConstants.RIGHT
            )
        }
    }

    override fun hitTest(x: Int, y: Int): Int? {
        val index = y / rowHeight
        return index.takeIf { it in dataset.entries.indices && x in 0..width }
    }
}

class ColumnChart(dataset: ChartDataset, metric: ChartMetric = ChartMetric.LINES) :
    AnimatedChartPanel(dataset, metric) {

    private val bounds = mutableListOf<Rectangle>()

    init {
        preferredSize = JBUI.size(620, 340)
    }

    override fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float) {
        val left = JBUI.scale(52)
        val right = JBUI.scale(16)
        val top = JBUI.scale(18)
        val bottom = JBUI.scale(46)
        val plotWidth = (width - left - right).coerceAtLeast(JBUI.scale(40))
        val plotHeight = (height - top - bottom).coerceAtLeast(JBUI.scale(40))
        val baseY = top + plotHeight
        val axisMax = dataset.max(metric).coerceAtLeast(1)

        g2.color = ChartPalette.GRID
        g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(10).toFloat())
        for (step in 0..4) {
            val y = baseY - plotHeight * step / 4f
            g2.drawLine(left, y.toInt(), left + plotWidth, y.toInt())
            g2.color = JBColor.foreground()
            drawText(
                g2,
                NUMBER.format(axisMax * step / 4),
                left - JBUI.scale(6),
                (y + 4).toInt(),
                JBUI.scale(44),
                SwingConstants.RIGHT
            )
            g2.color = ChartPalette.GRID
        }

        val slot = plotWidth.toFloat() / dataset.entries.size.coerceAtLeast(1)
        val barWidth = min(JBUI.scale(46).toFloat(), slot * 0.62f)
        bounds.clear()

        dataset.entries.forEachIndexed { index, entry ->
            val centerX = left + slot * (index + 0.5f)
            val x = centerX - barWidth / 2f
            val columnHeight = plotHeight.toFloat() * entry.value(metric) / axisMax * reveal
            val column = rounded(x, baseY - columnHeight, barWidth, columnHeight, JBUI.scale(6).toFloat())

            bounds.add(
                Rectangle(
                    (centerX - slot / 2f).toInt(),
                    top,
                    slot.toInt().coerceAtLeast(1),
                    plotHeight
                )
            )

            if (index == hoveredIndex) {
                g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.18f * hover)
                g2.color = ChartPalette.HOVER
                g2.fill(Rectangle((centerX - slot / 2f).toInt(), top, slot.toInt().coerceAtLeast(1), plotHeight))
                g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
            }

            val total = entry.total.coerceAtLeast(1)
            val segments = listOf(entry.code, entry.comments, entry.blanks)
            g2.clip = column
            var segmentY = baseY.toFloat()
            segments.forEachIndexed { seriesIndex, count ->
                val segmentHeight = columnHeight * count / total
                if (segmentHeight <= 0f) return@forEachIndexed
                g2.color = ChartPalette.SERIES[seriesIndex]
                g2.fillRect(x.toInt(), (segmentY - segmentHeight).toInt(), barWidth.toInt() + 1, segmentHeight.toInt() + 1)
                segmentY -= segmentHeight
            }
            g2.clip = null

            if (index == selectedIndex) {
                g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f * selection)
                g2.color = ChartPalette.ACCENT
                g2.draw(column)
                g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
            }

            g2.color = JBColor.foreground()
            g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(10).toFloat())
            drawText(
                g2,
                entry.label,
                centerX.toInt(),
                baseY + JBUI.scale(18),
                slot.toInt().coerceAtLeast(10),
                SwingConstants.CENTER
            )
        }
    }

    override fun hitTest(x: Int, y: Int): Int? {
        val index = bounds.indexOfFirst { it.contains(x, y) }
        return index.takeIf { it >= 0 }
    }
}

class PieChart(dataset: ChartDataset, metric: ChartMetric = ChartMetric.LINES) :
    AnimatedChartPanel(dataset, metric) {

    private var visibleEntries: List<ChartEntry> = emptyList()
    private var sliceRanges: List<Pair<Float, Float>> = emptyList()
    private var legendBounds: List<Rectangle> = emptyList()
    private var centerX = 0
    private var centerY = 0
    private var radius = 0

    init {
        preferredSize = JBUI.size(620, 340)
    }

    override fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float) {
        visibleEntries = dataset.top(metric, 10).entries
        val total = visibleEntries.sumOf { it.value(metric) }.coerceAtLeast(1)
        centerX = (width * 0.32f).toInt()
        centerY = height / 2
        radius = min(width * 0.27f, height * 0.38f).toInt().coerceAtLeast(JBUI.scale(30))
        val inner = radius * 0.55f

        var angle = -90f
        sliceRanges = emptyList()
        visibleEntries.forEachIndexed { index, entry ->
            val extent = 360f * entry.value(metric) / total * reveal
            val mid = angle + extent / 2f
            val hoverAmount = if (index == hoveredIndex) hover else 0f
            val selectAmount = if (index == selectedIndex) selection else 0f
            val offset = JBUI.scale(6) * hoverAmount + JBUI.scale(10) * selectAmount
            val radians = Math.toRadians(mid.toDouble())
            val dx = (cos(radians) * offset).toInt()
            val dy = (sin(radians) * offset).toInt()

            val arc = Arc2D.Double(
                (centerX + dx - radius).toDouble(),
                (centerY + dy - radius).toDouble(),
                (radius * 2).toDouble(),
                (radius * 2).toDouble(),
                angle.toDouble(),
                extent.toDouble(),
                Arc2D.PIE
            )
            g2.color = ChartPalette.forIndex(index)
            g2.fill(arc)
            g2.color = JBColor.background()
            g2.draw(arc)
            sliceRanges += angle to (angle + extent)
            angle += extent
        }

        g2.color = JBColor.background()
        g2.fillOval(
            (centerX - inner).toInt(),
            (centerY - inner).toInt(),
            (inner * 2).toInt(),
            (inner * 2).toInt()
        )
        g2.color = ChartPalette.GRID
        g2.drawOval(
            (centerX - inner).toInt(),
            (centerY - inner).toInt(),
            (inner * 2).toInt(),
            (inner * 2).toInt()
        )
        g2.color = ChartPalette.ACCENT
        g2.font = g2.font.deriveFont(Font.BOLD, JBUI.scale(16).toFloat())
        drawText(g2, NUMBER.format(total), centerX, centerY, (inner * 1.8f).toInt(), SwingConstants.CENTER)
        g2.color = JBColor.foreground()
        g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(10).toFloat())
        drawText(
            g2,
            msg(metric.labelKey),
            centerX,
            centerY + JBUI.scale(16),
            (inner * 1.8f).toInt(),
            SwingConstants.CENTER
        )

        drawLegend(g2, hover, selection)
    }

    private fun drawLegend(g2: Graphics2D, hover: Float, selection: Float) {
        val legendX = centerX + radius + JBUI.scale(24)
        val legendWidth = (width - legendX - JBUI.scale(8)).coerceAtLeast(JBUI.scale(80))
        val rowHeight = JBUI.scale(22)
        val top = centerY - visibleEntries.size * rowHeight / 2
        legendBounds = emptyList()

        visibleEntries.forEachIndexed { index, entry ->
            val y = top + index * rowHeight
            val row = Rectangle(legendX - JBUI.scale(4), y, legendWidth, rowHeight)
            legendBounds += row
            if (index == hoveredIndex) fillHighlight(g2, rounded(row.x.toFloat(), row.y.toFloat(), row.width.toFloat(), row.height.toFloat()), hover, ChartPalette.HOVER)
            if (index == selectedIndex) fillHighlight(g2, rounded(row.x.toFloat(), row.y.toFloat(), row.width.toFloat(), row.height.toFloat()), selection, ChartPalette.SELECTED)

            g2.color = ChartPalette.forIndex(index)
            g2.fillRect(legendX, y + rowHeight / 3, JBUI.scale(10), JBUI.scale(10))
            g2.color = JBColor.foreground()
            g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(11).toFloat())
            drawText(g2, entry.label, legendX + JBUI.scale(16), y + rowHeight / 2 + 3, legendWidth - JBUI.scale(64))
            g2.color = ChartPalette.ACCENT
            drawText(g2, NUMBER.format(entry.value(metric)), legendX + legendWidth, y + rowHeight / 2 + 3, JBUI.scale(56), SwingConstants.RIGHT)
        }
    }

    override fun hitTest(x: Int, y: Int): Int? {
        val legendIndex = legendBounds.indexOfFirst { it.contains(x, y) }
        if (legendIndex >= 0) return legendIndex

        val distance = kotlin.math.sqrt(((x - centerX) * (x - centerX) + (y - centerY) * (y - centerY)).toDouble())
        if (distance > radius || distance < radius * 0.35) return null
        var angle = Math.toDegrees(atan2((y - centerY).toDouble(), (x - centerX).toDouble())).toFloat() + 90f
        if (angle < 0f) angle += 360f
        val index = sliceRanges.indexOfFirst { (start, end) -> angle >= start + 90f && angle < end + 90f }
        return index.takeIf { it in visibleEntries.indices }
    }

    override fun tooltipFor(index: Int): String {
        val entry = visibleEntries.getOrNull(index) ?: return super.tooltipFor(index)
        val metricName = msg(metric.labelKey)
        return "<html><b>${entry.label}</b><br>$metricName: ${NUMBER.format(entry.value(metric))}" +
            "<br>${msg("cloc.summary.files")}: ${entry.files}</html>"
    }
}
