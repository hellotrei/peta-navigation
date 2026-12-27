# Arsitektur Sistem Dual-Mode — Spesifikasi Teknis Mikro

Dokumen ini adalah panduan implementasi *micromanagement-level* untuk **Arsitektur Sistem Dual-Mode & Tech Stack** di [`README.md`](../README.md) — mencakup kontrak data, *wire format* biner, *threading/memory budget*, *state machine*, *security guardrails*, dan aturan wajib code review. Perbandingan arsitektur *clean-room* & keunggulan kompetitif terhadap aplikasi referensi stabil ada di [`docs/REFERENCE_BENCHMARK.md`](./REFERENCE_BENCHMARK.md). Acuan visual awal *design pattern* & *design system* dikunci di [`design/peta-navigation-ui.figcraft`](../design/peta-navigation-ui.figcraft) (§7).

---

## 1. KMP Shared Core (`:shared`) — Kontrak Data, Protokol Biner & Concurrency

**Aturan batas keras:** `commonMain` **hanya** boleh berisi pure Kotlin domain logic. Dilarang memasukkan Android `Context`/`Bitmap`, iOS `CoreBluetooth`, atau memaksa Rust FFI (`Ferrostar`) masuk ke `commonMain` (cinterop ganda bikin build time & debugging jebol).

### 1.1 Kontrak `CanonicalNavState` (Strict RAM-Only)
```kotlin
data class CanonicalNavState(
    val sessionId: UShort,           // Random per sesi navigasi, buat deteksi sesi baru vs reroute
    val seq: UByte,                  // Monotonic wrap-around 0..255 untuk drop packet lama
    val maneuver: ManeuverCode,      // Enum 0x00..0x1F (STRAIGHT, TURN_LEFT, ROUNDABOUT_EXIT_1..4, dll.)
    val distToTurnMeters: UInt,      // WAJIB UInt (bukan UShort!), anti-overflow di tol > 65,5 km
    val remainingDistMeters: UInt,
    val etaMinutes: UShort,          // Menit sisa (clamp di 65535), bukan epoch timestamp
    val streetName: String,          // Sanitized UTF-8, strip emoji/control chars, max 23 byte (grapheme-safe)
    val haptic: HapticCode,          // NONE, LEFT, RIGHT, UTURN, ARRIVED
    val flags: UByte,                // Bitmask: ACTIVE | REROUTING | ARRIVED | NAV_ENDED | PING_TEST
    val monoTimestampMs: Long        // WAJIB monotonic clock (elapsedRealtime / systemUptime), BUKAN wall-clock
)
```
- **Kenapa `monoTimestampMs` wajib monotonic:** Wall-clock (`System.currentTimeMillis()`) bisa lompat mundur/maju saat sinkronisasi NTP/zona waktu dan merusak hitungan timeout/throttler.

#### 1.1.1 Canonical Maneuver Normalization & Fallback
- Upstream parser (Google Maps, Petal Maps, Waze, HERE, atau Valhalla) menghasilkan `60+` varian manuver (forks, on/off-ramps, multi-exit roundabout CW/CCW, merges).
- Layer `:shared` wajib menormalisasi seluruh varian tersebut secara deterministik ke **17 enum `ManeuverCode` 1-byte (`0x00..0x10`)** menggunakan tabel *fallback mapping* (contoh: `fork_left → KEEP_LEFT`, `on_ramp_normal_left → TURN_LEFT`, `roundabout_enter_ccw → ROUNDABOUT_EXIT_1`). Dengan begitu seluruh kelas smartwatch (termasuk Garmin `≤ 200 KB` dan Re-Poster ASCII) selalu merender ikon valid tanpa risiko *unknown-icon blank frame*.

### 1.2 Spesifikasi Byte `NavLink Binary v1.1` (Perbaikan Framing MTU 20B)
> Spesifikasi byte-level beku & tabel seluruh opcode (`FULL_NAV`, `DIST_TICK`, `STATUS_EVENT`, `PING_TEST`) tersedia di [`docs/navlink-v1.1-spec.md`](./navlink-v1.1-spec.md).

Versi awal di BRD gagal reassembly jika 1 chunk drop di MTU 20B Garmin. Pecah menjadi **2 lapisan**:

1. **Transport Chunk Header (2 byte di awal SETIAP paket BLE 20B — khusus jalur MTU sempit):**
   - `Byte 0`: `[ver:2][frameType:2][msgId:4]` (`ver = 01`, `frameType`: `00=SINGLE`, `01=FIRST`, `10=CONT`, `11=LAST`).
   - `Byte 1`: `[chunkIdx:4][totalChunks:4]` (maks 15 chunk; sisa **18 byte payload** per chunk).
   - Pada transport MTU besar (BLE 5.x ATT MTU ≥ 247B, Wear OS `MessageClient`, `WCSession`), kirim inner frame langsung tanpa chunking.
