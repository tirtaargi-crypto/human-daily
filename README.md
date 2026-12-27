# huly — human daily

Aplikasi Android native. Status: **Fase 1 (Foundation)**.

## Membangun

Prasyarat: JDK 21, Android SDK 36.

- Android Studio: buka folder ini, tunggu Gradle sync, jalankan konfigurasi `app`.
- Terminal: `./gradlew test assembleDebug`
- Tanpa komputer: unggah folder ini ke repository GitHub. Workflow `Android` di tab Actions
  membangun APK debug dan menyimpannya sebagai artifact `huly-debug-apk`.
- UI test (perlu emulator/perangkat): `./gradlew :designsystem:connectedDebugAndroidTest`

## Modul

| Modul | Isi |
|---|---|
| `app` | Activity, splash, NavHost, ViewModel utama |
| `core` | Logika waktu dan kalender (Kotlin murni) |
| `domain` | Model preferensi dan kontrak repository |
| `data` | Preferensi dengan DataStore, binding Hilt |
| `designsystem` | Token, Clay/Neumorphism, tipografi, komponen |
| `navigation` | Tujuan utama dan bottom bar |
| `feature/*` | Home, Modules, Insights, Profile |

Modul `feature:islamic`, `finance`, `health`, `productivity`, `learning`, `growth`, dan
`utilities` ditambahkan pada fasenya masing-masing.

## Roadmap

- [x] 1. Foundation (belum diverifikasi build Android)
- [ ] 2. Islamic Center
- [ ] 3. Finance
- [ ] 4. Health
- [ ] 5. Productivity
- [ ] 6. Learning & Self Growth
- [ ] 7. Integration (Home widget, Insights, Profile, Settings, bahasa)
- [ ] 8. Quality Assurance

## Catatan Fase 1

- Teks antarmuka masih ditulis langsung di kode, belum di `strings.xml`.
- Room, Supabase, Media3, WorkManager, dan Coil belum dipasang karena belum ada yang memakainya.
- Ikon launcher dan splash dipotong dari JPG 375×363 px. Ganti dengan PNG ≥1024 px atau SVG
  agar tajam: `designsystem/src/main/res/drawable-nodpi/huly_logo.png` dan
  `app/src/main/res/drawable-xxxhdpi/ic_launcher_foreground.png`.
- Splash sistem mengikuti tema perangkat, bukan pilihan tema di aplikasi.

## Yang perlu disiapkan untuk fase berikutnya

- Sumber teks Al-Qur'an, terjemahan, tafsir, dan audio beserta lisensinya.
- Proyek Supabase (URL dan anon key). Jangan pernah memasukkan service role key.

## Lisensi font

Inter, SIL Open Font License 1.1 (https://github.com/rsms/inter).
