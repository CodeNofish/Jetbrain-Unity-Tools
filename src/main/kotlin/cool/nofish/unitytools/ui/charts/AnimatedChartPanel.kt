package cool.nofish.unitytools.ui.charts

import com.intellij.ui.JBColor
import com.intellij.ui.components.JBPanel
import cool.nofish.unitytools.UnityToolsMessageBundle
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.text.NumberFormat
import javax.swing.ToolTipManager
import javax.swing.Timer

private const val REVEAL_TICKS = 34
private val NUMBER = NumberFormat.getIntegerInstance()

private fun msg(key: String): String = UnityToolsMessageBundle.message(key)

abstract class AnimatedChartPanel(
    initialDataset: ChartDataset,
    initialMetric: ChartMetric = ChartMetric.LINES
) : JBPanel<JBPanel<*>>() {

    protected var dataset: ChartDataset = initialDataset
        private set

    protected var metric: ChartMetric = initialMetric
        private set

    protected var reveal: Float = 0f
        private set

    var hoveredIndex: Int = -1
        private set

    var selectedIndex: Int = -1
        private set

    var onSelectionChanged: ((String?, AnimatedChartPanel) -> Unit)? = null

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
            override fun mouseExited(event: MouseEvent) = updateHover(-1)
            override fun mouseClicked(event: MouseEvent) = select(hitTest(event.x, event.y))
        })
        addMouseMotionListener(object : MouseAdapter() {
            override fun mouseMoved(event: MouseEvent) = updateHover(hitTest(event.x, event.y) ?: -1)
        })
        restartAnimation()
    }

    fun setDataset(newDataset: ChartDataset) {
        dataset = newDataset
        selectedIndex = -1
        updateHover(-1)
        restartAnimation()
    }

    fun setMetric(newMetric: ChartMetric) {
        if (metric == newMetric) return
        metric = newMetric
        restartAnimation()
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
        val index = hitTest(event.x, event.y) ?: return null
        return tooltipFor(index)
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        paintChart(g2, reveal, hoverAmount, selectionAmount)
        g2.dispose()
    }

    protected abstract fun paintChart(g2: Graphics2D, reveal: Float, hover: Float, selection: Float)

    protected abstract fun hitTest(x: Int, y: Int): Int?

    protected open fun tooltipFor(index: Int): String {
        val entry = dataset.entries[index]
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

    protected fun updateHover(index: Int) {
        if (hoveredIndex == index) return
        hoveredIndex = index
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
