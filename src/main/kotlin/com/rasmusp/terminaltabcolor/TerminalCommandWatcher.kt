package com.rasmusp.terminaltabcolor

import com.intellij.openapi.Disposable
import com.intellij.openapi.project.Project
import com.intellij.terminal.frontend.toolwindow.TerminalToolWindowTab
import com.intellij.terminal.frontend.toolwindow.TerminalToolWindowTabsManager
import com.intellij.ui.content.Content
import kotlinx.coroutines.launch
import org.jetbrains.plugins.terminal.view.shellIntegration.TerminalCommandExecutionListener
import org.jetbrains.plugins.terminal.view.shellIntegration.TerminalCommandFinishedEvent
import org.jetbrains.plugins.terminal.view.shellIntegration.TerminalCommandStartedEvent

/**
 * The ONLY file that touches the (experimental, 2025.3+) Reworked Terminal API.
 * Callers wrap every call in try/catch Throwable, so if these classes are missing or changed in
 * your IDE version the manual coloring keeps working and only the automatic coloring is off.
 */
internal object TerminalCommandWatcher {

    fun tabFor(content: Content): TerminalToolWindowTab? = content.getUserData(TerminalToolWindowTab.KEY)

    /** Must be called on the EDT. */
    fun openTabs(project: Project): List<TerminalToolWindowTab> =
        TerminalToolWindowTabsManager.getInstance(project).tabs

    /**
     * Calls [onStart] with the command text when a command starts in the tab, and [onFinish] when it ends.
     * Needs shell integration, which only exists for Bash, Zsh and PowerShell.
     * The callbacks may arrive on any thread.
     */
    fun watch(tab: TerminalToolWindowTab, parent: Disposable, onStart: (String?) -> Unit, onFinish: () -> Unit) {
        val view = tab.view
        view.coroutineScope.launch {
            val integration = view.shellIntegrationDeferred.await()
            integration.addCommandExecutionListener(parent, object : TerminalCommandExecutionListener {
                override fun commandStarted(event: TerminalCommandStartedEvent) {
                    onStart(event.commandBlock.executedCommand)
                }

                override fun commandFinished(event: TerminalCommandFinishedEvent) {
                    onFinish()
                }
            })
        }
    }
}
