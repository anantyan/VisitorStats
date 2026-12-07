# Visitor Stats — Aplikasi Statistik Kunjungan Halaman

Aplikasi Android native (**Kotlin + XML**) untuk mengambil, menampilkan, melihat detail, dan menyimpan data statistik kunjungan halaman secara lokal menggunakan **MVVM + Clean Architecture**, **Retrofit2**, **Room**, **Hilt**, dan **Material 3**.

---

## Fitur Utama

- **Fetch API (GET):** Mengambil data dari `https://storage.googleapis.com/static-sbf/test.json` menggunakan Retrofit2 + OkHttp + Gson.
- **Daftar Statistik (`RecyclerView`):** Menampilkan `date`, `label`, `nb_visits`, proporsi trafik, serta status penyimpanan lokal (`Tersimpan` / `Belum Tersimpan`).
- **Halaman Detail:** Menampilkan seluruh field (`id`, `date`, `label`, `nb_visits`, `nb_uniq_visitors`, `nb_actions`, `avg_time_on_page`, `description`) serta status database lokal. Nilai `null` otomatis ditampilkan sebagai `"-"`.
- **Save Anti-Duplikat (`Room`):** Menyimpan item ke tabel lokal dengan `OnConflictStrategy.IGNORE` pada primary key `id`, sehingga data ganda dicegah dan status tersimpan tetap persisten setelah aplikasi ditutup dan dibuka kembali.
- **Tombol Reload:** Menghapus seluruh data tersimpan di Room terlebih dahulu (`DELETE FROM saved_visitor_stats`), lalu mengambil ulang data terbaru dari API.
- **State & Null Safety:** Menangani kondisi Loading (skeleton pulse), Error (pesan + tombol `Coba Lagi`), Data Kosong, dan field `null` tanpa crash.
- **Material 3 & Animasi Transisi:** Menggunakan gaya visual *Obsidian & Teal Telemetry* (Light & Dark mode), `MaterialContainerTransform` shared-element transition dari kartu daftar ke halaman detail, `MaterialElevationScale`, `MaterialFadeThrough` antar-state, animasi bertahap `LayoutAnimation`, dan partial `DiffUtil` payload animation saat menyimpan item.

---

## Tech Stack

| Komponen | Library / Versi |
|---|---|
| Bahasa & Build | Kotlin (AGP `9.5.3` Built-in Kotlin), KSP `2.3.15` |
| UI & Navigasi | XML + ViewBinding, Material 3 `1.14.0`, Navigation Fragment `2.10.2`, RecyclerView `1.4.0`, SwipeRefreshLayout `1.2.0` |
| Arsitektur & DI | MVVM + Clean Architecture, Lifecycle ViewModel `2.11.1`, Dagger Hilt `2.61`, Coroutines `1.11.0` |
| Networking | Retrofit `3.0.0`, Converter Gson `3.0.0`, OkHttp `5.5.1` |
| Local Database | Room `2.8.5` (Runtime, KTX, Compiler via KSP) |
| Testing | JUnit4, MockK `1.14.13`, Turbine `1.2.1`, Coroutines Test, Robolectric `4.18.1`, MockWebServer `5.5.1`, Room Testing |

---

## Arsitektur (MVVM + Clean Architecture)

Aliran data bersifat **unidirectional** dan reaktif melalui `StateFlow` yang menggabungkan hasil API dengan `Flow<Set<Int>>` dari Room:

```text
UI (Fragments + Adapter)
   │  observe StateFlow<UiState> & trigger actions
   ▼
ViewModel (VisitorListViewModel / VisitorDetailViewModel)
   │  invoke UseCases
   ▼
Domain Layer (Pure Kotlin: VisitorStat, UseCases, VisitorStatRepository interface)
   ▲
   │  implements
Data Layer (VisitorStatRepositoryImpl)
   ├── Remote: Retrofit2 (VisitorStatApiService -> DTO -> Mapper)
   └── Local:  Room (VisitorStatsDatabase -> VisitorStatDao -> SavedVisitorStatEntity)
```

### Struktur Package (`com.example.visitorstats`)
- `domain/model/` — `VisitorStat`, `AppResult`, `SaveResult`
- `domain/repository/` — `VisitorStatRepository`
- `domain/usecase/` — `GetVisitorStatsUseCase`, `ObserveSavedIdsUseCase`, `SaveVisitorStatUseCase`, `ReloadVisitorStatsUseCase`
- `domain/util/` — `ValueFormatter` (formatting angka, durasi, ID, dan fallback `"-"`)
- `data/remote/` — `VisitorStatApiService`, `VisitorStatResponseDto`
- `data/local/` — `VisitorStatsDatabase`, `VisitorStatDao`, `SavedVisitorStatEntity`
- `data/mapper/` & `data/repository/` — Mapper & `VisitorStatRepositoryImpl`
- `di/` — `NetworkModule`, `DatabaseModule`, `RepositoryModule`
- `presentation/list/` & `presentation/detail/` — Fragments, ViewModels, UiStates, `VisitorStatAdapter`

---

## Cara Menjalankan, Testing & Build APK

Jalankan perintah berikut dari root project (`VisitorStats`):

### 1. Menjalankan Unit Test & Integration Test
```bash
./gradlew :app:testDebugUnitTest
```
- **Unit Test (`app/src/test/.../unit/`):** `ValueFormatterTest`, `VisitorStatMapperTest`, `VisitorStatUseCasesTest`, `VisitorListViewModelTest`, `VisitorDetailViewModelTest`.
- **Integration Test (`app/src/test/.../integration/`):** `VisitorStatDatabaseIntegrationTest` (Room in-memory DB) dan `VisitorStatRepositoryIntegrationTest` (MockWebServer + Retrofit + Room).

### 2. Build APK Debug
```bash
./gradlew :app:assembleDebug
```
Output APK tersedia di:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### 3. Install ke Emulator / Perangkat Android
```bash
./gradlew :app:installDebug
```

---

## CI/CD & Tag Release (GitHub Actions — Debug Only)

Workflow berada di [`.github/workflows/android-ci-cd.yml`](.github/workflows/android-ci-cd.yml) dengan konfigurasi kategori changelog di [`.github/release.yml`](.github/release.yml):

- **Push / Pull Request ke `main`:**
  1. Menjalankan seluruh **Unit Test & Integration Test** (`./gradlew :app:testDebugUnitTest`) dan mengunggah laporan test (`test-debug-reports`).
  2. Mem-build **Debug APK** (`./gradlew :app:assembleDebug`) dan mengunggahnya sebagai artifact (`visitor-stats-debug-apk`).
- **Push Tag `v*` (misal `v1.0.0`):**
  ```bash
  git tag -a v1.0.0 -m "Release v1.0.0"
  git push origin v1.0.0
  ```
  Setelah seluruh unit test, integration test, dan debug build lulus, workflow otomatis membuat **GitHub Release** berisi auto-generated changelog, metadata build debug (SHA-256 & ukuran APK), serta lampiran `VisitorStats-<tag>-debug.apk`.

