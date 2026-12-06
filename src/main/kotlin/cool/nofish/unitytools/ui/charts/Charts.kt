package cool.nofish.unitytools.ui.charts

import com.intellij.ui.JBColor
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.cloc.ClocIcons
import java.awt.AlphaComposite
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Dimension
import java.awt.Font
import java.awt.FontMetrics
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

private data class SegmentBounds(val entry: Int, val series: Int, val rect: Rectangle)

private fun SegmentBounds.contains(x: Int, y: Int, paddingX: Int = 0, paddingY: Int = 0): Boolean =
    x >= rect.x - paddingX && x < rect.x + rect.width + paddingX &&
        y >= rect.y - paddingY && y < rect.y + rect.height + paddingY

private fun drawText(
    g2: Graphics2D,
    text: String,
    x: Int,
    y: Int,
    align: Int = SwingConstants.LEFT
) {
    val width = g2.fontMetrics.stringWidth(text)
    val drawX = when (align) {
        SwingConstants.CENTER -> x - width / 2
        SwingConstants.RIGHT -> x - width
        else -> x
    }
    g2.drawString(text, drawX, y)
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
    private val segmentBounds = mutableListOf<SegmentBounds>()

    override fun chartPreferredSize(): Dimension {
        val labelWidth = dataset.entries.maxOfOrNull { chartFontMetrics(12).stringWidth(it.label) } ?: 0
        val valueWidth = dataset.entries.maxOfOrNull {
            chartFontMetrics(12, Font.BOLD).stringWidth(valueText(it))
        } ?: 0
        val width = iconSize + labelWidth + JBUI.scale(16) + JBUI.scale(220) + valueWidth + JBUI.scale(24)
        return Dimension(
            maxOf(JBUI.scale(560), width),
            dataset.entries.size * rowHeight + JBUI.scale(16)
        )
    }

    override fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float) {
        g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(12).toFloat())
        val labelWidth = dataset.entries.maxOfOrNull { g2.fontMetrics.stringWidth(it.label) }
            ?.coerceAtLeast(JBUI.scale(60)) ?: JBUI.scale(60)
        g2.font = g2.font.deriveFont(Font.BOLD, JBUI.scale(12).toFloat())
        val valueWidth = dataset.entries.maxOfOrNull { g2.fontMetrics.stringWidth(valueText(it)) }
            ?.coerceAtLeast(JBUI.scale(80)) ?: JBUI.scale(80)
        val barX = iconSize + labelWidth + JBUI.scale(16)
        val barWidth = (chartWidth - barX - valueWidth - JBUI.scale(12)).coerceAtLeast(JBUI.scale(24))
        val max = dataset.max(metric).coerceAtLeast(1)
        val fontY = JBUI.scale(4)

        segmentBounds.clear()
        dataset.entries.forEachIndexed { index, entry ->
            val y = index * rowHeight
            val row = rounded(2f, y + 1f, (chartWidth - 4).toFloat(), (rowHeight - 2).toFloat())
            if (index == hoveredIndex && hoveredSeries < 0) fillHighlight(g2, row, hover, ChartPalette.HOVER)
            if (index == selectedIndex) fillHighlight(g2, row, selection, ChartPalette.SELECTED)

            paintLanguageIcon(g2, this, entry.label, JBUI.scale(6), y + (rowHeight - iconSize) / 2, iconSize)
            g2.color = JBColor.foreground()
            g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(12).toFloat())
            drawText(g2, entry.label, iconSize + JBUI.scale(8), y + rowHeight / 2 + fontY)

            val trackY = y + (rowHeight - barHeight) / 2
            val track = rounded(barX.toFloat(), trackY.toFloat(), barWidth.toFloat(), barHeight.toFloat())
            g2.color = ChartPalette.TRACK
            g2.fill(track)

            val metricValue = entry.value(metric)
            val targetWidth = barWidth.toFloat() * metricValue / max * reveal
            val total = entry.total.coerceAtLeast(1)
            var offset = barX.toFloat()
            g2.clip = track
            ChartPalette.SERIES.forEachIndexed { seriesIndex, color ->
                val count = CHART_SERIES_METRICS[seriesIndex].value(entry)
                val segment = targetWidth * count / total
                if (segment <= 0f) return@forEachIndexed
                val emphasize = metric == ChartMetric.LINES || seriesOf(metric) == seriesIndex
                g2.composite = AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER,
                    if (emphasize) 1f else 0.55f
                )
                g2.color = color
                val segmentWidth = (segment + 0.5f).toInt()
                val segmentX = offset.toInt()
                g2.fillRect(segmentX, trackY, segmentWidth, barHeight)
                if (segmentWidth > 0) {
                    segmentBounds += SegmentBounds(index, seriesIndex, Rectangle(segmentX, trackY, segmentWidth, barHeight))
                }
                offset += segment
            }
            g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
            g2.clip = null

            if (index == hoveredIndex && hoveredSeries >= 0) {
                val hovered = segmentBounds.firstOrNull { it.entry == index && it.series == hoveredSeries }
                if (hovered != null && hover > 0f) {
                    g2.clip = track
                    g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f * hover)
                    g2.color = Color.WHITE
                    g2.fillRect(hovered.rect.x, hovered.rect.y, hovered.rect.width, hovered.rect.height)
                    g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
                    g2.color = ChartPalette.ACCENT
                    g2.stroke = BasicStroke(1.5f)
                    g2.drawRect(hovered.rect.x, hovered.rect.y, hovered.rect.width - 1, hovered.rect.height - 1)
                    g2.stroke = BasicStroke(1f)
                    g2.clip = null
                }
            }

            g2.color = ChartPalette.ACCENT
            g2.font = g2.font.deriveFont(Font.BOLD, JBUI.scale(12).toFloat())
            drawText(
                g2,
                valueText(entry),
                chartWidth - JBUI.scale(6),
                y + rowHeight / 2 + fontY,
                SwingConstants.RIGHT
            )
        }
    }

    override fun hitTest(x: Int, y: Int): ChartHit? {
        val index = y / rowHeight
        if (index !in dataset.entries.indices || x !in 0..chartWidth) return null
        val segment = segmentBounds.firstOrNull { it.entry == index && it.contains(x, y) }
        return ChartHit(index, segment?.series ?: -1)
    }

    private fun valueText(entry: ChartEntry): String =
        "${NUMBER.format(entry.value(metric))} / ${NUMBER.format(entry.total)}"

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
    private val segmentBounds = mutableListOf<SegmentBounds>()

    override fun chartPreferredSize(): Dimension {
        val labelWidth = dataset.entries.maxOfOrNull { chartFontMetrics(12).stringWidth(it.label) } ?: 0
        val valueWidth = dataset.entries.maxOfOrNull {
            chartFontMetrics(12, Font.BOLD).stringWidth(NUMBER.format(it.total))
        } ?: 0
        val width = iconSize + labelWidth + JBUI.scale(16) + JBUI.scale(200) + valueWidth + JBUI.scale(24)
        return Dimension(
            maxOf(JBUI.scale(560), width),
            dataset.entries.size * rowHeight + JBUI.scale(16)
        )
    }

    override fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float) {
        g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(12).toFloat())
        val labelWidth = dataset.entries.maxOfOrNull { g2.fontMetrics.stringWidth(it.label) }
            ?.coerceAtLeast(JBUI.scale(60)) ?: JBUI.scale(60)
        g2.font = g2.font.deriveFont(Font.BOLD, JBUI.scale(12).toFloat())
        val valueWidth = dataset.entries.maxOfOrNull { g2.fontMetrics.stringWidth(NUMBER.format(it.total)) }
            ?.coerceAtLeast(JBUI.scale(50)) ?: JBUI.scale(50)
        val barX = iconSize + labelWidth + JBUI.scale(16)
        val barWidth = (chartWidth - barX - valueWidth - JBUI.scale(12)).coerceAtLeast(JBUI.scale(24))
        val maxima = listOf(
            dataset.max(ChartMetric.CODE),
            dataset.max(ChartMetric.COMMENTS),
            dataset.max(ChartMetric.BLANKS)
        ).map { it.coerceAtLeast(1) }

        segmentBounds.clear()
        dataset.entries.forEachIndexed { index, entry ->
            val y = index * rowHeight
            val row = rounded(2f, y + 1f, (chartWidth - 4).toFloat(), (rowHeight - 2).toFloat())
            if (index == hoveredIndex && hoveredSeries < 0) fillHighlight(g2, row, hover, ChartPalette.HOVER)
            if (index == selectedIndex) fillHighlight(g2, row, selection, ChartPalette.SELECTED)

            paintLanguageIcon(g2, this, entry.label, JBUI.scale(6), y + (rowHeight - iconSize) / 2, iconSize)
            g2.color = JBColor.foreground()
            g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(12).toFloat())
            drawText(g2, entry.label, iconSize + JBUI.scale(8), y + rowHeight / 2 + 3)

            CHART_SERIES_METRICS.forEachIndexed { seriesIndex, seriesMetric ->
                val count = seriesMetric.value(entry)
                val staggered = (reveal * 3f - seriesIndex).coerceIn(0f, 1f)
                val barY = y + JBUI.scale(8) + seriesIndex * (barHeight + JBUI.scale(5))
                val track = rounded(barX.toFloat(), barY.toFloat(), barWidth.toFloat(), barHeight.toFloat())
                segmentBounds += SegmentBounds(index, seriesIndex, Rectangle(barX, barY, barWidth, barHeight))

                g2.color = ChartPalette.TRACK
                g2.fill(track)
                val barW = barWidth.toFloat() * count / maxima[seriesIndex] * staggered
                if (barW > 0f) {
                    g2.color = ChartPalette.SERIES[seriesIndex]
                    g2.fill(rounded(barX.toFloat(), barY.toFloat(), barW, barHeight.toFloat()))
                }
                if (index == hoveredIndex && seriesIndex == hoveredSeries && hover > 0f) {
                    g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.24f * hover)
                    g2.color = ChartPalette.ACCENT
                    g2.fill(track)
                    g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
                    g2.color = ChartPalette.ACCENT
                    g2.stroke = BasicStroke(1.2f)
                    g2.draw(track)
                    g2.stroke = BasicStroke(1f)
                }
            }

            g2.color = ChartPalette.ACCENT
            g2.font = g2.font.deriveFont(Font.BOLD, JBUI.scale(12).toFloat())
            drawText(
                g2,
                NUMBER.format(entry.total),
                chartWidth - JBUI.scale(6),
                y + rowHeight / 2 + 3,
                SwingConstants.RIGHT
            )
        }
    }

    override fun hitTest(x: Int, y: Int): ChartHit? {
        val index = y / rowHeight
        if (index !in dataset.entries.indices || x !in 0..chartWidth) return null
        val segment = segmentBounds.firstOrNull {
            it.entry == index && it.contains(x, y, paddingY = JBUI.scale(3))
        }
        return ChartHit(index, segment?.series ?: -1)
    }
}

