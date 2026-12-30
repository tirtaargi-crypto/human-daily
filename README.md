# huly — human daily

Aplikasi Android native. Status: **Fase 7 (Integrasi)**, versi 0.7.0.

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
| `core` | Waktu, kalender, salat, kiblat, keuangan, program latihan (Kotlin murni) |
| `domain` | Model dan kontrak repository |
| `data` | DataStore, Room, jaringan, unduhan, binding Hilt |
| `designsystem` | Token, Clay/Neumorphism, tipografi, komponen |
| `navigation` | Tujuan utama dan bottom bar |
| `feature/*` | Home, Modules, Insights, Profile |

`feature/islamic` berisi Quran, salat, kiblat, doa, dan tasbih. `feature/finance` berisi transaksi,
anggaran, tabungan, dan grafik. `feature/health` berisi program latihan, pustaka gerakan, timer,
air minum, dan jurnal tidur. `feature/productivity` berisi kalender, tugas, dan pengingat.
`feature/learning` berisi catatan, flashcard, dan timer fokus. `feature/growth` berisi kebiasaan dan
jurnal harian. Modul `utilities` belum ada.

## Roadmap

- [x] 1. Foundation
- [x] 2. Islamic Center (belum diverifikasi di perangkat; Asmaul Husna belum ada)
- [x] 3. Finance (belum diverifikasi di perangkat)
- [x] 4. Health (belum diverifikasi di perangkat)
- [x] 5. Productivity (belum diverifikasi di perangkat)
- [x] 6. Learning & Self Growth (belum diverifikasi di perangkat)
- [x] 7. Integration (Home, Insights, Profile, Settings; pilihan bahasa belum ada)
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
- Data disimpan di perangkat dan ikut cadangan bila pengguna masuk akun.
- Database naik lewat migrasi manual (versi 5 di Fase 6), jadi data lama tetap ada.

## Kesehatan

- Program latihan disusun dari usia, pengalaman, waktu, bagian tubuh yang dijaga, dan riwayat.
  Tanpa alat (cukup kursi, meja, atau dinding).
- Teks panduan gerakan dan aturan program ditulis untuk aplikasi ini dan **belum ditinjau pelatih
  atau tenaga medis**. Tinjau dulu sebelum rilis ke publik.
- Tidak ada hitungan kalori atau BMI.

## Akun dan cadangan (Supabase)

- Akun opsional. Yang dicadangkan: catatan, flashcard, sesi fokus, kebiasaan, jurnal, tugas, keuangan,
  kesehatan, ayat ditandai, riwayat baca, pengaturan ibadah, dan nama. Foto dan audio tidak ikut.
- Cadangan dibatasi aturan RLS per akun, tetapi tidak dienkripsi ujung ke ujung. Batas ukurannya 5 MB.
- Ini cadangan penuh satu akun, bukan sinkronisasi per baris. Cadangan di server yang belum pernah
  dilihat HP ini tidak ditimpa tanpa persetujuan pengguna. Pulihkan mengganti seluruh data di HP.
- URL proyek dan publishable key ada di `data/.../SupabaseApi.kt`. Keduanya memang boleh publik;
  akses dibatasi Row Level Security. **Jangan pernah** memasukkan secret/service_role key.
- Data di server dienkripsi oleh infrastruktur Supabase saja, bukan end-to-end: pemilik proyek
  dapat membacanya.
- Email bawaan Supabase hanya mengirim ke anggota organisasi proyek dan sangat dibatasi. Untuk
  pengguna lain, pasang SMTP sendiri.

Skema server (sudah diterapkan pada proyek):

```sql
create table public.backups (
  user_id uuid primary key default auth.uid() references auth.users on delete cascade,
  revision bigint not null default 1 check (revision > 0),
  upload_id uuid not null,
  device text not null check (char_length(device) <= 80),
  data jsonb not null check (pg_column_size(data) <= 5242880),
  updated_at timestamptz not null default now()
);
-- RLS aktif, anon tanpa akses, pengguna hanya bisa membaca dan mengubah barisnya sendiri.
```

## Catatan

- Data diambil saat pertama dibuka, lalu dibaca dari perangkat.
- Pengingat adzan memakai suara alarm sistem. Rekaman adzan tidak disertakan; pengguna dapat
  memilih suara sendiri lewat "Atur suara adzan".
