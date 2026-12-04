package cool.nofish.unitytools.unitydatatool

object UnityDataToolCommands {
    const val RELEASE_BASE_URL = "https://github.com/Unity-Technologies/UnityDataTools/releases/latest/download"

    data class AnalyzeOptions(
        val output: String,
        val searchPattern: String = "*",
        val verbose: Boolean = false,
        val skipReferences: Boolean = false,
        val skipCrc: Boolean = false,
        val noRecurse: Boolean = false
    )

    fun analyze(paths: List<String>, options: AnalyzeOptions): List<String> = buildList {
        add("analyze")
        addAll(paths)
        add("-o")
        add(options.output)
        if (options.searchPattern.isNotBlank() && options.searchPattern != "*") {
            add("-p")
            add(options.searchPattern)
        }
        if (options.verbose) add("-v")
        if (options.skipReferences) add("-s")
        if (options.skipCrc) add("--skip-crc")
        if (options.noRecurse) add("--no-recurse")
    }

    fun dump(path: String): List<String> = listOf("dump", path, "--stdout")

    fun archiveInfo(path: String): List<String> = listOf("archive", "info", path)

    fun archiveList(path: String): List<String> = listOf("archive", "list", path)

    fun serializedFile(
        subcommand: String,
        path: String,
        format: String = "Text",
        entry: String? = null
    ): List<String> = buildList {
        add("serialized-file")
        add(subcommand)
        add(path)
        if (!entry.isNullOrBlank()) {
            add("-e")
            add(entry)
        }
        add("-f")
        add(format)
    }

    fun findRefs(
        database: String,
        name: String? = null,
        type: String? = null,
        objectId: String? = null,
        all: Boolean = false
    ): List<String> = buildList {
        add("find-refs")
        add(database)
        if (!name.isNullOrBlank()) {
            add("-n")
            add(name)
        }
        if (!type.isNullOrBlank()) {
            add("-t")
            add(type)
        }
        if (!objectId.isNullOrBlank()) {
            add("-i")
            add(objectId)
        }
        if (all) add("-a")
    }

    fun releaseAssetName(osName: String, architecture: String): String {
        val os = osName.lowercase()
        val arch = architecture.lowercase()
        return when {
            os.contains("win") -> "UnityDataTool-windows-x64.zip"
            os.contains("mac") && (arch.contains("aarch64") || arch.contains("arm64")) ->
                "UnityDataTool-macos-arm64.zip"
            os.contains("linux") -> "UnityDataTool-linux-x64.zip"
            else -> throw IllegalStateException("Unsupported platform: $osName $architecture")
        }
    }

    fun executableName(osName: String): String =
        if (osName.lowercase().contains("win")) "UnityDataTool.exe" else "UnityDataTool"

    fun parseChecksums(text: String): Map<String, String> =
        text.lineSequence()
            .mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) return@mapNotNull null
                val parts = trimmed.split(Regex("\\s+"))
                if (parts.size < 2 || !parts[0].matches(Regex("[0-9a-fA-F]{64}"))) return@mapNotNull null
                parts[1].trimStart('*') to parts[0].lowercase()
            }
            .toMap()
}
