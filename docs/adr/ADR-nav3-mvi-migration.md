# ADR: Migrasi Navigasi Android ke Jetpack Navigation 3 (Nav3) + MVI

- **Status:** Accepted
- **Tanggal:** 2026-12-27
- **Target Toolchain:** Gradle `9.6.1` · AGP `9.2.1` (built-in Kotlin) · Kotlin `2.4.10` (K2) · Compose BOM `2026.06.01` · Lifecycle `2.11.0` · `kotlinx-serialization-json` `1.8.1`

---

## 1. Konteks & Audit Codebase (Phase 0)

| Aspek | Hasil Audit |
| :--- | :--- |
| **UI & Legacy Interop** | Pure Compose (`ComponentActivity`, `0` Fragment, `0` XML nav graph, `0` `SavedStateHandle`, `0` deep links) |
| **DI Framework** | Manual DI (`AppContainer`). `hilt` dan `dagger` **dilarang** oleh `scripts/peta-guard.sh` check #4 |
| **MVI Base Pattern** | Custom MVI Triad (`*UiState`, `*UiAction`, `*UiEvent`, `ViewModel`) across **23 ViewModels**, **25 Contracts**, **26 Screens**, **28 `@Serializable` routes** (`PetaRoutes.kt`) |
| **Multi-Backstack / Tabs** | 3-tab floating pill bottom bar (`HomeRoute`, `ConnectionRoute`, `SettingsRoute`) + pre-pairing root (`WelcomeRoute`) |
| **Audit `*UiEvent`** | **23 dari 25** `*UiEvent` murni navigasi (`Channel` + `LaunchedEffect` boilerplate). Hanya **2** yang punya non-navigation side effect: `GuidanceSettingsUiEvent.Vibrate` dan `PaywallUiEvent.{EntitlementSimulated, RestoreRequested}` |
| **Static Guardrails** | `non-test deps: 17/25`, file produksi maks `400` baris, zero `.collectAsState(`, zero `Dispatchers.*` / `Log.*` / magic UI literals |
| **Binary Size Budget** | `androidApp` ≤ `35 MB`, `wearApp` ≤ `5 MB` (`scripts/size-guard.sh`) |

---

## 2. Inventaris Modul & Dependensi

### Artefak Terverifikasi (Google Maven)
| Artefak | Versi | Status |
| :--- | :--- | :--- |
| `androidx.navigation3:navigation3-runtime` | `1.2.2` | Tambah (Phase 1) |
| `androidx.navigation3:navigation3-ui` | `1.2.2` | Tambah (Phase 1) |
| `androidx.lifecycle:lifecycle-viewmodel-navigation3` | `2.11.0` | Tambah (Phase 1, reuse `androidx-lifecycle`) |
| `androidx.compose.material3.adaptive:adaptive-navigation3` | `1.3.0` | Tambah (`ListDetailSceneStrategy` multi-pane adaptif) |
| `androidx.navigation:navigation-compose` | `2.9.8` | Hapus (Phase 6) |

Total non-test dependency di `gradle/libs.versions.toml`: `17` → `20` (Phase 1) → `19` (Phase 6 cleanup) → **`20/25`** (dengan `adaptive-navigation3:1.3.0`). Pemetaan pane adaptif `ListDetailSceneStrategy`:
- **`listPane`:** `HomeRoute`, `ConnectionRoute`, `SettingsRoute`.
- **`detailPane`:** `TripStartRoute`, `DiagnosticsRoute`, `OemWizardRoute`, `PocketTestRoute`, `IllustratedGuideRoute`, `RecoveryStatusRoute`, `NearbyWatchesRoute` (full-screen dari `WelcomeRoute`), `PaywallRoute`, `GuidanceSettingsRoute`, `WatchDisplaySettingsRoute`, `ReposterSettingsRoute`, `LanguageSettingsRoute`, `PrivacySettingsRoute`, `OtaUpdatesRoute`, `AboutRoute`.
- **`extraPane`:** `TextColorSettingsRoute`, `ScreenInfoSettingsRoute`, `MapModeSettingsRoute`, `FullWatchPreviewRoute`.
- **Single-pane full-screen:** `ActiveTripRoute`, `ArrivalSummaryRoute`, `DemoModeRoute`, dan layar onboarding lain.

### Perubahan Struktur Modul
- **Baru `:core-navigation`:** `NavigationState`, `Navigator`, `EntryProviderInstaller`, `PetaNavTransitions`, dan `ResultEventBus` (memakai API resmi `1.2.2` jika tersedia di artifact).
- **Baru `:feature-demo:api`:** Kontrak tipis `DemoModeRoute(val localeName: String = AppLocale.ID.name) : NavKey` (`@Serializable`), bergantung hanya ke `:shared` dan `navigation3-runtime`.
- **Baru `:feature-demo:impl`:** Screen, `DemoModeViewModel`, `DemoModeContract`, `demoModeEntryInstaller(...)`, dan JVM unit test tanpa dependensi ke `:androidApp`.
- **Pindah ke `:shared`:** `DemoRouteCatalog.kt` (`id.peta.nav.shared.model`) agar dipakai bersama oleh `:feature-demo:impl`, `:androidApp`, dan platform iOS tanpa circular dependency.

---

## 3. Desain `Navigator` & Multi-Backstack

