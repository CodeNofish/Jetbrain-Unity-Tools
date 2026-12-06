package cool.nofish.unitytools.settings

import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import cool.nofish.unitytools.UnityToolsMessageBundle
import cool.nofish.unitytools.ui.charts.AnimatedChartPanel
import cool.nofish.unitytools.ui.charts.ChartMetric
import java.awt.Component
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.DefaultListCellRenderer
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JList

class ClocSettingsConfigurable : Configurable {
    private var enabledBox: JBCheckBox? = null
    private var metricBox: JComboBox<ChartMetric>? = null
    private var animationBox: JBCheckBox? = null

    override fun getDisplayName(): String = msg("settings.UnityTools.cloc.displayName")

    override fun getHelpTopic(): String? = null

    override fun createComponent(): JComponent {
        val state = UnityToolsSettingsState.getInstance()
        enabledBox = JBCheckBox(msg("settings.UnityTools.enableCloc"), state.clocActionEnabled)
        animationBox = JBCheckBox(msg("settings.UnityTools.cloc.animations"), state.clocAnimationEnabled)
        metricBox = JComboBox(ChartMetric.entries.toTypedArray()).apply {
            renderer = object : DefaultListCellRenderer() {
                override fun getListCellRendererComponent(
                    list: JList<*>?,
                    value: Any?,
                    index: Int,
                    isSelected: Boolean,
                    hasFocus: Boolean
                ): Component {
                    super.getListCellRendererComponent(list, value, index, isSelected, hasFocus)
                    if (value is ChartMetric) text = msg(value.labelKey)
                    return this
                }
            }
            selectedItem = ChartMetric.fromId(state.clocDefaultMetric)
        }

        return JBPanel<JBPanel<*>>(GridBagLayout()).apply {
            border = JBUI.Borders.empty(12)
            add(enabledBox!!, row(0))
            add(JBLabel(msg("settings.UnityTools.enableCloc.comment")), row(1))
            add(JBLabel(msg("settings.UnityTools.cloc.defaultMetric")), row(2))
            add(metricBox!!, row(3))
            add(JBLabel(msg("settings.UnityTools.cloc.defaultMetric.comment")), row(4))
            add(animationBox!!, row(5))
            add(JBLabel(msg("settings.UnityTools.cloc.animations.comment")), row(6))
            add(JBLabel(""), fillerRow(7))
        }
    }

    override fun isModified(): Boolean {
        val state = UnityToolsSettingsState.getInstance()
        return enabledBox?.isSelected != state.clocActionEnabled ||
            (metricBox?.selectedItem as? ChartMetric)?.id != state.clocDefaultMetric ||
            animationBox?.isSelected != state.clocAnimationEnabled
    }

    override fun apply() {
        val state = UnityToolsSettingsState.getInstance()
        enabledBox?.let { state.clocActionEnabled = it.isSelected }
        (metricBox?.selectedItem as? ChartMetric)?.let { state.clocDefaultMetric = it.id }
        animationBox?.let { state.clocAnimationEnabled = it.isSelected }
        AnimatedChartPanel.animationsEnabled = state.clocAnimationEnabled
    }

    override fun reset() {
        val state = UnityToolsSettingsState.getInstance()
        enabledBox?.isSelected = state.clocActionEnabled
        metricBox?.selectedItem = ChartMetric.fromId(state.clocDefaultMetric)
        animationBox?.isSelected = state.clocAnimationEnabled
    }

    override fun disposeUIResources() {
        enabledBox = null
        metricBox = null
        animationBox = null
    }

    private fun row(index: Int): GridBagConstraints = GridBagConstraints(
        0, index, 1, 1, 1.0, 0.0,
        GridBagConstraints.WEST, GridBagConstraints.HORIZONTAL, JBUI.insetsBottom(8), 0, 0
    )

    private fun fillerRow(index: Int): GridBagConstraints = GridBagConstraints(
        0, index, 1, 1, 1.0, 1.0,
        GridBagConstraints.CENTER, GridBagConstraints.BOTH, JBUI.emptyInsets(), 0, 0
    )

    private fun msg(key: String): String = UnityToolsMessageBundle.message(key)
}
