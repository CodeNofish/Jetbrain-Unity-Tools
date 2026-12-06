package cool.nofish.unitytools.ui.charts

import java.awt.event.MouseEvent
import java.awt.event.MouseWheelEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartLayoutTest {
    private fun dataset(vararg labels: String): ChartDataset =
        ChartDataset(labels.map { ChartEntry(it, 1, 10, 1, 1) })

    @Test
    fun `column chart widens for long labels`() {
        val short = ColumnChart(dataset("C")).preferredSize.width
        val labels = (1..20).map { "Language $it" }.toTypedArray()
        val long = ColumnChart(dataset(*labels)).preferredSize.width

        assertTrue(long > short)
    }

    @Test
    fun `horizontal chart widens for long labels and values`() {
        val short = HorizontalStackedBarChart(dataset("C")).preferredSize.width
        val longLabel = "A very long language name ".repeat(10)
        val long = HorizontalStackedBarChart(dataset(longLabel)).preferredSize.width

        assertTrue(long > short)
    }

    @Test
    fun `wheel zoom changes preferred size and reset restores it`() {
        val chart = HorizontalStackedBarChart(dataset("Kotlin", "Java"))
        val base = chart.preferredSize
        val event = MouseWheelEvent(
            chart,
            MouseEvent.MOUSE_WHEEL,
            System.currentTimeMillis(),
            MouseEvent.CTRL_DOWN_MASK,
            10,
            10,
            0,
            false,
            MouseWheelEvent.WHEEL_UNIT_SCROLL,
            1,
            -1
        )

        chart.dispatchEvent(event)
        assertTrue(chart.preferredSize.width > base.width)

        chart.resetZoom()
        assertEquals(base, chart.preferredSize)
    }

    @Test
    fun `plain wheel leaves scrolling to the scroll pane`() {
        val chart = HorizontalStackedBarChart(dataset("Kotlin", "Java"))
        val base = chart.preferredSize
        val event = MouseWheelEvent(
            chart,
            MouseEvent.MOUSE_WHEEL,
            System.currentTimeMillis(),
            0,
            10,
            10,
            0,
            false,
            MouseWheelEvent.WHEEL_UNIT_SCROLL,
            1,
            -1
        )

        chart.dispatchEvent(event)
        assertEquals(base, chart.preferredSize)
        assertTrue(!event.isConsumed)
    }
}
