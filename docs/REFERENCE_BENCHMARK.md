# Reference Benchmark & Architectural Differentiators (Clean-Room)

Dokumen ini menjadi **referensi arsitektur utama** untuk **Peta Navigation** berdasarkan perbandingan *clean-room* tingkat tinggi terhadap aplikasi referensi navigasi smartwatch Android yang sudah stabil di produksi (benchmark v3.1).

> [!IMPORTANT]
> **Clean-Room & Legal Boundary:** Analisis sumber bersifat *read-only*, statis, dan menghormati seluruh pemberitahuan hak milik proprietary. **Dilarang keras** menyalin kode, aset, string, ikon, atau detail implementasi internal/billing/licensing/trial dari aplikasi referensi. Dokumen ini hanya mencatat perbandingan arsitektur, pola stabilitas OS, evaluasi izin, dan diferensiasi produk **Peta Navigation**.

---

## 1. Perbandingan Head-to-Head (5 Pilar Teknis)

| Pilar | Aplikasi Referensi Stabil (Android) | **Peta Navigation** *(Target & Fondasi Saat Ini)* | Dampak Engineering / Bisnis |
| :--- | :--- | :--- | :--- |
| **Platform** | Android-only (`minSdk = 32` / Android 12L+, `targetSdk = 36`). | **Android (`minSdk = 26` / 8.0+, `targetSdk = 36`) + iOS (`17+`)** via KMP `:shared`. | Menjangkau Android 8–11 yang masih masif di RI + *white space* iPhone & non-Apple watch. |
| **Footprint & Modularitas** | Base APK **`75 MB`**, `11.440` class, `69` komponen manifest, `773` resource, 3 fitur besar dalam 1 monolit (Nav + VoIP Caller ID + Voice Notes ASR ONNX). | Baseline release **`963.6 KB`** (`androidApp`) / **`1.22 MB`** (`wearApp`), hard CI gate `≤ 35 MB` / `≤ 5 MB`, maks `25` non-test deps, maks `400` baris/file. | Cold start instan, RAM kecil, hemat storage HP & smartwatch, bebas bloat. |
| **Permissions & Privasi** | **`39` izin** (termasuk `ACCESS_BACKGROUND_LOCATION`, `READ/WRITE_CONTACTS`, `WRITE_SYNC_SETTINGS`, `RECORD_AUDIO`, `MANAGE_OWN_CALLS`, `CAMERA`, `SYSTEM_ALERT_WINDOW`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`). | **Minimal (Fase 1A zero `ACCESS_FINE_LOCATION`, zero `AccessibilityService`, zero contacts/mic/camera)**. `CanonicalNavState` strict RAM-only + `SafeLogger` enforced di CI. | Risiko penolakan Google Play 2027 sangat rendah & trust privasi tinggi. |
| **Protokol & Logic Transport** | Protokol JSON (`ProtocolMessage` + `MapTilePayload` Base64 raster) + Wear OS Data Layer JSON path kustom, `staleEventTimeout = 30s`, `disconnectTimeout = 30s`, retry `[300, 1000] ms`. | **Biner `NavLink Binary v1.1`** (`DIST_TICK` `14B` = 1 chunk MTU 20B, `FULL_NAV` ≤ `40B`, `CRC16-CCITT`, UTF-8 safe truncation, latest-wins reassembler + 7 golden vectors). | **3,1× lebih ringkas** dari JSON, anti-lag 30 dtk, aman untuk Garmin MTU 20B & model lama. |
| **Flow & Ketahanan Parser** | Dual input (`ACTION_SEND`/`ACTION_VIEW` + `NotificationListenerService` Google/Petal Maps), `LivePositionService` FGS, Android 16 `ProgressStyle`, watchdog listener + boot recovery. | **Dual-Mode Ingestion** (Android Mirroring `$0` + iOS Share-to-Engine `Ferrostar`/Valhalla) + **Signed OTA `ParserRuleset` (Ed25519)** + circuit breaker auto-rollback `≥ 5` gagal + **Perceptual `24×24` Arrow Classifier** (`≥ 0.82`). | Tahan perubahan format Google Maps dalam hitungan jam tanpa tunggu rilis APK. |
| **End-to-End Starter** | Monolit obfuscated dengan 3rd-party SDK berat (`MapLibre`, `sherpa-onnx`, `Huawei`, `Xiaomi`, `Garmin`, `Play Services`). | Clean KMP Monorepo (`:shared`, `:core-ui`, `:core-platform`, `:androidApp`, `:wearApp`, `iosApp/CoreUI`), strict MVI triad, `LangKeys` terpusat, single-door PR workflow + `peta-guard.sh` + `size-guard.sh`. | Onboarding contributor 1 perintah (`./scripts/bootstrap.sh`), siap produksi sejak PR pertama. |

---

## 2. Keputusan Engineering: Adopt vs Reject

### A. Pola Stabilitas yang **DIADOPSI** *(Clean-Room Concepts)*
| # | Pola Referensi Stabil | Cara Peta Mengimplementasikannya Secara Lebih Ramping | Issue Terkait |
| :--- | :--- | :--- | :--- |
| **1** | **Capability Handshake & `connectionEpoch`** (`HELLO` / `HELLO_ACK`, `protocolMin`/`protocolMax`) | Tambahkan handshake ringan & `connectionEpoch` di layer `WatchTransportAdapter` / Wear OS path agar update asinkron antara app HP dan jam di 5 toko aplikasi tidak pernah menyebabkan *crash* atau *stale frame*. | `#12`, `#17`, `#18` |
| **2** | **Listener Watchdog & Boot Recovery** (`requestRebind()` + `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`) | Pasang `ListenerWatchdog` ringan (tanpa polling agresif) untuk memanggil `NotificationListenerService.requestRebind()` pasca update aplikasi atau OEM *process kill*. | `#9` |
| **3** | **Explicit `<queries>` untuk Google Maps & OEM Battery Managers** | Daftarkan `<queries>` spesifik untuk `com.google.android.apps.maps` dan manager baterai OEM (Xiaomi/MIUI, Samsung, ColorOS/OPPO, vivo/iQOO, Huawei/Honor) agar deep-link **OEM Battery Wizard** selalu tembus di Android 11+. | `#11` |
| **4** | **Dual Entry Link (`ACTION_SEND` + `ACTION_VIEW` `geo:` / `maps.app.goo.gl`)** | Terapkan pada target Share/handoff (`iosApp/ShareExtension` & intent Android opsional Fase 3) agar user bisa langsung melempar titik lokasi dari berbagai app peta. | `#16` |
| **5** | **Android 16 Promoted Ongoing (`ProgressStyle`) & Canonical Maneuver Fallback** | Gunakan `POST_PROMOTED_NOTIFICATIONS` + `ProgressStyle` pada Android 16 (API 36), serta petakan manuver kompleks ke 17 enum `ManeuverCode` 1-byte (`0x00..0x10`) agar konsisten di semua jam. | `#9`, `#12` |
| **6** | **SAF Read-Only `DocumentsProvider` untuk `.rpk` Xiaomi Vela** | Di Fase 3, ekspos paket `.rpk` read-only via `DocumentsProvider` untuk instalasi melalui Mi Fitness — menghindari kebutuhan *sideloading* ADB oleh pengguna awam. | `#22` |
| **7** | **Timeout & Retry Parameter Tervalidasi** | Validasi konstanta yang terbukti stabil: `staleEventTimeout = 30s` (selaras dengan heartbeat `30_000 ms` `DeltaThrottler`), `disconnectTimeout = 30s`, dan *initial reconnect backoff* `[300 ms, 1000 ms]`. | `#12` |
| **8** | **Full Watch Session State Machine & `onResume` Link-Drop Check** | State machine transport deterministik (`DISCONNECTED → HANDSHAKING (HELLO/HELLO_ACK) → READY (PING/SETTINGS) → SESSION_STARTED → NAVIGATING ↔ SESSION_PAUSED → ARRIVED / SESSION_ENDED`) + deteksi `watch_link_dropped` & cek versi `required_minimum` non-blocking saat `onResume`. | `#11`, `#12` |
| **9** | **Deterministic Arrival Gate, Bidirectional `STOP_NAVIGATION` & RAM Eviction** | Gate navigasi eksplisit (`NOT_NAVIGATING`, `NO_ACTIVE_ROUTE`, `REROUTE_IN_FLIGHT`, `AT_DESTINATION_GATE`), stop dua arah dari HP (`STOP_TRIP`) atau jam (`WATCH_COMMAND(STOP_NAVIGATION)`), enum anonim `stoppedBy` (`PHONE|WATCH|ARRIVED|SOURCE_ENDED`), dan *evict* RAM Zero-PII seketika + teardown FGS `≤ 15 dtk`. | `#9`, `#12`, `#15` |

### B. Pola yang **DITOLAK** *(Bloat, Risiko Privasi & Penolakan Store)*
| # | Pola yang Dihindari | Alasan Penolakan | Solusi Peta |
| :--- | :--- | :--- | :--- |
| **1** | **Scope Creep 3-in-1 (VoIP Caller ID + Contact SyncAdapter + Voice Notes ASR 68 MB)** | Memicu `39` izin sensitif (`READ/WRITE_CONTACTS`, `RECORD_AUDIO`, `MANAGE_OWN_CALLS`), membengkakkan APK ke `75 MB+`, dan mengaburkan fokus inti navigasi. | Tetap fokus **100% turn-by-turn pocket-locked navigation**. |
| **2** | **`minSdk = 32` (Android 12L+)** | Memotong basis pengguna Android 8–11 yang masih sangat besar di Indonesia (terutama HP komuter/ojol). | Pertahankan **`minSdk = 26`** (Android 8.0+). |
| **3** | **Izin Agresif di Fase 1A (`ACCESS_BACKGROUND_LOCATION`, `SYSTEM_ALERT_WINDOW`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)** | Risiko tinggi penolakan Google Play Store (termasuk kebijakan lokasi **27 Januari 2027**). | Zero lokasi di Android Mirroring MVP; gunakan `CompanionDeviceManager` + panduan manual **OEM Battery Wizard**. |
| **4** | **Payload JSON + Base64 Bitmap Frame di Jalur BLE Sempit** | Boros bandwidth BLE, rentan lag pada MTU 20B Garmin & jam RAM kecil. | **`NavLink Binary v1.1`** (`14B` `DIST_TICK` = 1 chunk) + integer polygon arrows di Garmin (`≤ 200 KB`). |
| **5** | **Wajib Akun untuk Trial (`SIGNED_IN_ELSEWHERE` Kickout) & Hardcoded Parser Tanpa OTA** | Menambah friksi onboarding (alur `password/OAuth → exchange → session` + kickout sesi tunggal) & memaksa rilis APK setiap Google Maps mengubah format notifikasi. | **Zero-login Device-Attested Freemium** (`App Attest` / `Play Integrity` JWT `15m`, `5 trip/mgg` Android) + **Signed OTA `ParserRuleset` (Ed25519)** + auto-rollback. |

---

## 3. 8 Keunggulan Struktural Peta Navigation (Competitive Moat)

1. **Cross-Platform Sejati (Android + iOS):** Melayani pengguna **iPhone + Garmin / Huawei / Amazfit** melalui `Share Extension` + `Ferrostar`/Valhalla — segmen *white space* dengan 0 kompetitor multi-brand iOS.
2. **Hyper-Lightweight & Terukur Otomatis:** Baseline R8 **`963.6 KB`** (`androidApp`) & **`1.22 MB`** (`wearApp`) dengan gate otomatis `scripts/size-guard.sh` & `scripts/peta-guard.sh` di setiap PR.
3. **Minimal Permissions & Strict Zero-PII RAM-Only:** Tidak meminta kontak, mikrofon, kamera, atau lokasi di Android Mirroring Fase 1A; `SafeLogger` memblokir logging mentah string/alamat secara compile-time & CI.
4. **Protokol Biner `NavLink v1.1` + Latest-Wins Conflation:** `3,1×` lebih ringkas dibanding JSON, bebas overflow jarak > `65.5 km` (`uint32`), UTF-8 code-point-safe, dan teruji *golden vectors* byte-exact lintas bahasa.
5. **Ketahanan Parser via Signed OTA Ed25519 + Perceptual Arrow Matching:** Hotfix regex dalam hitungan jam dengan validasi anti-ReDoS, *auto-rollback circuit breaker* (`≥ 5` gagal beruntun), dan klasifikasi ikon `24×24` Hamming (`≥ 0.82`) tahan DPI/dark mode.
6. **Universal High-Contrast Re-Poster Hari-1:** Langsung melayani Xiaomi/Redmi Watch, Amazfit, Fitbit, dan jam generik **tanpa** butuh toko aplikasi ketiga atau `.rpk` sideloading.
7. **Arsitektur Bersih & Contributor-Proof:** KMP `:shared` pure domain, strict MVI triad, `:core-ui`/`CoreUI` tokens, `LangKeys` terpusat tersinkronisasi JSON, zero banned libs, dan workflow PR satu pintu (`docs/WORKFLOW.md`).
8. **Unit Economics Sehat & Zero-Login Freemium:** Android Mirroring Pass sekali bayar (`$0` COGS), routing iOS lewat Thin Backend Proxy + Apple `App Attest` + spend circuit breaker + anti-loop reroute cooldown.

---

## 4. End-to-End Starter Reference Architecture

```mermaid
flowchart LR
    subgraph Input["1. Ingestion (Zero-PII RAM)"]
        I1["Android: Google Maps Notification"] --> L1["Listener + Watchdog (requestRebind)"]
        I2["iOS: Share Extension (<120 MB)"] --> L2["Multi-Tier Resolver + Ferrostar/Valhalla"]
    end

    subgraph Core["2. :shared KMP Core (Sudah Siap)"]
        P1["ParserRuleEngine + Signed OTA Ed25519"]
        C1["CanonicalNavState (RAM-Only)"]
        T1["DeltaThrottler + HapticPolicyEngine"]
        N1["NavLink Binary v1.1 (14B / <=40B + CRC16)"]
    end

    subgraph Transport["3. WatchTransportAdapter + Session FSM"]
        H1["HANDSHAKING (connectionEpoch) -> READY -> NAVIGATING"]
        W1["Wear OS (OngoingActivity + AOD <=15%)"]
        W2["Universal Re-Poster (ASCII Fallback)"]
        W3["Garmin CIQ (<=200 KB Polygon) / watchOS"]
        W4["Huawei / Zepp (Fase 2) & Vela SAF (Fase 3)"]
    end

    subgraph Teardown["4. Arrival Gate & Bidirectional Stop"]
        E1["AT_DESTINATION_GATE / STOP_TRIP / WATCH_COMMAND(STOP_NAVIGATION)"]
        E2["Evict CanonicalNavState (RAM) + Teardown <=15s"]
    end

    L1 --> P1 --> C1
    L2 --> C1
    C1 --> T1 --> N1 --> H1
    H1 --> W1
    H1 --> W2
    H1 --> W3
    H1 --> W4
    W1 --> E1
    W3 --> E1
    E1 --> E2
```

### Checklist Modul Starter yang Sudah Aktif di `main`
- [x] `:shared` — `CanonicalNavState`, `NavLinkCodec` v1.1 (`7` golden vectors), `DeltaThrottler`, `HapticPolicyEngine`, `ParserRuleset` + `ParserRuleEngine` (`56` skenario ID/EN + rollback circuit breaker), `LangKeys` + JSON sync.
- [x] `:core-ui` & `iosApp/CoreUI` — Design tokens (`PetaColor`/`PetaDp`/`PetaTypography`/`PetaShapes`) & komponen reusable.
- [x] `:core-platform` — `AndroidDispatcherProvider`, `AndroidMonotonicClock`, `AndroidSafeLogger`, `OemManufacturer`.
- [x] `:androidApp` & `:wearApp` — Thin host MVI reference (`HomeScreen`), `localeFilters = ["id", "en"]`, R8 release baseline `963.6 KB` / `1.22 MB`.
- [x] Governance & CI — `scripts/bootstrap.sh`, `scripts/peta-guard.sh` (`14` cek), `scripts/size-guard.sh`, `.githooks`, `CODEOWNERS`, GitHub Actions (`governance` + `test-and-lint`).

---

## 5. Actionable Mapping ke Backlog GitHub Issues
| Issue | Peningkatan dari Referensi Stabil yang Dimasukkan |
| :--- | :--- |
| **`#9`** *(Android Mirroring)* | Tambahkan `ListenerWatchdog` (`requestRebind`) + recovery `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` + Android 16 `ProgressStyle` + gate deterministik & `STOP_TRIP` eviction `≤ 15s`. |
| **`#11`** *(OEM Wizard & Diagnostics)* | Tambahkan `<queries>` eksplisit untuk Google Maps & OEM Battery Managers (Xiaomi, Samsung, OPPO/ColorOS, vivo, Huawei/Honor) di `AndroidManifest.xml`, serta `onResume` check `watch_link_dropped` & versi `required_minimum`. |
| **`#12`** *(Wear OS Bridge)* | Tambahkan `WatchSessionState` FSM (`DISCONNECTED → HANDSHAKING → READY → NAVIGATING`), `connectionEpoch`, `WATCH_COMMAND(STOP_NAVIGATION)`, dan timeout `30s` / backoff `[300, 1000] ms`. |
| **`#15`** *(iOS Share-to-Engine)* | Tambahkan `AT_DESTINATION_GATE`, `REROUTE_IN_FLIGHT` guard, dan eviction `CanonicalNavState` + `.invalidate()` `CLBackgroundActivitySession` saat `STOP_NAVIGATION`/`ARRIVED`. |
| **`#22`** *(Xiaomi Vela PoC)* | Evaluasi pola SAF read-only `DocumentsProvider` untuk instalasi `.rpk` via Mi Fitness tanpa ADB. |
