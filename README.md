# Peta — Pocket-Locked Smartwatch Navigation (Android & iOS)

Aplikasi pendamping navigasi *turn-by-turn* lintas platform (**Android & iOS**) untuk smartwatch lintas merek saat layar ponsel terkunci di saku (*pocket-locked*).

- **BRD:** [Peta: Navigation on the smartwatch](./BRD%20-%20Peta%20Navigation%20on%20the%20smartwatch.docx) *(BRD awal)*
- **Visi Produk:** Menghubungkan kemudahan pencarian tujuan di Google Maps dengan panduan visual ringkas (≤ 2 detik sekali lirik) & haptik di pergelangan tangan — aman dari hujan/panas/jambret, hemat baterai, dan patuh kebijakan store.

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
| **FR-03** | **Pocket-Locked Survival Engine** | **Android:** `FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE` + `CompanionDeviceManager` + `onTimeout()` defensif (dilarang `dataSync`). *Catatan:* Mode Universal Re-Poster dipisah agar tidak klaim BLE `connectedDevice` tanpa hardware. **iOS:** `CLBackgroundActivitySession` + `CoreBluetooth` State Restoration (`willRestoreState:`). Target: 0 *silent kill* selama 90 menit layar terkunci. |
| **FR-04** | **WatchTransportAdapter** | Kontrak plugin tunggal (`connect()`, `sendNavFrame(bytes)`, `sendHaptic(code)`, `wakeApp()`, `closeApp()`, `observeConnectionState()`). Mencakup Wear OS, Garmin Connect IQ (transport perlu divalidasi lewat spike SDK `transmit()` vs BLE GATT), Huawei Wear Engine, Amazfit Zepp OS, Apple Watch, dan Universal High-Contrast Re-Poster (dengan opsi panah ASCII). |
| **FR-05** | **NavLink Binary v1.1 & Delta Throttling** | Protokol biner ringkas pengganti JSON mentah (120B). **Perbaikan framing:** wajib punya `protocolVersion`/opcode di `HDR`, `msgId` + `chunkIdx` + `totalChunks` di setiap chunk MTU 20B, ukuran field `DistTurn` aman untuk tol antar-kota (tanpa overflow 65,5 km), definisi eksplisit satuan `ETA`, batas panjang `StreetUTF8` yang konsisten dengan total chunk + `CRC16`. Delta throttling: kirim penuh saat manuver/nama jalan berubah, tick ringkas per 100 m (>500 m) / 50 m (150–500 m) / 10 m (≤150 m), heartbeat tiap 30 detik. |
| **FR-06** | **Glanceable HUD, AOD & Haptik** | Mode aktif latar `#000000`, maks 4 elemen (ikon panah ≥ 40% tinggi layar, jarak tebal, nama jalan maks 2 baris tanpa *marquee*, ETA/sisa jarak). Mode AOD patuh Wear OS: ≤ 15% piksel aktif, wireframe tanpa anti-aliasing, margin ≥ 10 px, *Wake-on-Approaching-Turn*. Pola haptik distingtif (belok kiri, belok kanan, putar balik/bundaran, tiba). |
| **FR-07** | **Diagnostics & OEM Battery Wizard** | Halaman diagnostik real-time (hijau/merah) untuk 6 prasyarat: koneksi BLE/jam, izin notifikasi/background location, pengecualian optimasi baterai, channel notifikasi Google Maps, *Pause app activity if unused*, dan status Live Updates Android 16. Disertai panduan visual spesifik `Build.MANUFACTURER` (Xiaomi, Samsung, OPPO/realme, vivo, Huawei) & uji *Pocket Lock Test* 10 detik. |
| **FR-08** | **On-Device Privacy & Telemetry** | Teks notifikasi, nama jalan, koordinat, dan URL Share **strict RAM-only** (dilarang ditulis ke SQLite/log/Crashlytics). Telemetri teknis anonim *opt-in* (model HP, OS, versi Google Maps, merek jam, kode galat parser, latensi p95). |

### Non-Functional Requirements (NFR SLA Targets)
| Dimensi | Target SLA Rekayasa | Guardrail / Validasi |
| :--- | :--- | :--- |
| **Latensi End-to-End** | ≤ 800 ms (p95) BLE 5.x / Wear OS / watchOS / Huawei · ≤ 1.500 ms (p95) Garmin | Diukur dari event notifikasi/GPS hingga frame selesai dirender di jam. |
| **Baterai HP (Layar Terkunci)** | Android Mirroring: ≤ 1,5%/jam di atas Google Maps · iOS Engine: ≤ 7%–9%/jam total | Android Battery Historian & Xcode Energy Organizer (uji 60 menit). |
| **Baterai Smartwatch** | Wear OS / Apple Watch: ≤ 8%–12%/jam (AOD aktif) · Garmin / Huawei / Amazfit: ≤ 4%–6%/jam | Delta throttling BLE, AOD ≤ 15% piksel, GPS internal jam nonaktif. |
| **Auto-Reconnect** | ≤ 5 detik setelah gangguan sinyal singkat | Exponential backoff (1s, 2s, 4s) tanpa menghapus instruksi belokan terakhir. |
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
- [ ] Perilaku saat Android Auto/CarPlay aktif, panggilan telepon/WA masuk, atau user mematikan navigasi dari layar jam.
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
- **Exit Gate:** 4 PoC lulus uji perangkat fisik, spesifikasi `NavLink v1.1` beku, semua pengajuan akun Enterprise terkirim.

