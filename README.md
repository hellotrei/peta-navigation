# Peta — Pocket-Locked Smartwatch Navigation (Android & iOS)

Aplikasi pendamping navigasi *turn-by-turn* lintas platform (**Android & iOS**) untuk smartwatch lintas merek saat layar ponsel terkunci di saku (*pocket-locked*).

- **BRD:** [Peta: Navigation on the smartwatch](./docs/BRD%20-%20Peta%20Navigation%20on%20the%20smartwatch.docx) *(BRD awal)*
- **UI/UX Design Baseline:** [peta-navigation-ui.figcraft](./design/peta-navigation-ui.figcraft) *(acuan resmi terkunci: 5 halaman — 6 layar mobile utama, 6 layar Watch Display & kustomisasi, 6 layar sub-kustomisasi/panduan/edge-case, 4 HUD/AOD smartwatch, `PetaTokens`)*
- **Lisensi:** [MIT](./LICENSE)
- **Visi Produk:** Menghubungkan kemudahan pencarian tujuan di Google Maps dengan panduan visual ringkas (≤ 2 detik sekali lirik) & haptik di pergelangan tangan — aman dari hujan/panas/jambret, hemat baterai, dan patuh kebijakan store.

---

## UI/UX Design Preview (Locked Baseline)

> Acuan visual resmi terkunci di [`design/peta-navigation-ui.figcraft`](./design/peta-navigation-ui.figcraft) · rincian kontrak token & komponen di [`docs/ARCHITECTURE.md` §7](./docs/ARCHITECTURE.md#7-uiux-design-pattern--visual-baseline-locked).

![Peta Navigation — Mobile App UI (6 Screens)](./design/previews/mobile-app-screens.png)
*6 layar Dark OLED `#000000` + Neon Emerald `#00E676` · Zero-Login · Zero-GPS Fase 1A · Bahasa ramah pengguna awam (`LangKeys`)*

![Peta Navigation — Watch Display & Customization (6 Screens)](./design/previews/watch-display-customization.png)
*6 layar Watch Display & kustomisasi (`Ringkas`, `HUD Jalur/Kapsul/Dial`, `Mode Peta Kotak`, `Pilih Model Jam` multi-brand) · Dual-Mode (`Mirroring Maps` Zero-GPS & `Rute Peta` Fase 1B)*

![Peta Navigation — Customization, Guides & Edge-Case States (6 Screens)](./design/previews/customization-guides-states.png)
*6 layar pelengkap (`Teks & Warna`, `Info di Layar`, `Mode & Peta`, `Panduan Bergambar OEM`, `Status & Pemulihan`, `Pratinjau Penuh Bulat & Kotak`)*

![Peta Navigation — Smartwatch HUD, AOD & Universal Re-Poster](./design/previews/smartwatch-hud-aod.png)
*Wear OS Active & AOD (`≤ 15%` piksel) · Garmin Connect IQ (`≤ 200 KB`) · Universal Re-Poster (Unicode & ASCII `<-`)*

<details>
<summary>Lihat Design System — <code>PetaTokens</code> & Reusable Components</summary>

![Peta Navigation — Design Tokens & Reusable Components](./design/previews/design-tokens-components.png)

</details>

---

## 1. Target Persona & Business KPIs

### Persona Utama
| Persona | Platform & Ekosistem | Kebutuhan Utama |
| :--- | :--- | :--- |
| **Komuter Motor / Ojek / Kurir** *(Pasar Primer RI)* | Android (Xiaomi, Samsung, OPPO, vivo) + Wear OS / Huawei / Amazfit / Xiaomi Watch | Navigasi akurat & tahan *background kill* saat layar HP mati di saku. |
| **Pengguna iPhone + Non-Apple / Apple Watch** *(Diferensiasi Global & RI)* | iOS + Garmin / Huawei / Amazfit / Apple Watch | Navigasi berbasis tujuan Google Maps ke jam baterai mingguan atau HUD Apple Watch lebih kaya. |
| **Pesepeda, Pejalan Kaki, Pengemudi non-CarPlay/AA** | Lintas OS | Panduan *eyes-free haptics* dan ETA dalam lirikan singkat (≤ 2 detik). |

### Business KPIs
| Kategori | Metrik | Target MVP (Bulan 6) | Target Scale (Bulan 12) |
| :--- | :--- | :--- | :--- |
| **North Star** | Sesi *pocket-locked* selesai/WAU (≥ 5 mnt, layar terkunci >70%) | ≥ 3,0 sesi/minggu | ≥ 5,5 sesi/minggu |
| **Aktivasi** | *Setup Completion Rate* (Pairing + Uji Ping berhasil) | ≥ 65% | ≥ 80% |
| **Retensi** | *Day-30 Retention Rate* | ≥ 30% | ≥ 42% |
| **Monetisasi** | Konversi Gratis → Pro | ≥ 5% (Android), ≥ 8% (iOS) | ≥ 7% (Android), ≥ 12% (iOS) |
| **Kualitas Teknis** | *Crash-Free Navigation Sessions* & Rating Toko | ≥ 99,2% · ≥ 4,4★ | ≥ 99,6% · ≥ 4,6★ |

---

## 2. Arsitektur Sistem Dual-Mode & Tech Stack

> Spesifikasi teknis mikro (*wire format* `NavLink v1.1`, *perceptual arrow matching*, *threading/memory budget*, *state restoration*, *thin backend* 4 endpoint, dan *CI guardrails*) tersedia di [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) dan [`docs/navlink-v1.1-spec.md`](./docs/navlink-v1.1-spec.md). Referensi benchmark arsitektur *clean-room* & keunggulan kompetitif Peta ada di [`docs/REFERENCE_BENCHMARK.md`](./docs/REFERENCE_BENCHMARK.md). Standar coding wajib (Clean Architecture + MVI, reusable `:core-ui`, `LangKeys` terpusat, minimal third-party library) ada di [`AGENTS.md`](./AGENTS.md) dan skill suite [`.agents/skills/ponytail/`](./.agents/skills/ponytail/SKILL.md), [`compose-kotlin-agent-skills`](./.agents/skills/compose-kotlin-agent-skills/SKILL.md), serta REA ([`reverse-engineer-anything`](./.agents/skills/reverse-engineer-anything/SKILL.md), [`crash-triage`](./.agents/skills/crash-triage/SKILL.md)).

Karena Google Maps tidak menyediakan API publik untuk membaca sesi navigasi aktif dan sandbox iOS memblokir pembacaan notifikasi lintas aplikasi, sistem memakai **Dual-Mode Ingestion** yang bertemu di kontrak data tunggal **`CanonicalNavState`**.

```mermaid
flowchart LR
    subgraph Android["Android Mode: Mirroring (\$0 API)"]
        GM_A["Google Maps Aktif"] --> NLS["NotificationListenerService"]
        NLS --> PARSER["3-Tier Parser + Perceptual Arrow Classifier + Signed OTA Config"]
        FGS["FGS connectedDevice + CompanionDeviceManager"] --- NLS
    end

    subgraph iOS["iOS Mode: Share-to-Engine"]
        GM_I["Google Maps Share"] --> SHARE["Share Extension (Lightweight)"]
        SHARE --> RES["Multi-Tier URL/Text Resolver"]
        RES --> FERRO["Ferrostar SDK (Swift/Rust) + Valhalla Proxy"]
        BG["CLBackgroundActivitySession + CB State Restoration"] --- FERRO
    end

    PARSER --> CNS["CanonicalNavState (KMP Shared)"]
    FERRO --> CNS
    CNS --> THROTTLE["Delta Throttler + HapticPolicy"]
    THROTTLE --> CODEC["NavLink Binary v1.1 Codec"]
    CODEC --> ADAPTER["WatchTransportAdapter"]

    ADAPTER --> WEAR["Wear OS (Compose)"]
    ADAPTER --> GARMIN["Garmin CIQ (Monkey C)"]
    ADAPTER --> APPLE["Apple Watch (watchOS)"]
    ADAPTER --> HUAWEI["Huawei Wear Engine"]
    ADAPTER --> ZEPP["Amazfit Zepp OS"]
    ADAPTER --> REPOST["Universal Re-Poster (Xiaomi/Generik)"]
```

### Tech Stack
| Layer | Teknologi | Catatan Arsitektur |
| :--- | :--- | :--- |
| **Shared Core** | **Kotlin Multiplatform (KMP)** | Pure domain logic saja: `CanonicalNavState`, `NavLink Binary v1.1` codec, `DeltaThrottler`, `HapticPolicy`, `ParserRuleEngine`. |
| **Android Native** | Kotlin, Jetpack Compose, `NotificationListenerService`, `CompanionDeviceManager`, `ProgressStyle` (API 36) | UI & OS lifecycle 100% native. |
| **iOS Native** | Swift, SwiftUI, `Share Extension`, `Ferrostar` Swift SDK, `CLBackgroundActivitySession`, `CoreBluetooth`, `WCSession` | Ferrostar dipasang langsung di layer Swift (tanpa paksa cinterop ke KMP common). |
| **Wearable Apps** | Wear OS (Compose), Garmin CIQ (Monkey C), watchOS (SwiftUI), Huawei Wear Engine / HarmonyOS Lite JS, Zepp OS JS, Universal Re-Poster | Satu antarmuka kontrak `WatchTransportAdapter`. |
| **Thin Backend** | Serverless API / Proxy + CDN + DB ringan | Routing proxy ke Stadia Maps Valhalla + Apple `App Attest`, Ed25519 Signed OTA Parser Config, quota/entitlement guard, anonymous telemetry ingest. |

---

## 3. Ringkasan PRD

### Functional Requirements (FR-01 s/d FR-08)
| ID | Modul | Ringkasan Spesifikasi & Penyesuaian Engineering |
| :--- | :--- | :--- |
| **FR-01** | **Android Notification Ingestion** | Membaca notifikasi `com.google.android.apps.maps` via 3 jalur: Standard Extras, Android 16 `ProgressStyle` (Live Updates), dan fallback `RemoteViews`. Klasifikasi panah memakai **perceptual template matching** (grayscale → crop → resize 24×24 → similarity match, lebih tahan DPI/dark-mode dibanding exact bitmap hash). Ruleset regex/template dimuat via **Signed OTA JSON Config (Ed25519)**. Target: parsing ≤ 250 ms, akurasi ≥ 98% pada 100 skenario persimpangan ID/EN. |
| **FR-02** | **iOS Share Extension & Engine** | `Share Extension` ringan (<120 MB RAM) mengekstrak koordinat via multi-tier resolver (HTTP redirect `maps.app.goo.gl`, HTML meta, fallback `public.plain-text`). Routing via **Ferrostar + Valhalla Proxy** dengan profil `motorcycle` (`use_tolls = 0`), auto-reroute saat off-route > 35 m ≥ 4 detik (dengan cooldown 15–20 detik untuk cegah billing loop). Target: rute siap ≤ 3,0 detik (4G), deviasi ≤ 10 m. |
| **FR-03** | **Pocket-Locked Survival Engine** | **Android:** `FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE` + `CompanionDeviceManager` + `onTimeout()` defensif (dilarang `dataSync`) + `ListenerWatchdog` (`requestRebind()`) + boot/update recovery (`BOOT_COMPLETED`/`MY_PACKAGE_REPLACED`) + Android Auto guard (`CarConnection`). *Catatan:* Mode Universal Re-Poster dipisah agar tidak klaim BLE `connectedDevice` tanpa hardware. **iOS:** `CLBackgroundActivitySession` + `CoreBluetooth` State Restoration (`willRestoreState:`). Target: 0 *silent kill* selama 90 menit layar terkunci. |
| **FR-04** | **WatchTransportAdapter** | Kontrak plugin tunggal (`connect()`, `sendNavFrame(bytes)`, `sendHaptic(code)`, `wakeApp()`, `closeApp()`, `observeConnectionState()`) dengan `WatchSessionState` FSM lengkap (`DISCONNECTED → HANDSHAKING (HELLO/HELLO_ACK) → READY → SESSION_STARTED → NAVIGATING ↔ SESSION_PAUSED → ARRIVED/SESSION_ENDED`), `connectionEpoch`, dan bidirectional `WATCH_COMMAND(STOP_NAVIGATION)`. Mencakup Wear OS, Garmin Connect IQ (transport divalidasi lewat spike SDK `transmit()` vs BLE GATT), Huawei Wear Engine, Amazfit Zepp OS, Apple Watch, dan Universal High-Contrast Re-Poster (dengan opsi panah ASCII; Fase 3 opsi SAF read-only `DocumentsProvider` `.rpk` Xiaomi Vela). |
| **FR-05** | **NavLink Binary v1.1 & Delta Throttling** | Protokol biner ringkas pengganti JSON mentah (120B). **Perbaikan framing:** wajib punya `protocolVersion`/opcode di `HDR`, `msgId` + `chunkIdx` + `totalChunks` di setiap chunk MTU 20B, ukuran field `DistTurn` aman untuk tol antar-kota (tanpa overflow 65,5 km), definisi eksplisit satuan `ETA`, batas panjang `StreetUTF8` yang konsisten dengan total chunk + `CRC16`. Delta throttling: kirim penuh saat manuver/nama jalan berubah, tick ringkas per 100 m (>500 m) / 50 m (150–500 m) / 10 m (≤150 m), heartbeat tiap 30 detik. |
| **FR-06** | **Glanceable HUD, AOD & Haptik** | Mode aktif latar `#000000`, maks 4 elemen (ikon panah ≥ 40% tinggi layar, jarak tebal, nama jalan maks 2 baris tanpa *marquee*, ETA/sisa jarak). Mode AOD patuh Wear OS: ≤ 15% piksel aktif, wireframe tanpa anti-aliasing, margin ≥ 10 px, *Wake-on-Approaching-Turn*. Pola haptik distingtif (belok kiri, belok kanan, putar balik/bundaran, tiba). |
| **FR-07** | **Diagnostics & OEM Battery Wizard** | Halaman diagnostik real-time (hijau/merah) untuk 6 prasyarat: koneksi BLE/jam, izin notifikasi/background location, pengecualian optimasi baterai, channel notifikasi Google Maps, *Pause app activity if unused*, dan status Live Updates Android 16. Dilengkapi `onResume` health check otomatis (`watch_link_dropped` & versi `required_minimum` non-blocking), `<queries>` eksplisit Android 11+ untuk Google Maps, watch companion apps, dan manager baterai OEM (`Build.MANUFACTURER`: Xiaomi, Samsung, OPPO/realme, vivo, Huawei/Honor, OnePlus, Asus) + uji *Pocket Lock Test* 10 detik. |
| **FR-08** | **On-Device Privacy & Telemetry** | Teks notifikasi, nama jalan, koordinat, dan URL Share **strict RAM-only** (dilarang ditulis ke SQLite/log/Crashlytics) dan langsung di-*evict* saat `STOP_TRIP`/`WATCH_COMMAND(STOP_NAVIGATION)`/`ARRIVED`. Sesi backend memakai *Zero-Login Device-Attested JWT* (tanpa wajib akun/`SIGNED_IN_ELSEWHERE` di Fase 1A–1B). Telemetri teknis anonim *opt-in* (model HP, OS, versi Google Maps, merek jam, enum `stoppedBy`, kode galat parser, latensi p95). |

### Non-Functional Requirements (NFR SLA Targets)
| Dimensi | Target SLA Rekayasa | Guardrail / Validasi |
| :--- | :--- | :--- |
| **Latensi End-to-End** | ≤ 800 ms (p95) BLE 5.x / Wear OS / watchOS / Huawei · ≤ 1.500 ms (p95) Garmin | Diukur dari event notifikasi/GPS hingga frame selesai dirender di jam. |
| **Baterai HP (Layar Terkunci)** | Android Mirroring: ≤ 1,5%/jam di atas Google Maps · iOS Engine: ≤ 7%–9%/jam total | Android Battery Historian & Xcode Energy Organizer (uji 60 menit). |
| **Baterai Smartwatch** | Wear OS / Apple Watch: ≤ 8%–12%/jam (AOD aktif) · Garmin / Huawei / Amazfit: ≤ 4%–6%/jam | Delta throttling BLE, AOD ≤ 15% piksel, GPS internal jam nonaktif. |
| **Auto-Reconnect** | ≤ 5 detik setelah gangguan sinyal singkat | Two-stage backoff `[300 ms, 1.000 ms]` → exponential `[2s, 4s]` + `staleEventTimeout = 30s` & `disconnectTimeout = 30s` tanpa menghapus instruksi belokan terakhir. |
| **Ketahanan Sinyal Lemah** | Rute aktif iOS berjalan lokal 100% selama di koridor rute | Hanya *reroute* luar jalur yang butuh jaringan (hingga peta offline Fase 3). |
| **App Footprint** | HP: ≤ 35 MB (Android) / ≤ 45 MB (iOS) · Jam: ≤ 5 MB (Wear OS) / ≤ 200 KB (Garmin CIQ) | Alokasi buffer statis di Garmin/Huawei Lite Wearable. |
| **Keamanan & Biaya** | Zero hardcoded API key di binary iOS; Ed25519 signature pada OTA config; non-backtracking regex (anti-ReDoS) | Backend proxy + Apple `App Attest` + per-device rate limit + global daily spend circuit breaker. |

### Model Monetisasi & Compliance
| Paket | Harga RI | Harga Global | Cakupan |
| :--- | :--- | :--- | :--- |
| **Gratis (Freemium)** | Rp 0 | \$0 | Pairing penuh, *Pocket Lock Test*, 5 trip/minggu (Android) atau 3 trip/bulan (iOS), panah dasar. |
| **Pro Bulanan** | Rp 29.000/bln | \$2,99/bln | Trip tanpa batas, autostart, profil motor/mobil/sepeda (iOS), Live Traffic (Stadia), tema kontras tinggi. |
| **Pro Tahunan** | Rp 199.000/thn | \$19,99/thn | Semua fitur Pro Bulanan + multi-jam + akses awal peta offline. |
| **Android Mirroring Pass** | Rp 69.000 *(sekali bayar)* | \$4,99 *(sekali bayar)* | Khusus Android Mirroring seumur hidup (biaya variabel \$0). Tidak mencakup routing cloud iOS/Traffic. |

**Checklist Store Compliance:**
- **Google Play:** Video demo FGS `connectedDevice`, deklarasi `ACCESS_FINE_LOCATION` (penegakan 27 Jan 2027) jika meminta lokasi, *Prominent Disclosure* sebelum akses notifikasi, tanpa `AccessibilityService`, tanpa langsung panggil `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- **Apple App Store:** `UIBackgroundModes` hanya `location` dan `bluetooth-central` (dilarang `external-accessory`), `Demo Mode` tanpa jam fisik + video uji perangkat nyata di Review Notes (Guideline 2.5.4), bebas klaim/merek dagang Google Maps melanggar Guideline 2.3.

### Open Decisions (Wajib Ditutup Sebelum Sprint 1)
- [ ] Konfirmasi target rilis resmi: **6 bulan GA** vs **8 bulan GA** (atau phasing 1A → 1B di bawah).
- [ ] Definisi pasti pemotongan kuota "1 trip" Freemium (saat start vs jarak/durasi minimum) dan penanganan *cancel*/reroute.
- [ ] Skema langganan lintas platform (terikat store masing-masing vs akun login + RevenueCat/backend) dan batas "multi-jam".
- [ ] Keputusan Android Mirroring MVP: **zero `ACCESS_FINE_LOCATION`** (haptik jarak tetap) vs haptik adaptif kecepatan berbasis GPS.
- [ ] UX iOS saat rute/ETA Valhalla (OSM) berbeda dari Google Maps (preview rute dulu vs *auto-start* 3 detik).
- [ ] Perilaku saat panggilan telepon/WA masuk (jeda Android Auto via `CarConnection` & stop dua arah dari jam via `WATCH_COMMAND(STOP_NAVIGATION)` sudah diputuskan di arsitektur v2).
- [ ] Klasifikasi event KPI anonim: *essential product analytics* vs *strict opt-in*.

---

## 4. Roadmap & Milestone Setiap Fase

> Strategi pemangkasan risiko: fokus pada reliabilitas *pocket-locked* dulu (alasan utama rating kompetitor < 4,0★), bukan memaksa 5 OS jam sekaligus di hari pertama.

### Fase 0 — De-Risking Spikes & Legal Onboarding *(Minggu 1–2)*
- [ ] Pendaftaran akun Developer/Enterprise: **Huawei Wear Engine Enterprise** (lead time 2–3 minggu), Apple Organization, Google Play Organization, Garmin Connect IQ, Zepp Developer.
- [ ] Spike PoC 1: Validasi transport **Garmin CIQ** (`transmit()` via SDK vs direct BLE MTU 20B) di Android & iOS fisik.
- [ ] Spike PoC 2: Uji reliabilitas resolver `maps.app.goo.gl` (redirect, consent page, fallback `public.plain-text`).
- [ ] Spike PoC 3: Uji **Android 16 `ProgressStyle`** + *perceptual arrow template matching* lintas DPI & dark/light mode.
- [ ] Spike PoC 4: Uji ketahanan **`CLBackgroundActivitySession`** layar terkunci 60 menit di iPhone fisik.
- [ ] Kunci spesifikasi **`NavLink Binary v1.1`** (framing chunk, `protocolVersion`, `DistTurn`, `ETA`, `CRC16`) + *golden test vectors* lintas bahasa.

#### Jobdesk Teknis per Role
| Role | Jobdesk & Detail Teknis | Deliverable / Artifact |
| :--- | :--- | :--- |
| **Lead Mobile Architect (KMP & Protocol)** | Susun spesifikasi biner `NavLink Binary v1.1`: bitfield `HDR` (`protocolVersion` + opcode `FULL`/`TICK`/`REROUTING`/`NAV_ENDED`/`PING`), chunk header (`msgId`/`chunkIdx`/`totalChunks`) untuk MTU 20B, `DistTurn` `uint32`/scaled encoding anti-overflow (>65,5 km), definisi eksplisit `ETA` (menit sisa), dan `CRC16-CCITT`; generate *golden test vectors* (hex/JSON) untuk Kotlin, Swift, Monkey C, dan JS. | `docs/navlink-v1.1-spec.md`, golden hex vectors |
| **Android & Wear OS Engineer** | PoC ekstraksi `Notification.ProgressStyle` (Android 16 API 36) + `Notification.getLargeIcon()` dengan normalisasi grayscale → crop bounding box → resize `24×24` → binarize → perceptual template match lintas `mdpi`–`xxxhdpi` & dark/light mode; verifikasi batas izin `CompanionDeviceManager` + `FGS connectedDevice` vs mode Re-Poster tanpa BLE. | PoC Android parser & laporan akurasi DPI |
| **iOS & watchOS Engineer** | PoC `Share Extension` (<120 MB RAM) resolver `maps.app.goo.gl` (HTTP `Location` redirect → HTML meta fallback → parsing `public.plain-text`); PoC `CLBackgroundActivitySession` + `CLLocationManager` (`allowsBackgroundLocationUpdates = true`, `pausesLocationUpdatesAutomatically = false`) saat layar terkunci 60 menit fisik. | PoC iOS Share + background log 60 mnt |
| **Wearable Multi-OS Engineer** | Benchmark latensi & reliability transport Garmin Connect IQ: `Communications.transmit()` (CIQ SDK) vs `Toybox.BluetoothLowEnergy` MTU 20B vs `makeWebRequest` (`127.0.0.1`) di Android & iOS fisik; audit *device compatibility list* Huawei Wear Engine iOS. | Laporan benchmark Garmin & matriks Huawei iOS |
| **Backend & DevOps Engineer** | Setup CI baseline, generate keypair Ed25519 untuk signing OTA config, evaluasi akun dev Stadia Maps Valhalla & alur verifikasi Apple `App Attest`; tracking pengajuan akun Enterprise (Huawei, Apple, Google, Garmin, Zepp). | CI pipeline skeleton, dokumen threat model & tracker akun |
| **Product Designer** | Wireframe HUD Glanceable 4-elemen (panah ≥ 40% tinggi layar, latar `#000000`, tanpa *marquee*), spesifikasi AOD (≤ 15% on-pixel ratio, margin ≥ 10 px), spesifikasi tabel pola haptik dasar. | Design spec Figma HUD/AOD/Haptic v1 |
| **QA & Field Test Engineer** | Kumpulkan 100+ raw dump notifikasi Google Maps real (ID & EN, Android 14/15/16, bundaran/exit tol/U-turn) sebagai *golden parser corpus*; siapkan matriks perangkat uji fisik (Xiaomi, Samsung, OPPO, iPhone, Garmin, Wear OS). | Golden corpus JSON/bitmap & test matrix |

- **Exit Gate:** 4 PoC lulus uji perangkat fisik, spesifikasi `NavLink v1.1` beku, semua pengajuan akun Enterprise terkirim.

### Fase 1A — Android RI MVP *(Bulan 1–3)*
- [ ] Inisialisasi repo & modul KMP `shared` (`CanonicalNavState`, `NavLink Binary v1.1` codec, `DeltaThrottler`, `HapticPolicy`, `ParserRuleEngine`).
- [ ] Android Mirroring Engine: `NotificationListenerService` + 3-tier parser (`extras`, `ProgressStyle`, `RemoteViews`) + perceptual arrow classifier.
- [ ] Signed OTA Parser Config service (Ed25519) + auto-rollback + anonymous parser failure alert.
- [ ] `CompanionDeviceManager` + `FGS connectedDevice` + **OEM Battery Wizard & Diagnostics** + *Pocket Lock Test* 10 detik.
- [ ] **Wear OS App** (Jetpack Compose + Ongoing Activity + AOD ≤ 15% + *Wake-on-Approaching-Turn*).
- [ ] **Universal High-Contrast Re-Poster** (layani Xiaomi/Redmi Watch, Amazfit, Fitbit, Huawei notifikasi dasar, generik; tanpa klaim `connectedDevice` palsu).
- [ ] Zero `ACCESS_FINE_LOCATION` (haptik jarak tetap) + *Prominent Disclosure* + Play Billing **Android Mirroring Pass** (sekali bayar).

#### Jobdesk Teknis per Role
| Role | Jobdesk & Detail Teknis | Deliverable / Artifact |
| :--- | :--- | :--- |
| **Lead Mobile Architect (KMP & Protocol)** | Bangun modul KMP `shared`: `CanonicalNavState`, `NavLinkCodec` v1.1 (encoder/decoder + chunker/reassembler), `DeltaThrottler`, `HapticPolicyEngine`, `ParserRuleEngine`, skema SQLDelight (`paired_devices`, `user_preferences`, `parser_ruleset_cache`, `entitlement_state` — strict no-PII), serta kontrak interface `WatchTransportAdapter`. | Modul `:shared` KMP + unit test golden vectors 100% pass |
| **Android & Wear OS Engineer** | Implementasi `NotificationListenerService` (coroutine debouncing/conflation), 3-tier parser (`Standard Extras`, `ProgressStyle`, `RemoteViews`), perceptual `Arrow-Pixel Classifier`, verifier Ed25519 OTA config + rollback ke bundled ruleset; `CompanionDeviceManager` + `FGS connectedDevice` + `onTimeout()` defensif (zero `ACCESS_FINE_LOCATION`); **Universal High-Contrast Re-Poster** (opsi ASCII `->`/`<-`/`^`, service terpisah tanpa klaim `connectedDevice`); **OEM Battery Wizard** (`Build.MANUFACTURER`) + **Diagnostics Dashboard** 6 indikator + *Pocket Lock Test* 10 dtk; **Wear OS App** (Compose, `MessageClient`/`DataClient`, `OngoingActivity`, AOD ≤ 15% wireframe + `Wake-on-Approaching-Turn`); Play Billing (**Android Mirroring Pass**) + *Prominent Disclosure*. | APK/AAB Android + Wear OS companion app |
| **Backend & DevOps Engineer** | Bangun **Signed OTA Parser Config API/CDN** (immutable versioned JSON + Ed25519 signature + canary rollout) dan **Anonymous Telemetry Ingest** (`google_maps_version_code`, `android_api`, `locale`, `extraction_tier`, `parser_error_code`, latensi p95 — strict PII scrubbing) + alert otomatis jika *parser fail rate* > 2%; CI/CD Android + Wear OS, deploy Play Console internal track, video demo FGS. | Endpoint OTA + Telemetry, alert rules, CI/CD workflow |
| **Product Designer** | Desain final Android Onboarding Wizard (panduan visual per OEM: Xiaomi HyperOS, Samsung One UI, OPPO ColorOS, vivo Funtouch, Huawei EMUI), layar Diagnostics hijau/merah, Wear OS Active/AOD HUD, dan kartu notifikasi kontras tinggi Re-Poster. | UI kit final Android & Wear OS + aset ilustrasi OEM |
| **QA & Field Test Engineer** | Automated unit test terhadap *golden corpus* (target ≥ 98% pada 100 skenario ID/EN), fuzz/corruption test `NavLink` (chunk drop, out-of-order, CRC mismatch), profiling Android Battery Historian 60 menit (target ≤ 1,5%/jam overhead HP, ≤ 8–12%/jam Wear OS AOD), uji jalan motor 60 menit layar terkunci di Xiaomi/Samsung/OPPO (0 *silent kill*). | Laporan uji corpus, Battery Historian & field test log |

- **Exit Gate:** Akurasi parser ≥ 98% di 100 skenario Google Maps ID/EN; uji jalan motor 60 menit layar terkunci (Xiaomi HyperOS, Samsung One UI, OPPO ColorOS) dengan 0 *silent kill*; Android Open Beta live di Play Store.

### Fase 1B — iOS Differentiator & Garmin / Apple Watch *(Bulan 4–6)*
- [ ] **Thin Backend Routing Proxy:** Proxy ke Stadia Maps Valhalla + Apple `App Attest` + quota/anti-abuse free tier + reroute cooldown + daily spend circuit breaker.
- [ ] iOS `Share Extension` ringan + Multi-Tier URL/Text Resolver + handoff App Group ke Main App.
- [ ] Integrasi **Ferrostar SDK (Swift)** + Valhalla (`motorcycle`, `use_tolls = 0`) + auto-reroute + `CLBackgroundActivitySession` + `CoreBluetooth` State Restoration.
- [ ] **Garmin Connect IQ App** (Monkey C, Android & iOS) — dukung seri baru & lama (mis. Fenix 6).
- [ ] **Apple Watch App** (watchOS 10+ SwiftUI, `WCSession` + Taptic Engine + fallback `updateApplicationContext`).
- [ ] Subscription Paywall: Pro Bulanan & Pro Tahunan (Play Billing + StoreKit 2) + *Demo Mode* iOS.
- [ ] Audit kepatuhan penuh & rilis **Play Store + App Store v1.0 GA**.

#### Jobdesk Teknis per Role
| Role | Jobdesk & Detail Teknis | Deliverable / Artifact |
| :--- | :--- | :--- |
| **Lead Mobile Architect (KMP & Protocol)** | Ekspor XCFramework KMP `shared` untuk iOS; finalisasi kontrak cross-platform `NavLink v1.1` & `entitlement_state`; review integrasi boundary Swift ↔ KMP dan Ferrostar Swift native (hindari Rust cinterop ganda di KMP common). | XCFramework `:shared` + ADR integrasi iOS/Ferrostar |
| **iOS & watchOS Engineer** | Implementasi **iOS Share Extension** (<120 MB RAM) + Multi-Tier URL/Text Resolver (`Location` redirect → HTML meta → `public.plain-text` geocode fallback) + App Group handoff; integrasi **Ferrostar SDK (Swift)** profil `motorcycle` (`use_tolls = 0`), auto-reroute off-route > 35 m ≥ 4 dtk + cooldown 15–20 dtk; `CLBackgroundActivitySession` + `CoreBluetooth` `willRestoreState:` (re-assign `peripheral.delegate` & scan Service UUID eksplisit); **Apple Watch App** (watchOS 10+ SwiftUI, `WCSession` `sendMessage` foreground + fallback `updateApplicationContext` & local haptic notification, Taptic Engine); **StoreKit 2** paywall + **Demo Mode** (tanpa jam fisik); `Info.plist` hanya `location` + `bluetooth-central` (dilarang `external-accessory`). | IPA iOS + Share Extension + watchOS app |
| **Wearable Multi-OS Engineer** | Bangun **Garmin Connect IQ App** (Monkey C, static memory allocation ≤ 200 KB footprint, zero-GC render loop, dukungan Fenix 6 lama & seri baru, decoder `NavLink v1.1` via transport hasil spike Fase 0, HUD 4-elemen + pola haptik) + adapter Garmin untuk Android & iOS. | Paket `.iq` Connect IQ + Garmin adapter (Android/iOS) |
| **Android & Wear OS Engineer** | Integrasi Subscription Paywall (**Pro Bulanan & Pro Tahunan** via Play Billing v7+), dukungan multi-jam di `WatchTransportAdapter` untuk Garmin Android, pembaruan paket kepatuhan Play Store. | Modul Billing Android + Garmin bridge |
| **Backend & DevOps Engineer** | Bangun **Thin Backend Routing Proxy** ke Stadia Maps Valhalla (zero hardcoded API key di binary client), verifikasi **Apple `App Attest`** / Play Integrity, ledger `device_quotas` (enforce 3 trip/bln iOS anti-reinstall bypass), per-device rate limiter, dan *global daily spend circuit breaker*; CI/CD iOS/watchOS TestFlight + packaging `.iq` Garmin. | Routing Proxy API, quota DB, TestFlight & `.iq` pipeline |
| **Product Designer** | Desain UX Share-to-Start iOS (tombol *Mulai di Smartwatch* + preview/auto-start 3 detik), watchOS HUD & peta cue Taptic, adaptasi layar Garmin MIP (low-color) & AMOLED, serta Paywall & alur *Demo Mode* untuk reviewer App Store. | UI spec iOS, watchOS, Garmin & paywall |
| **QA & Field Test Engineer** | Profiling Xcode Energy Organizer (target ≤ 7–9%/jam total iPhone), pengukuran latensi p95 (≤ 800 ms BLE 5.x/watchOS, ≤ 1.500 ms Garmin), uji auto-reconnect ≤ 5 dtk & koridor *underpass* tanpa sinyal, uji lapangan 45–90 menit iPhone + Garmin & Apple Watch, validasi submission App Store (Guideline 2.5.4 + 2.3), Play Store, & Connect IQ Store. | Energy/latency report, checklist compliance & sign-off GA |

- **Exit Gate:** Uji lapangan 45–90 menit iOS + Garmin/Apple Watch lulus; latensi p95 ≤ 800 ms (BLE 5.x / Wear OS / watchOS) & ≤ 1.500 ms (Garmin); lolos review App Store, Play Store, dan Garmin Connect IQ tanpa penolakan kebijakan.

### Fase 2 — Multi-Brand & UX Scale *(Bulan 7–9)*
- [ ] **Huawei Wear Engine** native app (Android + iOS bagi model terverifikasi).
- [ ] **Amazfit Zepp OS Mini App** + Side Service (fallback otomatis ke Re-Poster jika tidak terpasang).
- [ ] Haptik Adaptif Kecepatan (evaluasi berbasis demand pengguna & kesiapan deklarasi lokasi 2027).
- [ ] Dukungan parser tambahan: **Waze** dan **HERE WeGo**.
- [ ] iOS **Live Activities** + remote parser hotfix pipeline terotomasi.

#### Jobdesk Teknis per Role
| Role | Jobdesk & Detail Teknis | Deliverable / Artifact |
| :--- | :--- | :--- |
| **Wearable Multi-OS Engineer** | Bangun **Huawei Wear Engine Adapter** (`com.huawei.hms:wearengine` Android + `WearEngineSDK.framework` iOS dengan `getPeerDevice()` & allowlist model terverifikasi) + **HarmonyOS Lite JS/ArkTS Watch App**; bangun **Amazfit Zepp OS Mini App** + Side Service (`MessageBuilder`/`peerSocket`, deteksi konflik single-companion Zepp vs Gadgetbridge, auto-fallback ke Re-Poster). | App & adapter Huawei AppGallery + Zepp App Store |
| **Android & Wear OS Engineer** | Tambah parser **Waze** & **HERE WeGo** ke 3-tier pipeline dan OTA ruleset; implementasi **Haptik Adaptif Kecepatan** (`>60`, `25–60`, `<25 km/jam` → pemicu 400 m / 150 m / 50 m) lengkap dengan deklarasi kebijakan lokasi Google Play (penegakan 27 Jan 2027) jika diaktifkan. | Parser Waze/HERE + modul adaptive haptic Android |
| **iOS & watchOS Engineer** | Implementasi **iOS Live Activities** (`ActivityKit` sinkronisasi lock screen & Dynamic Island), Haptik Adaptif Kecepatan berbasis GPS Ferrostar, integrasi adapter Huawei iOS & Amazfit iOS. | Ekstensi Live Activities + bridge iOS Huawei/Amazfit |
| **Backend & DevOps Engineer** | Otomasi pipeline *remote parser hotfix* OTA (canary rollout 5% → 25% → 100% + auto-rollback); perluas dashboard telemetri per-merek jam & versi app peta (Google Maps, Waze, HERE). | Automated OTA rollout pipeline + dashboard v2 |
| **Product Designer** | Adaptasi HUD & haptik untuk layar Huawei GT/Fit/Ultimate & Amazfit (bulat & kotak), layout iOS Live Activities, dan UI pengaturan kustomisasi pola haptik adaptif. | Spesifikasi visual Huawei/Amazfit & Live Activities |
| **QA & Field Test Engineer** | Uji regresi penuh matriks **10 kombinasi HP × Jam** (termasuk Huawei Android/iOS & Amazfit), validasi parser Waze/HERE lintas locale, pantau rating toko (target ≥ 4,5★) & *crash-free* (≥ 99,5%). | Matrix regression report & release sign-off |

- **Exit Gate:** Uji regresi lintas 10 kombinasi HP × Jam lulus; rating toko rata-rata ≥ 4,5★.

### Fase 3 — Offline & Cost Optimization *(Bulan 10–12)*
- [ ] Mode navigasi **offline regional** (Ferrostar + OSM/Valhalla lokal) untuk area minim sinyal.
- [ ] Komplikasi *watch face* (Wear OS & watchOS) + mini peta vektor ringan untuk layar AMOLED.
- [ ] Evaluasi **hybrid self-hosted Valhalla** (khusus rute non-traffic) jika skala melewati 20K–50K MAU.
- [ ] Eksplorasi kemitraan resmi **Xiaomi Vela OS** (`.rpk` global).

#### Jobdesk Teknis per Role
| Role | Jobdesk & Detail Teknis | Deliverable / Artifact |
| :--- | :--- | :--- |
| **Lead Mobile Architect (KMP & Protocol)** | Desain arsitektur *regional offline tile manager* (download/checksum/expiry/storage quota) dan strategi *hybrid routing router* (Stadia Traffic vs self-hosted Valhalla non-traffic). | RFC offline tiles & hybrid routing architecture |
| **Android & Wear OS Engineer** | Mode navigasi mandiri opsional berbasis **Ferrostar Offline Maps** di Android untuk area minim sinyal; **Wear OS Watch Face Complications** + mini peta vektor ringan untuk layar AMOLED. | Fitur offline Android + Wear OS complications/minimap |
| **iOS & watchOS Engineer** | Integrasi **Valhalla lokal / offline regional packs** di iOS (background download & manajemen kuota storage); **watchOS WidgetKit Complications** + mini peta vektor ringan. | Fitur offline iOS + watchOS complications/minimap |
| **Wearable Multi-OS Engineer** | Eksplorasi & PoC **Xiaomi Vela OS Quick App (`.rpk`)** + `Interconnect Module` (tergantung kemitraan bisnis Xiaomi); optimasi render polyline/minimap ringan di layar AMOLED ber-RAM terbatas. | PoC `.rpk` Xiaomi Vela & benchmark minimap AMOLED |
| **Backend & DevOps Engineer** | Bangun CDN distribusi **regional OSM/Valhalla tile packs** (pipeline build bulanan otomatis); evaluasi & provisioning klaster **self-hosted Valhalla** (region SEA/ID) untuk rute non-traffic saat skala > 20K–50K MAU + monitoring cost/MAU. | Tile pack CDN pipeline + self-hosted Valhalla benchmark |
| **Product Designer** | UX manajemen unduhan peta offline (indikator ukuran MB & region), desain Watch Face Complications (ringkas & hemat baterai), dan mini vector map kontras tinggi. | Desain offline manager, complications & minimap |
| **QA & Field Test Engineer** | Uji berkendara *airplane mode* / area *blank-spot* dengan peta offline (reroute lokal 100%), benchmark storage & baterai mini-map AMOLED, audit COGS/MAU pada load test skala 20K–50K MAU. | Laporan uji offline & audit efisiensi biaya routing |

- **Exit Gate:** COGS routing terkendali pada skala target & navigasi koridor offline teruji di rute minim sinyal.

---

## 5. Out-of-Scope Eksplisit
- Fitur pelacakan kesehatan/kebugaran (detak jantung, tidur, langkah).
- Solusi yang menuntut *root*, *jailbreak*, atau ekstraksi kunci enkripsi perangkat.
- Samsung Galaxy Watch berbasis Tizen OS (Watch 3 ke bawah).
- Pemasaran fitur pembacaan otomatis notifikasi Google Maps di iOS di luar kawasan DMA Uni Eropa.

## 6. Protokol Pengujian Lapangan (Wajib Pra-Rilis)
Setiap kandidat rilis wajib lulus uji berkendara nyata **minimal 45 menit** dengan HP terkunci penuh di dalam saku/jaket (bukan sekadar simulator GPS) mencakup:
1. Bundaran bertingkat.
2. Dua belokan beruntun berjarak < 50 m.
3. Kehilangan sinyal di bawah jalan layang / *underpass*.
4. Panggilan telepon masuk saat navigasi aktif.
5. Keterbacaan layar smartwatch di bawah sinar matahari siang (≤ 2 detik sekali lirik).

## 7. Quick Start (Starter Template)

Struktur modul siap dikembangkan sesuai [`AGENTS.md`](./AGENTS.md):
- `:shared` — KMP pure domain core (`CanonicalNavState`, `NavLink Binary v1.1` codec/chunker/reassembler, `DeltaThrottler`, `HapticPolicyEngine`, centralized `LangKeys` + `id.json`/`en.json`, ports `DispatcherProvider`/`MonotonicClock`/`SafeLogger`/`WatchTransportAdapter`, + unit tests).
- `:core-ui` — Design tokens (`PetaColor`, `PetaDp`, `PetaShapes`, `PetaTypography`, `PetaTheme`) & komponen reusable (`PetaCard`, `PetaButton`, `PetaOutlineButton`, `PetaStatusRow`, `PetaDisclosureDialog`).
- `:core-platform` — Adapter OS Android (`AndroidDispatcherProvider`, `AndroidMonotonicClock`, `AndroidSafeLogger`, `OemManufacturer`).
- `:androidApp` — Thin host + edge-to-edge `MainActivity`, manual `AppContainer`, type-safe `PetaNavGraph`, dan contoh referensi strict MVI (`feature/home/` + `HomeViewModelTest.kt`).
- `:wearApp` — Starter Wear OS Compose HUD (`#000000` OLED, zero marquee, `isAmbient` wireframe mode, reuse `:shared` `LangKeys` & `:core-ui` tokens).
- `iosApp/CoreUI` — Local Swift Package mirroring `:core-ui` (`PetaColor`, `PetaSpacing`, `PetaRadius`, `PetaFont`, `PetaCard`, `PetaButton`, `PetaStatusRow`).
- `design/peta-navigation-ui.figcraft` — Acuan awal resmi UI/UX design pattern (3 halaman: `01 — Mobile App Screens` 6 layar `390×844` Dark OLED `#000000` + `#00E676`, `02 — Smartwatch HUD & AOD`, `03 — Design Tokens & Components` dengan 17 native `PetaTokens` variables).
- `wearables/garmin-ciq/` & `backend/` — Catatan starter & kontrak teknis menuju Fase 1A/1B.

Onboarding 1 perintah & verifikasi penuh:
```bash
./scripts/bootstrap.sh   # aktifkan .githooks, cek JDK/SDK, jalankan peta-guard.sh
./gradlew :shared:jvmTest :core-platform:testDebugUnitTest :androidApp:testDebugUnitTest \
  :core-ui:compileDebugKotlin :core-platform:compileDebugKotlin :androidApp:compileDebugKotlin :wearApp:compileDebugKotlin \
  :core-ui:lintDebug :core-platform:lintDebug :androidApp:lintDebug :wearApp:lintDebug --no-daemon
```

> Aturan satu pintu branching, format commit, unit test wajib, linter, dan approval PR ada di [`docs/WORKFLOW.md`](./docs/WORKFLOW.md) dan skill [`.agents/skills/dev-workflow/SKILL.md`](./.agents/skills/dev-workflow/SKILL.md). Budget ukuran binary, asset, dependency ceiling, dan guardrail baterai/runtime ada di [`docs/LIGHTWEIGHT_GUARDRAILS.md`](./docs/LIGHTWEIGHT_GUARDRAILS.md).

## 8. Lisensi
Proyek ini dilisensikan di bawah [MIT License](./LICENSE).
