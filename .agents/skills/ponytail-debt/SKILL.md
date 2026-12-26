---
name: ponytail-debt
description: >
  Memindai seluruh komentar `// ponytail:` di repo Peta Navigation (Kotlin, Swift, Monkey C,
  JS/TS) menjadi technical debt ledger yang terstruktur agar shortcut pragmatis tidak mengendap.
  Gunakan saat: user meminta "ponytail debt", "/ponytail-debt", "cek shortcut", atau
  "audit technical debt ponytail".
license: MIT
metadata:
  author: DietrichGebert (adapted for Peta Navigation)
  last-updated: '2026-12-26'
  keywords:
    - technical-debt
    - ponytail
    - shortcuts
    - ledger
---

# Ponytail Debt — Deliberate Shortcuts Ledger

Setiap jalan pintas pragmatis yang disengaja wajib ditandai dengan:
`// ponytail: <batasan/asumsi saat ini>, <kondisi pemicu upgrade>`

Skill ini mengumpulkan seluruh marker tersebut agar tim tahu kapan sebuah shortcut wajib di-upgrade.

---

## Cara Pemindaian

```bash
git grep -n "ponytail:" -- "*.kt" "*.kts" "*.swift" "*.mc" "*.js" "*.ts"
```

*(Abaikan direktori build, `.gradle/`, `Pods/`, `DerivedData/`, `node_modules/`, `target/`.)*

---

## Output Format

Kelompokkan per modul/file:
`<file>:<line> — <apa yang disederhanakan>. limit: <batasan>. upgrade: <kondisi pemicu>.`

Marker tanpa kondisi pemicu upgrade wajib diberi tag `[no-trigger]`.

Akhiri dengan:
`<N> shortcut markers found (<M> without upgrade trigger).`

Jika bersih:
`No ponytail: debt found. Clean ledger.`
