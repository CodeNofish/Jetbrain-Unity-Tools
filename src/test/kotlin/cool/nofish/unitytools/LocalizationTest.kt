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
        assertEquals("Unity工具包", bundle.getString("group.UnityTools.text"))
        assertEquals("代码行数统计 (cloc)", bundle.getString("action.UnityTools.Cloc.text"))
        val english = ResourceBundle.getBundle(
            "messages.UnityToolsMessageBundle",
            Locale.ROOT,
            LocalizationTest::class.java.classLoader
        )
        assertEquals("Unity Tools", english.getString("group.UnityTools.text"))
    }

    @Test
    fun `unknown language id falls back to english`() {
        assertEquals(UnityToolsLanguage.ENGLISH, UnityToolsLanguage.fromId(null))
        assertEquals(UnityToolsLanguage.ENGLISH, UnityToolsLanguage.fromId("invalid"))
        assertEquals(UnityToolsLanguage.CHINESE, UnityToolsLanguage.fromId("CHINESE"))
        assertEquals(UnityToolsLanguage.FOLLOW_IDE, UnityToolsLanguage.fromId("FOLLOW_IDE"))
    }

    @Test
    fun `message locale never falls back to the system locale for english`() {
        assertEquals(Locale.ROOT, messageLocale(UnityToolsLanguage.ENGLISH, Locale.SIMPLIFIED_CHINESE))
        assertEquals(Locale.SIMPLIFIED_CHINESE, messageLocale(UnityToolsLanguage.CHINESE, Locale.ENGLISH))
        assertEquals(Locale.SIMPLIFIED_CHINESE, messageLocale(UnityToolsLanguage.FOLLOW_IDE, Locale.SIMPLIFIED_CHINESE))
        assertEquals(Locale.ROOT, messageLocale(UnityToolsLanguage.FOLLOW_IDE, Locale.JAPANESE))
    }

    @Test
    fun `unity tools group is a root level project view popup menu entry`() {
        val pluginXml = LocalizationTest::class.java.getResource("/META-INF/plugin.xml")!!.readText()
        val group = Regex("""<group id="UnityTools"[^>]*>.*?</group>""", RegexOption.DOT_MATCHES_ALL)
            .find(pluginXml)?.value ?: error("UnityTools group is not registered")
        assertTrue(group.contains("group-id=\"ProjectViewPopupMenu\""))
        assertTrue(!group.contains("group-id=\"ToolsMenu\""))
        assertTrue(!pluginXml.contains("group-id=\"ToolsMenu\""))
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