- Asmaul Husna belum ada karena belum ditemukan sumber yang terverifikasi.
- Teks antarmuka masih ditulis di kode, belum di `strings.xml`.
- Ikon dan splash dipotong dari JPG 375×363 px; ganti dengan PNG ≥1024 px atau SVG.

## Lisensi font

Inter, SIL Open Font License 1.1 (https://github.com/rsms/inter).

## Produktivitas

- Tugas bisa punya tanggal, jam, prioritas, pengulangan (harian, mingguan, bulanan), subtugas, dan
  pengingat. Tugas tanggal 31 jatuh di hari terakhir pada bulan yang lebih pendek.
- Pengingat memakai satu alarm untuk pengingat berikutnya. Tanpa izin alarm tepat waktu, notifikasi
  bisa terlambat beberapa menit.
- Cadangan versi 2 menambah tugas, versi 3 menambah data Fase 6. Memulihkan cadangan lama tidak
  menghapus data baru yang ada di HP.

## Integrasi

- Home dirangkai dari data semua modul. Bagiannya bisa disembunyikan dan diurutkan, dengan paling
  banyak empat pintasan.
- Insights memakai jendela berjalan (hari ini, 7 hari, 30 hari) dan membandingkannya dengan jendela
  sebelumnya. Modul yang belum pernah diisi tidak ditampilkan.
- Modul bisa disembunyikan dari Modules, Home, dan Insights; datanya tetap tersimpan.
- Susunan Home dan modul tersembunyi ikut cadangan.

## Belajar

- Catatan tersimpan otomatis saat layar ditutup atau aplikasi ke latar belakang. Catatan yang
  dikosongkan dihapus.
- Flashcard memakai jarak pengulangan Leitner: 1, 3, 7, 14, lalu 30 hari. "Lupa" mengulang dari awal,
  "Ragu" muncul lagi besok. Latihan bebas tidak mengubah jadwal.
- Timer fokus menyimpan waktu selesai, jadi tetap berjalan saat aplikasi ditutup. Akhir sesi
  diberitahukan lewat alarm; tanpa izin alarm tepat waktu bisa terlambat beberapa menit. Hanya sesi
  fokus yang selesai penuh yang dicatat.

## Pengembangan diri

- Kebiasaan dijadwalkan per hari dalam seminggu. Hari di luar jadwal tidak memutus rentetan, dan hari
  ini yang belum ditandai belum dianggap terlewat.
- Jurnal satu catatan per hari: suasana hati, cerita, dan dua pertanyaan refleksi.

## Ilustrasi latihan

Gambar gerak dibuat di aplikasi (`core/Illustrations.kt`), tanpa file gambar atau video. Belum
ditinjau pelatih.

## Rilis dan update dari aplikasi

Aplikasi rilis memeriksa GitHub Release terbaru saat dibuka (dan saat dibuka kembali, paling sering sejam sekali), menampilkan daftar perubahan, lalu
mengunduh dan memasang APK setelah pengguna menekan tombol. Android tetap meminta konfirmasi
pemasangan. Alamat GitHub tidak ditampilkan di aplikasi.

**Sekali saja**, setelah kode di-push: buat kunci tanda tangan, simpan sebagai secret, dan jalankan
rilis pertama. Di Termux:

```bash
cd ~/huly && bash scripts/setup-signing.sh
```

Cadangkan folder `~/huly-keys`. Kunci yang hilang berarti aplikasi terpasang tidak bisa di-update.

**Setiap rilis:**

1. Ubah `appVersion` di `app/build.gradle.kts` (mis. `0.5.1`).
2. Tambahkan bagian `## 0.5.1` di `CHANGELOG.md`; baris berawalan `-` tampil di popup.
3. Push ke `main`. Workflow membuat tag `v0.5.1`, APK bertanda tangan, dan Release-nya.

APK debug dari Actions tidak bisa di-update dari aplikasi karena kuncinya berbeda setiap build.
Berpindah dari APK debug ke APK rilis perlu uninstall sekali (cadangkan data dulu).

Repo ini publik, jadi siapa pun bisa mengunduh APK rilisnya.

## Kontak developer

danrey: TikTok `dnreywn_`, Instagram `devreyw_`. Ikon dari Simple Icons (CC0); merek milik
pemiliknya masing-masing.
