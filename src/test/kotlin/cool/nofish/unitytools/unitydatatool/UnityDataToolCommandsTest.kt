package cool.nofish.unitytools.unitydatatool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class UnityDataToolCommandsTest {
    @Test
    fun `analyze builds full argument list`() {
        val args = UnityDataToolCommands.analyze(
            listOf("/bundles", "/extra.bundle"),
            UnityDataToolCommands.AnalyzeOptions(
                output = "/out/db.sqlite",
                searchPattern = "*.bundle",
                verbose = true,
                skipReferences = true,
                skipCrc = true,
                noRecurse = true
            )
        )

        assertEquals(
            listOf(
                "analyze", "/bundles", "/extra.bundle", "-o", "/out/db.sqlite",
                "-p", "*.bundle", "-v", "-s", "--skip-crc", "--no-recurse"
            ),
            args
        )
    }

    @Test
    fun `analyze omits options that are not set`() {
        val args = UnityDataToolCommands.analyze(
            listOf("/bundles"),
            UnityDataToolCommands.AnalyzeOptions(output = "database.db")
        )
        assertEquals(listOf("analyze", "/bundles", "-o", "database.db"), args)
    }

    @Test
    fun `inspection commands use documented syntax`() {
        assertEquals(listOf("dump", "file.bundle", "--stdout"), UnityDataToolCommands.dump("file.bundle"))
        assertEquals(listOf("archive", "info", "file.bundle"), UnityDataToolCommands.archiveInfo("file.bundle"))
        assertEquals(listOf("archive", "list", "file.bundle"), UnityDataToolCommands.archiveList("file.bundle"))
        assertEquals(
            listOf("serialized-file", "externalrefs", "level0", "-e", "CAB-1", "-f", "Json"),
            UnityDataToolCommands.serializedFile("externalrefs", "level0", "Json", "CAB-1")
        )
        assertEquals(
            listOf("serialized-file", "header", "level0", "-f", "Text"),
            UnityDataToolCommands.serializedFile("header", "level0")
        )
    }

    @Test
    fun `find refs builds optional filters`() {
        assertEquals(
            listOf("find-refs", "db.sqlite", "-n", "Texture", "-t", "Texture2D", "-i", "42", "-a"),
            UnityDataToolCommands.findRefs("db.sqlite", "Texture", "Texture2D", "42", true)
        )
        assertEquals(listOf("find-refs", "db.sqlite"), UnityDataToolCommands.findRefs("db.sqlite"))
    }

    @Test
    fun `release assets are selected per platform`() {
        assertEquals("UnityDataTool-windows-x64.zip", UnityDataToolCommands.releaseAssetName("Windows 11", "amd64"))
        assertEquals(
            "UnityDataTool-macos-arm64.zip",
            UnityDataToolCommands.releaseAssetName("Mac OS X", "aarch64")
        )
        assertEquals("UnityDataTool-linux-x64.zip", UnityDataToolCommands.releaseAssetName("Linux", "amd64"))
        assertThrows(IllegalStateException::class.java) {
            UnityDataToolCommands.releaseAssetName("Plan9", "amd64")
        }
    }

    @Test
    fun `executable name depends on operating system`() {
        assertEquals("UnityDataTool.exe", UnityDataToolCommands.executableName("Windows 11"))
        assertEquals("UnityDataTool", UnityDataToolCommands.executableName("Linux"))
    }

    @Test
    fun `checksums file is parsed`() {
        val hash = "a".repeat(64)
        val text = """
            # checksums
            $hash  UnityDataTool-windows-x64.zip
            ${"b".repeat(64)} *UnityDataTool-linux-x64.zip
            malformed line
        """.trimIndent()

        val parsed = UnityDataToolCommands.parseChecksums(text)
        assertEquals(hash, parsed["UnityDataTool-windows-x64.zip"])
        assertEquals("b".repeat(64), parsed["UnityDataTool-linux-x64.zip"])
        assertEquals(2, parsed.size)
    }
}
