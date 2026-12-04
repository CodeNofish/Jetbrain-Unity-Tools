package cool.nofish.unitytools.cloc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

class ClocAnalyzerTest {
    @Test
    fun `single file is counted by language`() {
        val result = analyze(file("Main.kt", "fun main() {}\n// comment\n\n"))

        assertEquals(1, result.totalFiles)
        assertEquals(1, result.files.size)
        assertEquals("Kotlin", result.files.first().language)
        assertEquals(1, result.codeOf("Main.kt"))
        assertEquals(1, result.commentsOf("Main.kt"))
        assertEquals(1, result.blanksOf("Main.kt"))
    }

    @Test
    fun `files of the same language are aggregated`() {
        val result = analyze(
            file("A.kt", "val a = 1\n"),
            file("B.kt", "val b = 2\n// note\n")
        )

        assertEquals(2, result.totalFiles)
        assertEquals(1, result.languages.size)
        assertEquals("Kotlin", result.languages.first().name)
        assertEquals(2, result.totalCode)
        assertEquals(1, result.totalComments)
    }

    @Test
    fun `unsupported extensions are skipped`() {
        assertEquals(0, analyze(file("asset.meta", "ignored: true\n")).totalFiles)
    }

    @Test
    fun `special file names are detected`() {
        val result = analyze(file("Dockerfile", "FROM ubuntu\n# comment\n"))
        assertEquals(1, result.totalFiles)
        assertEquals("Dockerfile", result.files.first().language)
        assertEquals(1, result.totalCode)
        assertEquals(1, result.totalComments)
    }

    @Test
    fun `shebang is used for files without extension`() {
        val result = analyze(file("script", "#!/usr/bin/env python\n# comment\nx = 1\n"))
        assertEquals(1, result.totalFiles)
        assertEquals("Python", result.files.first().language)
        assertEquals(2, result.totalCode)
        assertEquals(1, result.totalComments)
    }

    @Test
    fun `shebang is used for text files with an otherwise unknown extension`() {
        val result = analyze(file("runner.txt", "#!/bin/bash\necho hi\n"))
        assertEquals(1, result.totalFiles)
        assertEquals("BASH", result.files.first().language)
    }

    @Test
    fun `nested directories are traversed and ignored directories are skipped`() {
        val root = directory(
            "Project",
            directory("Assets", file("Player.cs", "class Player {}\n")),
            directory("Library", file("Cached.cs", "class Cached {}\n")),
            directory(".git", file("config", "ignored"))
        )

        val result = analyze(root)

        assertEquals(1, result.totalFiles)
        assertTrue(result.files.first().path.endsWith("Player.cs"))
    }

    @Test
    fun `unity and shader files are recognised`() {
        val result = analyze(
            file("Scene.unity", "%YAML 1.1\n--- !u!\n"),
            file("Custom.shader", "Shader \"Custom\" {\n// comment\n}\n")
        )

        assertEquals(2, result.totalFiles)
        assertTrue(result.languages.any { it.name == "Unity-Prefab" })
        assertTrue(result.languages.any { it.name == "HLSL" })
    }

    @Test
    fun `ambiguous extensions use file content for detection`() {
        val objc = analyze(file("Model.m", "@interface Model\n@end\n"))
        val matlab = analyze(file("calc.m", "%{ doc\ndisp(1)\n"))
        val glsl = analyze(file("frag.fs", "void main() { gl_FragColor = vec4(1.0); }\n"))
        val fsharp = analyze(file("Program.fs", "module Program\nlet x = 1\n"))

        assertEquals("Objective-C", objc.files.first().language)
        assertEquals("MATLAB", matlab.files.first().language)
        assertEquals("GLSL", glsl.files.first().language)
        assertEquals("F#", fsharp.files.first().language)
    }

    @Test
    fun `empty files are skipped`() {
        assertEquals(0, analyze(file("Empty.kt", "")).totalFiles)
    }

    @Test
    fun `languages are sorted by code line count descending`() {
        val result = analyze(
            file("Big.kt", "a\nb\nc\n"),
            file("Small.py", "x = 1\n")
        )

        assertEquals(listOf("Kotlin", "Python"), result.languages.map { it.name })
    }

    private fun analyze(vararg sources: ClocSource): ClocResult =
        ClocAnalyzer().analyzeSources(sources.toList())

    private fun file(name: String, content: String): ClocSource = FakeSource(name, false, emptyList(), content)

    private fun directory(name: String, vararg children: ClocSource): ClocSource =
        FakeSource(name, true, children.toList(), "")

    private class FakeSource(
        override val name: String,
        override val isDirectory: Boolean,
        override val children: List<ClocSource>,
        private val content: String
    ) : ClocSource {
        override val path: String get() = "/$name"
        override val length: Long get() = content.toByteArray(Charsets.UTF_8).size.toLong()
        override fun openStream(): InputStream = ByteArrayInputStream(content.toByteArray(Charsets.UTF_8))
    }

    private fun ClocResult.codeOf(name: String): Int = files.first { it.path.endsWith(name) }.code
    private fun ClocResult.commentsOf(name: String): Int = files.first { it.path.endsWith(name) }.comments
    private fun ClocResult.blanksOf(name: String): Int = files.first { it.path.endsWith(name) }.blanks
}