2. **Inner Frame Layout (Little-Endian, diakhiri `CRC16-CCITT` 2B):**
   - **`DIST_TICK` (`0x02`) — 14 byte inner (+ 2B chunk hdr = 16B → 1 paket tunggal Garmin):**
     `Opcode(1B) + Maneuver(1B) + DistTurn(4B uint32) + RemDist(4B uint32) + ETA_Min(2B uint16) + CRC16(2B)`
   - **`FULL_NAV` (`0x01`) — maks 40 byte inner (3 chunk di Garmin, 1 paket di BLE 5.x):**
     `Opcode(1B) + Maneuver(1B) + DistTurn(4B) + RemDist(4B) + ETA_Min(2B) + Haptic(1B) + Flags(1B) + StreetLen(1B) + StreetUTF8(0..23B) + CRC16(2B)`
   - **UTF-8 Truncation Guard:** Saat memotong `streetName` ke ≤ 23 byte, **dilarang** `slice(0..22)` mentah pada byte array (bisa membelah karakter multi-byte UTF-8 → render kotak/crash di Monkey C). Potong per *code point* sampai `byteCount <= 23`.

### 1.3 Concurrency, Capability Handshake, Timeout & Anti-Spam Haptic
- **Latest-Wins Conflation (Anti-Lag 30 Detik):** Jangan pernah pakai FIFO queue tak terbatas menuju BLE. Pakai 1-slot `MutableStateFlow` / `Channel(CONFLATED)` sehingga saat radio BLE sedang macet, frame lama otomatis ditimpa frame terbaru.
- **Reassembler di Watch:** Simpan **hanya 1** `activeMsgId` dalam buffer statis. Begitu `msgId` baru tiba, langsung buang buffer lama; pasang timeout reassembly `1500 ms`.
- **Capability Handshake & `connectionEpoch`:** Saat transport terhubung, tukar frame kontrol ringan `HELLO` / `HELLO_ACK` berisi `phoneAppVersion`, `watchAppVersion`, `protocolMin`, `protocolMax`, `connectionEpoch`, `supportsHapticCue`, `supportsMapSnapshot`, dan `maxMapBitmapWidth`. Naikkan `connectionEpoch` setiap kali sesi *reconnect*, lalu buang frame atau perintah jam yang membawa `connectionEpoch` lama — mencegah *stale frame* dan *crash* akibat rilis asinkron antara app HP dan jam di 5 toko aplikasi.
- **Konstanta Timeout & Two-Stage Backoff (Tervalidasi):**
  - `staleEventTimeout = 30_000 ms` (selaras dengan heartbeat `30_000 ms` `DeltaThrottler`).
  - `disconnectTimeout = 30_000 ms` (tahan tampilan belokan terakhir yang masih relevan saat sinyal terputus sesaat).
  - **Two-stage reconnect backoff:** burst cepat `[300 ms, 1_000 ms]` lalu exponential `[2_000 ms, 4_000 ms]` untuk mencapai target SLA auto-reconnect `≤ 5 detik`.
  - **Bluetooth UUID Standar:** BLE CCCD `00002902-0000-1000-8000-00805f9b34fb` dan Classic BT SPP `00001101-0000-1000-8000-00805f9b34fb` (hanya bila profil fallback diperlukan).
- **Hysteresis Haptic:** Simpan key `(maneuverHash, triggerStage)` (mis. `PRE_150M`, `FINAL_40M`). GPS bounce `42m → 39m → 41m → 38m` tidak boleh memicu getaran berulang untuk belokan yang sama.
- **CI Golden Vectors:** `shared/src/commonTest/resources/navlink_golden_vectors.json` berisi input struct + expected hex + chunk list + CRC16. **Wajib** lolos di test suite Kotlin, Swift, Monkey C, dan JS sebelum merge.

### 1.4 End-to-End Session Lifecycle, Arrival Gate & Bidirectional Stop
- **`WatchSessionState` FSM (Transisi Deterministik):**
  `DISCONNECTED → HANDSHAKING (HELLO / HELLO_ACK) → READY (PING / SETTINGS_UPDATE / SETTINGS_ACK) → SESSION_STARTED → NAVIGATING ↔ SESSION_PAUSED → ARRIVED / SESSION_ENDED` (dengan cabang `ERROR` dan perintah dua arah `WATCH_COMMAND`).
- **Canonical Session Event Stream (`:shared`):**
  `SESSION_STARTED`, `NAVIGATION_UPDATED`, `SESSION_PAUSED`, `SESSION_RESUMED`, `ARRIVED`, `SESSION_ENDED`, `ERROR`. Setiap event membawa `connectionEpoch` aktif sehingga transisi sesi lama otomatis diabaikan.
- **Deterministic Navigation Gate (Anti-Race Condition):**
  Sebelum memicu *reroute* atau menutup sesi, engine mengevaluasi state gate eksplisit: `NOT_NAVIGATING`, `NO_ACTIVE_ROUTE`, `REROUTE_IN_FLIGHT`, dan `AT_DESTINATION_GATE`. Status `REROUTE_IN_FLIGHT` menahan duplikasi request jaringan; status `AT_DESTINATION_GATE` mencegah *reroute* telat tepat saat pengguna sudah tiba di tujuan.
