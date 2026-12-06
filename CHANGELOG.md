<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# Unity-tools Changelog

## Unreleased

## 1.0.5 - 2026-12-06

### Added

- Segment-level hover in all cloc chart views: hovering a code, comment or blank segment highlights it and updates the detail panel and tooltip.

### Fixed

- Rider no longer shows the Unity Tools group twice in the Solution Explorer context menu; the duplicate entry under Tools is removed.

## 1.0.4 - 2026-12-06

### Added

- Rider Solution and File System context menu support through `SolutionExplorerPopupMenu`.

### Fixed

- The Unity Tools menu title no longer shows the raw resource key in Rider and follows the configured language.
- Settings pages now align their content to the top instead of centering it vertically.
- Rider menu group no longer invokes the override-only `ActionGroup.getChildren` API.

## 1.0.3 - 2026-12-05

### Added

- Multiple interactive chart views in the cloc result window: stacked bars, grouped bars, columns and a donut pie chart, with metric selection, entrance/hover/selection animations and a synchronized detail panel.
- Reusable chart components under `ui/charts`.
- Feature settings split into child pages under Unity Tools; common settings remain on the parent page.
- Shared startup path detection for Typora and UnityDataTools, plus cloc default metric and animation settings.
- Chinese-named PowerShell scripts in `scripts/` for launching the sandbox IDE, running tests, building/verifying the plugin and cleaning the build.

### Fixed

- Renamed the Project View context menu group to "Unity Tools" / "Unity工具包" and registered it directly at the root level, next to built-in groups such as Tools.
- English localization no longer falls back to the system locale.
- Context actions now read virtual files on a background update thread, fixing EDT data-access assertions in the Project View popup.
- Chart labels and axis ticks are no longer truncated, layouts expand to fit their content, and all charts support wheel zoom with double-click reset.

## 1.0.2 - 2026-12-05

### Fixed

- Removed deprecated `DynamicBundle` constructor usage to stay compatible with future IDE releases.

## 1.0.1 - 2026-12-05

### Added

- Count Lines (cloc) context action with chart UI and bundled language SVG icons.
- Kotlin port of the gocloc counting core with unit tests.
- UnityDataTools context submenu with checksum-verified auto-download and configurable install directory.
- Open with Typora action with configurable executable path and Windows auto-detection.
- English/Chinese localization with IDE-language mode.
