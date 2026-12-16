package com.rasmusp.terminaltabcolor

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.DataKey
import com.intellij.openapi.actionSystem.PlatformDataKeys
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.ColorChooserService
import com.intellij.ui.ColoredListCellRenderer
import com.intellij.util.ui.ColorIcon
import com.intellij.ui.content.Content
import java.awt.Color
import javax.swing.JList

class SetTerminalTabColorAction : DumbAwareAction() {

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

    override fun getActionUpdateThread() = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        // The action sits in the shared tool window tab menu, so only show it there for Terminal tabs.
        val inOtherToolWindowMenu = e.isFromContextMenu &&
            e.getData(PlatformDataKeys.TOOL_WINDOW)?.id != TERMINAL_TOOL_WINDOW_ID
        e.presentation.isEnabledAndVisible = e.project != null && !inOtherToolWindowMenu
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow(TERMINAL_TOOL_WINDOW_ID) ?: return
        val service = project.service<TerminalTabColorService>()
        service.attach(toolWindow)

        // When invoked from a tab's right-click menu the platform puts the clicked tab under the
        // data id "Content"; from the Tools menu / Find Action we fall back to the selected tab.
        val content = e.getData(CONTENT_KEY)
            ?: toolWindow.contentManager.selectedContent
            ?: return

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

    private companion object {
        /** The platform puts the clicked tab under this id in a tool window tab's context menu. */
        val CONTENT_KEY = DataKey.create<Content>("Content")
    }
}
