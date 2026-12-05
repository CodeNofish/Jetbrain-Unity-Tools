# Unity Tools

Unity-specific utilities for JetBrains IDEs, available from the **Unity Tools** group in the Project View context menu (Chinese UI: **Unity工具包**).

[![JetBrains Marketplace](https://img.shields.io/badge/JetBrains%20Marketplace-Unity%20Tools-blue)](https://plugins.jetbrains.com/plugin/36637-unity-tools)
[![Build](https://github.com/CodeNofish/Jetbrain-Unity-Tools/actions/workflows/build.yml/badge.svg)](https://github.com/CodeNofish/Jetbrain-Unity-Tools/actions/workflows/build.yml)

## Features

### Remove Meta File

Deletes the `.meta` file that belongs to the selected file, or recursively deletes every `.meta` file under the selected folder. A confirmation dialog lists the affected files before anything is removed.

### Count Lines (cloc)

Counts code, comment and blank lines for the selected files or folders. The result window provides:

- a summary of files, total lines, code, comments and blanks;
- four interactive views: stacked bars, grouped bars, columns and a donut pie chart, all with bundled SVG language icons;
- a metric selector (total lines, code, comments, blanks), chart entrance/hover/selection animations and a detail panel that stays in sync across views;
- a per-file table;
- a **Copy Summary** action.

The counting core is a Kotlin port of the gocloc algorithm and understands 200+ languages, including nested block comments, shebangs, BOM markers and ambiguous file extensions.

### Open with Typora

Opens the selected file or folder in Typora. The executable path can be configured in the settings; on Windows it can also be detected automatically.

### UnityDataTools

Integrates the [UnityDataTools](https://github.com/Unity-Technologies/UnityDataTools) command-line tool:

| Action | Description |
|--------|-------------|
| **Analyze...** | Analyze Unity build files into a SQLite database |
| **Dump SerializedFile** | Dump a SerializedFile as human-readable text |
| **Archive Info** | Show summary information for a Unity Archive |
| **List Archive Contents** | List the entries of a Unity Archive |
| **Inspect SerializedFile...** | Inspect header, metadata, objects or external references |
| **Find References...** | Trace reference chains in an analysis database |

On first use the latest UnityDataTools release is downloaded from GitHub, verified against the release's SHA-256 checksums, and extracted into the install directory. The download can be disabled or triggered manually in the settings.

Supported platforms: Windows x64, macOS arm64 and Linux x64. If automatic download is disabled, point the install directory to an existing UnityDataTool installation or make `UnityDataTool` available on `PATH`.

### Localization

The UI is available in English and Simplified Chinese. English is the default; **Follow IDE language** uses the IDE locale when a translation exists and falls back to English otherwise.

## Requirements

- IntelliJ Platform 2026.2 (build 262) or newer.
- JDK 21 for building from source.

## Installation

### JetBrains Marketplace

Open **Settings / Preferences > Plugins > Marketplace**, search for **Unity Tools** and install it.

### From a release archive

Download `unity-tools-<version>.zip` from the [releases page](https://github.com/CodeNofish/Jetbrain-Unity-Tools/releases), then use **Settings / Preferences > Plugins > Gear icon > Install Plugin from Disk...**.

## Usage

Right-click a file or folder in the Project View and open **Unity Tools** (Chinese UI: **Unity工具包**). The group is registered directly on the context menu, at the same level as built-in groups such as Tools:

```text
Unity Tools
├── Remove Meta File
├── Count Lines (cloc)
├── Open with Typora
└── UnityDataTools
    ├── Analyze...
    ├── Dump SerializedFile
    ├── Archive Info
    ├── List Archive Contents
    ├── Inspect SerializedFile...
    └── Find References...
```

## Settings

Open **Settings / Preferences > Tools > Unity Tools**.

The parent page holds common settings:

| Setting | Description |
|---------|-------------|
| Detect paths on IDE startup | Fill empty Typora and UnityDataTools paths from the system at startup |
| Language | English, Simplified Chinese, or Follow IDE language |

Feature-specific settings are listed as child pages under **Unity Tools**:

| Child page | Settings |
|------------|----------|
| Count Lines (cloc) | Enable the action, default chart metric, chart animations |
| Remove Meta File | Enable the action |
| Open with Typora | Executable path, browse, detect from Windows |
| UnityDataTools | Automatic download, install directory, download/update, open folder |

Startup detection is implemented as a shared detector abstraction and only fills values that are currently empty.

Default UnityDataTools install directories:

- Windows: `%LOCALAPPDATA%\Programs\UnityDataTool`
- Linux/macOS: `~/.local/share/UnityDataTool`

## Building from source

```bash
./gradlew build          # Build and run checks
./gradlew test           # Run unit tests
./gradlew runIde         # Launch a sandbox IDE with the plugin
./gradlew buildPlugin    # Create the distributable ZIP
./gradlew verifyPlugin   # Run the IntelliJ Plugin Verifier
```

The target IDE is configured in `gradle.properties`:

```properties
platformType = IC
platformVersion = 2026.2.5.1
```

Any `IntelliJPlatformType` product code can be used, for example:

```bash
./gradlew runIde -PplatformType=RD -PplatformVersion=2026.3.0.2
```

## Releasing

Publishing is automated by the `Release` GitHub Actions workflow when a GitHub Release is published:

1. Update `version` in `gradle.properties` and update `CHANGELOG.md`.
2. Create and publish a GitHub Release with the same version tag.
3. The workflow builds the plugin, signs it, publishes it to JetBrains Marketplace, and uploads the ZIP to the release.

Required repository secrets:

| Secret | Purpose |
|--------|---------|
| `JETBRAINS_MARKETPLACE_TOKEN` (or `PUBLISH_TOKEN`) | JetBrains Marketplace token used for publishing |
| `CERTIFICATE_CHAIN` | Base64-encoded plugin signing certificate chain |
| `PRIVATE_KEY` | Base64-encoded plugin signing private key |
| `PRIVATE_KEY_PASSWORD` | Password for the private key |

Signing is mandatory for publishing to JetBrains Marketplace.

## Project structure

```text
src/main/kotlin/cool/nofish/unitytools/
├── actions/          Remove Meta File, Count Lines, Open with Typora actions
├── cloc/             Line counting core and language definitions
├── settings/         Settings state, settings UI and Typora locator
├── ui/               Statistics result window
│   └── charts/       Reusable animated chart components
└── unitydatatool/    UnityDataTools integration, downloads and dialogs

src/main/resources/
├── META-INF/plugin.xml
├── icons/languages/  SVG icons used by the statistics window
└── messages/         English and Chinese message bundles
```

## License

[MIT](LICENSE)
