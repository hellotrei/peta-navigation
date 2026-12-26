# iosApp — Starter Layout (Fase 1B)

Struktur target Xcode/SPM mengikuti [`AGENTS.md`](../AGENTS.md) dan [`docs/ARCHITECTURE.md`](../docs/ARCHITECTURE.md):
- `CoreUI/` — Design tokens & reusable SwiftUI components (**sudah siap sebagai local SPM package**).
- `Features/` — MVI views/viewmodels (`@Observable`, `struct` `Equatable`, `AsyncStream` events).
- `ShareExtension/` — **Strict lightweight (< 120 MB RAM)**: hanya `Foundation` + `UniformTypeIdentifiers` (dilarang link `Ferrostar`, `CoreBluetooth`, atau `:shared`).
- `WatchApp/` — watchOS 10+ SwiftUI + `WCSession` + Taptic Engine.

Export framework KMP untuk iOS:
```bash
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
```
