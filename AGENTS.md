# AGENTS.md — Peta Navigation Engineering Standards

Aturan arsitektur wajib untuk seluruh agent & engineer di repo `peta-navigation`. Baca berdampingan dengan [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md), [`docs/REFERENCE_BENCHMARK.md`](./docs/REFERENCE_BENCHMARK.md), dan skill [`.agents/skills/ponytail/SKILL.md`](./.agents/skills/ponytail/SKILL.md).

---

## 1. Struktur Modul (Clean Monorepo Boundaries)

```text
shared/                 # KMP commonMain: pure Kotlin domain only (NO Android/iOS/Rust FFI)
├── model/              # CanonicalNavState, ManeuverCode, HapticCode, PairedDevice, Entitlement
├── protocol/           # NavLink Binary v1.1 codec, chunker/reassembler, CRC16-CCITT, golden vectors
├── engine/             # DeltaThrottler, HapticPolicyEngine, ParserRuleEngine (regex non-backtracking)
├── i18n/               # LangKeys (single source of truth) + i18n/id.json, i18n/en.json
├── port/               # Interfaces boundary: WatchTransportAdapter, RouteEngine, DispatcherProvider, SafeLogger
└── storage/            # SQLDelight schema (NO PII: paired_devices, prefs, ruleset_cache, entitlement)

core-ui/                # Android/Wear OS reusable UI: PetaColor, PetaDp, PetaTypography, PetaShapes, Peta* components
core-platform/          # Android OS adapters: CompanionDeviceManager, OEM detector, Ed25519 verifier, SafeLogger
androidApp/             # Thin host + NavGraph + feature-* (onboarding, diagnostics, paywall, settings, mirroring)
wearApp/                # Wear OS Compose app (OngoingActivity + AOD <= 15% + Wake-on-Turn)

iosApp/
├── CoreUI/             # SwiftUI design tokens & reusable components (mirror :core-ui)
├── Features/           # MVI views/viewmodels (onboarding, share-to-start, diagnostics, paywall, demo)
├── ShareExtension/     # STRICT LIGHTWEIGHT (< 120 MB): Foundation + UniformTypeIdentifiers ONLY
└── WatchApp/           # watchOS 10+ SwiftUI + WCSession + Taptic Engine

wearables/
├── garmin-ciq/         # Monkey C (<= 200 KB, zero-GC render loop, polygon arrows)
├── huawei/             # HarmonyOS Lite JS/ArkTS (Fase 2)
└── zepp/               # Amazfit Zepp OS Mini App + Side Service (Fase 2)

backend/                # Thin proxy (4 endpoints): attest, route/geocode, config/parser, telemetry
```

- **Dependency direction:** `feature-* → :core-ui / :core-platform → :shared`. Feature tidak boleh saling depend langsung.
- **Boundary ketat `ShareExtension`:** Dilarang link `Ferrostar`, `CoreBluetooth`, atau `:shared` di target Share Extension.

---

## 2. Pattern Wajib (Modern Clean Architecture + MVI)

### A. UDF / MVI Triad (Wajib untuk Semua Screen Baru)
Setiap screen terdiri dari:
1. **`<Flow>UiState`:** `@Immutable data class` (Kotlin) / `struct` `Equatable` (Swift). Sediakan 1 factory `placeholder()` yang dipakai bersama oleh state awal & semua `@Preview` (dilarang duplikasi sample list di UI).
2. **`<Flow>UiAction`:** `sealed interface` (Kotlin) / `enum` (Swift) untuk seluruh interaksi user.
3. **`<Flow>UiEvent`:** `sealed interface` / `enum` untuk one-shot side effect (navigasi, snackbar, system intent), dikirim via `Channel(BUFFERED)` → `Flow` (Kotlin) atau `AsyncStream` (Swift).
4. **Stateless Screen:** Hanya menerima `(uiState, onAction)`. Tidak membaca `LocalConfiguration`/context untuk business branching dan tidak memanggil network/BLE/storage.
5. **Navigation Ownership:** `NavGraph` (Android) / `Coordinator` (iOS) yang memegang `NavController`/`NavigationPath` dan mengeksekusi navigasi dari `UiEvent`.

### B. Clean Architecture Pragmatis (Tanpa Boilerplate)
- Alur wajib: `Screen → ViewModel (StateFlow / @Observable) → Repository / Engine → OS / API`.
- **Dilarang membuat pass-through UseCase** yang hanya meneruskan 1 method Repository tanpa logika bisnis/orkestrasi lintas repo.
- Interface hanya boleh dibuat pada **boundary arsitektur**: `Repository`, `WatchTransportAdapter`, `RouteEngine`, `DispatcherProvider`, dan `SafeLogger`.

---

## 3. Reusable Components & Design Tokens