class ColumnChart(dataset: ChartDataset, metric: ChartMetric = ChartMetric.LINES) :
    AnimatedChartPanel(dataset, metric) {

    private val bounds = mutableListOf<Rectangle>()
    private val segmentBounds = mutableListOf<SegmentBounds>()

    override fun chartPreferredSize(): Dimension {
        val metrics = chartFontMetrics(10)
        val left = axisLeft(metrics)
        val labelWidth = dataset.entries.maxOfOrNull { metrics.stringWidth(it.label) }
            ?.plus(JBUI.scale(12)) ?: 0
        val slot = maxOf(JBUI.scale(48), labelWidth)
        val width = left + JBUI.scale(16) + slot * dataset.entries.size.coerceAtLeast(1)
        return Dimension(maxOf(JBUI.scale(620), width), JBUI.scale(340))
    }

    override fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float) {
        g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(10).toFloat())
        val left = axisLeft(g2.fontMetrics)
        val right = JBUI.scale(16)
        val top = JBUI.scale(18)
        val bottom = JBUI.scale(46)
        val plotWidth = (chartWidth - left - right).coerceAtLeast(JBUI.scale(40))
        val plotHeight = (chartHeight - top - bottom).coerceAtLeast(JBUI.scale(40))
        val baseY = top + plotHeight
        val axisMax = dataset.max(metric).coerceAtLeast(1)

        g2.color = ChartPalette.GRID
        for (step in 0..4) {
            val y = baseY - plotHeight * step / 4f
            g2.drawLine(left, y.toInt(), left + plotWidth, y.toInt())
            g2.color = JBColor.foreground()
            drawText(
                g2,
                NUMBER.format(axisMax * step / 4),
                left - JBUI.scale(6),
                (y + 4).toInt(),
                SwingConstants.RIGHT
            )
            g2.color = ChartPalette.GRID
        }

        val slot = plotWidth.toFloat() / dataset.entries.size.coerceAtLeast(1)
        val barWidth = min(JBUI.scale(46).toFloat(), slot * 0.62f)
        bounds.clear()
        segmentBounds.clear()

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

            if (index == hoveredIndex && hoveredSeries < 0) {
                g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.18f * hover)
                g2.color = ChartPalette.HOVER
                g2.fill(Rectangle((centerX - slot / 2f).toInt(), top, slot.toInt().coerceAtLeast(1), plotHeight))
                g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
            }

            val total = entry.total.coerceAtLeast(1)
            g2.clip = column
            var segmentY = baseY.toFloat()
            CHART_SERIES_METRICS.forEachIndexed { seriesIndex, seriesMetric ->
                val count = seriesMetric.value(entry)
                val segmentHeight = columnHeight * count / total
                if (segmentHeight <= 0f) return@forEachIndexed
                val segmentRect = Rectangle(
                    x.toInt(),
                    (segmentY - segmentHeight).toInt(),
                    barWidth.toInt() + 1,
                    segmentHeight.toInt() + 1
                )
                g2.color = ChartPalette.SERIES[seriesIndex]
                g2.fillRect(segmentRect.x, segmentRect.y, segmentRect.width, segmentRect.height)
                segmentBounds += SegmentBounds(index, seriesIndex, segmentRect)
                segmentY -= segmentHeight
            }
            g2.clip = null

            if (index == hoveredIndex && hoveredSeries >= 0) {
                val hovered = segmentBounds.firstOrNull { it.entry == index && it.series == hoveredSeries }
                if (hovered != null && hover > 0f) {
                    g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f * hover)
                    g2.color = Color.WHITE
                    g2.fillRect(hovered.rect.x, hovered.rect.y, hovered.rect.width, hovered.rect.height)
                    g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
                    g2.color = ChartPalette.ACCENT
                    g2.stroke = BasicStroke(1.5f)
                    g2.drawRect(hovered.rect.x, hovered.rect.y, hovered.rect.width - 1, hovered.rect.height - 1)
                    g2.stroke = BasicStroke(1f)
                }
            }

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
                SwingConstants.CENTER
            )
        }
    }

    private fun axisLeft(metrics: FontMetrics): Int {
        val axisMax = dataset.max(metric).coerceAtLeast(1)
        val widest = (0..4).maxOf { metrics.stringWidth(NUMBER.format(axisMax * it / 4)) }
        return (widest + JBUI.scale(12)).coerceAtLeast(JBUI.scale(52))
    }

    override fun hitTest(x: Int, y: Int): ChartHit? {
        val segment = segmentBounds.firstOrNull { it.contains(x, y) }
        if (segment != null) return ChartHit(segment.entry, segment.series)
        val index = bounds.indexOfFirst { it.contains(x, y) }
        return index.takeIf { it >= 0 }?.let { ChartHit(it) }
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

    override fun chartPreferredSize(): Dimension {
        val entries = dataset.top(metric, 10).entries
        val labelWidth = entries.maxOfOrNull { chartFontMetrics(11).stringWidth(it.label) } ?: 0
        val valueWidth = entries.maxOfOrNull {
            chartFontMetrics(11).stringWidth(NUMBER.format(it.value(metric)))
        } ?: 0
        val legendWidth = JBUI.scale(16) + labelWidth + JBUI.scale(8) + valueWidth
        val width = JBUI.scale(260) + JBUI.scale(8) + legendWidth + JBUI.scale(16)
        return Dimension(
            maxOf(JBUI.scale(620), width),
            maxOf(JBUI.scale(340), entries.size * JBUI.scale(22) + JBUI.scale(40))
        )
    }

    override fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float) {
        visibleEntries = dataset.top(metric, 10).entries
        val total = visibleEntries.sumOf { it.value(metric) }.coerceAtLeast(1)
        g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(11).toFloat())
        val labelWidth = visibleEntries.maxOfOrNull { g2.fontMetrics.stringWidth(it.label) } ?: 0
        val valueWidth = visibleEntries.maxOfOrNull {
            g2.fontMetrics.stringWidth(NUMBER.format(it.value(metric)))
        } ?: 0
        val legendWidth = JBUI.scale(16) + labelWidth + JBUI.scale(8) + valueWidth
        val pieWidth = (chartWidth - legendWidth - JBUI.scale(24)).coerceAtLeast(JBUI.scale(200))
        centerX = pieWidth / 2
        centerY = chartHeight / 2
        radius = min(pieWidth * 0.42f, chartHeight * 0.40f).toInt().coerceAtLeast(JBUI.scale(30))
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
            val alpha = if (hoveredIndex >= 0 && index != hoveredIndex) 0.55f else 1f
            g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha)
            g2.color = ChartPalette.forIndex(index)
            g2.fill(arc)
            g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f)
            g2.color = if (index == hoveredIndex) ChartPalette.ACCENT else JBColor.background()
            g2.stroke = BasicStroke(if (index == hoveredIndex) 2f else 1f)
            g2.draw(arc)
            g2.stroke = BasicStroke(1f)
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
        drawText(g2, NUMBER.format(total), centerX, centerY, SwingConstants.CENTER)
        g2.color = JBColor.foreground()
        g2.font = g2.font.deriveFont(Font.PLAIN, JBUI.scale(10).toFloat())
        drawText(
            g2,
            msg(metric.labelKey),
            centerX,
            centerY + JBUI.scale(16),
            SwingConstants.CENTER
        )

        drawLegend(g2, hover, selection, pieWidth + JBUI.scale(8), legendWidth)
    }

    private fun drawLegend(g2: Graphics2D, hover: Float, selection: Float, legendX: Int, legendWidth: Int) {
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
            drawText(g2, entry.label, legendX + JBUI.scale(16), y + rowHeight / 2 + 3)
            g2.color = ChartPalette.ACCENT
            drawText(g2, NUMBER.format(entry.value(metric)), legendX + legendWidth, y + rowHeight / 2 + 3, SwingConstants.RIGHT)
        }
    }

    override fun hitTest(x: Int, y: Int): ChartHit? {
        val legendIndex = legendBounds.indexOfFirst { it.contains(x, y) }
        if (legendIndex >= 0) return ChartHit(legendIndex)

        val distance = kotlin.math.sqrt(((x - centerX) * (x - centerX) + (y - centerY) * (y - centerY)).toDouble())
        if (distance > radius || distance < radius * 0.35) return null
        var angle = Math.toDegrees(atan2((y - centerY).toDouble(), (x - centerX).toDouble())).toFloat() + 90f
        if (angle < 0f) angle += 360f
        val index = sliceRanges.indexOfFirst { (start, end) -> angle >= start + 90f && angle < end + 90f }
        return index.takeIf { it in visibleEntries.indices }?.let { ChartHit(it) }
    }

    override fun tooltipFor(index: Int, series: Int): String {
        val entry = visibleEntries.getOrNull(index) ?: return ""
        return entryTooltip(entry)
    }
}
