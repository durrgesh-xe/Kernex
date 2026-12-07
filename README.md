# Aixen

**Aixen** (`god.kaixen`) is an independent, redesigned Android mobile AI workspace and terminal IDE built as a modified version of **[AntiGem](https://github.com/antigem/antigem)** by **Santosh Kurmi**.

## Features

All core capabilities from AntiGem are preserved:
- **Five AI Coding Agents**: Antigravity, Claude Code, OpenCode, Codex, and DeepSeek Harness (`dsh`)
- **Go IDE Bridge (`agy_ide_bridge`)**: Full local/remote agent bridge, file & terminal multiplexing, and checkpoints
- **Native Linux Terminal & Editor**: Termux-compatible package relocation (`god.kaixen` / `god.kaixdv`, 10-character package ID), Sora code editor, Git/GitHub integration
- **Browser, MCP, Plugins, Skills & Mini Apps**: Built-in WebView browser with CDP/MCP automation, extensions, and local mini apps
- **Jarvis Voice Assistant, Teams, Automation, Network Interceptor & Private Space**

### Aixen Design System
- **Liquid Glass UI**: Unified translucent glass panels, specular highlights, animated backdrops, press-bounce physics, custom sliders and switches, and haptic feedback
- **Settings Dashboard**: Horizontally scrollable pill-tab dashboard covering every settings section and sub-page, with unified settings search
- **Solar Linear Icons**: Tintable 24dp vector icon system across all screens
- **Typography**: `ViauraDevanagari-Bold` UI font (English & Devanagari) with automatic system font fallback, "Use System Font" toggle, and monospace terminal/code rendering

## Building

Aixen vendors `termux-am` directly in the repository, so a fresh clone builds with no extra submodule setup:

```bash
# Universal ARM debug compile check
./gradlew :app:compileDebugKotlin

# Build Universal ARM APK (arm64-v8a + armeabi-v7a)
./gradlew :app:assembleRelease -Pabi=arm64 -Pnetcap=bundle

# Build ARM64-only APK (arm64-v8a)
./gradlew :app:assembleRelease -Pabi=arm64 -Parm64Only=true -Pnetcap=bundle
```

GitHub Actions (`.github/workflows/build.yml`) builds both APKs on every push using deterministic signing (`.github/signing/debug.keystore.b64` fallback or `RELEASE_KEYSTORE_B64` / `STORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD` secrets) and publishes a GitHub Release when pushing a `v*` tag (e.g., `v1.0.0` → `Aixen-1.0.0.apk` and `Aixen-1.0.0-arm64.apk`).

## Credits & License

- **Upstream Project**: Aixen is a modified version of **AntiGem** created by **Santosh Kurmi**, licensed under the **GNU General Public License v3.0 (GPLv3)**. See [LICENSE](LICENSE) for full license terms.
- **Icons**: Uses icons from the **Solar Icons (Linear)** set by 480 Design (CC BY 4.0), converted to tintable Android vector drawables.
