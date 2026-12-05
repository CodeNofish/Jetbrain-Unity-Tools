package cool.nofish.unitytools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import java.util.Properties
import java.util.ResourceBundle

class LocalizationTest {
    @Test
    fun `english and chinese bundles contain the same keys`() {
        assertEquals(loadKeys(ENGLISH), loadKeys(CHINESE))
    }

    @Test
    fun `chinese bundle contains translated menu and settings text`() {
        val chinese = Properties().apply { load(resource(CHINESE).bufferedReader(Charsets.UTF_8)) }
        assertTrue(chinese.getProperty("action.UnityTools.Cloc.text").contains("代码行数统计"))
        assertTrue(chinese.getProperty("settings.UnityTools.unityDataTools.download").contains("下载"))
        assertEquals("简体中文", chinese.getProperty("settings.UnityTools.language.chinese"))
    }

    @Test
    fun `resource bundle resolves the chinese locale`() {
        val bundle = ResourceBundle.getBundle(
            "messages.UnityToolsMessageBundle",
            Locale.SIMPLIFIED_CHINESE,
            LocalizationTest::class.java.classLoader
        )
        assertEquals("编辑器工具", bundle.getString("group.UnityTools.text"))
        assertEquals("代码行数统计 (cloc)", bundle.getString("action.UnityTools.Cloc.text"))
    }

    @Test
    fun `unknown language id falls back to english`() {
        assertEquals(UnityToolsLanguage.ENGLISH, UnityToolsLanguage.fromId(null))
        assertEquals(UnityToolsLanguage.ENGLISH, UnityToolsLanguage.fromId("invalid"))
        assertEquals(UnityToolsLanguage.CHINESE, UnityToolsLanguage.fromId("CHINESE"))
        assertEquals(UnityToolsLanguage.FOLLOW_IDE, UnityToolsLanguage.fromId("FOLLOW_IDE"))
    }

    private fun loadKeys(path: String): Set<String> =
        Properties().apply { load(resource(path).bufferedReader(Charsets.UTF_8)) }.stringPropertyNames()

    private fun resource(path: String) =
        LocalizationTest::class.java.getResourceAsStream(path) ?: error("Missing resource: $path")

    private companion object {
        const val ENGLISH = "/messages/UnityToolsMessageBundle.properties"
        const val CHINESE = "/messages/UnityToolsMessageBundle_zh.properties"
    }
}
