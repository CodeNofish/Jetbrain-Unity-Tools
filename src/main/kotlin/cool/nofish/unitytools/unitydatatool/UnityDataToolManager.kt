package cool.nofish.unitytools.unitydatatool

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.progress.ProgressIndicator
import cool.nofish.unitytools.settings.UnityToolsSettingsState
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration
import java.util.zip.ZipInputStream

data class CommandResult(val title: String, val args: List<String>, val exitCode: Int, val output: String) {
    val commandLine: String get() = (listOf("UnityDataTool") + args).joinToString(" ")
}

@Service(Service.Level.APP)
class UnityDataToolManager {
    private val settings get() = UnityToolsSettingsState.getInstance()
    private val client = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(30))
        .build()

    fun installDir(): File {
        val configured = settings.unityDataToolsDirectory.trim().trim('"')
        return if (configured.isEmpty()) defaultInstallDir() else File(configured)
    }

    fun findExecutable(): File? {
        val local = File(installDir(), executableName())
        if (local.isFile) return local
        return System.getenv("PATH")
            ?.split(File.pathSeparator)
            ?.map { File(it, executableName()) }
            ?.firstOrNull { it.isFile }
    }

    fun ensureExecutable(indicator: ProgressIndicator? = null): File {
        findExecutable()?.let { return it }
        if (!settings.unityDataToolsAutoDownload) {
            throw IOException("UnityDataTool is not installed. Enable automatic download or set the install directory in Settings > Tools > Unity Tools.")
        }
        download(indicator)
        return findExecutable() ?: throw IOException("UnityDataTool executable was not found after installation: ${installDir()}")
    }

    fun version(executable: File): String =
        execute(executable, listOf("--version"), null)
            .output
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?: "unknown"

    fun download(indicator: ProgressIndicator? = null) {
        val asset = UnityDataToolCommands.releaseAssetName(
            System.getProperty("os.name") ?: "",
            System.getProperty("os.arch") ?: ""
        )
        indicator?.isIndeterminate = false
        indicator?.text2 = asset

        val checksums = getText("${UnityDataToolCommands.RELEASE_BASE_URL}/checksums.txt")
        val expected = UnityDataToolCommands.parseChecksums(checksums)[asset]
            ?: throw IOException("checksums.txt does not contain an entry for $asset")

        val archive = File.createTempFile("unitydatatool-", ".zip")
        try {
            downloadFile("$asset", archive, indicator)
            indicator?.checkCanceled()
            val actual = sha256(archive)
            if (!actual.equals(expected, ignoreCase = true)) {
                throw IOException("SHA-256 mismatch for $asset: expected $expected, got $actual")
            }
            indicator?.isIndeterminate = true
            extract(archive, installDir(), indicator)
        } finally {
            archive.delete()
        }
    }

    fun execute(executable: File, args: List<String>, indicator: ProgressIndicator? = null): CommandResult {
        val process = ProcessBuilder(listOf(executable.absolutePath) + args)
            .redirectErrorStream(true)
            .start()
        val output = StringBuilder()
        try {
            process.inputStream.use { stream ->
                stream.bufferedReader(StandardCharsets.UTF_8).useLines { lines ->
                    lines.forEach { line ->
                        if (indicator?.isCanceled == true) {
                            process.destroyForcibly()
                            throw ProcessCanceledException()
                        }
                        if (output.length < MAX_OUTPUT_CHARS) output.append(line).append('\n')
                    }
                }
            }
            val exitCode = process.waitFor()
            if (output.length >= MAX_OUTPUT_CHARS) output.append("\n[output truncated]\n")
            return CommandResult(executable.name, args, exitCode, output.toString())
        } catch (e: ProcessCanceledException) {
            process.destroyForcibly()
            throw e
        }
    }

    private fun getText(url: String): String {
        val request = HttpRequest.newBuilder(URI.create(url)).GET().timeout(Duration.ofMinutes(2)).build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        if (response.statusCode() !in 200..299) throw IOException("HTTP ${response.statusCode()} from $url")
        return response.body()
    }

    private fun downloadFile(name: String, target: File, indicator: ProgressIndicator?) {
        val request = HttpRequest.newBuilder(URI.create("${UnityDataToolCommands.RELEASE_BASE_URL}/$name"))
            .GET()
            .timeout(Duration.ofMinutes(10))
            .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream())
        if (response.statusCode() !in 200..299) {
            throw IOException("HTTP ${response.statusCode()} while downloading $name")
        }
        val contentLength = response.headers().firstValueAsLong("Content-Length").orElse(-1L)
        response.body().use { input ->
            FileOutputStream(target).use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    indicator?.checkCanceled()
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    total += read
                    if (contentLength > 0) indicator?.fraction = (total.toDouble() / contentLength).coerceAtMost(1.0)
                }
            }
        }
    }

    private fun extract(archive: File, destination: File, indicator: ProgressIndicator?) {
        val root = destination.toPath().toAbsolutePath().normalize()
        Files.createDirectories(root)
        ZipInputStream(archive.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                indicator?.checkCanceled()
                val target = root.resolve(entry.name).normalize()
                if (!target.startsWith(root)) throw IOException("Unsafe archive entry: ${entry.name}")
                if (entry.isDirectory) {
                    Files.createDirectories(target)
                } else {
                    Files.createDirectories(target.parent)
                    Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING)
                    val name = target.fileName.toString()
                    if (name == "UnityDataTool" || name.startsWith("UnityFileSystemApi")) {
                        target.toFile().setExecutable(true, false)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun defaultInstallDir(): File {
        val os = System.getProperty("os.name") ?: ""
        return if (os.lowercase().contains("win")) {
            File(System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home"), "Programs/UnityDataTool")
        } else {
            File(System.getProperty("user.home"), ".local/share/UnityDataTool")
        }
    }

    private fun executableName(): String =
        UnityDataToolCommands.executableName(System.getProperty("os.name") ?: "")

    companion object {
        private const val MAX_OUTPUT_CHARS = 4 * 1024 * 1024

        @JvmStatic
        fun getInstance(): UnityDataToolManager =
            ApplicationManager.getApplication().getService(UnityDataToolManager::class.java)
    }
}