- **Zero magic values:** Dilarang menulis literal `Color(0xFF...)`, `16.dp`, `14.sp`, `.padding(12)` di `feature-*`. Wajib pakai token:
  - Kotlin/Compose (`:core-ui`): `PetaColor.*`, `PetaDp.*`, `PetaTypography.*`, `PetaShapes.*`.
  - SwiftUI (`CoreUI`): `PetaColor.*`, `PetaSpacing.*`, `PetaFont.*`, `PetaRadius.*`.
- **Reuse-first lookup:** Cek `:core-ui` / `CoreUI` sebelum membuat komponen baru (`PetaButton`, `PetaOutlineButton`, `PetaCard`, `PetaStatusRow`, `PetaDisclosureDialog`, `PetaHudArrow`).
- **Compact & clean UI:** Jika data opsional kosong/invalid, hapus section-nya (jangan tampilkan placeholder kosong yang memakan layar).
- **Dynamic insets:** Gunakan runtime insets (`WindowInsets` / safe area), hindari hardcoded margin bottom `48dp`/`56dp`.
- **Locked UI/UX Design Baseline:** Gunakan [`design/peta-navigation-ui.figcraft`](./design/peta-navigation-ui.figcraft) (dirinci di `docs/ARCHITECTURE.md` §7) sebagai acuan visual resmi: Dark OLED `#000000` + Neon Emerald `#00E676`, floating pill 3-tab bottom nav (`Beranda`, `Koneksi`, `Pengaturan`), ikon vektor `24×24` unik *center-to-center* di dalam badge lingkaran, serta copy menu ramah pengguna awam di `LangKeys` (hindari jargon teknis pada label menu utama).

---

## 4. Centralized `LangKeys` (Localization Single Source of Truth)

- **Zero hardcoded UI strings** di Composable, SwiftUI View, XML, atau watch view.
- Semua key didefinisikan satu kali di `:shared/i18n/LangKeys` dengan sumber terjemahan `id.json` (default RI) dan `en.json` (global), lalu direferensikan oleh Android, Wear OS, iOS, watchOS, dan kode pesan ringkas smartwatch.
- Format penamaan key: `<DOMAIN>_<SCREEN>_<ELEMENT>` (mis. `ONBOARDING_OEM_AUTOSTART_TITLE`, `DIAG_BATTERY_OK`, `PAYWALL_PRO_MONTHLY_CTA`).
- **Pemisahan wajib:** Keyword pencocokan notifikasi Google Maps/Waze/HERE **bukan** `LangKeys` — itu hidup di OTA `ParserRuleset` agar bisa di-hotfix tanpa rilis aplikasi.

---

## 5. Manajemen Library & Minimal Third-Party Policy

1. **Single source of truth versi dependency:**
   - Android/KMP: wajib terpusat di `gradle/libs.versions.toml` (dilarang hardcode versi di `build.gradle.kts` modul).
   - iOS: wajib Swift Package Manager (`Package.swift` / Xcode SPM lock) — hindari CocoaPods jika tidak mutlak perlu.
   - Backend: lockfile tunggal (`pnpm-lock.yaml` / `go.sum`).
2. **Approved Allowlist (Default Minimal):**
   - KMP/Android: Kotlin Coroutines, `kotlinx-serialization-json`, SQLDelight (hanya metadata non-PII), Jetpack Compose + Wear Compose + `androidx.car.app.connection`, Play Billing Library, Google Play Integrity.
   - iOS: Native `Foundation`, `SwiftUI`, `CoreLocation`, `CoreBluetooth`, `WatchConnectivity`, `StoreKit 2`, `CryptoKit`, `DeviceCheck` (`App Attest`), **Ferrostar** Swift SDK (alasan legal/routing core).
   - Dependency DI: **constructor injection / manual AppContainer** dulu. Tambahkan DI framework (mis. Hilt/Koin) hanya jika graph dependency melampaui 4 level atau > 15 screen.
3. **Explicit Banlist (Ditolak di PR):**
   - `Guava`, `Gson`, `RxJava`, `Alamofire`, wrapper BLE third-party (mis. RxAndroidBle/Nordic wrapper berat jika API OS cukup), library logging berat, reflection-based JSON/DI di hot path, atau library chart/animation untuk HUD jam.
4. **Size Gate:** Setiap library baru wajib menyertakan alasan singkat di PR & tidak melanggar budget: Android AAB ≤ `35 MB`, iOS IPA ≤ `45 MB`, Wear OS APK ≤ `5 MB`, Garmin `.prg` ≤ `200 KB`.

---

## 6. Concurrency, Privasi, Keamanan & Hygiene

