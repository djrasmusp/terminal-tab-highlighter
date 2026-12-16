package com.rasmusp.terminaltabcolor

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.util.xmlb.XmlSerializerUtil
import java.awt.Color

/**
 * Which command gives which tab color, e.g. claude -> orange, opencode -> green.
 * Application-wide, so the rules apply in every project. Stored by the IDE in its own config.
 */
@State(name = "TerminalTabColorRules", storages = [Storage("terminal-tab-color.xml")])
class TerminalTabColorRules : PersistentStateComponent<TerminalTabColorRules.State> {

    class State {
        /** command name (lower case, no path) -> "#RRGGBB" */
        var rules: MutableMap<String, String> = linkedMapOf(
            "opencode" to "#46A758", // green
            "claude" to "#F7811F",   // orange
        )
    }

    private var state = State()

    override fun getState(): State = state

    override fun loadState(state: State) {
        XmlSerializerUtil.copyBean(state, this.state)
    }

    /** Returns the color for the first recognised command in [commandLine], or null. */
    fun colorFor(commandLine: String): Color? {
        for (segment in commandLine.split("&&", "||", ";", "|")) {
            val name = commandName(segment) ?: continue
            val hex = state.rules[name] ?: continue
            TerminalTabColorService.parse(hex)?.let { return it }
        }
        return null
    }

    fun asText(): String = state.rules.entries.joinToString("\n") { "${it.key}=${it.value}" }

    /** Parses "command=#RRGGBB" lines; invalid lines are ignored. */
    fun setFromText(text: String) {
        val parsed = linkedMapOf<String, String>()
        for (line in text.lines()) {
            val key = line.substringBefore('=', "").trim().lowercase()
            val value = line.substringAfter('=', "").trim()
            if (key.isNotEmpty() && TerminalTabColorService.parse(value) != null) parsed[key] = value
        }
        state.rules = parsed
    }

    private fun commandName(segment: String): String? {
        val tokens = segment.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val token = tokens.firstOrNull {
            !ASSIGNMENT.matches(it) && it.lowercase() !in WRAPPERS && !it.startsWith("-")
        } ?: return null
        return token.substringAfterLast('/').substringAfterLast('\\')
            .lowercase().removeSuffix(".exe").removeSuffix(".cmd")
    }

    companion object {
        private val ASSIGNMENT = Regex("[A-Za-z_][A-Za-z0-9_]*=.*")
        private val WRAPPERS = setOf("sudo", "env", "time", "nohup", "exec", "command")

        fun getInstance(): TerminalTabColorRules = service()
    }
}
