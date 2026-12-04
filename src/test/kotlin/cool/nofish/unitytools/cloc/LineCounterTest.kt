package cool.nofish.unitytools.cloc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class LineCounterTest {
    @Test
    fun `kotlin line and block comments`() {
        val source = """
            package demo

            // comment
            fun main() {
                /* block
                   still block */
                println("hi")
            }
        """.trimIndent() + "\n"

        val result = count("kt", source)
        assertEquals(4, result.code)
        assertEquals(3, result.comments)
        assertEquals(1, result.blanks)
    }

    @Test
    fun `python docstring counts as comment`() {
        val source = "#!/usr/bin/env python\n# comment\n\n\"\"\"\ndocstring\n\"\"\"\nx = 1\n"

        val result = count("py", source)
        assertEquals(2, result.code)
        assertEquals(4, result.comments)
        assertEquals(1, result.blanks)
    }

    @Test
    fun `csharp comments and code`() {
        val source = """
            using System;

            /* header */
            class C
            {
                // field
                int x = 1;
            }
        """.trimIndent() + "\n"

        val result = count("cs", source)
        assertEquals(5, result.code)
        assertEquals(2, result.comments)
        assertEquals(1, result.blanks)
    }

    @Test
    fun `nested block comments stay in comment until every level closes`() {
        val source = """
            let a = 1
            /* outer
               /* inner
               still inner */
               outer again */
            let b = 2
        """.trimIndent() + "\n"

        val result = count("swift", source)
        assertEquals(2, result.code)
        assertEquals(4, result.comments)
        assertEquals(0, result.blanks)
    }

    @Test
    fun `blank line inside block comment counts as blank`() {
        val result = count("kt", "/* start\n\nend */\n")
        assertEquals(0, result.code)
        assertEquals(2, result.comments)
        assertEquals(1, result.blanks)
    }

    @Test
    fun `trailing inline comment after code stays code`() {
        val result = count("kt", "val x = 1 // inline\n")
        assertEquals(1, result.code)
        assertEquals(0, result.comments)
    }

    @Test
    fun `line comment prefix that is also a block delimiter falls through to block scan`() {
        val result = count("html", "<!-- comment -->\n<p>hi</p>\n")
        assertEquals(1, result.code)
        assertEquals(1, result.comments)
    }

    @Test
    fun `multiple block delimiters are all tracked`() {
        val result = count("dats", "// line\n/* c */\n(* d *)\ncode\n")
        assertEquals(1, result.code)
        assertEquals(3, result.comments)
    }

    @Test
    fun `regex line comment keeps shebang as code`() {
        val language = LanguageDefinitions.resolve("just") ?: error("Just not defined")
        val result = LineCounter.count(
            "# just comment\n#!/usr/bin/env just\n#!special\nlet x = 1\n".reader().buffered(),
            language
        )
        assertEquals(3, result.code)
        assertEquals(1, result.comments)
    }

    @Test
    fun `bom on first line does not turn a comment into code`() {
        val result = count("kt", "\uFEFF// bom comment\nval x = 1\n")
        assertEquals(1, result.code)
        assertEquals(1, result.comments)
    }

    @Test
    fun `crlf line endings are trimmed correctly`() {
        val result = count("kt", "// c\r\nval x=1\r\n\r\n")
        assertEquals(1, result.code)
        assertEquals(1, result.comments)
        assertEquals(1, result.blanks)
    }

    @Test
    fun `json without comment syntax counts every non blank line as code`() {
        val result = count("json", "{\"a\": 1}\n[1, 2]\n\n")
        assertEquals(2, result.code)
        assertEquals(0, result.comments)
        assertEquals(1, result.blanks)
    }

    @Test
    fun `empty file produces zero counts`() {
        val result = count("kt", "")
        assertEquals(0, result.total)
    }

    @Test
    fun `language definitions resolve known keys`() {
        assertNotNull(LanguageDefinitions.resolve("kt"))
        assertNotNull(LanguageDefinitions.resolve("cs"))
        assertNotNull(LanguageDefinitions.resolve("hlsl"))
        assertNotNull(LanguageDefinitions.resolve("shader"))
        assertNotNull(LanguageDefinitions.resolve("ts"))
        assertNotNull(LanguageDefinitions.detectSpecialName("CMakeLists.txt"))
    }

    private fun count(extension: String, source: String): FileCloc {
        val language = LanguageDefinitions.resolve(extension) ?: error("Unknown language: $extension")
        return LineCounter.count(source.reader().buffered(), language)
    }
}