- **Bidirectional Stop & Immediate Zero-PII RAM Eviction:**
  Penghentian sesi dapat dipicu dari **HP** (`STOP_TRIP` dari notifikasi/UI) maupun dari **jam** (`WATCH_COMMAND(STOP_NAVIGATION)`). Catat hanya enum anonim `stoppedBy` (`PHONE | WATCH | ARRIVED | SOURCE_ENDED`), langsung **evict `CanonicalNavState` & cache rute dari RAM**, kirim `SESSION_ENDED`, dan lepaskan `FGS connectedDevice` / `CLBackgroundActivitySession` dalam waktu `≤ 15 detik`.

---

## 2. Android Mirroring Engine (`:androidApp`) — Detail Mikro OS & OEM

### 2.1 `NotificationListenerService` Ingestion Pipeline
- **Early Filter (di baris pertama `onNotificationPosted`):**
  ```kotlin
  if (sbn.packageName != "com.google.android.apps.maps") return
  if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
  if (!sbn.isOngoing) return
  ```
  Menyaring notifikasi promo/review/timeline Google Maps sebelum menyentuh parser.
- **Threading & Bitmap Ownership:** Ekstrak `Bundle` extras + copy `Icon` bitmap segera di callback, lalu lempar snapshot ke `Channel(CONFLATED)` pada `Dispatchers.Default`. **Jangan pernah** jalankan regex atau pemrosesan bitmap di binder/main thread.
- **Debounce `onNotificationRemoved`:** Google Maps sering *remove + repost* notifikasi dalam jeda 300–800 ms saat *rerouting* atau ganti segmen. Tunggu **debounce 5 detik** sebelum mengirim `NAV_ENDED` ke jam (batalkan timer jika notifikasi baru muncul).
- **`ListenerWatchdog` & Boot/Update Recovery:** Pasang `ListenerWatchdog` ringan (berbasis `JobService`, tanpa polling agresif) untuk memanggil `NotificationListenerService.requestRebind()` bila binding terputus setelah OEM *process kill*. Sertakan receiver `BOOT_COMPLETED` dan `MY_PACKAGE_REPLACED` agar kesiapan listener pulih otomatis pasca-reboot atau update aplikasi.
- **Dual Entry Link (Opsional Fase 3 Standalone):** Dukungan `ACTION_SEND` (`text/plain`) dan `ACTION_VIEW` (`geo:`, `maps.app.goo.gl`) dicadangkan di Android untuk mode navigasi offline mandiri Fase 3 (bukan keharusan di Fase 1A Mirroring).
- **Single-Activity Shell & `onResume` Health Check:** Shell Compose tunggal memulihkan metadata non-PII (`paired_devices` / companion association state) dan locale `LangKeys`. Setiap `onResume`, jalankan pemeriksaan cepat tanpa blocking UI: deteksi `watch_link_dropped`, cek status izin listener/baterai, serta pengecekan versi `required_minimum` non-blocking.

### 2.2 3-Tier Parser + Perceptual `Arrow-Pixel Classifier`
1. **Tier 1 (Android 16 / API 36 `Notification.ProgressStyle`):** Baca segmen/subtext langsung dari API `ProgressStyle` agar teks tidak bertumpuk saat *Live Updates* aktif. Untuk notifikasi live milik Peta sendiri, deklarasikan `POST_PROMOTED_NOTIFICATIONS` dan flag `android.requestPromotedOngoing` pada Android 16+.
2. **Tier 2 (`Standard Extras`):** Baca `EXTRA_TITLE`, `EXTRA_TEXT`, `EXTRA_SUB_TEXT`, `EXTRA_BIG_TEXT`, `EXTRA_TEXT_LINES`, dan `EXTRA_INFO_TEXT`. Normalisasi angka multi-locale (`1,2 km` vs `1.2 km`, `m`/`km`/`ft`/`mi`/`mnt`/`min`/`jam`/`hr`) menggunakan pola regex **non-backtracking** (hindari nested quantifiers `(a+)+` penyebab ReDoS). Schema `ParserRuleset` tetap *extensible* untuk sumber peta tambahan (Petal Maps, Waze, dan HERE WeGo di Fase 2).
3. **Tier 3 (`RemoteViews` fallback):** Inflate di isolated `Context` hanya jika Tier 1 & 2 gagal; wajib `try-catch(Throwable)` karena rawan error pada skin OEM.
4. **Perceptual Arrow Matching (Pengganti Exact Bitmap Hash):**
   - Render `largeIcon` ke pre-allocated `Bitmap` (hindari alokasi heap baru per detik).
   - Cek warna piksel sudut untuk mendeteksi dark/light theme → ekstrak alpha/luminance mask → invert jika perlu.
   - Hitung *tight bounding box* piksel aktif lalu crop (menghilangkan perbedaan padding/DPI `mdpi`–`xxxhdpi` dan OEM icon mask).
   - Resize ke `24×24`, binarize threshold `128` → pack ke `LongArray(9)` (576 bit).
   - Bandingkan *Hamming distance* (`(a xor b).countOneBits()`) terhadap kamus 16+ template (wajib bedakan **bundaran left-hand traffic Indonesia** vs right-hand traffic).
   - Threshold confidence: `1.0 - (minHamming / 576.0) >= 0.82`. Jika di bawah `0.82`, fallback ke keyword teks (`"Belok kiri"`, `"Putar balik"`, dll.) dan kirim telemetri anonim `ARROW_LOW_CONF`.

