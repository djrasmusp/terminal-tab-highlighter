package com.rasmusp.terminaltabcolor

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.Messages
import com.intellij.ui.ColorChooserService
import com.intellij.ui.ColoredTableCellRenderer
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.ToolbarDecorator
import com.intellij.ui.table.TableView
import com.intellij.util.ui.ColorIcon
import com.intellij.util.ui.ColumnInfo
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.ListTableModel
import java.awt.BorderLayout
import java.awt.Color
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.table.TableCellRenderer

/** Settings | Tools | Terminal Tab Color: which command gives which tab color. */
class TerminalTabColorConfigurable : Configurable {

    private class Rule(var command: String, var color: Color)

    private val commandColumn = object : ColumnInfo<Rule, String>("Command") {
        override fun valueOf(item: Rule) = item.command
        override fun isCellEditable(item: Rule) = true
        override fun setValue(item: Rule, value: String?) {
            item.command = value.orEmpty().trim().lowercase()
        }
    }

    private val colorColumn = object : ColumnInfo<Rule, Color>("Color") {
        override fun valueOf(item: Rule) = item.color
        override fun getRenderer(item: Rule): TableCellRenderer = object : ColoredTableCellRenderer() {
            override fun customizeCellRenderer(
                table: JTable, value: Any?, selected: Boolean, hasFocus: Boolean, row: Int, column: Int,
            ) {
                val color = value as? Color ?: return
                icon = ColorIcon(14, color)
                append(TerminalTabColorService.format(color))
                append("   double-click to change", SimpleTextAttributes.GRAYED_ATTRIBUTES)
            }
        }
    }

    private val model = ListTableModel<Rule>(commandColumn, colorColumn)
    private var panel: JPanel? = null

    override fun getDisplayName() = "Terminal Tab Color"

    override fun createComponent(): JComponent {
        val table = TableView(model).apply {
            setShowGrid(false)
            addMouseListener(object : MouseAdapter() {
                override fun mouseClicked(e: MouseEvent) {
                    if (e.clickCount != 2) return
                    val row = rowAtPoint(e.point)
                    if (row < 0 || convertColumnIndexToModel(columnAtPoint(e.point)) != 1) return
                    pickColor(this@apply, this@TerminalTabColorConfigurable.model.getItem(convertRowIndexToModel(row)))
                }
            })
        }
        val decorated = ToolbarDecorator.createDecorator(table)
            .setAddAction {
                val command = Messages.showInputDialog(
                    table, "Command name, for example  claude", "Add Command Color", null,
                )?.trim()?.lowercase()
                if (!command.isNullOrEmpty()) {
                    val rule = Rule(command, Color(0x3B, 0x82, 0xF6))
                    model.addRow(rule)
                    pickColor(table, rule)
                }
            }
            .createPanel()

        return JPanel(BorderLayout(0, JBUI.scale(8))).apply {
            add(
                JLabel(
                    "<html>A terminal tab takes this color while the command runs in it. " +
                        "A color you set on a tab by hand (right-click the tab) takes priority, " +
                        "for that tab until you close it.</html>",
                ),
                BorderLayout.NORTH,
            )
            add(decorated, BorderLayout.CENTER)
            panel = this
            reset()
        }
    }

    private fun pickColor(table: TableView<Rule>, rule: Rule) {
        val picked = ColorChooserService.getInstance().showDialog(
            table, "Color for ${rule.command}", rule.color, false, emptyList(), false,
        ) ?: return
        rule.color = picked
        model.fireTableDataChanged()
    }

    private fun currentRules(): Map<String, String> = model.items
        .filter { it.command.isNotBlank() }
        .associate { it.command to TerminalTabColorService.format(it.color) }

    override fun isModified() = currentRules() != TerminalTabColorRules.getInstance().rules

    override fun apply() {
        TerminalTabColorRules.getInstance().rules = currentRules()
    }

    override fun reset() {
        model.items = TerminalTabColorRules.getInstance().rules.mapNotNull { (command, hex) ->
            TerminalTabColorService.parse(hex)?.let { Rule(command, it) }
        }
    }

    override fun disposeUIResources() {
        panel = null
    }
}
