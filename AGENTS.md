# AgentTerm Repository Rules

Inherits workspace rules from `/sdcard/Documents/AntigravityX/workspaces/AGENTS.md` (Vietnamese Gen Z tone, zero emojis everywhere, plan-first and wait for `ok`, inspect `workspaces/agents` skills before acting).

## 1. Platform and Architecture Constraints
- Application ID: `com.aiterm` (`namespace = "com.termux"`), `arm64-v8a` only.
- SDK targets: `minSdk = 26`, `compileSdk = 35`, `targetSdk = 28` (locked to allow direct `execve()` under W^X rules).
- Storage permission model: use runtime `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` only. Never introduce `MANAGE_EXTERNAL_STORAGE` or `isExternalStorageManager`. Verify real access via temp-file probe in `StorageProbe.canWriteWorkspace`.

## 2. Kotlin, UI, and Motion Guardrails
- `app/src/main/kotlin/**/*.kt`: maximum `300` lines per file (`String.lines().size <= 300`, enforced by `EmojiLintTest.kt`).
- `app/src/**/*.kt`: maximum `140` characters per line (`detekt.yml`), zero emojis (`[\U0001F300-\U0001FAFF\u2600-\u27BF]`).
- Color tokens: never hardcode `Color(0x...)` outside `Tokens.kt`.
- Forbidden APIs: `Blur`, `RenderEffect`, `RuntimeShader`, `Modifier.shadow`, `animateContentSize`, `AnimatedVisibility`, `Lottie`.
- Motion & haptics: animate only via `graphicsLayer` (`alpha`, `translationX/Y`, `scaleX/Y`), and skip animations when `ANIMATOR_DURATION_SCALE == 0f`. Keep terminal tab content swap, key press, and IME at `0ms`.
- Action Bar: 44dp per key slot (`0dp` gap, `8dp` horizontal bar padding, `2dp` visual inset per side); fixed row from `>= 368dp`, scrollable `LazyRow` + `16dp` right edge fade below `368dp` or `fontScale > 1.15f`.

## 3. Terminal & Termux Prefix Rules
- `TerminalSessionClient.onTextChanged` must dispatch `onScreenUpdated()` on the main thread when `view.currentSession === changedSession`.
- `TerminalSessionClient` must forward `onCopyTextToClipboard` and `onPasteTextFromClipboard` to Android `ClipboardManager` / `TerminalSession`.
- `PtySpawner.buildLaunchScript` drops into `exec bash -l` if an agent exits non-zero so users are never trapped in a dead PTY.
- `PrefixRelocator` (`.relocator_v2`) rewrites `com.termux` -> `com.aiterm` (10 bytes) via `DPkg::Pre-Install-Pkgs` and `dpkg` wrapper, passing `--nocheck` to `dpkg-deb` because upstream `termux-glibc` `.deb` metadata includes trailing commas in `DEBIAN/conffiles`.

## 4. Build and Verification
- No local JDK or Android SDK exists on the Termux host; do not expect local `./gradlew` execution.
- Run Python static verification before commits (`<= 300` lines/file, `<= 140` chars/line, zero emojis, zero forbidden APIs, zero raw hex colors).
- Trigger CI on `DiemMyCodex/AgentTerm` (`main`, `.github/workflows/debug_build.yml`) which runs `:app:compileDebugKotlin`, `:app:detekt`, `:app:lintDebug`, `:app:testDebugUnitTest`, and `:app:assembleRelease`.
- After a green CI run, download `agentterm-release-arm64-v8a` into `/sdcard/Documents/AntigravityX/workspaces/agentterm_apt-android-7-release_arm64-v8a.apk` and `dist-apk/` inside the repo.
