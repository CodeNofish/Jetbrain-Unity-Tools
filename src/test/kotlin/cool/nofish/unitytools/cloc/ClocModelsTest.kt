package cool.nofish.unitytools.cloc

import org.junit.Assert.assertEquals
import org.junit.Test

class ClocModelsTest {
    @Test
    fun `file cloc total sums all categories`() {
        val file = FileCloc("/src/Main.kt", "Kotlin", code = 12, comments = 3, blanks = 2)
        assertEquals(17, file.total)
    }

    @Test
    fun `language stat total sums all categories`() {
        val stat = LanguageStat("Kotlin", files = 2, code = 20, comments = 5, blanks = 4)
        assertEquals(29, stat.total)
    }

    @Test
    fun `cloc result aggregates language stats`() {
        val files = listOf(
            FileCloc("/a.kt", "Kotlin", 10, 2, 1),
            FileCloc("/b.py", "Python", 5, 3, 2)
        )
        val result = ClocResult(
            files,
            listOf(
                LanguageStat("Kotlin", 1, 10, 2, 1),
                LanguageStat("Python", 1, 5, 3, 2)
            )
        )

        assertEquals(2, result.totalFiles)
        assertEquals(15, result.totalCode)
        assertEquals(5, result.totalComments)
        assertEquals(3, result.totalBlanks)
        assertEquals(23, result.totalLines)
    }

    @Test
    fun `empty result has zero totals`() {
        val result = ClocResult(emptyList(), emptyList())
        assertEquals(0, result.totalFiles)
        assertEquals(0, result.totalLines)
    }
}
