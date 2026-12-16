package com.rasmusp.terminaltabcolor

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.ui.Messages

class EditTerminalTabColorRulesAction : DumbAwareAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val rules = TerminalTabColorRules.getInstance()
        val text = Messages.showMultilineInputDialog(
            e.project,
            "One rule per line:  command=#RRGGBB   (for example  claude=#F7811F)",
            "Terminal tab color rules",
            rules.asText(),
            null,
            null,
        ) ?: return
        rules.setFromText(text)
    }
}
