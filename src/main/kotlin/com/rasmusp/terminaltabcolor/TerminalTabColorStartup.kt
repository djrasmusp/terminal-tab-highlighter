package com.rasmusp.terminaltabcolor

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import java.util.concurrent.atomic.AtomicBoolean

class TerminalTabColorStartup : ProjectActivity {
    override suspend fun execute(project: Project) {
        project.service<TerminalTabColorService>().start()
        TerminalMenuHook.installOnce()
    }
}

/**
 * I could not verify the id of the terminal tab's right-click menu group, so instead of guessing it
 * we look for the group that contains the built-in "Rename ..." terminal action and add ours next to it.
 * The result is written to idea.log (search for "TerminalTabColor"). If nothing is found the action
 * is still available under Tools and in Find Action.
 */
object TerminalMenuHook {
    private const val ACTION_ID = "TerminalTabColor.SetColor"
    private val log = Logger.getInstance("TerminalTabColor")
    private val done = AtomicBoolean(false)

    fun installOnce() {
        if (!done.compareAndSet(false, true)) return
        try {
            val am = ActionManager.getInstance()
            val ours = am.getAction(ACTION_ID) ?: return
            val ids = am.getActionIdList("")
            val renameActions = ids
                .filter { it.contains("Terminal", ignoreCase = true) && it.contains("Rename", ignoreCase = true) }
                .mapNotNull { am.getActionOrStub(it) }
            log.info("Terminal rename actions found: ${renameActions.size}")

            var attached = 0
            for (id in ids) {
                val group = am.getActionOrStub(id) as? DefaultActionGroup ?: continue
                val children = group.childActionsOrStubs
                if (children.none { c -> renameActions.any { it === c } }) continue
                if (children.any { it === ours }) continue
                group.add(ours)
                attached++
                log.info("Added '$ACTION_ID' to group '$id'")
            }
            if (attached == 0) log.info("No terminal tab menu group found; use Tools | Set Terminal Tab Color…")
        } catch (t: Throwable) {
            log.warn("Could not hook terminal tab menu", t)
        }
    }
}
