---
name: ponytail-help
description: >
  Kartu referensi cepat untuk daftar mode intensitas dan seluruh skill Ponytail di repo
  Peta Navigation. Gunakan saat: user bertanya "ponytail help", "/ponytail-help",
  "perintah ponytail apa saja", atau "cara pakai ponytail".
license: MIT
metadata:
  author: DietrichGebert (adapted for Peta Navigation)
  last-updated: '2026-12-26'
  keywords:
    - help
    - reference
    - ponytail
---

# Ponytail Help — Quick Reference Card (Peta Navigation)

## Intensitas Mode

| Level | Pemanggilan | Deskripsi |
| :--- | :--- | :--- |
| **Lite** | `/ponytail lite` | Implementasikan sesuai request, sebutkan opsi lebih sederhana dalam 1 baris. |
| **Full** | `/ponytail` | Tegakkan Tangga Keputusan: YAGNI → reuse `:core-ui`/`LangKeys`/`:shared` → stdlib → native → approved dep → minimal code. *(Default)* |
| **Ultra** | `/ponytail ultra` | YAGNI garis keras. Hapus sebelum menambah, tantang kebutuhan & dependency sebelum menulis kode. |

## Daftar Skill Ponytail

| Skill | Trigger Prompt | Fungsi |
| :--- | :--- | :--- |
| **ponytail** | `/ponytail` atau "pakai mode ponytail" | Panduan coding ramping, reusable, minimal dependency, patuh `AGENTS.md`. |
| **ponytail-review** | `/ponytail-review` atau "review over-engineering" | Standar review kode utama: buru bloat, hardcoded strings/tokens, dep tak perlu, & pelanggaran layer. |
| **ponytail-audit** | `/ponytail-audit` atau "audit bloat modul ini" | Audit menyeluruh satu modul/repo (one-shot report, read-only). |
| **ponytail-debt** | `/ponytail-debt` atau "cek ponytail debt" | Daftar ledger seluruh komentar `// ponytail:` beserta *upgrade trigger*. |

## Deaktivasi
Katakan: `"stop ponytail"` atau `"kembali ke mode normal"`.
