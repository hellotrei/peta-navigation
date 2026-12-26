## Summary
- 

## Governance & Workflow Check (`docs/WORKFLOW.md`)
- [ ] Branch mengikuti `<type>/<slug>` (bukan commit langsung ke `main`)
- [ ] Semua commit 1 baris `<type>(<scope>): short description` tanpa body/emoji/AI co-author
- [ ] Unit test (`*Test.kt`) ditambahkan/diperbarui untuk perubahan logic (`:shared`, `ViewModel`, `Engine`, `Parser`, `Codec`, `Throttler`)
- [ ] `./scripts/peta-guard.sh` PASS
- [ ] `./gradlew :shared:jvmTest :core-ui:lintDebug :core-platform:lintDebug :androidApp:lintDebug` PASS
- [ ] Self-review via `/ponytail-review` sudah dijalankan

## Architecture & Security Check (`AGENTS.md`)
- [ ] Clean Architecture & MVI triad (`UiState` `@Immutable` + `placeholder()`, `UiAction`, `UiEvent` via `Channel`)
- [ ] Reusable components & design tokens (`PetaColor`, `PetaDp`, `PetaTypography`, `PetaShapes`) — zero magic literals
- [ ] Centralized `LangKeys` — zero hardcoded UI strings
- [ ] Minimal third-party policy — tanpa banned deps (`Guava`, `Gson`, `RxJava`, `Alamofire`, heavy BLE wrappers)
- [ ] `DispatcherProvider` & monotonic clock dipakai untuk concurrency/timeout
- [ ] Zero-PII — `CanonicalNavState`/street/coords/URLs RAM-only, logging via `SafeLogger` saja

## Lightweight & Size Gate Impact (`docs/LIGHTWEIGHT_GUARDRAILS.md`)
- [ ] Zero `GlobalScope`, `runBlocking`, `Thread.sleep`, `.collectAsState()`, `basicMarquee`
- [ ] Dependency non-test ≤ `25` & asset dalam batas (mobile ≤ `200 KB`, wear ≤ `30 KB`)
- [ ] File produksi baru/berubah ≤ `400` baris
- [ ] `./scripts/size-guard.sh --require-android` PASS (lampirkan angka CI bila menyentuh dep/asset/UI besar)
- Android AAB/APK (≤ 35 MB): 
- Wear OS APK (≤ 5 MB): 
- iOS IPA (≤ 45 MB): 
- Garmin `.prg` (≤ 200 KB): 
