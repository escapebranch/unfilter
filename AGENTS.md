# Agent Contribution Guide (AGENTS.md)

This document defines engineering standards for **UnFilter** (native Android Kotlin + Jetpack Compose). We prioritize **technical integrity**, **architectural clarity**, and **UI/UX excellence**.

---

## 1. Architecture & Coding Standards

### 1.1 Declarative & Immutable
- Use **Kotlin**, **Jetpack Compose (Material 3)**, **Hilt**, and **Coroutines / StateFlow**.
- Keep UI state immutable (`@Immutable` data classes / sealed interfaces exposed via `StateFlow`).
- Keep Compose screen logic thin; push business state, async work, and caching into `@HiltViewModel` and `@Singleton` repositories/engines.
- Respect `minSdk = 24`: avoid `java.time.*` APIs unless core library desugaring is added; prefer epoch millis, `Calendar`, and `SimpleDateFormat`.

### 1.2 Directory Layout (`app/src/main/kotlin/com/escapebranch/unfilter/`)
- `engine/`: Android system & binary inspection engines (`AppRepository`, `StackDetector`, `DeepAnalyzer`, `UsageManager`, `StorageAnalyzer`, `ProcessManager`, `BatteryAnalyzer`, `SystemDetailReader`, `SensorDiagnosticsManager`, `UpdateManager`, `AppActionsManager`, `AppIconLoader`).
- `core/`: App-wide design tokens & Compose theme (`theme/`), DataStore preferences (`preferences/`), logging (`logging/`), connectivity, release notes & Play review (`version/`), Type-Safe Navigation (`navigation/`), shared UI components (`ui/`), and process-isolated crash recovery (`crash/`).
- `feature/*`: Self-contained vertical slices (`onboarding`, `scan`, `home`, `search`, `apps`, `analytics`, `taskmanager`, `sensors`, `info`, `language`).

### 1.3 Professional Logging
- **NEVER** use emojis or icons in `LoggingService` or logcat output.
- Follow the format: `[FeatureName] LEVEL: Message`.
- Use `LoggingService.info()`, `LoggingService.debug()`, and `LoggingService.error()`.

---

## 2. UI/UX Compliance

### 2.1 The "UnFilter Look"
- Check `DESIGN.md` before creating any UI: monochrome black/white surface hierarchy, zero-elevation bordered cards, subtle opacity steps, and haptic feedback on primary actions.
- Use **UncutSans** (`res/font/uncut_sans_variable.ttf`) across all typography styles.
- Preserve **Tamil typography scaling** (`0.60`/`0.70`/`0.75`/`0.80` factors) in `UnfilterTheme`.

### 2.2 Interactions & Icons
- Load app icons directly through `AppIconImage(packageName, iconLoader)` backed by `AppIconLoader`'s bitmap `LruCache`—do not serialize icon byte arrays across layers.
- Prefer `Icons.AutoMirrored.Rounded.*` over deprecated directional icons.
- Support multi-select long-press on log/list views where appropriate and provide clear empty states on every list.

---

## 3. Reliability & Verification

### 3.1 Crash Protection
- Wrap all file I/O, network calls, package queries, `/proc` reads, and sensor registrations in `try-catch` with safe fallback states.
- Keep `CrashRecoveryActivity` (`:crash_recovery` process) free of Hilt/DI initialization so it renders reliably even if startup fails.

### 3.2 Definition of Done
Before committing any change, verify cleanly with Java 17:
```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease --console=plain
```
All tests, lint checks, and debug/release builds (including R8 shrinking/obfuscation) must succeed with exit code `0`.