### 2.3 Signed OTA Parser Config (Ed25519) & Auto-Rollback
- Envelope: `{ schemaVersion, rulesetVersion, minAppVersion, payloadJson, signatureEd25519 }`.
- **Urutan wajib:** Verify Ed25519 memakai public key hardcoded di APK → cek `schemaVersion` & `minAppVersion` → baru parse JSON.
- **Auto-Rollback Circuit Breaker:** Jika ruleset OTA baru menghasilkan `≥ 5` *parse failure* berturut-turut pada notifikasi aktif, otomatis *blacklist* `rulesetVersion` tersebut di lokal dan rollback ke `bundled_ruleset.json`.

### 2.4 Background Survival & Pemisahan Service (Compliance Play Store)
| Mode Koneksi | Mekanisme Lifecycle | Larangan Keras |
| :--- | :--- | :--- |
| **BLE / SDK Watch** *(Wear OS, Garmin, Huawei)* | `CompanionDeviceManager.associate()` + `startObservingDevicePresence()` + `BluetoothDevice.createBond()` (atasi rotasi MAC RPA) → promosikan `FGS connectedDevice` + implementasi `Service.onTimeout()` (cleanup ≤ 15 dtk). | Dilarang pakai `FOREGROUND_SERVICE_TYPE_DATA_SYNC` (batas 6 jam di Android 15+); dilarang minta `ACCESS_FINE_LOCATION` di Fase 1A. |
| **Universal Re-Poster** *(Xiaomi, Redmi, Fitbit, generik)* | Berjalan murni dari `NotificationListenerService`. Post ulang ke `peta_reposter_channel`: set `setOnlyAlertOnce(false)` hanya saat `maneuver`/`haptic` berubah, dan `true` saat hanya tick jarak. | Dilarang start `FGS connectedDevice` jika tidak ada koneksi hardware BLE langsung ke app kita (rawan reject Play Store). |

- **Android Auto Guard:** Observe `CarConnection` (`androidx.car.app.connection`). Jika `CONNECTION_TYPE_PROJECTION` aktif, otomatis pause mirroring ke jam.
- **Android 11+ Explicit `<queries>` Contract:** Daftarkan package visibility eksplisit di `AndroidManifest.xml` agar deteksi companion app dan deep-link **OEM Battery Wizard** selalu tembus:
  - **Peta:** `com.google.android.apps.maps`
  - **Watch Companion Apps:** `com.huawei.health`, `com.xiaomi.wearable`, `com.mi.health`, `com.huami.watch.hmwatchmanager`, `com.garmin.android.apps.connectmobile`
  - **OEM Battery/Autostart Managers:** Xiaomi/MIUI, Samsung One UI, ColorOS/OPPO, OnePlus, vivo, iQOO, Huawei, Honor, dan Asus.
- **Platform & Anti-Bloat Boundaries (Wajib):**
  - Pertahankan **`minSdk = 26`** (Android 8.0+) — dilarang menaikkan ke `minSdk = 32` yang memotong pengguna komuter Android 8–11 di Indonesia.
  - **Single-Purpose Navigation Focus:** Dilarang memasukkan fitur di luar domain navigasi (VoIP Caller ID, hidden Contact SyncAdapter, atau offline Voice Notes ASR monolith) ke dalam repo inti agar permukaan izin tetap minimal (zero kontak/mic/kamera/background location di Fase 1A) dan ukuran APK jauh di bawah batas `35 MB`.

---

## 3. iOS Share-to-Engine (`:iosApp`) — Detail Mikro Sandbox & Background

