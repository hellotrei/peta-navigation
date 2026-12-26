# wearables/garmin-ciq — Starter Notes (Fase 1B)

Target **Garmin Connect IQ** (Monkey C):
- Budget footprint: **≤ 200 KB** (`.prg`), static pre-allocated `ByteArray`, **zero allocation** di `onUpdate(dc)`.
- Render panah menggunakan integer polygon (`dc.fillPolygon()`), bukan bitmap PNG.
- Decoder mengikuti spesifikasi `NavLink Binary v1.1` (2B chunk header + Little-Endian + `CRC16-CCITT`) di [`docs/ARCHITECTURE.md`](../../docs/ARCHITECTURE.md).
- Validasi transport di Fase 0: `Communications.transmit()` vs `Toybox.BluetoothLowEnergy` MTU 20B.
