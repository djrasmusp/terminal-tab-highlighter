# Terminal Tab Color

![Build](https://github.com/djrasmusp/terminal-tab-highlighter/workflows/Build/badge.svg)
[![Version](https://img.shields.io/jetbrains/plugin/v/37428-terminal-tab-color.svg)](https://plugins.jetbrains.com/plugin/37428-terminal-tab-color)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/37428-terminal-tab-color.svg)](https://plugins.jetbrains.com/plugin/37428-terminal-tab-color)

A JetBrains IDE plugin that colors terminal tabs, so you can tell them apart at a glance.

- **Pick a color by hand:** right-click a terminal tab and choose **Set Terminal Tab Color…**. Pick one of
  eight preset colors, **Custom…** for a color picker, or **Clear color**.
- **Color by command:** a tab changes color automatically while a known command runs in it.
  By default `claude` turns the tab orange and `opencode` turns it green. When the command
  ends, the tab goes back to its manual color, or to none.

Works in IntelliJ IDEA, WebStorm, PhpStorm, Rider and the other JetBrains IDEs, version 2026.2 and later.

## Usage

### Manual colors

Right-click a terminal tab → **Set Terminal Tab Color…**. The action is also under
**Tools → Set Terminal Tab Color…** and in **Find Action**, where it applies to the selected tab.

Manual colors are saved per project by the IDE itself (in `.idea/workspace.xml`), so they survive
a restart. A color belongs to the tab's name: rename the tab and the color follows it. Two tabs with
the same name share a color.

### Automatic colors

**Tools → Edit Terminal Tab Color Rules…** opens the rules, one per line:

```
claude=#F7811F
opencode=#46A758
```

The rules apply in every project. A command is matched on its first word, also after `&&`, `||`,
`;` and `|`. `sudo`, `env`, `time`, `nohup`, `exec`, `command` and variable assignments such as
`FOO=1` are skipped, so `FOO=1 sudo claude` still matches `claude`.

Automatic colors rely on the terminal's shell integration, which exists for **Bash, Zsh and
PowerShell**. In other shells only manual colors work. The plugin uses the terminal's command API,
which JetBrains marks as experimental. If a future IDE version changes it, automatic coloring
turns off and manual colors keep working.

## Building

Requires a JDK 17 or newer to run Gradle. Gradle downloads Java 25 and the IntelliJ Platform
itself.

```sh
./gradlew buildPlugin
```

The plugin zip ends up in `build/distributions/`. Install it with
**Settings → Plugins → ⚙ → Install Plugin from Disk…**.

To compile against an IDE you have installed instead of downloading one:

```sh
./gradlew buildPlugin -PlocalIde=/Applications/WebStorm.app
```

The platform version is set by `platformVersion` in `gradle.properties`.

## Troubleshooting

The plugin writes to the IDE log (**Help → Show Log in Finder/Explorer**). Search `idea.log` for
`TerminalTabColor` to see which menu it hooked into and which commands it detected.

## License

[MIT](LICENSE)
