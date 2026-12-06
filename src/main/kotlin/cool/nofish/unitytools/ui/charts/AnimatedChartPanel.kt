package cool.nofish.unitytools.ui.charts

import com.intellij.ui.JBColor
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import java.awt.Dimension
import java.awt.Font
import java.awt.FontMetrics
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.text.NumberFormat
import javax.swing.Scrollable
import javax.swing.SwingConstants
import javax.swing.ToolTipManager
import javax.swing.Timer
import javax.swing.UIManager
import kotlin.math.roundToInt

private const val REVEAL_TICKS = 34
private const val MIN_ZOOM = 0.5
private const val MAX_ZOOM = 3.0
private const val ZOOM_STEP = 1.12
private val NUMBER = NumberFormat.getIntegerInstance()
private val PERCENT = NumberFormat.getPercentInstance().apply { maximumFractionDigits = 1 }

data class ChartHit(val index: Int, val series: Int = -1)

private fun msg(key: String): String = UnityToolsMessageBundle.message(key)

abstract class AnimatedChartPanel(
    initialDataset: ChartDataset,
    initialMetric: ChartMetric = ChartMetric.LINES
) : JBPanel<JBPanel<*>>(), Scrollable {

    protected var dataset: ChartDataset = initialDataset
        private set

    protected var metric: ChartMetric = initialMetric
        private set

    protected var reveal: Float = 0f
        private set

    protected var chartWidth: Int = 0
        private set

    protected var chartHeight: Int = 0
        private set

    var hoveredIndex: Int = -1
        private set

    var hoveredSeries: Int = -1
        private set

    var selectedIndex: Int = -1
        private set

    var onSelectionChanged: ((String?, AnimatedChartPanel) -> Unit)? = null
    var onHoverChanged: ((ChartEntry?, Int, AnimatedChartPanel) -> Unit)? = null

    private var zoomFactor: Double = 1.0
    private var hoverAmount: Float = 0f
    private var selectionAmount: Float = 0f
    private var revealTicks: Int = 0
    private val timer = Timer(16) { advance() }

    companion object {
        var animationsEnabled: Boolean = true
    }

    init {
        isOpaque = true
        background = JBColor.background()
        ToolTipManager.sharedInstance().registerComponent(this)
        addMouseListener(object : MouseAdapter() {
            override fun mouseExited(event: MouseEvent) = updateHover(null)

            override fun mouseClicked(event: MouseEvent) {
                if (event.clickCount >= 2) {
                    resetZoom()
                    return
                }
                select(hitTest(chartX(event), chartY(event))?.index)
            }
        })
        addMouseMotionListener(object : MouseAdapter() {
            override fun mouseMoved(event: MouseEvent) =
                updateHover(hitTest(chartX(event), chartY(event)))
        })
        addMouseWheelListener { event ->
            if (!event.isControlDown && !event.isMetaDown) return@addMouseWheelListener
            val rotation = event.preciseWheelRotation
            if (rotation == 0.0) return@addMouseWheelListener
            val next = (zoomFactor * Math.pow(ZOOM_STEP, -rotation)).coerceIn(MIN_ZOOM, MAX_ZOOM)
            if (next == zoomFactor) return@addMouseWheelListener
            zoomFactor = next
            revalidate()
            repaint()
            event.consume()
        }
        restartAnimation()
    }

    fun setDataset(newDataset: ChartDataset) {
        dataset = newDataset
        selectedIndex = -1
        updateHover(null)
        restartAnimation()
        revalidate()
        repaint()
    }

    fun setMetric(newMetric: ChartMetric) {
        if (metric == newMetric) return
        metric = newMetric
        restartAnimation()
        revalidate()
        repaint()
    }

    fun select(index: Int?, notify: Boolean = true) {
        val next = index?.takeIf { it in dataset.entries.indices } ?: -1
        if (selectedIndex == next) return
        selectedIndex = next
        if (notify) onSelectionChanged?.invoke(dataset.entries.getOrNull(next)?.label, this)
        ensureTimerRunning()
        repaint()
    }

    fun selectLabel(label: String?, notify: Boolean = true) = select(dataset.indexOf(label), notify)

    fun selectedEntry(): ChartEntry? = dataset.entries.getOrNull(selectedIndex)

    override fun getToolTipText(event: MouseEvent): String? {
        val hit = hitTest(chartX(event), chartY(event)) ?: return null
        return tooltipFor(hit.index, hit.series)
    }

    fun resetZoom() {
        if (zoomFactor == 1.0) return
        zoomFactor = 1.0
        revalidate()
        repaint()
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        chartWidth = (width / zoomFactor).roundToInt().coerceAtLeast(1)
        chartHeight = (height / zoomFactor).roundToInt().coerceAtLeast(1)
        g2.scale(zoomFactor, zoomFactor)
        paintChart(g2, reveal, hoverAmount, selectionAmount)
        g2.dispose()
    }

    protected open fun chartPreferredSize(): Dimension = super.getPreferredSize()

    override fun getPreferredSize(): Dimension {
        val base = chartPreferredSize()
        return Dimension(
            (base.width * zoomFactor).roundToInt().coerceAtLeast(1),
            (base.height * zoomFactor).roundToInt().coerceAtLeast(1)
        )
    }

    override fun getPreferredScrollableViewportSize(): Dimension =
        Dimension(JBUI.scale(800), JBUI.scale(420))

    override fun getScrollableUnitIncrement(visibleRect: Rectangle?, orientation: Int, direction: Int): Int =
        if (orientation == SwingConstants.VERTICAL) JBUI.scale(24) else JBUI.scale(48)

    override fun getScrollableBlockIncrement(visibleRect: Rectangle?, orientation: Int, direction: Int): Int =
        if (orientation == SwingConstants.VERTICAL) {
            (visibleRect?.height ?: JBUI.scale(200)).coerceAtLeast(JBUI.scale(24))
        } else {
            (visibleRect?.width ?: JBUI.scale(400)).coerceAtLeast(JBUI.scale(24))
        }

    override fun getScrollableTracksViewportWidth(): Boolean = false

    override fun getScrollableTracksViewportHeight(): Boolean = false

    protected fun chartFontMetrics(size: Int, style: Int = Font.PLAIN): FontMetrics {
        val baseFont = font
            ?: UIManager.getFont("Label.font")
            ?: Font("Dialog", Font.PLAIN, JBUI.scale(12))
        return getFontMetrics(baseFont.deriveFont(style, JBUI.scale(size).toFloat()))
    }

    private fun chartX(event: MouseEvent): Int = (event.x / zoomFactor).toInt()

    private fun chartY(event: MouseEvent): Int = (event.y / zoomFactor).toInt()

    protected abstract fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float)

    protected abstract fun hitTest(x: Int, y: Int): ChartHit?

    protected open fun tooltipFor(index: Int, series: Int): String {
        val entry = dataset.entries.getOrNull(index) ?: return ""
        return if (series in CHART_SERIES_METRICS.indices) {
            segmentTooltip(entry, series)
        } else {
            entryTooltip(entry)
        }
    }

    protected open fun entryTooltip(entry: ChartEntry): String {
        val metricName = msg(metric.labelKey)
        return buildString {
            append("<html><b>").append(entry.label).append("</b><br>")
            append(metricName).append(": ").append(NUMBER.format(entry.value(metric))).append("<br>")
            append(msg("cloc.summary.files")).append(": ").append(entry.files).append("<br>")
            append(msg("cloc.summary.code")).append(": ").append(NUMBER.format(entry.code)).append("<br>")
            append(msg("cloc.summary.comments")).append(": ").append(NUMBER.format(entry.comments)).append("<br>")
            append(msg("cloc.summary.blanks")).append(": ").append(NUMBER.format(entry.blanks))
            append("</html>")
        }
    }

    protected open fun segmentTooltip(entry: ChartEntry, series: Int): String {
        val seriesMetric = CHART_SERIES_METRICS.getOrNull(series) ?: return entryTooltip(entry)
        val value = seriesMetric.value(entry)
        val percent = PERCENT.format(value.toDouble() / entry.total.coerceAtLeast(1))
        return buildString {
            append("<html><b>").append(entry.label).append("</b><br>")
            append("<b>").append(msg(seriesMetric.labelKey)).append("</b>: ")
                .append(NUMBER.format(value)).append(" (").append(percent).append(")<br>")
            append(msg("cloc.summary.lines")).append(": ").append(NUMBER.format(entry.total)).append("<br>")
            append(msg("cloc.summary.files")).append(": ").append(entry.files)
            append("</html>")
        }
    }

    private fun updateHover(hit: ChartHit?) {
        val nextIndex = hit?.index?.takeIf { it in dataset.entries.indices } ?: -1
        val nextSeries = if (nextIndex >= 0) {
            hit?.series?.takeIf { it in CHART_SERIES_METRICS.indices } ?: -1
        } else {
            -1
        }
        if (hoveredIndex == nextIndex && hoveredSeries == nextSeries) return
        hoveredIndex = nextIndex
        hoveredSeries = nextSeries
        onHoverChanged?.invoke(dataset.entries.getOrNull(nextIndex), nextSeries, this)
        ensureTimerRunning()
        repaint()
    }

    private fun restartAnimation() {
        revealTicks = 0
        reveal = 0f
        ensureTimerRunning()
        repaint()
    }

    private fun ensureTimerRunning() {
        if (!timer.isRunning) timer.start()
    }

    private fun advance() {
        val hoverTarget = if (hoveredIndex >= 0) 1f else 0f
        val selectionTarget = if (selectedIndex >= 0) 1f else 0f
        if (!animationsEnabled) {
            revealTicks = REVEAL_TICKS
            reveal = 1f
            hoverAmount = hoverTarget
            selectionAmount = selectionTarget
            repaint()
            timer.stop()
            return
        }
        revealTicks = (revealTicks + 1).coerceAtMost(REVEAL_TICKS)
        reveal = easeOutCubic(revealTicks / REVEAL_TICKS.toFloat())
        hoverAmount = approach(hoverAmount, hoverTarget)
        selectionAmount = approach(selectionAmount, selectionTarget)
        repaint()
        if (reveal >= 1f && hoverAmount == hoverTarget && selectionAmount == selectionTarget) timer.stop()
    }
}
