---
name: ponytail-audit
description: >
  Audit menyeluruh seluruh repo atau modul Peta Navigation untuk mendeteksi over-engineering,
  kode mati, duplikasi komponen UI/helper, hardcoded string/token, dependency third-party
  berlebih, dan abstraksi spekulatif.
  Gunakan saat: user meminta "audit codebase", "audit bloat", "apa saja yang bisa dipangkas",
  atau /ponytail-audit. Laporan one-shot, tidak mengubah kode otomatis.
license: MIT
metadata:
  author: DietrichGebert (adapted for Peta Navigation)
  last-updated: '2026-12-26'
  keywords:
    - audit
    - over-engineering
    - bloat
    - dependencies
    - yagni
---

# Ponytail Audit — Whole-Repo / Module Bloat Audit

Audit seluruh repo atau satu modul spesifik di **Peta Navigation** untuk menemukan potensi pemangkasan kode, abstraksi, dan dependency.

---

## Checklist Pemburuan (The Hunt)

1. **Dependency Bloat:** Library third-party di `gradle/libs.versions.toml`, `Package.swift`, `package.json`, atau `manifest.xml` yang bisa diganti stdlib/native OS atau sudah tumpang tindih.
2. **Reinvented Core / Stdlib:** Komponen UI, token warna/spacing, parser util, atau formatter di `feature-*` yang seharusnya reuse `:core-ui`, `CoreUI`, `:shared`, atau stdlib.
3. **Hardcoded Strings / Scattered Tokens:** Teks UI di luar `LangKeys` + `i18n/{id,en}.json`; literal `Color(...)`, `.dp`, `.sp` di luar token.
4. **Abstraksi Sepihak:** Interface 1-impl di luar boundary wajib (`Repository`, `WatchTransportAdapter`, `RouteEngine`, `DispatcherProvider`), *pass-through UseCase*, atau factory 1-tipe.
5. **Dead Code & Unused Config:** Flag remote config, enum maneuver/error, atau resource drawable/string yatim.
6. **Over-Engineered Helpers:** Utility class besar yang hanya dipakai di 1 file/call-site.
7. **Watch/Extension Weight:** Import berat di `ShareExtension` (risiko Jetsam 120 MB) atau alokasi di render loop Garmin CIQ.

---

## Output Format

Urutkan dari dampak pemangkasan terbesar:
`<tag> <apa yang dipangkas>. <pengganti lebih ringkas>. [<file_path>]`

Akhiri dengan:
`net: -<N> lines, -<M> unnecessary classes/deps possible.`

Jika sudah ramping:
`Lean already. No speculative bloat found. Ship.`

---

## Batasan

- Read-only analysis — jangan mengubah file tanpa persetujuan user.
- Hormati standar wajib di [`AGENTS.md`](../../../AGENTS.md) (MVI, `:core-ui`, `LangKeys`, `DispatcherProvider`, Zero-PII security).
