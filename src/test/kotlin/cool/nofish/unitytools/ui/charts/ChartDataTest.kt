package cool.nofish.unitytools.ui.charts

import cool.nofish.unitytools.cloc.ClocResult
import cool.nofish.unitytools.cloc.LanguageStat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChartDataTest {
    private val languages = listOf(
        LanguageStat("Kotlin", 3, 120, 30, 10),
        LanguageStat("Java", 2, 80, 20, 5),
        LanguageStat("XML", 1, 10, 0, 4)
    )
    private val dataset = ChartDataset.from(ClocResult(emptyList(), languages))

    @Test
    fun `dataset maps language stats and metric values`() {
        assertEquals(listOf("Kotlin", "Java", "XML"), dataset.entries.map { it.label })
        assertEquals(160, dataset.max(ChartMetric.LINES))
        assertEquals(120, dataset.max(ChartMetric.CODE))
        assertEquals(279, dataset.total(ChartMetric.LINES))
        assertEquals(160, dataset.entries[0].value(ChartMetric.LINES))
        assertEquals(30, dataset.entries[0].value(ChartMetric.COMMENTS))
    }

    @Test
    fun `top aggregates remaining entries into other`() {
        val top = dataset.top(ChartMetric.LINES, 2)
        assertEquals(2, top.entries.size)
        assertEquals("Kotlin", top.entries[0].label)
        assertEquals("Other", top.entries[1].label)
        assertEquals(3, top.entries[1].files)
        assertEquals(119, top.entries[1].value(ChartMetric.LINES))
        assertEquals(279, top.total(ChartMetric.LINES))
    }

    @Test
    fun `label lookup resolves selection`() {
        assertEquals(1, dataset.indexOf("Java"))
        assertNull(dataset.indexOf("Missing"))
        assertNull(dataset.indexOf(null))
    }

    @Test
    fun `easing stays within zero and one`() {
        assertEquals(0f, easeOutCubic(-1f))
        assertEquals(1f, easeOutCubic(2f))
        assertEquals(0.5f, easeOutCubic(0.206299474f), 0.0001f)
    }

    @Test
    fun `approach moves toward target without overshooting`() {
        assertEquals(0.5f, approach(0.4f, 1f, 0.1f))
        assertEquals(1f, approach(0.97f, 1f, 0.1f))
        assertEquals(0f, approach(0.05f, 0f, 0.1f))
        assertEquals(0.4f, approach(0.4f, 0.4f, 0.1f))
    }
}
