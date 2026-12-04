package cool.nofish.unitytools.cloc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageDefinitionsTest {
    @Test
    fun `every extension mapping resolves to a defined language`() {
        val unresolved = LanguageDefinitions.supportedExtensions.filter {
            LanguageDefinitions.resolve(it) == null
        }
        assertTrue("Unresolved extensions: $unresolved", unresolved.isEmpty())
    }

    @Test
    fun `every language definition keeps a block delimiter pair`() {
        val invalid = LanguageDefinitions.allDefinitions.filter { it.multiLines.isEmpty() }
        assertTrue("Definitions without block delimiters: ${invalid.map { it.name }}", invalid.isEmpty())
    }

    @Test
    fun `every configured icon path exists as a bundled resource`() {
        val missing = LanguageDefinitions.allDefinitions.mapNotNull { language ->
            val path = LanguageDefinitions.iconPath(language.name)
            if (path != null && LanguageDefinitionsTest::class.java.getResource(path) == null) path else null
        }
        assertTrue("Missing icons: $missing", missing.isEmpty())
    }

    @Test
    fun `special file names are recognised`() {
        val cases = listOf(
            "CMakeLists.txt" to "CMake",
            "Makefile" to "Makefile",
            "makefile" to "Makefile",
            "Makefile.am" to "Makefile",
            "Dockerfile" to "Dockerfile",
            "pom.xml" to "Maven",
            "build.xml" to "Ant",
            "meson.build" to "Meson",
            "configure.ac" to "M4",
            "justfile" to "Just",
            "nukefile" to "Nu",
            "dune" to "Dune"
        )
        cases.forEach { (fileName, expected) ->
            assertEquals(fileName, expected, LanguageDefinitions.detectSpecialName(fileName)?.name)
        }
    }

    @Test
    fun `rebar and ordinary files have no special language`() {
        assertNull(LanguageDefinitions.detectSpecialName("rebar"))
        assertNull(LanguageDefinitions.detectSpecialName("Main.kt"))
        assertNull(LanguageDefinitions.detectSpecialName("Library"))
    }

    @Test
    fun `ambiguous extensions are resolved from file content`() {
        assertEquals("Objective-C", ambiguousName("m", "@interface Foo"))
        assertEquals("Objective-C", ambiguousName("m", "#import <Foundation>"))
        assertEquals("MATLAB", ambiguousName("m", "x = 1; %{ comment"))
        assertEquals("GLSL", ambiguousName("fs", "void main() {}"))
        assertEquals("F#", ambiguousName("fs", "module Main"))
        assertEquals("TypeScript", ambiguousName("ts", ""))
        assertEquals("R", ambiguousName("r", ""))
        assertEquals("Verilog", ambiguousName("v", ""))
        assertEquals("Motoko", ambiguousName("mo", ""))
    }

    @Test
    fun `resolve is case insensitive and accepts a leading dot`() {
        assertEquals("Kotlin", LanguageDefinitions.resolve("KT")?.name)
        assertEquals("Python", LanguageDefinitions.resolve(".py")?.name)
        assertEquals("HLSL", LanguageDefinitions.resolve("HLSL")?.name)
        assertNull(LanguageDefinitions.resolve("meta"))
        assertNull(LanguageDefinitions.resolve("not-a-language"))
    }

    @Test
    fun `icon path is only returned for mapped languages`() {
        assertNotNull(LanguageDefinitions.iconPath("Kotlin"))
        assertEquals("/icons/languages/unity.svg", LanguageDefinitions.iconPath("Unity-Prefab"))
        assertNull(LanguageDefinitions.iconPath("Ballerina"))
    }

    private fun ambiguousName(extension: String, head: String): String =
        LanguageDefinitions.resolveAmbiguous(extension, head)?.name
            ?: error("Unresolved ambiguous extension: $extension")
}
