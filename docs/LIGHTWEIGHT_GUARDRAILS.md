# Lightweight Application Guardrails

Dokumen ini menetapkan batas terukur agar **Peta Navigation** tetap ringan, hemat baterai, cepat saat *cold start*, dan kecil di perangkat HP maupun smartwatch. Seluruh batas ditegakkan otomatis oleh [`scripts/peta-guard.sh`](../scripts/peta-guard.sh), [`scripts/size-guard.sh`](../scripts/size-guard.sh), `.githooks/pre-push`, dan GitHub Actions CI.

---

## 1. Budget Ukuran Binary (`scripts/size-guard.sh`)
| Target | Warn | Hard Limit (CI Fail) | Optimizasi Wajib |
| :--- | :--- | :--- | :--- |
| **`androidApp` release APK/AAB** | `20 MB` | **`35 MB`** | R8 `isMinifyEnabled = true`, `isShrinkResources = true`, `localeFilters = ["id", "en"]`. |
| **`wearApp` release APK** | `3,5 MB` | **`5 MB`** | R8 + shrink resources + `localeFilters = ["id", "en"]`, tanpa icon/bitmap berat. |
| **`iosApp` IPA** *(Fase 1B)* | `30 MB` | **`45 MB`** | Zero heavy pods; `ShareExtension` strict `< 120 MB RAM`. |
| **`garmin-ciq` `.prg`** *(Fase 1B)* | `160 KB` | **`200 KB`** | Static buffer, polygon arrows, zero-GC `onUpdate(dc)`. |

---

## 2. Budget Dependency, Asset & Modularitas (`scripts/peta-guard.sh`)
| Guardrail | Batas / Aturan | Alasan |
| :--- | :--- | :--- |
| **Non-test dependency ceiling** | Maks **`25`** library di `gradle/libs.versions.toml` | Mencegah bloat & konflik transitif; utamakan stdlib & API native OS. |
| **Hardcoded dep versions** | **0** (`implementation("g:a:v")` dilarang) | Semua versi wajib satu pintu di `gradle/libs.versions.toml`. |
| **Banned heavy libs** | `guava`, `gson`, `rxjava`, `alamofire`, `rxandroidble`, `lottie`, `material-icons-extended`, `jackson`, `retrofit`, `glide`, `picasso`, `eventbus`, `dagger`, `hilt` | Menekan ukuran APK/IPA, method count, dan startup overhead. |
| **Raster assets** | Mobile `res/` **≤ 200 KB**/file · Wear `res/` **≤ 30 KB**/file · dilarang `.bmp`/`.tiff`/`.gif` | Gunakan vector drawable / polygon / WebP lossless terkompresi. |
| **Production file size** | Maks **`400`** baris per `.kt` / `.swift` | Mencegah God class & menjaga kemudahan review `/ponytail-review`. |

---

## 3. Aturan Efisiensi Runtime & Baterai (`scripts/peta-guard.sh`)
- **Dilarang `GlobalScope`** (memory/coroutine leak).
- **Dilarang `runBlocking`** di production code (freeze main/binder thread & risiko ANR).
- **Dilarang `Thread.sleep(`** (buang thread/baterai; gunakan coroutine `delay()`).
- **Dilarang `System.currentTimeMillis()`** di `:shared`, `*Throttler*`, `*Engine*`, `*Service*` (wajib monotonic clock `elapsedRealtime()` / `systemUptime`).
- **Dilarang `.collectAsState()`** di `:androidApp` (wajib `collectAsStateWithLifecycle()` agar tidak buang baterai saat layar mati/background).
- **Dilarang `basicMarquee`** di `:wearApp` (boros OLED & melanggar guideline NHTSA ≤ 2 detik lirik).
- **Strict `iosApp/ShareExtension` boundary:** dilarang `import Ferrostar`, `CoreBluetooth`, atau `PetaShared`.

---

## 4. Perintah Verifikasi Lokal
```bash
# 1. Static efficiency, dependency, asset & security check (< 1 detik)
./scripts/peta-guard.sh

# 2. Build release APK & cek hard budget ukuran binary
./gradlew :androidApp:assembleRelease :wearApp:assembleRelease --no-daemon
./scripts/size-guard.sh --require-android
```

## 5. Proses Pengecualian (Exception)
Penaikan budget atau penghapusan satu library dari banlist **hanya** boleh lewat PR terpisah dengan:
1. Bukti alasan teknis mengapa stdlib/API native tidak mencukupi.
2. Pengukuran dampak ukuran APK/IPA sebelum & sesudah via `./scripts/size-guard.sh`.
3. Approval eksplisit `@hellotrei` (`.github/CODEOWNERS`).