- **Concurrency:** Kotlin/KMP wajib injeksi `DispatcherProvider` (`io`, `default`, `main`). iOS wajib Swift Structured Concurrency (`async/await`, `Actor`) — hindari raw GCD baru kecuali queue serial `CBCentralManager`.
- **Monotonic clock:** Timeout, debounce, dan throttler wajib pakai `elapsedRealtime()` / `systemUptime`, bukan wall-clock.
- **Zero-PII:** `CanonicalNavState`, `streetName`, koordinat GPS, dan URL Share **strict RAM-only**. Semua logging wajib lewat `SafeLogger` (ditegakkan Detekt/Android Lint & SwiftLint di CI).
- **Ponytail Workflow:** Gunakan `/ponytail` saat menulis fitur, `/ponytail-review` saat review PR, `/ponytail-audit` untuk cek bloat modul, dan `/ponytail-debt` untuk melacak komentar `// ponytail: <limit>, <upgrade trigger>`.
- **REA (`reverse-engineer-anything` & `crash-triage`):** Gunakan **hanya** untuk analisis artifact/binary (audit ukuran & isi APK/AAB/IPA, inspeksi resource/layout notifikasi Google Maps, analisis SDK Garmin/Huawei/Zepp, atau crash triage native Rust/Ferrostar). Lewati untuk analisis source repo biasa; bersifat strictly read-only (dilarang bypass DRM/proteksi atau ekstraksi kunci privat).
- **`compose-kotlin-agent-skills`:** Gunakan sebagai referensi Kotlin 2.x K2, Compose 2026 stability/edge-to-edge, Navigation 3, coroutines/Flow, testing, dan `00-banned-antipatterns.md`. Jika ada konflik dengan aturan minimal dependency, `LangKeys`, `:core-ui`, manual DI, atau KMP SQLDelight (mis. default Hilt/Room/Retrofit/Coil di skill tersebut), **aturan `AGENTS.md` & `ponytail` yang menang**.
- **Commit format:** `<type>(<scope>): short description` — 1 baris, tanpa body, tanpa emoji, tanpa AI co-author (`feat`, `fix`, `chore`, `refactor`, `test`, `docs`).
- **Verification:** Android gunakan compile-only check (`:<module>:compileDebugKotlin`) kecuali diminta build penuh.

---

## 7. Single-Door Development Workflow (Wajib Sebelum Eksekusi & PR)

Seluruh developer & agent **wajib** mengikuti [`.agents/skills/dev-workflow/SKILL.md`](./.agents/skills/dev-workflow/SKILL.md) dan [`docs/WORKFLOW.md`](./docs/WORKFLOW.md):

1. **Read First:** Baca `AGENTS.md` + `docs/WORKFLOW.md` sebelum menulis kode.
2. **Branching:** Default sementara **Solo-Dev Mode** (`PETA_REQUIRE_PR=0`) mengizinkan direct push ke `main` dengan seluruh quality gate wajib tetap aktif (lihat [`docs/HERMES_EXECUTION_RUNBOOK.md`](./docs/HERMES_EXECUTION_RUNBOOK.md)). Saat multi-contributor (`PETA_REQUIRE_PR=1`), wajib branch `<type>/<slug>` dan dilarang push langsung ke `main`.
3. **Mandatory Unit Test:** Perubahan di `shared/src/commonMain/`, `*ViewModel.kt`, `*Engine*.kt`, `*Parser*.kt`, `*Codec*.kt`, atau `*Throttler*.kt` **wajib** disertai `*Test.kt`.
4. **Mandatory Linter & Checks:** Wajib lulus `./scripts/peta-guard.sh`, `:shared:jvmTest`, `compileDebugKotlin`, dan Android `lintDebug` (plus self-review `/ponytail-review`) sebelum push/PR.
5. **Approval Gate:** Pada mode `PETA_REQUIRE_PR=1`, semua perubahan masuk ke `main` **hanya melalui PR** dengan CI hijau & approval `@hellotrei` (`.github/CODEOWNERS`). Agent **dilarang self-merge**.
6. **Local Hooks:** Pastikan `git config core.hooksPath .githooks` aktif di setiap clone.

---

## 8. Lightweight Application Guardrails

Seluruh batas efisiensi & ukuran binary terdokumentasi di [`docs/LIGHTWEIGHT_GUARDRAILS.md`](./docs/LIGHTWEIGHT_GUARDRAILS.md) dan ditegakkan otomatis oleh `scripts/peta-guard.sh` + `scripts/size-guard.sh` di CI:
- **Release Size Gate:** `androidApp` ≤ `35 MB`, `wearApp` ≤ `5 MB`, `iosApp` ≤ `45 MB`, `garmin-ciq` ≤ `200 KB` (R8 + `isShrinkResources` + `localeFilters = ["id", "en"]`).
- **Dependency & Asset Ceiling:** Maks `25` library non-test di `gradle/libs.versions.toml`, zero hardcoded versions, mobile asset ≤ `200 KB`, wear asset ≤ `30 KB`, max `400` baris/file produksi.
- **Runtime/Battery Bans:** Zero `GlobalScope`, `runBlocking`, `Thread.sleep`, `System.currentTimeMillis()` di domain/throttler/service, `.collectAsState()` (wajib `collectAsStateWithLifecycle()`), dan `basicMarquee` di Wear OS.