### 3.1 Share Extension (Hard Cap ~120 MB RAM — Anti-Jetsam Kill)
- **Aturan keras:** Target Share Extension **dilarang** me-link `Ferrostar`, `CoreBluetooth`, atau KMP `shared`. Hanya `Foundation` + `UniformTypeIdentifiers`.
- Baca `UTType.url` **dan** `UTType.plainText` dari `NSExtensionItem.attachments`.
- **Multi-Tier Resolver (Total timeout keras: `2.5s`):**
  1. Direct regex koordinat (`@lat,lng`, `!3dlat!4dlng`, `q=lat,lng`, Plus Code).
  2. Untuk `maps.app.goo.gl`: pakai `URLSession` dengan `URLSessionTaskDelegate.urlSession(_:task:willPerformHTTPRedirection:...)` untuk menangkap header `Location` **tanpa** men-download body HTML penuh.
  3. Jika redirect terkena consent/HTML tanpa koordinat di URL: lakukan HTTP GET dengan cap `Range: bytes=0-65535`, ekstrak `center=lat%2Clng` dari meta `og:image`.
  4. Jika tetap gagal: simpan `plainText` (nama tempat + alamat) ke **App Group** (`group.id.peta.nav`) agar Main App memanggil `/v1/geocode` di Backend Proxy.
- Handoff ke Main App via App Group file/JSON + URL scheme `peta://navigate?id=<uuid>` (sediakan tombol manual + local notification fallback jika iOS menahan auto-open).

### 3.2 Ferrostar + Valhalla Engine (Native Swift)
- Integrasikan `FerrostarCore` langsung di Swift dengan custom `RouteRequestGenerator` mengarah ke **Backend Routing Proxy** (jangan pernah hardcode API key Stadia di client).
- Parameter costing motor Indonesia:
  ```json
  {
    "costing": "motorcycle",
    "costing_options": {
      "motorcycle": { "use_tolls": 0.0, "use_highways": 0.3, "use_trails": 0.0 }
    }
  }
  ```
- **Anti-Loop Reroute Guard (Urban Canyon Jakarta):** Trigger reroute hanya jika seluruh syarat terpenuhi:
  `distanceFromPolyline > 35m` **AND** `durationOffRoute >= 4s` **AND** `location.horizontalAccuracy <= 25m` **AND** `timeSinceLastReroute >= 15s` **AND** `sessionRerouteCount < 15`.

### 3.3 `CLBackgroundActivitySession` & `CoreBluetooth` State Restoration
- `CLLocationManager`: `desiredAccuracy = kCLLocationAccuracyBestForNavigation`, `activityType = .automotiveNavigation`, `allowsBackgroundLocationUpdates = true`, `pausesLocationUpdatesAutomatically = false`. Simpan strong reference `CLBackgroundActivitySession()` saat navigasi jalan, dan **wajib** `.invalidate()` saat `NAV_ENDED`/`ARRIVED` (indikator biru wajib mati agar lolos Guideline 2.5.4).
- `CBCentralManager`: wajib init di dedicated serial `DispatchQueue` dengan `CBCentralManagerOptionRestoreIdentifierKey`.
- Di `centralManager(_:willRestoreState:)`: ekstrak `CBCentralManagerRestoredStatePeripheralsKey` → **wajib set ulang `peripheral.delegate = self`** → panggil `connect(peripheral)` jika `.disconnected`.
- Background scan **wajib** menyertakan `[CBUUID]` eksplisit (`scanForPeripherals(withServices: nil)` diblokir diam-diam saat layar mati).
- **BLE Write Backpressure:** Cek `peripheral.canSendWriteWithoutResponse`; jika `false`, **jangan antri** — set `hasPendingFrame = true` lalu kirim `CanonicalNavState` terbaru saat callback `peripheralIsReady(toSendWriteWithoutResponse:)` terpanggil.

---

## 4. Wearable Layer — Detail Mikro per OS Jam

| Ekosistem | Transport & Lifecycle Kritis | Aturan UI / Memori / Baterai |
| :--- | :--- | :--- |
| **Wear OS** *(Compose)* | `MessageClient` (frame biner `NavLink v1.1` latensi rendah + channel kontrol `connectionEpoch` handshake & stop-navigation command; tanpa Base64 raster JSON) + `DataClient` (preferensi saja). Wajib pasang **`OngoingActivity`** agar ikon navigasi nempel di watch face & angkat pergelangan langsung balik ke HUD. | `AmbientLifecycleObserver`: on-pixel ratio **≤ 15%**, wireframe stroke `2dp` tanpa fill solid, `antiAlias = false` di low-bit screen, **jangan geser piksel manual** (OS handle burn-in shift), margin aman ≥ 10 px (layar bulat pakai inset `14.6%`). Wake-on-Turn pakai wake lock singkat 5–8 dtk lalu release. |
| **Apple Watch** *(watchOS 10+)* | Cek `WCSession.isReachable`: `true` → `sendMessageData(bytes)`; `false` (layar tidur) → `updateApplicationContext` + trigger local `UNNotificationRequest` seketika untuk event belokan kritis agar Taptic bergetar. | Pakai `WKInterfaceDevice.current().play(...)` dengan scheduler presisi untuk membedakan ritme kiri (2 ketukan × 3) vs kanan (ketukan rapat). |
| **Garmin Connect IQ** *(Monkey C)* | Validasi di Fase 0: `Communications.transmit()` (via Garmin Connect) vs BLE GATT 20B. Jangan bergantung pada HTTP `127.0.0.1` di iOS. | **Heap ekstrem (28–128 KB di Fenix 6 lama):** Pre-allocate 1 `ByteArray` statis; **zero allocation** di `onUpdate(dc)`; render panah dari **array poligon integer** (`dc.fillPolygon()`) bukan PNG bitmap; redraw hanya via `WatchUi.requestUpdate()` saat frame berubah. Fase 3 dapat menambahkan *compact vector route-preview payload* opsional khusus seri AMOLED (`≤ 200 KB`). |
| **Huawei, Amazfit & Xiaomi Vela** *(Fase 2–3)* | Huawei: cek `getPeerDevice()` + model allowlist iOS sebelum P2P. Amazfit: `MessageBuilder`/`peerSocket` + deteksi konflik *single-companion* (Zepp vs Gadgetbridge). Xiaomi Vela (Fase 3): **SAF Read-Only `DocumentsProvider`** (`MANAGE_DOCUMENTS`) untuk mengekspos paket `.rpk` read-only ke Mi Fitness tanpa *sideloading* ADB oleh user. | Auto-fallback ke Universal Re-Poster di Android jika companion watch app belum terinstal (solusi Hari-1 untuk Xiaomi/Redmi Watch). |

