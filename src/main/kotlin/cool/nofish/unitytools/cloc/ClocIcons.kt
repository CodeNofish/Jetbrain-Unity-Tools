package cool.nofish.unitytools.cloc

import com.intellij.openapi.util.IconLoader
import com.intellij.util.ui.JBUI
import java.awt.Color
import java.awt.Component
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import javax.swing.Icon

object ClocIcons {
    fun forLanguage(languageName: String): Icon {
        val path = LanguageDefinitions.iconPath(languageName)
        if (path != null) {
            val icon = IconLoader.getIcon(path, ClocIcons::class.java)
            if (icon != null && icon.iconWidth > 0 && icon.iconHeight > 0) return icon
        }
        return InitialIcon(languageName)
    }

    private class InitialIcon(name: String) : Icon {
        private val letter = (name.firstOrNull() ?: '?').uppercaseChar().toString()
        private val size = JBUI.scale(16)
        private val color: Color = run {
            val hue = ((name.hashCode() and 0x7FFFFFFF) % 360) / 360f
            Color.getHSBColor(hue, 0.55f, 0.85f)
        }

        override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
            val g2 = g.create() as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.color = color
            g2.fillRoundRect(x, y, size, size, size / 3, size / 3)
            g2.color = Color.WHITE
            g2.font = g2.font.deriveFont(Font.BOLD, (size * 0.75f))
            val metrics = g2.fontMetrics
            val textX = x + (size - metrics.stringWidth(letter)) / 2
            val textY = y + (size - metrics.height) / 2 + metrics.ascent
            g2.drawString(letter, textX, textY)
            g2.dispose()
        }

        override fun getIconWidth(): Int = size
        override fun getIconHeight(): Int = size
    }
}
