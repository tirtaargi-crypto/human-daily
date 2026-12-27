# huly — human daily

Aplikasi Android native. Status: **Fase 3 (Keuangan)**.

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
| `core` | Waktu, kalender, salat, kiblat, hitungan keuangan (Kotlin murni) |
| `domain` | Model dan kontrak repository |
| `data` | DataStore, Room, jaringan, unduhan, binding Hilt |
| `designsystem` | Token, Clay/Neumorphism, tipografi, komponen |
| `navigation` | Tujuan utama dan bottom bar |
| `feature/*` | Home, Modules, Insights, Profile |

`feature/islamic` berisi Quran, salat, kiblat, doa, dan tasbih. `feature/finance` berisi transaksi,
anggaran, tabungan, dan grafik. Modul `health`, `productivity`, `learning`, `growth`, dan
`utilities` ditambahkan pada fasenya masing-masing.

## Roadmap

- [x] 1. Foundation
- [x] 2. Islamic Center (belum diverifikasi di perangkat; Asmaul Husna belum ada)
- [x] 3. Finance (belum diverifikasi di perangkat)
- [ ] 4. Health
- [ ] 5. Productivity
- [ ] 6. Learning & Self Growth
- [ ] 7. Integration (Home widget, Insights, Profile, Settings, bahasa)
- [ ] 8. Quality Assurance

## Sumber konten

- Teks Al-Qur'an (Mushaf Standar Indonesia), terjemahan, tafsir: Kementerian Agama RI, melalui
  API [EQuran.id](https://equran.id/apidev/v2). Audio murottal: [EveryAyah](https://everyayah.com).
- Doa dan dzikir: API [EQuran.id](https://equran.id/apidev/doa); sumber tiap bacaan ada di kolomnya.
- Syarat layanan EQuran.id (https://equran.id/terms): pemakaian wajar, data tidak boleh diperjualbelikan.
  Penyimpanan offline tidak disebut di sana, jadi minta izin mereka sebelum merilis ke publik.
- Jadwal salat, kiblat, tanggal Hijriah (Umm al-Qura) dihitung di perangkat.

## Keuangan

- Semua angka dalam rupiah bulat. Grafik dan ringkasan hanya dari transaksi yang dicatat.
- Anggaran berlaku tiap bulan. Notifikasi muncul saat pengeluaran bulan berjalan mencapai 80%
  atau melewati batas.
- Tabungan dicatat terpisah dan tidak dihitung sebagai pengeluaran.
- Data hanya ada di perangkat; sinkronisasi menunggu Supabase.
- Database naik ke versi 2 lewat migrasi manual, jadi data Fase 2 tetap ada.

## Catatan

- Data diambil saat pertama dibuka, lalu dibaca dari perangkat.
- Pengingat adzan memakai suara alarm sistem. Rekaman adzan tidak disertakan; pengguna dapat
  memilih suara sendiri lewat "Atur suara adzan".
- Asmaul Husna belum ada karena belum ditemukan sumber yang terverifikasi.
- Teks antarmuka masih ditulis di kode, belum di `strings.xml`.
- Supabase belum dipasang (dibutuhkan proyek dan anon key).
- Ikon dan splash dipotong dari JPG 375×363 px; ganti dengan PNG ≥1024 px atau SVG.

## Lisensi font

Inter, SIL Open Font License 1.1 (https://github.com/rsms/inter).
