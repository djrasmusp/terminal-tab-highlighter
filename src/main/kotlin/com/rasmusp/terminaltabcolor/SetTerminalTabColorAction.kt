package com.rasmusp.terminaltabcolor

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowContextMenuActionBase
import com.intellij.ui.ColorChooserService
import com.intellij.ui.ColoredListCellRenderer
import com.intellij.util.ui.ColorIcon
import com.intellij.ui.content.Content
import java.awt.Color
import javax.swing.JList

class SetTerminalTabColorAction : ToolWindowContextMenuActionBase() {

    private class Choice(val title: String, val color: Color?, val custom: Boolean = false)

    private val choices = listOf(
        Choice("Red", Color(0xE5, 0x48, 0x4D)),
        Choice("Orange", Color(0xF7, 0x81, 0x1F)),
        Choice("Yellow", Color(0xE8, 0xB9, 0x31)),
        Choice("Green", Color(0x46, 0xA7, 0x58)),
        Choice("Cyan", Color(0x2B, 0xB5, 0xC4)),
        Choice("Blue", Color(0x3B, 0x82, 0xF6)),
        Choice("Purple", Color(0x8E, 0x5B, 0xD9)),
        Choice("Pink", Color(0xE0, 0x5B, 0xA5)),
        Choice("Custom…", null, custom = true),
        Choice("Clear color", null),
    )

    override fun update(e: AnActionEvent, toolWindow: ToolWindow, content: Content?) {
        // The tab menu is shared by all tool windows, so only show the action for Terminal tabs.
        e.presentation.isEnabledAndVisible =
            e.project != null && content != null && toolWindow.id == TERMINAL_TOOL_WINDOW_ID
    }

    /** [content] is the right-clicked tab, or the selected tab when run from Find Action. */
    override fun actionPerformed(e: AnActionEvent, toolWindow: ToolWindow, content: Content?) {
        val project = e.project ?: return
        if (content == null) return
        val service = project.service<TerminalTabColorService>()
        service.attach(toolWindow)

        val popup = JBPopupFactory.getInstance()
            .createPopupChooserBuilder(choices)
            .setTitle("Terminal tab color")
            .setRenderer(object : ColoredListCellRenderer<Choice>() {
                override fun customizeCellRenderer(
                    list: JList<out Choice>, value: Choice, index: Int, selected: Boolean, hasFocus: Boolean,
                ) {
                    append(value.title)
                    icon = value.color?.let { ColorIcon(14, it) }
                }
            })
            .setItemChosenCallback { choice ->
                when {
                    choice.custom -> {
                        val initial = service.colorOf(content) ?: Color(0x3B, 0x82, 0xF6)
                        val picked = ColorChooserService.getInstance().showDialog(
                            project, toolWindow.component, "Terminal tab color", initial, false, emptyList(), false,
                        )
                        if (picked != null) service.setColor(content, picked)
                    }
                    else -> service.setColor(content, choice.color)
                }
            }
            .createPopup()
        popup.showInBestPositionFor(e.dataContext)
    }
}
