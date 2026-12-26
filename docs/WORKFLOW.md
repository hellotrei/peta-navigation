# Development Workflow — Single-Door Governance

Seluruh engineer & coding agent wajib melewati **satu pintu alur kerja** sebelum kode masuk ke `main`.

---

## 1. Setup Lokal Wajib (1× per Clone)
```bash
git config core.hooksPath .githooks
```
Mengaktifkan `.githooks/commit-msg` dan `.githooks/pre-push` secara otomatis.

---

## 2. Aturan Branching (Dilarang Direct Push/Merge ke `main`)
- `main` selalu dalam kondisi *buildable & releasable*.
- **Dilarang keras** commit, push, atau merge langsung ke `main`.
- Setiap task wajib dibuat di branch pendek dari `main` dengan format:
  `<type>/<slug>` (huruf kecil, strip/titik/underscore)
  - Contoh valid: `feat/android-nls-parser`, `fix/navlink-crc-check`, `chore/update-deps`, `test/delta-throttler`.
  - Allowed types: `feat`, `fix`, `chore`, `refactor`, `test`, `docs`.

---

## 3. Format Commit (Ditegakkan Hook & CI)
```text
<type>(<scope>): short description
```
- **Wajib 1 baris saja** (tanpa body, tanpa emoji, tanpa `Co-Authored-By:` atau atribusi AI).
- Panjang deskripsi `5–72` karakter, scope huruf kecil/angka/strip (`[a-z0-9-]+`).
- Contoh valid:
  - `feat(parser): add ProgressStyle tier 1 extractor`
  - `fix(navlink): guard multi-byte utf8 truncation`
  - `test(home): cover locale toggle and disclosure flow`

---

## 4. Gate Wajib Sebelum PR / MR (Unit Test + Linter + Review)
Semua perubahan wajib lulus **4 gerbang lokal** sebelum membuka PR:
1. **Static Guardrail Linter:**
   ```bash
   ./scripts/peta-guard.sh
   ```
   *(Cek Zero raw `Log.*`/`println`, zero hardcoded `Dispatchers.*`, zero magic `Color`/`dp`/`sp` di `feature/**`, zero banned deps, zero `ACCESS_FINE_LOCATION`/`AccessibilityService`, zero secret markers.)*
2. **Unit Test KMP:**
   ```bash
   ./gradlew :shared:jvmTest --no-daemon
   ```
   *(Perubahan di `shared/src/commonMain/`, `*ViewModel.kt`, `*Engine*.kt`, `*Parser*.kt`, `*Codec*.kt`, atau `*Throttler*.kt` **wajib** menyertakan/memperbarui `*Test.kt`.)*
3. **Android Compile + Lint:**
   ```bash
   ./gradlew :core-ui:compileDebugKotlin :core-platform:compileDebugKotlin :androidApp:compileDebugKotlin :core-ui:lintDebug :core-platform:lintDebug :androidApp:lintDebug --no-daemon
   ```
4. **Ponytail Review:** Jalankan `/ponytail-review` pada diff PR untuk memangkas over-engineering & boilerplate.

---

## 5. Aturan PR / MR & Approval
1. Push branch ke remote dan buka PR via `gh pr create --base main`.
2. Isi seluruh checklist di [`.github/PULL_REQUEST_TEMPLATE.md`](../.github/PULL_REQUEST_TEMPLATE.md).
3. Wajib **CI hijau** (`governance` + `test-and-lint`).
4. Wajib **minimal 1 approval** dari CODEOWNER (`@hellotrei` di `.github/CODEOWNERS`).
5. **Dilarang self-merge.** Merge hanya memakai **Squash and merge** setelah disetujui, lalu hapus branch task.

---

## 6. Catatan GitHub Server-Side Branch Protection
Repo saat ini bersifat **private pada paket GitHub Free** (server-side Branch Protection / Rulesets pada private repo butuh GitHub Pro/Team). Saat ini proteksi ditegakkan melalui:
- `.githooks/` (lokal) + `scripts/peta-guard.sh` + GitHub Actions CI + `.github/CODEOWNERS` + aturan agent `AGENTS.md` §7.

Begitu repo di-upgrade ke GitHub Pro/Team (atau dijadikan public), aktifkan **Ruleset / Branch Protection** pada `main`:
- Require pull request before merging (min `1` approval, require **Code Owner** review, dismiss stale approvals).
- Require status checks to pass (`governance`, `test-and-lint`).
- Require linear history (Squash merge only).
- Block force pushes & deletions.
