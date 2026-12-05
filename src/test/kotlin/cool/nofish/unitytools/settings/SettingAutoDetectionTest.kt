package cool.nofish.unitytools.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingAutoDetectionTest {
    private class FakeDetector(
        override val displayName: String,
        private val detected: String?,
        private val needed: Boolean = true
    ) : PathDetector {
        var applied: String? = null
            private set

        override fun isNeeded(state: UnityToolsSettingsState): Boolean = needed

        override fun detect(): String? = detected

        override fun apply(state: UnityToolsSettingsState, value: String) {
            applied = value
            state.typoraPath = value
        }
    }

    @Test
    fun `detects only empty settings and applies values`() {
        val state = UnityToolsSettingsState()
        val detector = FakeDetector("typora", " /opt/Typora ")
        val skipped = FakeDetector("other", "/ignored", needed = false)

        assertTrue(applyDetections(state, listOf(detector, skipped)))
        assertEquals("/opt/Typora", state.typoraPath)
        assertNull(skipped.applied)
    }

    @Test
    fun `auto detection can be disabled`() {
        val state = UnityToolsSettingsState().apply { autoDetectOnStartup = false }
        val detector = FakeDetector("typora", "/opt/Typora")

        assertFalse(applyDetections(state, listOf(detector)))
        assertNull(detector.applied)
        assertEquals("", state.typoraPath)
    }

    @Test
    fun `blank or failed detection is ignored`() {
        val state = UnityToolsSettingsState()
        val blank = FakeDetector("blank", "  ")
        val failed = FakeDetector("failed", null)

        assertFalse(applyDetections(state, listOf(blank, failed)))
        assertNull(blank.applied)
        assertNull(failed.applied)
    }
}
