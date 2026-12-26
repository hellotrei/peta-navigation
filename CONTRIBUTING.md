# Contributing to Peta Navigation

Semua perubahan masuk ke `main` melalui **satu pintu Pull Request**.

## 1. Onboarding 1 Perintah
```bash
./scripts/bootstrap.sh
```
Script ini mengaktifkan `.githooks`, memvalidasi JDK & `local.properties`, lalu menjalankan `./scripts/peta-guard.sh`.

## 2. Baca Sebelum Menulis Kode
- [`AGENTS.md`](./AGENTS.md) — Batas modul, MVI triad, `:core-ui`/`CoreUI`, `LangKeys`, minimal third-party deps, Zero-PII.
- [`docs/WORKFLOW.md`](./docs/WORKFLOW.md) — Branching `<type>/<slug>`, commit 1 baris, unit test wajib, linter, dan approval `@hellotrei`.
- [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) — Spesifikasi mikro `NavLink Binary v1.1`, Android parser, iOS Share-to-Engine, & Thin Backend.

## 3. Verifikasi Sebelum Membuka PR
```bash
./scripts/peta-guard.sh
./gradlew :shared:jvmTest :core-platform:testDebugUnitTest :androidApp:testDebugUnitTest \
  :core-ui:compileDebugKotlin :core-platform:compileDebugKotlin :androidApp:compileDebugKotlin :wearApp:compileDebugKotlin \
  :core-ui:lintDebug :core-platform:lintDebug :androidApp:lintDebug :wearApp:lintDebug --no-daemon
```
Jalankan `/ponytail-review` pada diff sebelum `gh pr create --base main`. **Jangan self-merge ke `main`.**
