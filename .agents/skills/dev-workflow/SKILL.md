---
name: dev-workflow
description: >
  Workflow satu pintu wajib untuk seluruh coding agent dan developer di repo peta-navigation
  sebelum menulis kode, membuat commit, atau membuka Pull Request / Merge Request.
  Menegakkan pembacaan rules, branching, format commit, unit test wajib, linter
  (peta-guard.sh + Android Lint), dan larangan merge langsung ke main tanpa approval.
  Gunakan saat: memulai fitur, bugfix, refactor, membuat commit, atau menaikkan PR/MR.
license: MIT
metadata:
  author: Peta Navigation
  last-updated: '2026-12-26'
  keywords:
    - workflow
    - governance
    - branch-protection
    - commit-format
    - pr
    - linter
    - unit-test
---

# Dev Workflow — Single-Door Execution & PR Protocol

Ikuti 6 langkah ini **secara berurutan tanpa melewati satu pun** setiap kali mengerjakan task di `peta-navigation`.

---

## Step 1 — Read Rules First (WAJIB)
Sebelum mengedit file apa pun, baca dan patuhi:
1. [`AGENTS.md`](../../../AGENTS.md) — struktur modul, MVI triad, `:core-ui`/`CoreUI`, `LangKeys`, minimal third-party policy, Zero-PII.
2. [`docs/WORKFLOW.md`](../../../docs/WORKFLOW.md) — aturan branch, commit, linter, unit test, dan approval.
3. Aktifkan git hooks jika belum aktif: `git config --get core.hooksPath` → jika kosong, jalankan `git config core.hooksPath .githooks`.

## Step 2 — Branch Isolation (Dilarang di `main`)
1. Pastikan starting point dari `main` terbaru.
2. Buat branch baru: `git checkout -b <type>/<slug>` (`feat`, `fix`, `chore`, `refactor`, `test`, `docs`).
3. **Jangan pernah** commit, push, atau merge langsung ke `main`.

## Step 3 — Implement + Wajib Unit Test
1. Ikuti Tangga Keputusan [`.agents/skills/ponytail/SKILL.md`](../ponytail/SKILL.md).
2. Jika mengubah logic di `shared/src/commonMain/`, `*ViewModel.kt`, `*Engine*.kt`, `*Parser*.kt`, `*Codec*.kt`, atau `*Throttler*.kt`, **wajib** menambahkan/memperbarui unit test `*Test.kt`.
3. Dilarang menambah dependency banned (`Guava`, `Gson`, `RxJava`, `Alamofire`, heavy BLE wrappers), raw logging, hardcoded `Dispatchers.*`, atau magic UI literals/strings.

## Step 4 — Mandatory Pre-Commit & Pre-PR Verification
Jalankan seluruh pemeriksaan berikut dan pastikan **exit code 0**:
```bash
./scripts/peta-guard.sh
./gradlew :shared:jvmTest :core-ui:compileDebugKotlin :core-platform:compileDebugKotlin :androidApp:compileDebugKotlin :core-ui:lintDebug :core-platform:lintDebug :androidApp:lintDebug --no-daemon
```
*(Di Mac lokal gunakan `JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"` jika perlu.)*
Lakukan self-review diff memakai [`.agents/skills/ponytail-review/SKILL.md`](../ponytail-review/SKILL.md).

## Step 5 — Atomic Conventional Commit
- Stage file relevan saja (jangan masukkan `local.properties` atau file rahasia).
- Format wajib 1 baris (tanpa body, emoji, atau atribusi AI):
  `<type>(<scope>): short description`

## Step 6 — Push & Open PR / MR (Tanpa Self-Merge)
1. Push branch: `git push -u origin <type>/<slug>`.
2. Buka PR ke `main`: `gh pr create --base main` dengan seluruh checklist [`.github/PULL_REQUEST_TEMPLATE.md`](../../../.github/PULL_REQUEST_TEMPLATE.md) terisi.
3. **STOP** setelah PR dibuat — laporkan URL PR dan hasil test/lint ke user. **Dilarang menjalankan `gh pr merge` sendiri** tanpa approval eksplisit dari CODEOWNER (`@hellotrei`).
