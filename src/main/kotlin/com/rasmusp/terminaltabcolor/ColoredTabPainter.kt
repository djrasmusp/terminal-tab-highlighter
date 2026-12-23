package com.rasmusp.terminaltabcolor

import com.intellij.icons.AllIcons
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.wm.ToolWindow
import com.intellij.ui.ColorUtil
import com.intellij.ui.Graphics2DDelegate
import com.intellij.ui.JBColor
import com.intellij.ui.LayeredIcon
import com.intellij.ui.tabs.JBTabPainter
import com.intellij.ui.tabs.JBTabsPosition
import com.intellij.ui.scale.JBUIScale
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.Shape
import java.awt.image.BufferedImage
import java.lang.reflect.Field
import javax.swing.Icon
import javax.swing.JComponent

/**
 * Paints a colored, selected terminal tab like the unselected ones (one filled, tinted shape)
 * and draws its border in the tab's own color, instead of the IDE's frame with a solid block inside.
 * Every other tab, and every tab without a color, is painted by the IDE's own painter.
 *
 * Only the geometry comes from the IDE: we let its painter draw an unselected tab into a recorder
 * and keep the shapes it fills. The last one is the border, which we fill again in the tab color.
 *
 * It also gives a colored tab's close button ("x") a deeper shade of the tab color, so it stands out
 * on the tint. The tab's label, which draws the "x", is painted right after its background, so we
 * swap the label's close icons here, just before that.
 */
internal class ColoredTabPainter(val delegate: JBTabPainter, private val layout: Any) : JBTabPainter by delegate {

    /** (tab color, hovered, light theme) -> "x". The theme is part of the key: it can change while the IDE runs. */
    private val closeIcons = HashMap<Triple<Int, Boolean, Boolean>, Icon>()

    override fun paintTab(
        position: JBTabsPosition, g: Graphics2D, rect: Rectangle, borderThickness: Int,
        tabColor: Color?, active: Boolean, hovered: Boolean,
    ) {
        delegate.paintTab(position, g, rect, borderThickness, tabColor, active, hovered)
        colorCloseButton(rect, tabColor)
    }

