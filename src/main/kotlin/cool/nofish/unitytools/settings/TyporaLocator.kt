package cool.nofish.unitytools.settings

import com.intellij.openapi.util.SystemInfo
import java.io.File

internal object TyporaLocator {
    private const val EXE_NAME = "Typora.exe"

    fun resolve(customPath: String): String? {
        val custom = customPath.trim().trim('"')
        if (custom.isNotEmpty()) {
            val file = File(custom)
            val candidate = if (file.isDirectory) File(file, EXE_NAME) else file
            if (candidate.isFile) return candidate.absolutePath
        }
        return detect()
    }

    fun detect(): String? {
        if (!SystemInfo.isWindows) return null
        return sequenceOf(
            { fromAppPaths("HKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\App Paths\\Typora.exe") },
            { fromAppPaths("HKEY_LOCAL_MACHINE\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\App Paths\\Typora.exe") },
            { fromKnownLocations() },
            { fromPath() }
        ).firstNotNullOfOrNull { it() }?.takeIf { File(it).isFile }
    }

    private fun fromAppPaths(key: String): String? {
        val output = runCommand("reg", "query", key, "/ve") ?: return null
        return output.lineSequence()
            .map(String::trim)
            .mapNotNull { line ->
                val marker = when {
                    line.contains("REG_EXPAND_SZ") -> "REG_EXPAND_SZ"
                    line.contains("REG_SZ") -> "REG_SZ"
                    else -> null
                }
                marker?.let { line.substringAfter(it).trim().trim('"').takeIf(String::isNotEmpty) }
            }
            .firstOrNull()
    }

    private fun fromKnownLocations(): String? {
        return listOfNotNull(
            System.getenv("LOCALAPPDATA")?.let { "$it\\Programs\\Typora\\$EXE_NAME" },
            System.getenv("ProgramFiles")?.let { "$it\\Typora\\$EXE_NAME" },
            System.getenv("ProgramFiles(x86)")?.let { "$it\\Typora\\$EXE_NAME" }
        ).map(::File).firstOrNull { it.isFile }?.absolutePath
    }

    private fun fromPath(): String? {
        val path = System.getenv("PATH") ?: return null
        return path.split(File.pathSeparator)
            .asSequence()
            .map { File(it, EXE_NAME) }
            .firstOrNull { it.isFile }
            ?.absolutePath
    }

    private fun runCommand(vararg command: String): String? = try {
        val process = ProcessBuilder(*command).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        if (process.waitFor() == 0) output else null
    } catch (_: Exception) {
        null
    }
}
