# Changelog

All notable changes to Terminal Tab Color. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the section for the version being
built becomes the plugin's "What's New" on the JetBrains Marketplace.

## [Unreleased]

## [1.1.1] - 2026-12-23

### Changed

- Uses current IntelliJ Platform APIs in place of ones that are deprecated or scheduled for removal, so the plugin keeps working in future IDE versions.

## [1.1.0] - 2026-12-23

### Added

- Command colors are edited under **Settings | Tools | Terminal Tab Color**, with a color picker for each command.
- New tab style, **Colored dot**: shows the color as a small dot before the tab name instead of coloring the whole tab.
- **Color Terminal Tab** in a terminal tab's right-click menu, with its own icon.

### Changed

- A colored selected tab has the same soft tint and shape as the other tabs, with a border in its own color, so its text is easy to read.
- A colored tab's close button is drawn in a deeper shade of the tab color, so it is easier to see.
- A color picked by hand wins over the command color. It belongs to that tab only and is not stored, so new tabs and windows start from the command colors.

### Removed

- The **Tools** menu entries. Use the tab's right-click menu and the settings page instead.

## [1.0.0] - 2026-12-16

### Added

- Set a terminal tab's color by hand: eight preset colors, a color picker, or clear.
- Automatic tab colors while a known command runs, e.g. `claude` turns the tab orange and `opencode` green.

[Unreleased]: https://github.com/djrasmusp/terminal-tab-highlighter/compare/v1.1.1...HEAD
[1.1.1]: https://github.com/djrasmusp/terminal-tab-highlighter/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/djrasmusp/terminal-tab-highlighter/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/djrasmusp/terminal-tab-highlighter/commits/v1.0.0