    override fun paintSelectedTab(
        position: JBTabsPosition, g: Graphics2D, rect: Rectangle, borderThickness: Int,
        tabColor: Color?, active: Boolean, hovered: Boolean,
    ) {
        colorCloseButton(rect, tabColor)
        if (tabColor == null) {
            delegate.paintSelectedTab(position, g, rect, borderThickness, null, active, hovered)
            return
        }
        val border = try {
            recordFills(g) { delegate.paintTab(position, it, rect, borderThickness, tabColor, active, hovered) }
                .takeIf { it.size >= 2 }?.last()
        } catch (_: Throwable) {
            null
        }
        if (border == null) {
            // The IDE painter does not work the way we expect: keep its normal look.
            delegate.paintSelectedTab(position, g, rect, borderThickness, tabColor, active, hovered)
            return
        }
        delegate.paintTab(position, g, rect, borderThickness, tabColor, active, hovered)
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val opaque = Color(tabColor.rgb and 0xFFFFFF)
            g2.color = if (active) opaque else ColorUtil.withAlpha(opaque, 0.7)
            g2.fill(border)
        } finally {
            g2.dispose()
        }
    }

    /**
     * Gives the "x" of the tab at [rect] a deeper shade of [tabColor], or puts the IDE's own icon
     * back when the tab has no color. Leaves pinned tabs (which show a pin instead) alone.
     */
    private fun colorCloseButton(rect: Rectangle, tabColor: Color?) {
        try {
            val label = (tabsField?.get(layout) as? List<*>)
                ?.firstOrNull { (it as? JComponent)?.bounds == rect } as? JComponent ?: return
            for ((fieldName, hover) in listOf("myRegularCloseIcon" to false, "myActiveCloseIcon" to true)) {
                val layered = field(label.javaClass, fieldName).get(label) as? LayeredIcon ?: continue
                val current = layered.getIcon(0)
                if (tabColor == null) {
                    if (current is ColoredCloseIcon) layered.setIcon(current.original, 0)
                    continue
                }
                val original = (current as? ColoredCloseIcon)?.original ?: current ?: continue
                if (original === AllIcons.Actions.PinTab) continue // pinned tabs show a pin, not an "x"
                val rgb = tabColor.rgb and 0xFFFFFF
                val bright = JBColor.isBright()
                if ((current as? ColoredCloseIcon)?.let { it.rgb == rgb && it.bright == bright } == true) continue
                val colored = closeIcons.getOrPut(Triple(rgb, hover, bright)) {
                    CrossIcon(original.iconWidth, original.iconHeight, closeColor(Color(rgb), hover))
                }
                layered.setIcon(ColoredCloseIcon(colored, original, rgb, bright), 0)
            }
        } catch (_: Throwable) {
            // Internals changed: the "x" keeps the IDE's own look.
        }
    }

    /** A deeper shade of the tab color: darker on light themes, lighter on dark ones. Stronger on hover. */
    private fun closeColor(tabColor: Color, hover: Boolean): Color {
        val amount = if (hover) 0.75 else 0.55
        return ColorUtil.mix(tabColor, if (JBColor.isBright()) Color.BLACK else Color.WHITE, amount)
    }

    private val tabsField: Field? by lazy {
        try { field(layout.javaClass, "tabs") } catch (_: Throwable) { null }
    }

    /**
     * A solid "x" in one color, the size of the IDE's close icon. The IDE's own icon is thin and
     * partly transparent, which stays faint even when recolored.
     */
    private class CrossIcon(private val width: Int, private val height: Int, private val color: Color) : Icon {
        override fun getIconWidth() = width
        override fun getIconHeight() = height

        override fun paintIcon(c: java.awt.Component?, g: java.awt.Graphics, x: Int, y: Int) {
            val g2 = g.create() as Graphics2D
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
                g2.color = color
                g2.stroke = java.awt.BasicStroke(
                    JBUIScale.scale(1.5f), java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND,
                )
                // The cross takes the middle ~45% of the icon, like the IDE's own.
                val arm = minOf(width, height) * 0.225
                val cx = x + width / 2.0
                val cy = y + height / 2.0
                g2.draw(java.awt.geom.Line2D.Double(cx - arm, cy - arm, cx + arm, cy + arm))
                g2.draw(java.awt.geom.Line2D.Double(cx - arm, cy + arm, cx + arm, cy - arm))
            } finally {
                g2.dispose()
            }
        }
    }

    /** Our recolored "x", remembering the IDE's icon so it can be put back. */
    private class ColoredCloseIcon(val icon: Icon, val original: Icon, val rgb: Int, val bright: Boolean) : Icon by icon

    /** Runs [paint] against a graphics that paints nothing and returns the shapes it filled. */
    private fun recordFills(g: Graphics2D, paint: (Graphics2D) -> Unit): List<Shape> {
        val shapes = mutableListOf<Shape>()
        val scratch = BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics()
        scratch.transform = g.transform // same pixel snapping as on screen (HiDPI)
        val recorder = object : Graphics2DDelegate(scratch) {
            override fun fill(s: Shape) {
                shapes += s
            }

            override fun create() = this
            override fun dispose() {}
        }
        try {
            paint(recorder)
        } finally {
            scratch.dispose()
        }
        return shapes
    }

    companion object {
        private val log = Logger.getInstance(ColoredTabPainter::class.java)
        private var loggedProblem = false

        /**
         * Puts a [ColoredTabPainter] in front of the painter of [toolWindow]'s tab strip.
         * The painter is a private field of IDE internals, so this uses reflection and does nothing
         * (but log once) if those internals change. Must be called on the EDT. Safe to call repeatedly.
         */
        fun install(toolWindow: ToolWindow) {
            try {
                val cm = toolWindow.contentManager
                val ui = cm.javaClass.getMethod("getUI").invoke(cm) ?: return
                val layout = field(ui.javaClass, "tabsLayout").get(ui) ?: return
                val painterField = field(layout.javaClass, "tabPainter")
                val current = painterField.get(layout) as? JBTabPainter ?: return
                if (current is ColoredTabPainter) return
                painterField.set(layout, ColoredTabPainter(current, layout))
                toolWindow.component.repaint()
            } catch (t: Throwable) {
                if (!loggedProblem) {
                    loggedProblem = true
                    log.warn("Colored tab borders are unavailable, using the IDE's tab look: $t")
                }
            }
        }

        private fun field(type: Class<*>, name: String): Field {
            var c: Class<*>? = type
            while (c != null) {
                c.declaredFields.firstOrNull { it.name == name }?.let {
                    it.isAccessible = true
                    return it
                }
                c = c.superclass
            }
            throw NoSuchFieldException("${type.name}.$name")
        }
    }
}
