package com.rasmusp.terminaltabcolor

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.ex.ToolWindowManagerListener
import com.intellij.ui.ColorUtil
import com.intellij.ui.content.Content
import com.intellij.ui.content.ContentManager
import com.intellij.ui.content.ContentManagerEvent
import com.intellij.ui.content.ContentManagerListener
import com.intellij.util.concurrency.AppExecutorUtil
import java.awt.Color
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.TimeUnit

const val TERMINAL_TOOL_WINDOW_ID = "Terminal"

/**
 * Paints a color onto terminal tabs. Two sources of color:
 *  - manual: picked by the user from the tab's right-click menu. Wins over the automatic color.
 *    Belongs to that one tab and lasts until the tab is closed; nothing is stored, so new tabs and
 *    new windows always start from the command rules.
 *  - automatic: a command from [TerminalTabColorRules] is running in the tab (e.g. claude -> orange).
 *    It lasts until the command ends.
 */
class TerminalTabColorService(private val project: Project) : Disposable {

    private val log = Logger.getInstance(TerminalTabColorService::class.java)

    // All of the below is touched on the EDT only.
    private val tracked: MutableSet<Content> = Collections.newSetFromMap(WeakHashMap())
    private val manualColors = WeakHashMap<Content, Color>()
    private val autoColors = WeakHashMap<Content, Color>()
    private val watchers = WeakHashMap<Content, Disposable>()
    private var attachedTo: ContentManager? = null
    private var loggedApiProblem = false

    override fun dispose() {}

    /** Called once per project after startup. */
    fun start() {
        project.messageBus.connect(this).subscribe(ToolWindowManagerListener.TOPIC, object : ToolWindowManagerListener {
            override fun toolWindowShown(toolWindow: ToolWindow) {
                if (toolWindow.id == TERMINAL_TOOL_WINDOW_ID) attach(toolWindow)
            }
        })
        ApplicationManager.getApplication().invokeLater {
            if (project.isDisposed) return@invokeLater
            val tw = ToolWindowManager.getInstance(project).getToolWindow(TERMINAL_TOOL_WINDOW_ID)
            // Only touch the content manager if the window is already open, so we never force
            // the terminal to spawn a shell at startup.
            if (tw != null && tw.isVisible) attach(tw)
        }
    }

    /** Hooks the terminal tool window's tabs. Safe to call repeatedly. */
    fun attach(toolWindow: ToolWindow) {
        ApplicationManager.getApplication().invokeLater {
            if (project.isDisposed) return@invokeLater
            val cm = toolWindow.contentManager
            if (attachedTo !== cm) {
                attachedTo = cm
                val listener = object : ContentManagerListener {
                    override fun contentAdded(event: ContentManagerEvent) {
                        track(event.content)
                    }

                    override fun contentRemoved(event: ContentManagerEvent) {
                        watchers.remove(event.content)?.let { Disposer.dispose(it) }
                        autoColors.remove(event.content)
                        manualColors.remove(event.content)
                    }

                    override fun selectionChanged(event: ContentManagerEvent) {
                        // Restored tabs only get their terminal view once first selected.
                        hookCommands(event.content, 0)
                    }
                }
                cm.addContentManagerListener(listener)
                Disposer.register(this) { cm.removeContentManagerListener(listener) }
            }
            cm.contents.forEach(::track)
        }
    }

    /** The color the tab shows right now, if any. */
    fun colorOf(content: Content): Color? = manualColors[content] ?: autoColors[content]

    /** Sets (or clears, with null) the manual color of a tab, for as long as the tab is open. */
    fun setColor(content: Content, color: Color?) {
        if (color == null) manualColors.remove(content) else manualColors[content] = color
        refresh(content)
    }

    private fun track(content: Content) {
        if (tracked.add(content)) refresh(content)
        hookCommands(content, 0)
    }

    /**
     * Starts listening for commands in this tab. The terminal's own tab object may not be attached
     * to the Content yet when the tab is added, so we retry a few times.
     */
    private fun hookCommands(content: Content, attempt: Int) {
        if (watchers.containsKey(content) || project.isDisposed) return
        try {
            val tab = TerminalCommandWatcher.tabFor(content)
            if (tab == null) {
                if (attempt < 20) {
                    AppExecutorUtil.getAppScheduledExecutorService().schedule(Runnable {
                        ApplicationManager.getApplication().invokeLater { hookCommands(content, attempt + 1) }
                    }, 250, TimeUnit.MILLISECONDS)
                }
                return
            }
            val watcherDisposable = Disposer.newDisposable(this, "TerminalTabColorWatcher")
            watchers[content] = watcherDisposable
            TerminalCommandWatcher.watch(
                tab, watcherDisposable,
                onStart = { command -> onCommandStarted(content, command) },
                onFinish = { onCommandFinished(content) },
            )
        } catch (t: Throwable) {
            // Most likely the experimental terminal API is missing or changed in this IDE version.
            if (!loggedApiProblem) {
                loggedApiProblem = true
                log.warn("Automatic coloring by command is unavailable: ${t.javaClass.simpleName}: ${t.message}")
            }
        }
    }

    private fun onCommandStarted(content: Content, command: String?) {
        val color = command?.let { TerminalTabColorRules.getInstance().colorFor(it) }
        log.info("Command started in '${content.displayName}': '$command' -> ${color?.let(::format) ?: "no rule"}")
        ApplicationManager.getApplication().invokeLater {
            if (color != null) autoColors[content] = color else autoColors.remove(content)
            refresh(content)
        }
    }

    private fun onCommandFinished(content: Content) {
        ApplicationManager.getApplication().invokeLater {
            if (autoColors.remove(content) != null) refresh(content)
        }
    }

    /**
     * Paints the effective color: the manual one, otherwise the automatic one.
     * The IDE tints unselected tabs with the color at 40% opacity but fills the selected tab with the
     * color as given, which makes dark text hard to read. Passing the color at 40% opacity already
     * makes the selected tab look like the others (unselected tabs replace the opacity anyway).
     */
    private fun refresh(content: Content) {
        content.tabColor = colorOf(content)?.let { ColorUtil.withAlpha(it, TINT_ALPHA) }
    }

    companion object {
        private const val TINT_ALPHA = 0.4

        fun format(c: Color): String = "#%06X".format(c.rgb and 0xFFFFFF)
        fun parse(hex: String): Color? = try { Color.decode(hex) } catch (_: NumberFormatException) { null }
    }
}