### Fase 1A — Android RI MVP *(Bulan 1–3)*
- [ ] Inisialisasi repo & modul KMP `shared` (`CanonicalNavState`, `NavLink Binary v1.1` codec, `DeltaThrottler`, `HapticPolicy`, `ParserRuleEngine`).
- [ ] Android Mirroring Engine: `NotificationListenerService` + 3-tier parser (`extras`, `ProgressStyle`, `RemoteViews`) + perceptual arrow classifier.
- [ ] Signed OTA Parser Config service (Ed25519) + auto-rollback + anonymous parser failure alert.
- [ ] `CompanionDeviceManager` + `FGS connectedDevice` + **OEM Battery Wizard & Diagnostics** + *Pocket Lock Test* 10 detik.
- [ ] **Wear OS App** (Jetpack Compose + Ongoing Activity + AOD ≤ 15% + *Wake-on-Approaching-Turn*).
- [ ] **Universal High-Contrast Re-Poster** (layani Xiaomi/Redmi Watch, Amazfit, Fitbit, Huawei notifikasi dasar, generik; tanpa klaim `connectedDevice` palsu).
- [ ] Zero `ACCESS_FINE_LOCATION` (haptik jarak tetap) + *Prominent Disclosure* + Play Billing **Android Mirroring Pass** (sekali bayar).
- **Exit Gate:** Akurasi parser ≥ 98% di 100 skenario Google Maps ID/EN; uji jalan motor 60 menit layar terkunci (Xiaomi HyperOS, Samsung One UI, OPPO ColorOS) dengan 0 *silent kill*; Android Open Beta live di Play Store.

### Fase 1B — iOS Differentiator & Garmin / Apple Watch *(Bulan 4–6)*
- [ ] **Thin Backend Routing Proxy:** Proxy ke Stadia Maps Valhalla + Apple `App Attest` + quota/anti-abuse free tier + reroute cooldown + daily spend circuit breaker.
- [ ] iOS `Share Extension` ringan + Multi-Tier URL/Text Resolver + handoff App Group ke Main App.
- [ ] Integrasi **Ferrostar SDK (Swift)** + Valhalla (`motorcycle`, `use_tolls = 0`) + auto-reroute + `CLBackgroundActivitySession` + `CoreBluetooth` State Restoration.
- [ ] **Garmin Connect IQ App** (Monkey C, Android & iOS) — dukung seri baru & lama (mis. Fenix 6).
- [ ] **Apple Watch App** (watchOS 10+ SwiftUI, `WCSession` + Taptic Engine + fallback `updateApplicationContext`).
- [ ] Subscription Paywall: Pro Bulanan & Pro Tahunan (Play Billing + StoreKit 2) + *Demo Mode* iOS.
- [ ] Audit kepatuhan penuh & rilis **Play Store + App Store v1.0 GA**.
- **Exit Gate:** Uji lapangan 45–90 menit iOS + Garmin/Apple Watch lulus; latensi p95 ≤ 800 ms (BLE 5.x / Wear OS / watchOS) & ≤ 1.500 ms (Garmin); lolos review App Store, Play Store, dan Garmin Connect IQ tanpa penolakan kebijakan.

### Fase 2 — Multi-Brand & UX Scale *(Bulan 7–9)*
- [ ] **Huawei Wear Engine** native app (Android + iOS bagi model terverifikasi).
- [ ] **Amazfit Zepp OS Mini App** + Side Service (fallback otomatis ke Re-Poster jika tidak terpasang).
- [ ] Haptik Adaptif Kecepatan (evaluasi berbasis demand pengguna & kesiapan deklarasi lokasi 2027).
- [ ] Dukungan parser tambahan: **Waze** dan **HERE WeGo**.
- [ ] iOS **Live Activities** + remote parser hotfix pipeline terotomasi.
- **Exit Gate:** Uji regresi lintas 10 kombinasi HP × Jam lulus; rating toko rata-rata ≥ 4,5★.

### Fase 3 — Offline & Cost Optimization *(Bulan 10–12)*
- [ ] Mode navigasi **offline regional** (Ferrostar + OSM/Valhalla lokal) untuk area minim sinyal.
- [ ] Komplikasi *watch face* (Wear OS & watchOS) + mini peta vektor ringan untuk layar AMOLED.
- [ ] Evaluasi **hybrid self-hosted Valhalla** (khusus rute non-traffic) jika skala melewati 20K–50K MAU.
- [ ] Eksplorasi kemitraan resmi **Xiaomi Vela OS** (`.rpk` global).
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
