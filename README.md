# Terminal Tab Color

![Build](https://github.com/djrasmusp/terminal-tab-highlighter/workflows/Build/badge.svg)
[![Version](https://img.shields.io/jetbrains/plugin/v/37428-terminal-tab-color.svg)](https://plugins.jetbrains.com/plugin/37428-terminal-tab-color)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/37428-terminal-tab-color.svg)](https://plugins.jetbrains.com/plugin/37428-terminal-tab-color)

![Terminal tabs with colored backgrounds and with colored dots](docs/promo.png)

A JetBrains IDE plugin that colors terminal tabs, so you can tell them apart at a glance.

- **Pick a color by hand:** right-click a terminal tab and choose **Color Terminal Tab**. Pick one of
  eight preset colors, **Custom…** for a color picker, or **Clear color**.
- **Color by command:** a tab changes color automatically while a known command runs in it.
  By default `claude` turns the tab orange and `opencode` turns it green. When the command
  ends, the tab loses the color again. A color picked by hand wins over the command color.

Works in IntelliJ IDEA, WebStorm, PhpStorm, Rider and the other JetBrains IDEs, version 2026.2 and later.

## Usage

### Manual colors

Right-click a terminal tab → **Color Terminal Tab**. It is also in **Find Action** while the
terminal has focus, where it applies to the selected tab.

A color picked by hand wins over the command color, also while that command runs. It belongs to
that one tab until you close it, and is not saved: new tabs, new windows and a restarted IDE start
from the command colors. **Clear color** hands the tab back to the command colors.

### Automatic colors

Edit the commands and their colors under **Settings → Tools → Terminal Tab Color**. Use **+** and
**−** to add or remove a command, and double-click a color to change it. By default:

| Command    | Color     |
|------------|-----------|
| `claude`   | `#F7811F` |
| `opencode` | `#46A758` |

**Show the color as** at the top of that page picks the look: a colored tab, or a small colored
dot before the tab name.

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

## Releasing

Changes are collected in [CHANGELOG.md](CHANGELOG.md) under **Unreleased**. The section for the
version being built becomes the plugin's "What's New" on the JetBrains Marketplace.

1. Set `pluginVersion` in `gradle.properties` to the new version.
2. Run `./gradlew patchChangelog`. It turns **Unreleased** into a dated section for that version.
3. Commit, merge to `main`, then tag the merge with `v` and the version (for example `v1.1.0`)
   and push the tag. The Release workflow publishes to the Marketplace and creates a GitHub
   release. It stops if the tag does not match `pluginVersion` or `CHANGELOG.md` has no section
   for the version.

## Troubleshooting

The plugin writes to the IDE log (**Help → Show Log in Finder/Explorer**). Search `idea.log` for
`TerminalTabColor` to see which commands it detected, and whether colored tab borders are
unavailable in your IDE version.

## License

[MIT](LICENSE)
