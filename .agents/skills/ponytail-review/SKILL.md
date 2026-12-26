---
name: ponytail-review
description: >
  Standar review kode utama untuk Peta Navigation yang berfokus pada prinsip Lazy Senior Dev,
  anti over-engineering, YAGNI, kepatuhan Clean Architecture/MVI, reuse `:core-ui`/`CoreUI`/
  `LangKeys`, minimal dependency third-party, dan shortest working diff.
  Format satu baris per temuan: lokasi, apa yang dipangkas, penggantinya.
  Gunakan saat: user meminta "ponytail review", "review for over-engineering",
  "apa yang bisa dihapus", "cek apakah kode ini terlalu rumit", atau /ponytail-review.
license: MIT
metadata:
  author: DietrichGebert (adapted as Main Review Standard for Peta Navigation)
  last-updated: '2026-12-26'
  keywords:
    - code-review
    - over-engineering
    - yagni
    - clean-architecture
    - mvi
    - minimal-dependencies
---

# Ponytail Review — Main Code Review Standard (Peta Navigation)

Standar review kode utama untuk menjaga codebase **ramping, modern, modular, dan minim dependency third-party**. Satu baris per temuan: lokasi, apa yang dipangkas/diperbaiki, dan penggantinya.

---

## Format Temuan

`<file>:L<line>: <tag> <apa yang dipangkas/salah>. <pengganti lebih bersih>.`

### Tags
- `delete:` Kode mati, flag tak terpakai, fitur spekulatif Fase 2–3. Pengganti: *hapus*.
- `core:` Membuat komponen UI/token sendiri padahal ada di `:core-ui`, `CoreUI`, atau `:shared`.
- `langkey:` String UI hardcoded (tidak lewat `LangKeys` + `i18n/{id,en}.json`).
- `dep:` Menambah library third-party yang tidak perlu / melanggar banlist / melebihi budget ukuran.
- `stdlib:` Helper/loop manual padahal sudah tersedia di Kotlin/Swift stdlib.
- `native:` Wrapper manual padahal sudah disediakan API native Android/Compose/iOS/SwiftUI/OS.
- `yagni:` Abstraksi berlebih (interface 1-impl di luar boundary wajib, pass-through UseCase, factory 1-produk).
- `shrink:` Logika sama yang bisa dipendekkan (single expression, `when`, `.associateBy {}`).
- `arch:` Pelanggaran layer wajib (network/BLE/parser di Composable/View, hardcode `Dispatchers.*`, raw `Log.d` di modul parser/share).

---

## Contoh Temuan

- `androidApp/.../DiagnosticsScreen.kt:L42: core: Rounded card & Color(0xFF121212) manual. Gunakan PetaCard() dan PetaColor.SurfaceDark dari :core-ui.`
- `androidApp/.../OnboardingScreen.kt:L88: langkey: Hardcoded "Aktifkan Autostart". Gunakan LangKeys.ONBOARDING_OEM_AUTOSTART.`
- `gradle/libs.versions.toml:L29: dep: Menambahkan Gson. Gunakan kotlinx-serialization-json yang sudah di-approve.`
- `shared/.../NavLinkCodec.kt:L64: stdlib: Loop manual konversi list ke map by opcode. Gunakan frames.associateBy { it.opcode }.`
- `androidApp/.../GetDeviceUseCase.kt:L10: yagni: Pass-through UseCase hanya memanggil repo.getDevice(). Panggil Repository langsung dari ViewModel.`
- `iosApp/ShareExtension/Resolver.swift:L18: dep: Import library networking eksternal. Gunakan URLSession native (jaga cap < 120 MB RAM).`
- `androidApp/.../MapsParser.kt:L77: arch: Hardcode Dispatchers.Default. Injeksi dispatcher.default via DispatcherProvider.`
- `wearables/garmin-ciq/source/NavView.mc:L55: delete: Alokasi array/bitmap baru di dalam onUpdate(dc). Pindahkan ke pre-allocated field statis.`

---

## Scoring

Akhiri review dengan metrik penghematan:
`net: -<N> lines possible, -<M> redundant abstractions.`

Jika diff sudah bersih, minimal, dan patuh standar:
`Lean already. Clean architecture respected. Ship.`

---

## Scope Guardrails

- **Fokus:** Over-engineering, dependency bloat, pelanggaran reuse/`LangKeys`/MVI/boundary layer.
- **Jangan pernah tandai untuk dihapus:**
  - Pemisahan `Screen -> ViewModel -> Repository/Engine -> DataSource/OS`.
  - Token `PetaColor`, `PetaDp`, `PetaTypography`, `PetaShapes`, dan `LangKeys`.
  - Validasi Ed25519 OTA, `CRC16`, Zero-PII `SafeLogger`, `App Attest`, dan golden vector tests.
