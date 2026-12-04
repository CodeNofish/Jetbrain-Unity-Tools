package cool.nofish.unitytools.cloc

import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.vfs.VirtualFile
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

internal interface ClocSource {
    val name: String
    val path: String
    val length: Long
    val isDirectory: Boolean
    val children: List<ClocSource>
    fun openStream(): InputStream
}

private class VirtualFileSource(private val file: VirtualFile) : ClocSource {
    override val name: String get() = file.name
    override val path: String get() = file.path
    override val length: Long get() = file.length
    override val isDirectory: Boolean get() = file.isDirectory
    override val children: List<ClocSource> get() = file.children.map { VirtualFileSource(it) }
    override fun openStream(): InputStream = file.inputStream
}

class ClocAnalyzer(private val indicator: ProgressIndicator? = null) {
    fun analyze(roots: List<VirtualFile>): ClocResult =
        analyzeSources(roots.map { VirtualFileSource(it) })

    internal fun analyzeSources(roots: List<ClocSource>): ClocResult {
        val targets = collectFiles(roots)
        val fileResults = ArrayList<FileCloc>(targets.size)

        indicator?.isIndeterminate = false
        for ((index, target) in targets.withIndex()) {
            indicator?.checkCanceled()
            indicator?.fraction = index.toDouble() / targets.size.coerceAtLeast(1)
            indicator?.text2 = target.source.path

            try {
                target.source.openStream().use { input ->
                    val reader = BufferedReader(InputStreamReader(input, Charsets.UTF_8))
                    fileResults.add(
                        LineCounter.count(
                            reader,
                            target.language,
                            FileCloc(target.source.path, target.language.name)
                        )
                    )
                }
            } catch (e: ProcessCanceledException) {
                throw e
            } catch (_: Exception) {
                continue
            }
        }

        val languageStats = fileResults
            .groupBy { it.language }
            .map { (name, files) ->
                LanguageStat(
                    name,
                    files.size,
                    files.sumOf { it.code },
                    files.sumOf { it.comments },
                    files.sumOf { it.blanks }
                )
            }
            .sortedWith(compareByDescending<LanguageStat> { it.code }.thenBy { it.name })

        return ClocResult(fileResults, languageStats)
    }

    private fun collectFiles(roots: List<ClocSource>): List<Target> {
        val result = ArrayList<Target>()
        val stack = ArrayDeque<ClocSource>()
        roots.forEach { stack.addLast(it) }

        while (stack.isNotEmpty()) {
            indicator?.checkCanceled()
            val file = stack.removeLast()
            if (file.isDirectory) {
                if (file.name in IGNORED_DIRS) continue
                val children = file.children
                for (i in children.indices.reversed()) stack.addLast(children[i])
            } else if (file.length in 1..MAX_FILE_SIZE) {
                detectLanguage(file)?.let { result.add(Target(file, it)) }
            }
        }
        return result
    }

    private data class Target(val source: ClocSource, val language: LanguageDefinition)

    private fun detectLanguage(file: ClocSource): LanguageDefinition? {
        LanguageDefinitions.detectSpecialName(file.name)?.let { return it }

        val extension = file.name.substringAfterLast('.', missingDelimiterValue = "")
            .takeIf { file.name.contains('.') }
            ?.lowercase()
            ?: return detectByShebang(file)

        return when (extension) {
            "m", "v", "fs", "r", "mo" -> LanguageDefinitions.resolveAmbiguous(extension, readHead(file))
            "ts" -> LanguageDefinitions.resolve("typescript")
            else -> detectByShebang(file) ?: LanguageDefinitions.resolve(extension)
        }
    }

    private fun detectByShebang(file: ClocSource): LanguageDefinition? {
        if (file.length > SHEBANG_BYTES) return null
        val head = readHead(file)
        val firstLine = head.lineSequence().firstOrNull()?.trim() ?: return null
        if (!firstLine.startsWith("#!")) return null

        val interpreter = Regex("^#! *(\\S+/env) ([a-zA-Z]+)")
            .find(firstLine)?.groupValues?.get(2)
            ?: Regex("^#! *[.a-zA-Z/]+/([a-zA-Z]+)")
                .find(firstLine)?.groupValues?.get(1)
            ?: return null

        return LanguageDefinitions.resolve(SHEBANG_TO_EXT[interpreter.lowercase()] ?: interpreter)
    }

    private fun readHead(file: ClocSource): String =
        file.openStream().use { String(it.readNBytes(HEAD_BYTES), Charsets.UTF_8) }

    private companion object {
        const val HEAD_BYTES = 8192
        const val SHEBANG_BYTES = 4096
        const val MAX_FILE_SIZE = 16L * 1024 * 1024

        val IGNORED_DIRS = setOf(
            ".git", ".svn", ".hg", ".bzr", ".cvs", ".idea", ".vs", ".gradle",
            "node_modules", "Library", "Temp", "Logs", "obj", "build", "Build",
            "dist", "venv", "__pycache__"
        )

        val SHEBANG_TO_EXT = mapOf(
            "gosh" to "scm",
            "perl" to "pl",
            "rc" to "plan9sh",
            "python" to "py",
            "ruby" to "rb",
            "escript" to "erl"
        )
    }
}
