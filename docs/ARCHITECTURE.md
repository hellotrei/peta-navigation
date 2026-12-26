# Arsitektur Sistem Dual-Mode — Spesifikasi Teknis Mikro

Dokumen ini adalah panduan implementasi *micromanagement-level* untuk **Arsitektur Sistem Dual-Mode & Tech Stack** di [`README.md`](../README.md) — mencakup kontrak data, *wire format* biner, *threading/memory budget*, *state machine*, *security guardrails*, dan aturan wajib code review. Perbandingan arsitektur *clean-room* & keunggulan kompetitif terhadap aplikasi referensi stabil ada di [`docs/REFERENCE_BENCHMARK.md`](./REFERENCE_BENCHMARK.md).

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

### 1.3 Concurrency, Throttling & Anti-Spam Haptic
- **Latest-Wins Conflation (Anti-Lag 30 Detik):** Jangan pernah pakai FIFO queue tak terbatas menuju BLE. Pakai 1-slot `MutableStateFlow` / `Channel(CONFLATED)` sehingga saat radio BLE sedang macet, frame lama otomatis ditimpa frame terbaru.
- **Reassembler di Watch:** Simpan **hanya 1** `activeMsgId` dalam buffer statis. Begitu `msgId` baru tiba, langsung buang buffer lama; pasang timeout reassembly `1500 ms`.
- **Hysteresis Haptic:** Simpan key `(maneuverHash, triggerStage)` (mis. `PRE_150M`, `FINAL_40M`). GPS bounce `42m → 39m → 41m → 38m` tidak boleh memicu getaran berulang untuk belokan yang sama.
- **CI Golden Vectors:** `shared/src/commonTest/resources/navlink_golden_vectors.json` berisi input struct + expected hex + chunk list + CRC16. **Wajib** lolos di test suite Kotlin, Swift, Monkey C, dan JS sebelum merge.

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

### 2.2 3-Tier Parser + Perceptual `Arrow-Pixel Classifier`
1. **Tier 1 (Android 16 / API 36 `Notification.ProgressStyle`):** Baca segmen/subtext langsung dari API `ProgressStyle` agar teks tidak bertumpuk saat *Live Updates* aktif.
2. **Tier 2 (`Standard Extras`):** Baca `EXTRA_TITLE`, `EXTRA_TEXT`, `EXTRA_SUB_TEXT`, `EXTRA_BIG_TEXT`. Normalisasi angka multi-locale (`1,2 km` vs `1.2 km`, `m`/`km`/`ft`/`mi`/`mnt`/`min`/`jam`/`hr`) menggunakan pola regex **non-backtracking** (hindari nested quantifiers `(a+)+` penyebab ReDoS).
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
| **Wear OS** *(Compose)* | `MessageClient` (frame `NavLink` latensi rendah) + `DataClient` (preferensi saja). Wajib pasang **`OngoingActivity`** agar ikon navigasi nempel di watch face & angkat pergelangan langsung balik ke HUD. | `AmbientLifecycleObserver`: on-pixel ratio **≤ 15%**, wireframe stroke `2dp` tanpa fill solid, `antiAlias = false` di low-bit screen, **jangan geser piksel manual** (OS handle burn-in shift), margin aman ≥ 10 px (layar bulat pakai inset `14.6%`). Wake-on-Turn pakai wake lock singkat 5–8 dtk lalu release. |
| **Apple Watch** *(watchOS 10+)* | Cek `WCSession.isReachable`: `true` → `sendMessageData(bytes)`; `false` (layar tidur) → `updateApplicationContext` + trigger local `UNNotificationRequest` seketika untuk event belokan kritis agar Taptic bergetar. | Pakai `WKInterfaceDevice.current().play(...)` dengan scheduler presisi untuk membedakan ritme kiri (2 ketukan × 3) vs kanan (ketukan rapat). |
| **Garmin Connect IQ** *(Monkey C)* | Validasi di Fase 0: `Communications.transmit()` (via Garmin Connect) vs BLE GATT 20B. Jangan bergantung pada HTTP `127.0.0.1` di iOS. | **Heap ekstrem (28–128 KB di Fenix 6 lama):** Pre-allocate 1 `ByteArray` statis; **zero allocation** di `onUpdate(dc)`; render panah dari **array poligon integer** (`dc.fillPolygon()`) bukan PNG bitmap; redraw hanya via `WatchUi.requestUpdate()` saat frame berubah. |
| **Huawei & Amazfit** *(Fase 2)* | Huawei: cek `getPeerDevice()` + model allowlist iOS sebelum P2P. Amazfit: `MessageBuilder`/`peerSocket` + deteksi konflik *single-companion* (Zepp vs Gadgetbridge). | Auto-fallback ke Universal Re-Poster di Android jika companion watch app belum terinstal. |

---

## 5. Thin Backend & Security Guardrails (`:backend`)

Cukup **1 layanan ringan** (Cloudflare Workers atau Go/Hono + Postgres + R2/CDN) dengan **4 endpoint**:

1. **`POST /v1/attest/session`** — Terima Apple `App Attest` assertion / Play Integrity token + challenge nonce → verifikasi kriptografis → keluarkan short-lived JWT (`exp: 15m`, klaim `deviceHash` & `tier`).
2. **`POST /v1/route` & `POST /v1/geocode`** — Validasi JWT → cek kuota `device_quotas` di DB (free tier iOS: 3 trip/30 hari dihitung per `sessionId` baru, bukan per reroute; rate limit `4 req/mnt` & maks `15 reroute/sesi`) → proxy ke Stadia Maps Valhalla pakai server-side API key → cek **global daily spend counter** (soft-alert 70%, hard circuit breaker / downgrade ke non-traffic di 95%).
3. **`GET /v1/config/parser`** — Serve static JSON immutable dari CDN (`ETag`, `Cache-Control: max-age=3600`) dengan header `X-Peta-Signature` (Ed25519) + dukungan canary rollout (5% → 25% → 100%).
4. **`POST /v1/telemetry`** — Batch JSON ≤ 10 KB dengan **strict allowlist schema** di API gateway (langsung *reject* HTTP 400 jika ada field `street`, `address`, `lat`, `lng`, `url`, `title` sebagai *defense-in-depth* anti-PII leak).

---

## 6. Guardrail Engineering & CI/CD (Wajib Ditegakkan di PR)

- **Zero PII Logging Enforcement:** Pasang rule Detekt/Android Lint (Android) & SwiftLint (iOS) yang **memblokir build** jika ada panggilan `Log.d`/`println`/`Crashlytics.log` langsung di package `parser`, `share_extension`, atau `ferrostar` (semua log wajib lewat `SafeLogger` yang hanya menerima enum/kode error & angka anonim).
- **Automated Size Gate di CI:** Fail PR jika Android AAB > `35 MB`, iOS IPA > `45 MB`, Wear OS APK > `5 MB`, atau Garmin `.prg` > `200 KB`.
- **Parser Health Alert:** Dashboard monitoring agregasi `(google_maps_version_code, android_api, locale, tier_used)` → trigger alert jika `tier3_fallback_rate > 2%` atau `arrow_low_conf_rate > 5%` supaya hotfix OTA ruleset bisa didorong dalam hitungan jam.
