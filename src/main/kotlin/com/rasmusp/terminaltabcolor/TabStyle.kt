package com.rasmusp.terminaltabcolor

import com.intellij.util.ui.JBUI
import java.awt.Color
import java.awt.Component
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import javax.swing.Icon

/** How a terminal tab shows its color. Chosen in Settings | Tools | Terminal Tab Color. */
enum class TabStyle(val title: String) {
    FILL("Colored tab"),
    DOT("Colored dot"),
}

/** A filled circle, shown before the tab name in [TabStyle.DOT]. */
internal class DotIcon(val color: Color) : Icon {
    override fun getIconWidth() = JBUI.scale(SIZE)
    override fun getIconHeight() = JBUI.scale(SIZE)

    override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.color = color
            g2.fillOval(x, y, iconWidth, iconHeight)
        } finally {
            g2.dispose()
        }
    }

    override fun equals(other: Any?) = other is DotIcon && other.color == color
    override fun hashCode() = color.hashCode()

    private companion object {
        const val SIZE = 8
    }
}
