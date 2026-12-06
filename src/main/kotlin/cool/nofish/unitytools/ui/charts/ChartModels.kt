package cool.nofish.unitytools.ui.charts

import com.intellij.ui.JBColor
import cool.nofish.unitytools.cloc.ClocResult
import java.awt.Color

enum class ChartMetric(val labelKey: String) {
    LINES("cloc.metric.lines"),
    CODE("cloc.metric.code"),
    COMMENTS("cloc.metric.comments"),
    BLANKS("cloc.metric.blanks");

    val id: String get() = name

    fun value(entry: ChartEntry): Int = when (this) {
        LINES -> entry.total
        CODE -> entry.code
        COMMENTS -> entry.comments
        BLANKS -> entry.blanks
    }

    companion object {
        fun fromId(id: String?): ChartMetric = entries.find { it.id == id } ?: LINES
    }
}

data class ChartEntry(
    val label: String,
    val files: Int,
    val code: Int,
    val comments: Int,
    val blanks: Int
) {
    val total: Int get() = code + comments + blanks

    fun value(metric: ChartMetric): Int = metric.value(this)
}

internal val CHART_SERIES_METRICS: List<ChartMetric> = listOf(
    ChartMetric.CODE,
    ChartMetric.COMMENTS,
    ChartMetric.BLANKS
)

data class ChartDataset(val entries: List<ChartEntry>) {
    fun max(metric: ChartMetric): Int = entries.maxOfOrNull { it.value(metric) } ?: 0

    fun total(metric: ChartMetric): Int = entries.sumOf { it.value(metric) }

    fun indexOf(label: String?): Int? {
        if (label == null) return null
        val index = entries.indexOfFirst { it.label == label }
        return if (index >= 0) index else null
    }

    fun top(metric: ChartMetric, limit: Int): ChartDataset {
        if (entries.size <= limit) return this
        val sorted = entries.sortedByDescending { it.value(metric) }
        val head = sorted.take(limit - 1)
        val tail = sorted.drop(limit - 1)
        val other = ChartEntry(
            label = "Other",
            files = tail.sumOf { it.files },
            code = tail.sumOf { it.code },
            comments = tail.sumOf { it.comments },
            blanks = tail.sumOf { it.blanks }
        )
        return ChartDataset(head + other)
    }

    companion object {
        fun from(result: ClocResult): ChartDataset = ChartDataset(
            result.languages.map {
                ChartEntry(
                    label = it.name,
                    files = it.files,
                    code = it.code,
                    comments = it.comments,
                    blanks = it.blanks
                )
            }
        )
    }
}

object ChartPalette {
    val CODE: Color = JBColor(0x4C9AFF, 0x5FA8FF)
    val COMMENTS: Color = JBColor(0x59A869, 0x6DBA7C)
    val BLANK: Color = JBColor(0xA8AFB8, 0x7A828C)
    val TRACK: Color = JBColor(0xE6E9ED, 0x3C4148)
    val GRID: Color = JBColor(0xEDEFF2, 0x383D44)
    val ACCENT: Color = JBColor(0x3574F0, 0x6E9EFF)
    val HOVER: Color = JBColor(0xEDF4FF, 0x333C4A)
    val SELECTED: Color = JBColor(0xD8E8FF, 0x3B4A63)

    val SERIES: List<Color> = listOf(CODE, COMMENTS, BLANK)

    private val LANGUAGE_COLORS: List<Color> = listOf(
        JBColor(0x008FFB, 0x4FB0FF),
        JBColor(0x00E396, 0x4FD9AE),
        JBColor(0xFEB019, 0xFFC250),
        JBColor(0xFF4560, 0xFF7388),
        JBColor(0x775DD0, 0x9A82E8),
        JBColor(0x26A69A, 0x4BC2B7),
        JBColor(0x546E7A, 0x8198A3),
        JBColor(0xD10FF1, 0xE05CF5),
        JBColor(0xEE9B00, 0xFFB84D),
        JBColor(0x2E7D32, 0x66A569)
    )

    fun forIndex(index: Int): Color = LANGUAGE_COLORS[Math.floorMod(index, LANGUAGE_COLORS.size)]
}

internal fun easeOutCubic(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return 1f - (1f - t) * (1f - t) * (1f - t)
}

internal fun approach(current: Float, target: Float, step: Float = 0.09f): Float = when {
    current < target -> (current + step).coerceAtMost(target)
    current > target -> (current - step).coerceAtLeast(target)
    else -> current
}
