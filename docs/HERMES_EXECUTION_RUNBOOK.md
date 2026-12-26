# Autonomous Execution Runbook (30-Min Cron · Solo-Dev Mode)

Panduan operasional deterministik untuk agen lokal yang menjalankan issue berlabel `hermes:ready` di repo `peta-navigation` setiap **30 menit** secara berurutan, aman, dan langsung push ke `main` selama fase kontributor solo (`PETA_REQUIRE_PR=0`).

---

## 1. Pre-Flight & Locking Check
1. Pastikan bekerja di `/Users/trei/Desktop/peta-navigation`.
2. Cek `git status --short`:
   - Jika working tree kotor dari run sebelumnya, abort dengan aman tanpa menghapus perubahan user — catat log & keluar.
3. Sinkronkan `main`:
   ```bash
   git checkout main && git pull --ff-only origin main
   ```
4. Pastikan local hooks aktif: `git config core.hooksPath .githooks`.

---

## 2. Pilih Tepat 1 Issue Berikutnya (Dependency-Aware)
1. Ambil daftar issue terbuka berlabel `hermes:ready` (urut nomor terkecil dulu):
   ```bash
   gh issue list --state open --label "hermes:ready" --limit 50 --json number,title,labels,body --jq 'sort_by(.number)'
   ```
2. Lewati issue yang memiliki label `blocked`.
3. Periksa baris `Depends on:` di body issue. Issue hanya **eligible** jika **seluruh** `#N` yang tercantum berstatus `CLOSED`:
   ```bash
   gh issue view <N> --json state --jq .state
   ```
4. Ambil **1 issue eligible bernomor paling kecil**. Jika tidak ada yang eligible, tulis status `"NO_ELIGIBLE_ISSUE"` lalu selesai.

---

## 3. Implementasi (Strict Scope & Guardrails)
1. Baca `AGENTS.md`, `docs/ARCHITECTURE.md` §7, dan file yang tercantum di bagian `## Exact Files to Create / Modify` pada issue.
2. Ikuti seluruh aturan wajib:
   - **Strict MVI Triad:** `<Flow>UiState` (`@Immutable` + `placeholder()`), `<Flow>UiAction`, `<Flow>UiEvent` via `Channel(BUFFERED)`, stateless screen `(uiState, onAction)`, `collectAsStateWithLifecycle()`.
   - **Zero magic UI literals** di `feature/**` (wajib `PetaColor.*`, `PetaDp.*`, `PetaTypography.*`, `PetaShapes.*`).
   - **Zero hardcoded UI strings** (wajib sinkron `LangKeys` + `id.json` + `en.json`).
   - **Zero banned deps** & jaga **maks `25` non-test libs** di `gradle/libs.versions.toml` + **maks `400` baris/file**.
   - **Zero raw logging/dispatchers:** gunakan `SafeLogger`, `DispatcherProvider`, dan `MonotonicClock`.
   - **Zero `ACCESS_FINE_LOCATION` / `AccessibilityService`** di Fase 1A Android.
   - **Copy ramah user awam** di layar `Pengaturan` (tanpa jargon teknis seperti `Ed25519`, `AOD`, `Zero-PII`, `LangKeys`, `NavLink`).
   - **Zero third-party brand mentions** di kode, string, commit, atau komentar.
   - **No manual physical-device testing:** seluruh verifikasi dilakukan via unit test, compile, lint, dan `peta-guard.sh`.

---

## 4. Verification Gate Wajib (Harus Hijau 100%)
```bash
export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./scripts/peta-guard.sh
./gradlew :shared:jvmTest :core-platform:testDebugUnitTest :androidApp:testDebugUnitTest \
  :core-ui:compileDebugKotlin :core-platform:compileDebugKotlin :androidApp:compileDebugKotlin :wearApp:compileDebugKotlin \
  :core-ui:lintDebug :core-platform:lintDebug :androidApp:lintDebug :wearApp:lintDebug --no-daemon
```
*(Jalankan minimal target relevan yang disebut di issue; untuk issue lintas modul gunakan perintah penuh di atas.)*

---

## 5. Commit, Push Direct ke `main` & Close Issue
1. Commit **1 baris ASCII saja**, tanpa body, tanpa emoji, dan **tanpa** nama AI / `Co-Authored-By`:
   ```bash
   git add <file-yang-diubah>
   git commit -m "<type>(<scope>): short description"
   git push origin main
   ```
2. Tutup issue dengan hash commit & ringkasan verifikasi:
   ```bash
   SHORT_HASH="$(git rev-parse --short HEAD)"
   gh issue close <ISSUE_NUM> --comment "Completed in commit ${SHORT_HASH} (pushed to main). Verified: peta-guard PASS, unit tests PASS, compileDebugKotlin PASS, lintDebug PASS."
   ```

---

## 6. Protokol Gagal / Blocked (Anti-Loop)
- Maksimal **2 percobaan fix** per run.
- Jika masih gagal (compile error, lint error, test fail, atau requirement ambigu):
  1. **Jangan push kode rusak ke `main`!**
  2. Kembalikan file yang belum ter-commit (`git checkout -- . && git clean -fd`).
  3. Tambahkan komentar error singkat di issue & beri label `blocked`:
     ```bash
     gh issue comment <ISSUE_NUM> --body "Blocked after 2 attempts: <ringkasan error>"
     gh issue edit <ISSUE_NUM> --add-label "blocked"
     ```
  4. Keluar bersih (`git status` clean) agar run berikutnya bisa lanjut ke issue eligible lain atau menunggu review manusia.