- **Offline Regional Packs (Fase 3):** Gunakan binary *ADM1 region locator* ringkas (mis. `IDN-ADM1`) dan unduhan *resumable* file `.part` melalui `JobService` (`RUN_USER_INITIATED_JOBS`) lengkap dengan verifikasi checksum SHA-256 sebelum aktivasi lokal.

---

## 5. Thin Backend & Security Guardrails (`:backend`)

Cukup **1 layanan ringan** (Cloudflare Workers atau Go/Hono + Postgres + R2/CDN) dengan **4 endpoint** — **tanpa database akun pengguna wajib** pada Fase 1A/1B (menggunakan *Zero-Login Device-Attested Session*, bukan alur `password/OAuth → exchange → session` dengan kickout `SIGNED_IN_ELSEWHERE`):

1. **`POST /v1/attest/session`** — Terima Apple `App Attest` assertion / Play Integrity token + challenge nonce → verifikasi kriptografis → keluarkan short-lived JWT (`exp: 15m`, klaim `deviceHash` & `tier`).
2. **`POST /v1/route` & `POST /v1/geocode`** — Validasi JWT → cek kuota `device_quotas` di DB (free tier iOS: 3 trip/30 hari dihitung per `sessionId` baru, bukan per reroute; rate limit `4 req/mnt` & maks `15 reroute/sesi`) → proxy ke Stadia Maps Valhalla pakai server-side API key → cek **global daily spend counter** (soft-alert 70%, hard circuit breaker / downgrade ke non-traffic di 95%).
3. **`GET /v1/config/parser`** — Serve static JSON immutable dari CDN (`ETag`, `Cache-Control: max-age=3600`) dengan header `X-Peta-Signature` (Ed25519) + dukungan canary rollout (5% → 25% → 100%).
4. **`POST /v1/telemetry`** — Batch JSON ≤ 10 KB dengan **strict allowlist schema** di API gateway (langsung *reject* HTTP 400 jika ada field `street`, `address`, `lat`, `lng`, `url`, `title` sebagai *defense-in-depth* anti-PII leak).

---

## 6. Guardrail Engineering & CI/CD (Wajib Ditegakkan di PR)

- **Zero PII Logging Enforcement:** Pasang rule Detekt/Android Lint (Android) & SwiftLint (iOS) yang **memblokir build** jika ada panggilan `Log.d`/`println`/`Crashlytics.log` langsung di package `parser`, `share_extension`, atau `ferrostar` (semua log wajib lewat `SafeLogger` yang hanya menerima enum/kode error & angka anonim).
- **Automated Guardrails & Size Gate di CI:** Ditegakkan otomatis oleh `scripts/peta-guard.sh` (14 cek POSIX: maks `25` non-test deps di `libs.versions.toml`, zero hardcoded versions, maks `400` baris/file produksi, larangan API berbahaya/PII logging) dan `scripts/size-guard.sh` (fail PR jika Android AAB > `35 MB`, iOS IPA > `45 MB`, Wear OS APK > `5 MB`, atau Garmin `.prg` > `200 KB`; baseline R8 terverifikasi: **`963.6 KB`** Android / **`1.22 MB`** Wear OS).
- **Parser Health Alert:** Dashboard monitoring agregasi `(google_maps_version_code, android_api, locale, tier_used)` → trigger alert jika `tier3_fallback_rate > 2%` atau `arrow_low_conf_rate > 5%` supaya hotfix OTA ruleset bisa didorong dalam hitungan jam.

---

## 7. UI/UX Design Pattern & Visual Baseline (Locked)

