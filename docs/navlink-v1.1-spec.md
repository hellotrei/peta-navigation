# NavLink Binary v1.1 — Wire Protocol Specification

Status: **FROZEN (Fase 0 — Issue #7)**  
Reference Implementation: [`NavLinkCodec.kt`](../shared/src/commonMain/kotlin/id/peta/nav/shared/protocol/NavLinkCodec.kt)  
Golden Vectors (WAJIB lolos di Kotlin, Swift, Monkey C, JS): [`navlink_golden_vectors.json`](../shared/src/commonTest/resources/navlink_golden_vectors.json)

---

## 1. Konstanta Global
| Parameter | Nilai | Catatan |
| :--- | :--- | :--- |
| **`PROTOCOL_VERSION`** | `1` (`0b01`) | Disematkan di 2 bit tertinggi byte chunk header (`Byte 0`). |
| **Byte Order** | **Little-Endian (LE)** | Berlaku untuk `uint16`, `uint32`, dan `CRC16`. |
| **Integrity Check** | **CRC16-CCITT** | `poly = 0x1021`, `init = 0xFFFF`, `refIn = false`, `refOut = false`, `xorOut = 0x0000`. Dihitung atas seluruh byte inner frame kecuali 2 byte CRC terakhir. |
| **Default Narrow MTU** | `20` byte | Batas aman BLE 4.x / Garmin MTU (2B chunk header + max 18B payload/chunk). |
| **Wide MTU Mode** | ≥ `42` byte (mis. BLE 5.x ATT MTU 247B, Wear OS `MessageClient`, `WCSession`) | Kirim inner frame langsung tanpa chunking, atau 1 chunk tunggal. |
| **Max Street Name** | `23` byte UTF-8 | Dipotong per Unicode code point (dilarang potong mentah byte array). |

---

## 2. Transport Chunk Header (2 Byte — Narrow MTU)

Diletakkan di awal **setiap** chunk saat menggunakan mode chunking (mis. Garmin MTU 20B):

| Byte | Bits | Field | Nilai / Keterangan |
| :--- | :--- | :--- | :--- |
| `0` | `7..6` | `ver` | `0b01` (`PROTOCOL_VERSION = 1`). Receiver wajib drop jika `ver != 1`. |
| `0` | `5..4` | `frameType` | `00 = SINGLE`, `01 = FIRST`, `10 = CONT`, `11 = LAST`. |
| `0` | `3..0` | `msgId` | Rolling 4-bit ID (`0..15`) untuk deteksi pergantian frame (*latest-wins*). |
| `1` | `7..4` | `chunkIdx` | Indeks chunk 0-based (`0..totalChunks-1`). |
| `1` | `3..0` | `totalChunks` | Total chunk (`1..15`). Drop jika `totalChunks == 0` atau `chunkIdx >= totalChunks`. |

Payload tiap chunk: maks `mtu - 2` byte (`18` byte pada MTU `20B`).

---

## 3. Inner Frame Layouts (Little-Endian)

### 3.1 `0x01 FULL_NAV` — `17..40` byte (`2..3` chunk @ MTU 20B)
Dikirim saat sesi baru, manuver berubah, nama jalan berubah, flags berubah, atau haptic aktif.

| Offset | Size | Type | Field | Keterangan |
| :--- | :--- | :--- | :--- | :--- |
| `0` | `1` | `uint8` | `opcode` | `0x01` |
| `1` | `1` | `uint8` | `maneuver` | `ManeuverCode` (`0x00..0x10`) |
| `2` | `4` | `uint32` | `distToTurnMeters` | Anti-overflow untuk exit tol > `65.5 km` |
| `6` | `4` | `uint32` | `remainingDistMeters` | Sisa total jarak rute (meter) |
| `10` | `2` | `uint16` | `etaMinutes` | Menit sisa (clamp `65535`), **bukan** epoch timestamp |
| `12` | `1` | `uint8` | `haptic` | `HapticCode` (`0x00..0x04`) |
| `13` | `1` | `uint8` | `flags` | Bitmask `NavStateFlags` |
| `14` | `1` | `uint8` | `streetLen` | Panjang `streetUTF8` dalam byte (`0..23`) |
| `15` | `streetLen` | `bytes` | `streetUTF8` | UTF-8 sanitized & code-point-safe truncated |
| `15+streetLen` | `2` | `uint16` | `crc16` | CRC16-CCITT atas byte `0 .. (14 + streetLen)` |

### 3.2 `0x02 DIST_TICK` — `14` byte (`16B` = **1 chunk tunggal** @ MTU 20B)
Dikirim untuk update jarak berkala tanpa perubahan manuver/nama jalan.

| Offset | Size | Type | Field | Keterangan |
| :--- | :--- | :--- | :--- | :--- |
| `0` | `1` | `uint8` | `opcode` | `0x02` |
| `1` | `1` | `uint8` | `maneuver` | `ManeuverCode` |
| `2` | `4` | `uint32` | `distToTurnMeters` | Meter menuju manuver |
| `6` | `4` | `uint32` | `remainingDistMeters` | Sisa jarak rute (meter) |
| `10` | `2` | `uint16` | `etaMinutes` | Menit sisa |
| `12` | `2` | `uint16` | `crc16` | CRC16-CCITT atas byte `0..11` |

### 3.3 `0x03 STATUS_EVENT` — `5` byte (`7B` = **1 chunk tunggal** @ MTU 20B)
Digunakan untuk event ringkas status sesi (`REROUTING`, `ARRIVED`, `NAV_ENDED`).

| Offset | Size | Type | Field | Keterangan |
| :--- | :--- | :--- | :--- | :--- |
| `0` | `1` | `uint8` | `opcode` | `0x03` |
| `1` | `1` | `uint8` | `flags` | Bitmask `NavStateFlags` |
| `2` | `1` | `uint8` | `haptic` | `HapticCode` opsional (mis. `ARRIVED`) |
| `3` | `2` | `uint16` | `crc16` | CRC16-CCITT atas byte `0..2` |

### 3.4 `0x04 PING_TEST` — `7` byte (`9B` = **1 chunk tunggal** @ MTU 20B)
Digunakan untuk *Pocket Lock Test* 10 detik saat onboarding/diagnostik.

| Offset | Size | Type | Field | Keterangan |
| :--- | :--- | :--- | :--- | :--- |
| `0` | `1` | `uint8` | `opcode` | `0x04` |
| `1` | `2` | `uint16` | `nonce` | ID uji korelasi ping |
| `3` | `1` | `uint8` | `maneuver` | `ManeuverCode` simulasi panah |
| `4` | `1` | `uint8` | `haptic` | `HapticCode` simulasi getaran |
| `5` | `2` | `uint16` | `crc16` | CRC16-CCITT atas byte `0..4` |

---

## 4. Enum & Bitmask Tables

### `ManeuverCode` (`uint8`)
| Hex | Nama | Hex | Nama | Hex | Nama |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `0x00` | `UNKNOWN` | `0x06` | `TURN_RIGHT` | `0x0C` | `ROUNDABOUT_EXIT_3` |
| `0x01` | `STRAIGHT` | `0x07` | `SHARP_RIGHT` | `0x0D` | `ROUNDABOUT_EXIT_4` |
| `0x02` | `SLIGHT_LEFT` | `0x08` | `UTURN_LEFT` | `0x0E` | `MERGE` |
| `0x03` | `TURN_LEFT` | `0x09` | `UTURN_RIGHT` | `0x0F` | `FERRY` |
| `0x04` | `SHARP_LEFT` | `0x0A` | `ROUNDABOUT_EXIT_1` | `0x10` | `ARRIVED` |
| `0x05` | `SLIGHT_RIGHT` | `0x0B` | `ROUNDABOUT_EXIT_2` | — | Nilai lain → `UNKNOWN` |

### `HapticCode` (`uint8`)
| Hex | Nama | Pola Standar |
| :--- | :--- | :--- |
| `0x00` | `NONE` | Tanpa getaran |
| `0x01` | `LEFT` | 2 ketukan pendek × 3 |
| `0x02` | `RIGHT` | Rangkaian ketukan rapat stabil |
| `0x03` | `UTURN` | 1 getaran panjang + 2 pendek (bundaran / putar balik) |
| `0x04` | `ARRIVED` | 1 getaran panjang 800 ms |

### `NavStateFlags` (`uint8` bitmask)
| Bit | Hex | Nama |
| :--- | :--- | :--- |
| `0` | `0x01` | `ACTIVE` |
| `1` | `0x02` | `REROUTING` |
| `2` | `0x04` | `ARRIVED` |
| `3` | `0x08` | `NAV_ENDED` |
| `4` | `0x10` | `PING_TEST` |

---

## 5. UTF-8 Sanitization & Truncation
1. Buang seluruh control char (`c < 0x20` atau `c == 0x7F`), lalu `trim()`.
2. Iterasi per **Unicode code point** (hormati surrogate pair di UTF-16).
3. Hentikan penambahan sebelum total byte UTF-8 melebihi `23`.
4. Receiver wajib menolak `FULL_NAV` apabila `streetLen > 23` atau `bytes.size != 17 + streetLen`.

---

## 6. Receiver Reassembler State Machine (Latest-Wins)
1. Receiver hanya menyimpan **1** buffer `activeMsgId` statis (wajib *pre-allocated* di Garmin CIQ).
2. Jika `nowMonoMs - startedAtMs > 1500` ms, reset buffer sebelum memproses chunk baru.
3. Jika `msgId != activeMsgId` atau `total != totalChunks`, langsung buang buffer lama dan mulai buffer baru (*latest-wins*, mencegah lag antrean).
4. Tracking kelengkapan memakai bitmask `receivedMask |= (1 << chunkIdx)`; frame boleh datang *out-of-order*.
5. Begitu `receivedMask == (1 << totalChunks) - 1`, gabung chunk, reset state, lalu wajib verifikasi `CRC16-CCITT` sebelum update HUD.

---

## 7. Cross-Language Compatibility Checklist
Setiap implementasi decoder/encoder baru (Swift, Monkey C, HarmonyOS Lite JS, Zepp OS JS) **wajib** lulus seluruh entri di [`shared/src/commonTest/resources/navlink_golden_vectors.json`](../shared/src/commonTest/resources/navlink_golden_vectors.json) byte-for-byte (inner frame hex, chunk list hex @ MTU 20B, dan hasil reassembly).
