# AGENTS.md

Musx is an Android music client (YouTube Music, JioSaavn, SMB/WebDAV, local audio).
Stack: Kotlin `2.3.10`, AGP `9.1.1`, Jetpack Compose (`1.7.8` in `:app`; BOM `2026.09.00` in `:glasmio-*`), Material 3, Media3 `1.7.1`, Room `2.8.5` (KSP `2.3.5`), Coil 3 `3.3.0`, Ktor `3.4.0`, Haze `1.3.1`, SMBJ `0.15.0`, NewPipeExtractor `v0.26.1`.
SDK: `compileSdk 37`, `targetSdk 36`, `minSdk 26` (`:glasmio-*` `minSdk 31`), JDK 17 (`:glasmio-*` Java 21).

## Commands
- Build debug APK: `.\gradlew.bat :app:assembleDebug` (Unix: `./gradlew :app:assembleDebug`)
- Unit tests: `.\gradlew.bat testDebugUnitTest` (current repo fails `:app:compileDebugKotlin` on unresolved `MipmapRes` in `AppIconType.kt`; `:glasmio-core`, `:glasmio-ui`, `:glasmio-glass` unit test tasks run)
- Instrumentation tests: None configured
- Android Lint: `.\gradlew.bat :app:lintDebug`
- Kotlin linter (`ktlint` / `detekt`): None configured

## Mandatory Reading Triggers
- Before editing any UI: read `docs/design-system.md`, `docs/components.md`, and `docs/screens.md` (`docs/rules.md`: None configured).
- Before editing audio, playback, queue, or state logic: read `docs/architecture.md`.

## Non-Negotiable Rules
1. Reuse or extend `MusxTheme` tokens and `ui/component/` + `ui/player/` composables before creating new UI primitives.
2. Keep UI decoupled: read state from `ViewModel`s (`MusxViewModelFactory`) or `PlayerManager.playbackState` and dispatch mutations via callbacks—never call data/playback layers directly from screens.
3. Preserve `AppUi.kt` bottom-dock visibility (`AppFloatingNavBar` vs `FloatingStandaloneMiniPlayer` vs hidden) and screen `contentPadding` / bottom inset contracts.
4. Gate every Liquid Glass (`LocalLiquidGlass`) and Haze (`HazeState`) effect on `reduceBlur` and API 31+ (`SDK_INT >= S`) fallbacks.
5. Keep `AppNavigator` as the single overlay back stack and `MusxGraph` as the single process-scoped object graph.