Acuan resmi awal *design pattern* dan *component library* **Peta Navigation** dikunci di [`design/peta-navigation-ui.figcraft`](../design/peta-navigation-ui.figcraft) (**5 halaman**, **17 native `PetaTokens` variables**), tersinkronisasi 1:1 dengan `:core-ui` (`PetaTokens.kt`, `PetaComponents.kt`) dan `iosApp/CoreUI`.

### 7.1 Kontrak Sistem Visual (`PetaTokens`)
- **Canvas & Surfaces:** Dark OLED pitch black (`#000000`), grouped cards (`#111418`, radius `20dp`, hairline border `1dp` `#2B323D`), elevated modal sheets (`#181D24` / `#1A1F26`, radius `28–30dp`).
- **Signature Accent & Status:** Primary CTA & active HUD Neon Emerald (`#00E676`, on-accent `#00210E`), status OK (`#00E676`), warning/setup (`#FFC400`), error (`#FF5252`).
- **Tipografi & Navigasi:** Font `Inter` (`Regular` 400 / `SemiBold` 600 / `Bold` 700; HUD jarak `46–52sp Bold`), dan **Floating Pill Bottom Navigation** 3 tab (`Beranda`, `Koneksi`, `Pengaturan`).

### 7.2 Inventori Layar Terkunci (`Page 1: 01 — Mobile App Screens`)
| # | Layar (`390×844`) | Pola & Konten Utama |
| :--- | :--- | :--- |
| **01** | **Welcome & Watch Picker** | Dual-watch hero (round + squircle), *zero-login*, CTA `Hubungkan Smartwatch`, opsi merek jam lain, `Mode Re-Poster Universal`, dan `Mode Demo`. |
| **02** | **Nearby Watches Modal** | Elevated modal sheet pemindaian BLE/Companion (`Galaxy Watch 7`, `Garmin`, `HUAWEI`, `Amazfit`, `Redmi Watch`) + aksi `Lewati` / `Memindai...`. |
| **03** | **Connection & Readiness** | Ringkasan `Ponsel` vs `Smartwatch`, peringatan *zero-GPS* Fase 1A (fokus Akses Notifikasi & baterai OEM), wizard *Peta NavLink*, `Uji Ping Kunci Layar (10 dtk)`, dan toggle `Universal Re-Poster`. |
| **04** | **Home Dashboard** | Header `Peta` + watch status pill, centered live OLED watch hero, toggle `Auto-Start Mirroring`, quick card `Mirroring Android ($0 API)`, bento 2 kolom (`Perangkat` & `Diagnostik OEM 6/6`), dan kartu status mirroring. |
| **05** | **Settings** | 3 grup berbahasa ramah user awam (`Paket & Langganan`, `Jam & Navigasi`, `Aplikasi & Privasi`) dengan **9 ikon vektor unik `24×24` center-to-center** di dalam badge lingkaran `34dp` (tanpa duplikasi, tanpa jargon teknis). |
| **06** | **Prominent Disclosure Modal** | Bottom sheet kepatuhan Play Store untuk izin Akses Notifikasi (RAM lokal, tanpa simpan nama jalan/alamat/GPS) + CTA `Lanjutkan` / `Nanti saja`. |

### 7.3 Wearable HUD & Re-Poster Terkunci (`Page 2: 02 — Smartwatch HUD & AOD`)
- **Wear OS Active HUD (`384×384`):** Latar `#000000`, panah ≥ 40% tinggi layar, jarak tebal `#00E676`, nama jalan maks 2 baris tanpa *marquee*, tombol stop `WATCH_COMMAND(STOP_NAVIGATION)`.
- **Wear OS Ambient / AOD (`384×384`):** Wireframe stroke `2dp` tanpa fill solid, on-pixel ratio `≤ 15%`, margin aman `≥ 10px` (OS tangani pergeseran anti burn-in).
- **Garmin Connect IQ (`≤ 200 KB`):** Panah poligon integer (tanpa PNG), zero-GC render loop, `DIST_TICK` `14B` = 1 chunk MTU `20B`.
- **Universal Re-Poster Cards:** Kartu kontras tinggi **Mode Unicode** (`← 150 m · Jl. Sudirman`) dan **Mode ASCII Fallback** (`<- 150 m | Jl. Sudirman`, nonaktifkan OpenType `calt`/`liga` saat preview) untuk Xiaomi/Redmi/Fitbit.

