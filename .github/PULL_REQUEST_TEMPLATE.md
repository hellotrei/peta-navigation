## Summary
- 

## Checklist (AGENTS.md & Ponytail)
- [ ] Clean Architecture & MVI triad (`UiState` `@Immutable` + `placeholder()`, `UiAction`, `UiEvent` via `Channel`)
- [ ] Reusable components & design tokens (`PetaColor`, `PetaDp`, `PetaTypography`, `PetaShapes`) — zero magic literals
- [ ] Centralized `LangKeys` — zero hardcoded UI strings
- [ ] Minimal third-party policy — no banned deps (`Guava`, `Gson`, `RxJava`, `Alamofire`, heavy BLE wrappers), justified in PR if any new dep added
- [ ] `DispatcherProvider` injected & monotonic clock (`elapsedRealtime()` / `systemUptime`) for timeouts/throttlers
- [ ] Zero-PII — `CanonicalNavState`/street/coords/URLs RAM-only, logging via `SafeLogger` only
- [ ] Verified compile/unit tests (`:shared:jvmTest` and affected `:module:compileDebugKotlin`)

## Size Gate Impact
- Android AAB (≤ 35 MB): 
- iOS IPA (≤ 45 MB): 
- Wear OS APK (≤ 5 MB): 
- Garmin `.prg` (≤ 200 KB): 
