# AgentTerm

Lightweight ARM64 Android terminal built with Kotlin + Jetpack Compose on top of `terminal-emulator` and `terminal-view`, tuned for running native Bionic AI coding agents (`opencode`, `claude`, `agy`) without `proot` overhead.

## Key Capabilities

- **Native Bionic Execution (`targetSdk = 28`):** Runs ARM64 native Node.js, Git, ripgrep, and AI agent CLIs directly in `$PREFIX/bin` and `$HOME/.local/bin` without Android W^X `execve()` blocks or Linux container overhead.
- **Side-by-Side Package (`com.aiterm`):** Installs alongside existing Termux apps via deterministic bootstrap patching (`scripts/patch_bootstrap.py`, stripping `share/doc`, `share/man`, and `share/info`).
- **Agent-First Compose UI:** Single-activity `enableEdgeToEdge()` layout with `0ms` Extra Key response, `WindowInsets.ime` resize without bottom-row clipping, session pills, Quick Agent Launcher, and an Android Keystore AES-GCM Env & Key Vault.
- **One-Tap Image & File Attach:** Photo Picker (`PickVisualMedia` with `OpenDocument` fallback) and document picker copy attachments asynchronously to `$HOME/.cache/agent-attachments/{sessionId}/` and inject sanitized paths directly into the active PTY.

## Quick Start

Requires JDK 17, Android SDK (`compileSdk 35`, `NDK 29.0.14206865`), and Python 3.

```bash
git clone https://github.com/DiemMyCodex/AgentTerm.git
cd AgentTerm
chmod +x gradlew
./gradlew :app:compileDebugKotlin :app:detekt :app:lintDebug :app:testDebugUnitTest :app:assembleRelease
```

The signed ARM64 Release APK is written to `app/build/outputs/apk/release/agentterm_apt-android-7-release_arm64-v8a.apk`.

## Architecture

```text
AgentTerm/
├── app/
│   ├── build.gradle                     # arm64-v8a only, R8 full mode, shrinkResources, bootstrap tasks
│   ├── proguard-rules.pro               # JNI & terminal keep rules
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml      # windowSoftInputMode="adjustNothing", Theme.AgentTerm
│       │   ├── baseline-prof.txt        # ART startup & session-switch profile
│       │   ├── cpp/                     # Native bootstrap JNI loader (termux-bootstrap.c)
│       │   ├── java/com/termux/app/     # TermuxService, TermuxInstaller, RunCommandService
│       │   └── kotlin/com/termux/
│       │       ├── app/                 # TermuxActivity (Compose root + Compat pickers)
│       │       ├── state/               # AppUiState, SessionViewModel, VaultRepository, AgentShellEnvironment
│       │       └── ui/                  # theme, icons, topbar, terminal, actionbar, attach, sheets
│       └── test/kotlin/com/termux/      # PathEscape, SafeName, AttachFormat, EmojiLint, ImeInsets, TouchTarget
├── scripts/
│   └── patch_bootstrap.py               # Strips docs/man/info and patches prefix to com.aiterm
├── terminal-emulator/                   # Upstream PTY & VT100/xterm emulator
├── terminal-view/                       # Upstream hardware/IME TerminalView canvas
├── termux-shared/                       # Shared environment & TermuxConstants (com.aiterm)
├── detekt.yml                           # Static analysis rules (0 weighted issues gate)
└── .github/workflows/debug_build.yml    # Automated CI compile, detekt, lint, test, and Release APK
```

## Configuration & CI

| Item | Kind | Value / Default | Purpose |
| --- | --- | --- | --- |
| `applicationId` | Gradle (`app/build.gradle`) | `com.aiterm` | Parallel install alongside `com.termux` |
| `targetSdkVersion` | Gradle (`gradle.properties`) | `28` (locked) | Allows native `execve()` in `$PREFIX/bin` (W^X) |
| `compileSdkVersion` | Gradle (`gradle.properties`) | `35` | Compiles modern `WindowCompat` / Photo Picker APIs |
| `abiFilters` | Gradle (`app/build.gradle`) | `arm64-v8a` | Single-ABI APK without multi-arch bloat |
| `android.r8.fullMode` | Gradle (`gradle.properties`) | `true` | Full R8 optimization and resource shrinking |
| `TERMUX_PACKAGE_VARIANT` | Env | `apt-android-7` | Selects upstream bootstrap variant for `patch_bootstrap.py` |
| `TERMUX_APK_VERSION_TAG` | Env (optional) | `apt-android-7-release` | Overrides output APK filename tag |

## Verification Commands

| Command | Purpose |
| --- | --- |
| `./gradlew :app:compileDebugKotlin` | Compile Kotlin & Jetpack Compose sources |
| `./gradlew :app:detekt` | Run Detekt static analysis (`maxIssues: 0`) |
| `./gradlew :app:lintDebug` | Run Android Lint (`ExpiredTargetSdkVersion` suppressed for sideload) |
| `./gradlew :app:testDebugUnitTest` | Run unit, Robolectric IME inset, and Compose touch-target tests |
| `./gradlew :app:assembleRelease` | Build R8-minified, resource-shrunk ARM64 Release APK |