### 7.4 Watch Display & Customization Terkunci (`Page 4: 04 — Watch Display & Customization`)
| # | Layar (`390×844`) | Mode & Fokus Utama |
| :--- | :--- | :--- |
| **07** | **Watch Display · Ringkas** | `Mirroring Maps` *(Zero-GPS Fase 1A)* · mode `Ringkas` (bulat) dengan panah belok, jarak `#00E676`, nama jalan 2 baris, ETA, dan badge pengingat getar `150 m` / `40 m` + grid 2×2 `Teks & Warna`, `Info di Layar`, `Getaran Belokan`, `Hemat Layar`. |
| **08** | **Watch Display · HUD Jalur** | `Mirroring Maps` · `HUD` sub-gaya `Jalur`: perspektif jalur melengkung Neon Emerald + 3 chevron arah + rider puck + pill `CanonicalNavState` (`2,4 km` & `7 mnt`, tanpa GPS/kamera/speedometer palsu). |
| **09** | **Watch Display · HUD Kapsul** | `Mirroring Maps` · `HUD` sub-gaya `Kapsul`: 3 kapsul vertikal (`2,4 km`, hero `150 m / 7 mnt`, getar `150m / 2/4`) + 2 toggle inline (`Tampilkan ETA di tengah`, `Nama jalan di bawah`). |
| **10** | **Watch Display · HUD Dial** | `Rute Peta` *(Fase 1B Turn-by-Turn)* · `HUD` sub-gaya `Dial`: cincin progres radial halus (Cyan sisa segmen, Amber jendela getar, Emerald progres belokan) + 2 toggle inline (`Progres jarak di cincin`, `Nama jalan di bawah`). |
| **11** | **Watch Display · Mode Peta (Kotak)** | `Rute Peta` · mode `Peta` pada bezel squircle (`HUAWEI Watch Fit 3`) dengan peta vektor gelap + grid penuh `Sesuaikan Tampilan` (`Mode & Peta`, `Teks & Warna`, `Info di Layar`, `Getaran Belokan`, `Hemat Layar`, `Satuan Jarak`). |
| **12** | **Pilih Model Jam (Modal)** | Modal multi-brand (`Wear OS`, `Garmin Connect IQ`, `HUAWEI & Amazfit`) dengan pemilih bentuk `Bulat`/`Kotak`, indikator aktif emerald, tombol `×` & scroll hint `⌄` terpisah tanpa tabrakan teks. |

### 7.5 Customization, Guides & Edge-Case States Terkunci (`Page 5: 05 — Customization & Guides`)
| # | Layar (`390×844`) | Peran & Fokus Utama |
| :--- | :--- | :--- |
| **13** | **Teks & Warna** | Mini preview OLED bulat, ukuran teks (`Normal`/`Besar`), 4 aksen kontras tinggi (`Emerald`, `Cyan`, `Amber`, `Putih`), toggle `Nama jalan 2 baris` & `Huruf tebal pada jarak`. |
| **14** | **Info di Layar** | Checklist 5 elemen `CanonicalNavState` (jam, ETA, sisa jarak, urutan belokan, badge pengingat getar `150m/40m`) + panduan keterbacaan `≤ 2 detik`. |
| **15** | **Mode & Peta *(Fase 1B)*** | Preview peta squircle + kompas `U`, orientasi (`Ikuti Arah`/`Utara di Atas`), zoom (`Jauh`/`Sedang`/`Dekat`), gaya (`Gelap`/`Kontras`/`Hemat`), auto-AOD & sembunyikan label kecil. |
| **16** | **Panduan Bergambar (OEM)** | Tab merek (`Xiaomi`, `Samsung`, `OPPO`, `vivo`), ilustrasi layar baterai ponsel dengan sorotan `Tanpa batasan` & tap target bersih, langkah `1/3`, CTA `Lewati` / `Lanjut`. |
| **17** | **Status & Pemulihan** | 4 kartu nyata ramah pengguna awam: `Izin notifikasi mati`, `Koneksi jam terputus`, `Aturan baca dikembalikan` (`Aman · v1.0`), dan empty state `Belum ada jam terpasang`. |
| **18** | **Pratinjau Penuh *(Bulat & Kotak)*** | Switch `Bulat`/`Kotak`/`AOD`, hero preview `256×256`, thumbnail selector 4 gaya (`Ringkas`, `Jalur`, `Kapsul`, `Dial`), kartu paritas kotak/AOD, CTA `Uji Getar` & `Putar Simulasi`. |

### 7.6 Aturan Wajib Design Pattern untuk Contributor
1. **Center-to-Center Icon Box:** Seluruh ikon vektor wajib berada dalam frame `24×24` dengan pusat geometri tepat di `(12, 12)`. Offset di dalam badge lingkaran dihitung otomatis: `(badgeSize - 24 * iconScale) / 2`.
2. **Satu Ikon Unik per Menu:** Dilarang menduplikasi ikon yang sama pada baris menu berbeda di satu layar (contoh: `Pengaturan` memiliki 9 ikon berbeda untuk 9 baris).
3. **Copywriting Ramah User Awam (`LangKeys`):** Istilah teknis internal (`Ed25519`, `AOD`, `Zero-PII`, `LangKeys`, `NavLink`, `OTA`) hanya boleh tampil di dokumentasi/halaman diagnostik — label menu utama wajib memakai Bahasa Indonesia sehari-hari (mis. `Bahasa & Tampilan`, `Privasi & Keamanan`, `Pembaruan Otomatis`, `Agar Koneksi Tetap Stabil`).