1. **Back Stack sebagai Single Source of Truth:**
   - `NavigationState` memegang `topLevelRoute: MutableState<NavKey>` + `backStacks: Map<NavKey, MutableList<NavKey>>` + `rootRoute: NavKey`.
   - Di Compose (`rememberNavigationState`), tiap root (`topLevelRoutes + startRoute`) memakai `rememberNavBackStack(root)` sehingga tahan configuration change dan process death.
   - Di unit test JVM (`NavigationState.inMemory`), state memakai `mutableStateOf` dan `mutableStateListOf` tanpa Robolectric/Android runtime.
2. **Operasi Deterministik (`Navigator`):**
   - `navigate(key)`: switch tab bila `key in topLevelRoutes`; singleTop bila sama dengan top stack; deduplikasi posisi lama lalu `add(key)`.
   - `selectTab(tabKey)`: switch tab aktif; re-select tab aktif memangkas stack tab tersebut kembali ke root tab.
   - `goBack(): Boolean`: pop elemen terakhir; bila di root tab non-home dan bukan `rootRoute`, kembali ke `homeRoute`; lindungi root agar tidak pernah kosong.
   - `replaceTop(key)`: mengganti top entry (dipakai `ActiveTrip` → `ArrivalSummary` agar Back tidak masuk ulang ke trip yang sudah di-evict).
   - `clearAndNavigate(key)`: mereset seluruh stack ke root masing-masing dan mempromosikan `rootRoute = homeRoute` (mencegah Back kembali ke onboarding `WelcomeRoute`).
   - `navigateWithSyntheticStack(keys)`: membentuk synthetic back stack deterministik untuk deep link `peta://nav/...`.
3. **Preservasi `ViewModelStore` Multi-Backstack & Pencegahan Duplicate Key:**
   - `toDecoratedEntries` memanggil `rememberDecoratedNavEntries` secara **unconditional** untuk setiap stack di `backStacks` dengan `[rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()]`. Perpindahan tab tidak pernah memanggil `ViewModel.onCleared()`.
   - Saat aktif di tab non-home (`ConnectionRoute` / `SettingsRoute`), entries yang dirender adalah `[decoratedEntries[homeRoute].first()] + decoratedEntries[topLevelRoute]`. Layar sekunder tab `Home` (mis. `DiagnosticsRoute`) tidak ikut terpasang di belakang `Settings`, sehingga mustahil terjadi bentrok `contentKey` duplikat sekaligus tetap mempertahankan preview predictive back ke `HomeRoute`.
4. **Rotation Safety (Manual DI):**
   - `PetaApplication` memegang `AppContainer` dan `Navigator`. `PetaNavDisplay` melakukan `appContainer.navigator.bind(navigationState)` secara sinkron agar `ViewModel` yang bertahan saat rotasi selalu memutasi `NavigationState` aktif tanpa memegang referensi `Activity`/`Context`.
5. **Eliminasi `NavigationEffect`:**
   - 23 ViewModel yang sebelumnya memancarkan `Channel<*UiEvent>` untuk navigasi di-refactor agar langsung memanggil `navigator`. Hanya side effect perangkat/billing (`GuidanceSettingsUiEvent.Vibrate`, `PaywallUiEvent.{EntitlementSimulated, RestoreRequested}`) yang tetap memakai `Channel`.

---

## 4. Fitur Pilot (Phase 2–3) & Risiko

- **Pilot:** `DemoMode` (`:feature-demo:api` + `:feature-demo:impl`).
- **Alasan:** Sepenuhnya terisolasi dari `UiSessionStore`, memiliki `WatchSessionStateMachine` mandiri, menerima argumen bertipe `DemoModeRoute(localeName)`, dan memiliki coroutine ticker periodik sehingga pembatalan `onCleared()` saat di-pop mudah diverifikasi secara deterministik.
- **Risiko & Mitigasi:**
  - *Signature drift Nav3 `1.2.2`:* Verifikasi bytecode jar hasil resolusi Gradle (`javap`) sebelum menulis glue `NavDisplay` / `ResultEventBus`.
  - *R8 release stripping:* Tambah `-keep class * implements androidx.navigation3.runtime.NavKey { *; }` di `androidApp/proguard-rules.pro` dan verifikasi `:androidApp:assembleRelease` + `scripts/size-guard.sh`.
  - *Batas file `400` baris:* Pecah installer rute per domain (`Onboarding`, `MainTab`, `Trip`, `Settings`, `WatchCustomization`).

---

## 5. Strategi Koeksistensi & Rollout (Strangler Fig)

1. **Phase 1:** Bangun `:core-navigation` + unit test JVM independen; Nav2 lama belum tersentuh.
2. **Phase 2–3:** Ekstrak `:shared` `DemoRouteCatalog`, `:feature-demo:api`, dan `:feature-demo:impl`; verifikasi pilot secara terisolasi.
3. **Phase 4:** Migrasi seluruh 27 rute lain di `:androidApp`, refactor 22 ViewModel tersisa, tambah `PetaApplication` + `PetaDeepLinkParser` + `PetaNavDisplay`.
4. **Phase 5:** Migrasi seluruh test ViewModel + `EndToEndUiJourneyTest` ke `Navigator` in-memory + test deep link & lifecycle `ViewModelStore`.
5. **Phase 6:** Hapus file Nav2 lama, hapus `androidx-navigation-compose` dari catalog, update CI, verifikasi test/compile/lint/release APK size, dan sync Obsidian vault.
