# FotoStudio (Java Swing Desktop Application)

Aplikasi desktop pemesanan jasa fotografi studio berbasis **Java Swing**, **JDBC**, dan **MySQL** untuk **Apache NetBeans IDE 31** (kompatibel dengan **JDK 21** dan di atasnya).

## Status Saat Ini
Tahap yang selesai:
- **Tahap 1 — Fondasi Project & Database**: Struktur package `SNAPSTUDIO`, `Main.java`, `PasswordUtil.java`, `Koneksi.java`, 13 `Entity`, `database/fotostudio_db.sql`, `config.properties.example`, `.gitignore`, dan 12 gambar placeholder demo di `assets/demo/`.
- **Tahap 2 — DAO (`Interface` + `Imple`)**: `PaketFoto`, `KonsepFoto`, `Pelanggan`, dan `Jadwal` (dengan `PreparedStatement`, `try-with-resources`, transaksi JDBC, pengecekan overlap, dan `FOR UPDATE`).
- **Tahap 3 — Normalisasi Pelanggan & Halaman Daftar Paket**: Normalisasi nomor HP di `PelangganImple`, komponen `CardPaket`, halaman `PaketFotoPage`, serta `Main.java` yang langsung membuka `PaketFotoPage` setelah koneksi sukses.
- **Tahap 4 — Sistem Booking**:
  - `PelangganImple.normalizeNoHp()` mendukung awalan `0`, `62`, `+62` serta menghapus spasi, tanda hubung, titik, dan tanda kurung.
  - FK `jadwal.id_booking` diperbarui ke `ON DELETE RESTRICT` pada `database/fotostudio_db.sql` dan tersedia skrip migrasi `database/migrations/2027_01_01_fk_jadwal_booking_restrict.sql`.
  - `BookingInterface` & `BookingImple` (transaksi booking atomik + pembatalan/penolakan/kedaluwarsa yang melepas slot lewat `lepasSlotDariBooking()`).
  - `BookingPage` (tema *Soft Elegant*, slot 09:00–17:00 langsung dari database, validasi H-1 s.d. H+30 & kapasitas, dialog konfirmasi kode booking).
- **Tahap 5 — Penyempurnaan Booking & Pembayaran DP**:
  - Retry deadlock otomatis di `BookingImple.buatBooking()` (SQLState `40001` / error code `1213`, maks. 3 percobaan, koneksi baru, backoff bertahap, pesan aman `"Slot baru saja dipesan, silakan pilih jam lain."`).
  - Sistem kedaluwarsa otomatis idempotent (`prosesBookingKedaluwarsa()`, zona waktu `Asia/Makassar` WITA) dijalankan saat startup `Main.java`, sebelum memuat slot jadwal, dan sebelum menyimpan booking baru; tidak menyentuh `MENUNGGU_VERIFIKASI` / pembayaran terverifikasi / dibatalkan.
  - Dialog konfirmasi saat nomor HP sudah terdaftar atas nama berbeda (tanpa mengubah data lama secara otomatis).
  - `PembayaranInterface`, `PembayaranImple`, dan `PembayaranPage` (Transfer Bank & QRIS Simulasi, validasi bukti JPG/JPEG/PNG/PDF maks. 5 MB + cek magic bytes + nama file UUID ke `uploads/pembayaran/`, hanya ubah `status_pembayaran` ke `MENUNGGU_VERIFIKASI`).
- **Tahap 6 — Cek Booking & Admin**:
  - `CekBookingPage` (tema *Soft Elegant*): pencarian wajib kode booking + nomor HP ter-normalisasi, menjalankan kedaluwarsa otomatis terlebih dahulu, menampilkan alasan penolakan bukti, tombol `"Lanjutkan Pembayaran"` (`BELUM_DIBAYAR`) dan `"Upload Ulang Bukti"` (`DITOLAK`), serta memblokir pembayaran untuk booking `KEDALUWARSA` / `DIBATALKAN` / `DITOLAK` / `SELESAI`.
  - `AdminSession`, `AdminInterface`, `AdminImple`, dan `LoginAdmin` (tema *Dark Elegant*): autentikasi PBKDF2WithHmacSHA256 melalui `PasswordUtil`, pembersihan buffer password `char[]`, tanpa registrasi admin publik, dan pencatatan `activity_log`.
  - `DashboardInterface`, `DashboardImple`, dan `DashboardAdmin` (tema *Dark Elegant*): dilindungi guard `AdminSession`, 6 KPI langsung dari agregasi SQL, 2 grafik Java2D (pendapatan & jumlah booking 6 bulan), manajemen booking (cari/detail/terima/tolak beserta pelepasan slot), antrean verifikasi pembayaran, preview bukti aman (`uploads/pembayaran/` & `assets/demo/`), serta log aktivitas admin.
  - Verifikasi pembayaran transaksional (`PembayaranImple.verifikasiSetujuiDp` & `verifikasiTolakDp`) dengan penguncian `booking -> pembayaran` (`FOR UPDATE`), pencegah transaksi ganda, pencatatan `id_admin_verifikator`, `tanggal_verifikasi`, `transaksi`, `activity_log`, dan `notifikasi`.
- **Tahap 7 — Perbaikan Status Booking & Pelunasan**:
  - `BookingImple.prosesBookingKedaluwarsa()` kini juga mengkedaluwarsakan booking dengan `status_pembayaran = 'DITOLAK'` (selain `BELUM_DIBAYAR`) ketika `batas_waktu_bayar` terlewati, melepas slot lewat `lepasSlotDariBooking()` secara atomik, tetap idempotent, serta mengecualikan `MENUNGGU_VERIFIKASI`, `DP_TERVERIFIKASI`, `LUNAS`, `DIBATALKAN`, `DITOLAK` (booking), `SELESAI`, dan `KEDALUWARSA`.
  - `PembayaranImple.verifikasiTolakDp()` mempertahankan riwayat pembayaran ditolak, menyimpan alasan penolakan, tidak melepas slot, dan memperpanjang `booking.batas_waktu_bayar` berdasarkan nilai `batas_bayar_jam` dari tabel `pengaturan` (fallback 24 jam).
  - `DashboardImple.terimaBooking()` dibatasi hanya jika `status_pembayaran` adalah `DP_TERVERIFIKASI` atau `LUNAS` (dengan guard SQL `WHERE` dan pesan `"Booking belum dapat diterima karena pembayaran DP belum diverifikasi."`).
  - Fitur **Catat Pelunasan** atomik (`PembayaranImple.catatPelunasan()`): hanya untuk booking `DP_TERVERIFIKASI` non-final, menghitung sisa langsung dari DB (`total_harga - SUM(DISETUJUI)`), mencegah overpayment/duplikasi, mencatat baris `pembayaran` (`PELUNASAN`) + `transaksi`, dan mengubah `status_pembayaran` menjadi `LUNAS` saat total terbayar tepat sama dengan `total_harga`.
  - Fitur **Tandai Selesai** atomik (`DashboardImple.tandaiBookingSelesai()`): hanya untuk booking `DITERIMA` dan `LUNAS` disertai verifikasi total pembayaran di DB, serta bersifat final.
  - Modal **Detail Booking** *Dark Elegant* di `DashboardAdmin` menampilkan status booking/pembayaran, alasan penolakan, ringkasan keuangan, tab riwayat pembayaran & transaksi, preview bukti aman (termasuk penanda `DICATAT_ADMIN`), serta tombol aksi kontekstual `Catat Pelunasan` dan `Tandai Selesai`.
- **Tahap 8 — Pembatalan Booking & Refund**:
  - `RefundInterface` & `RefundImple`: daftar refund berfilter (kata kunci + status), detail refund, pembacaan default `persentase_refund` dari tabel `pengaturan` (50%), serta penyelesaian refund atomik (`selesaikanRefund()`).
  - `DashboardImple.batalkanBooking()` & `tolakBooking()` berjalan dalam satu transaksi JDBC: alasan wajib, menolak bukti pembayaran yang masih menggantung, otomatis membuat baris `refund` berstatus `DIPROSES` dan mengubah `status_pembayaran = 'REFUND_DIPROSES'` bila sudah ada pembayaran `DISETUJUI`, mencegah duplikasi refund, serta melepas slot jadwal tanpa menghapus riwayat booking/pembayaran.
  - `RefundImple.selesaikanRefund()`: memvalidasi `status_refund == 'DIPROSES'` dan `id_transaksi IS NULL`, mencatat baris `transaksi` (`REFUND`, `BERHASIL`), memperbarui `refund` ke `SELESAI` beserta `processed_at`, mengubah `booking.status_pembayaran` ke `REFUND_SELESAI` bila tidak ada refund terbuka lain, serta aman dari klik/proses ulang.
  - **Pendapatan Bersih Dashboard** (`DashboardImple.getStatistik()` & `getGrafikPendapatanBulanan()`): dihitung sebagai `SUM(pembayaran.nominal_dibayar WHERE status_verifikasi = 'DISETUJUI') - SUM(refund.nominal_refund WHERE status_refund = 'SELESAI')` sehingga bebas double-counting dan refund `DIPROSES` belum mengurangi pendapatan aktual.
  - **Validasi Waktu Selesai Sesi (`DashboardImple.tandaiBookingSelesai()`)**: menghitung waktu selesai sesi dari `tanggal_pemotretan + jam_mulai + paket_foto.durasi_menit` pada zona waktu `Asia/Makassar` (WITA) dan menolak penyelesaian sebelum sesi berakhir dengan pesan `"Booking belum dapat diselesaikan karena sesi pemotretan belum berakhir."`.
  - **Tombol `Terima Booking` dihapus** (termasuk `DashboardInterface.terimaBooking` & `DashboardImple.terimaBooking`) karena persetujuan DP sudah otomatis menerima booking secara atomik.
  - Halaman **Kelola Refund**, badge status berwarna, modal **Detail Refund**, dialog konfirmasi **Batalkan/Tolak Booking** (dengan pratinjau nominal refund real-time), tab **Riwayat Refund** pada Detail Booking, serta sanitasi pesan error (`formatUserError`) agar error SQL mentah tidak ditampilkan ke pengguna.

> **Catatan Kejujuran Teknis**:
> 1. Lingkungan pembuatan project ini tidak memiliki `javac`/JDK, MySQL server, maupun Apache NetBeans. Karena itu seluruh file `.java` **belum dikompilasi/diuji terhadap MySQL hidup** di sini dan perlu Anda compile/jalankan di NetBeans 31 + XAMPP lokal.
> 2. Saya **tidak membuat file `.form` palsu**. `PaketFotoPage`, `BookingPage`, `PembayaranPage`, `CekBookingPage`, `LoginAdmin`, `DashboardAdmin`, dan `CardPaket` saat ini ditulis secara programatik (tanpa metadata XML `.form`), sehingga **belum dapat diedit langsung melalui tab Design (GUI Builder) NetBeans** sampai dibuat ulang sebagai *JFrame Form / JPanel Form* di dalam NetBeans.
> 3. **Keterbatasan skema saat ini (tidak diubah sepihak)**:
>    - Tabel `pengaturan` belum memiliki baris `batas_bayar_ulang_jam`, sehingga penolakan DP sementara menggunakan ulang `batas_bayar_jam` (`24` jam).
>    - Kolom `pembayaran.bukti_path` masih `VARCHAR(255) NOT NULL`, sehingga pelunasan yang dicatat admin tanpa unggahan file menggunakan nilai literal `"DICATAT_ADMIN"`.
>    - Enum `pembayaran.metode_pembayaran` hanya memiliki `('TRANSFER_BANK', 'QRIS_SIMULASI')` (belum ada `'TUNAI'`), sehingga dialog `Catat Pelunasan` hanya menawarkan metode yang sudah tersedia.
>    - Tabel `refund` tidak memiliki kolom `metode_refund` maupun `bukti_refund_path`; metode pengembalian dana disimpan di `transaksi.metode` (`VARCHAR(40)`) saat refund ditandai `SELESAI`.
>    - Status pada `booking.status_pembayaran` memakai `REFUND_DIPROSES` / `REFUND_SELESAI`, sedangkan `refund.status_refund` memakai `MENUNGGU` / `DIPROSES` / `SELESAI` / `DITOLAK` — keduanya dipertahankan sesuai skema yang ada.

## Struktur Folder
```text
FotoStudio/
├── assets/
│   └── demo/                  # 12 gambar placeholder data demonstrasi (ikut GitHub)
├── src/
│   ├── Entity/                # 13 POJO Entity + Enum status (sesuai tabel MySQL)
│   ├── Interface/             # Kontrak DAO (PaketFoto, KonsepFoto, Pelanggan, Jadwal, Booking, Pembayaran, Admin, Dashboard)
│   ├── Imple/                 # Implementasi JDBC & transaksi
│   ├── Koneksi/               # Koneksi.java (JDBC + config.properties + APP_ZONE Asia/Makassar)
│   └── fotostudio/
│       ├── Main.java          # Entry point Swing -> cek DB -> expiry -> PaketFotoPage
│       ├── AdminSession.java  # Pengelola sesi login admin in-memory (tanpa password hash)
│       ├── PasswordUtil.java  # PBKDF2WithHmacSHA256 hash & verify
│       ├── halaman/           # PaketFotoPage, GaleriPage, BookingPage, PembayaranPage, CekBookingPage, LoginAdmin, DashboardAdmin, PanelManajemenPaket, PanelManajemenKonsep, PanelManajemenJadwal, PanelGaleriAdmin, PanelLaporanAdmin (programatik, belum ada .form)
│       └── komponen/          # CardPaket.java (Soft Elegant reusable card)
├── database/
│   ├── fotostudio_db.sql      # Schema lengkap + data demonstrasi
│   └── migrations/            # Migrasi FK jadwal.id_booking ON DELETE RESTRICT
├── uploads/                   # File upload runtime pengguna (diabaikan .gitignore)
│   ├── galeri/
│   ├── pembayaran/
│   └── konsep/
├── backups/                   # File backup SQL runtime (diabaikan .gitignore)
├── config.properties.example
├── .gitignore
└── README.md
```

## Panduan Instalasi & Menjalankan di NetBeans IDE 31

### 1. Siapkan Database MySQL (XAMPP & phpMyAdmin)
1. Buka **XAMPP Control Panel** lalu klik **Start** pada **Apache** dan **MySQL**.
2. Buka `http://localhost/phpmyadmin`.
3. Pilih tab **Import**, pilih file `FotoStudio/database/fotostudio_db.sql`, lalu klik **Go / Import**.
4. Pastikan database `fotostudio_db` muncul dengan 13 tabel.

### 2. Siapkan Konfigurasi Koneksi
1. Salin `FotoStudio/config.properties.example` menjadi `FotoStudio/config.properties`.
2. Sesuaikan `db.host`, `db.port`, `db.user`, `db.password`, serta opsi opsional `db.useSSL` (`false` untuk localhost XAMPP, `true` untuk server dengan TLS) dan `db.allowPublicKeyRetrieval` dengan MySQL/MariaDB Anda.
3. File `config.properties`, isi folder `uploads/` (selain `.gitkeep`), dan `backups/` sudah diabaikan oleh `.gitignore` agar kredensial dan data lokal tidak ikut ter-push ke GitHub.
4. Anda juga dapat menimpa konfigurasi menggunakan environment variable: `FOTOSTUDIO_DB_HOST`, `FOTOSTUDIO_DB_PORT`, `FOTOSTUDIO_DB_NAME`, `FOTOSTUDIO_DB_USER`, `FOTOSTUDIO_DB_PASSWORD`, `FOTOSTUDIO_DB_USE_SSL`, `FOTOSTUDIO_DB_ALLOW_PUBLIC_KEY`.

### 3. Gambar Placeholder Data Demonstrasi
12 file gambar placeholder yang cocok dengan path di `database/fotostudio_db.sql` disimpan di `FotoStudio/assets/demo/` agar dapat ikut disimpan di repository GitHub. Folder `uploads/` tetap khusus untuk file unggahan runtime pelanggan/admin.

### 4. Buka Project di Apache NetBeans IDE 31
1. Buka NetBeans 31 → **File → New Project → Java with Ant → Java Application** (atau *Java Project with Existing Sources*).
2. Beri nama project `FotoStudio`, arahkan lokasi ke folder `FotoStudio/`, dan pastikan **Source Package Folders** menunjuk ke `FotoStudio/src`.
3. Pilih **JDK 21** (atau JDK lebih baru yang kompatibel) pada *Project Properties → Libraries → Java Platform*.
4. Tambahkan dependency **MySQL Connector/J** (`mysql-connector-j-9.x.x.jar`) melalui klik kanan **Libraries → Add JAR/Folder**.
5. Pastikan **Main Class** di *Project Properties → Run* adalah `fotostudio.Main`.
6. Klik **Run Project (F6)** untuk memverifikasi koneksi database berhasil.

## Kredensial Admin Demonstrasi
- **Username**: `admin`
- **Password**: `AdminFoto2027!`

> Password disimpan di tabel `admin` dalam format hash `PBKDF2WithHmacSHA256` (bukan plaintext). **Segera ganti password** melalui menu Pengaturan atau buat hash baru dengan menjalankan:
> ```bash
> java -cp build/classes fotostudio.PasswordUtil "PasswordBaruAnda"
> ```

## Pembaruan Tahap 9 — Penyebab Refund, Pengajuan Pembatalan, & Manajemen Studio
1. **Aturan Refund Berdasarkan Penyebab Pembatalan**: Dialog penolakan/pembatalan admin mewajibkan pemilihan penyebab:
   - `PIHAK_STUDIO` → refund otomatis **100%** dari total pembayaran berstatus `DISETUJUI`.
   - `PERMINTAAN_PELANGGAN` → refund mengikuti persentase pada tabel `pengaturan` (`persentase_refund`, default 50%).
   - Nominal refund ditampilkan sebelum konfirmasi, dan duplikasi refund dicegah dengan pemeriksaan baris `refund` aktif (`FOR UPDATE`).
2. **Pengajuan Pembatalan oleh Pelanggan (`CekBookingPage`)**: Pelanggan dapat melihat status refund, nominal refund, dan alasan pembatalan. Untuk booking berstatus `MENUNGGU_KONFIRMASI` atau `DITERIMA`, tombol **Ajukan Pembatalan** mengubah status menjadi `MENUNGGU_PEMBATALAN` tanpa melepas slot jadwal. Admin dapat menyetujui (membuka dialog penyebab & refund lalu melepas slot) atau menolak (mengembalikan status aktif dan tetap mengunci slot).
3. **Manajemen Paket Foto (`PanelManajemenPaket`)**: Daftar, tambah, edit, aktif/nonaktif, serta proteksi hapus permanen bagi paket yang sudah pernah dipakai pada tabel `booking`.
4. **Manajemen Konsep Foto (`PanelManajemenKonsep`)**: Daftar, tambah, edit, aktif/nonaktif, upload gambar aman ke `uploads/konsep/` (JPG/JPEG/PNG maks. 5 MB dengan validasi *magic bytes* dan nama UUID), serta proteksi hapus bagi konsep yang digunakan booking.
5. **Manajemen Jadwal Studio (`PanelManajemenJadwal`)**: Menampilkan seluruh slot operasional per jam (`09:00–17:00` WITA) per tanggal, mendukung penutupan slot tersedia dengan alasan wajib (`jadwal.keterangan`), pembukaan kembali slot tertutup, serta melindungi slot berstatus `DIBOOKING`.

### Catatan Keterbatasan Skema Database
- Tabel `pengaturan` belum memiliki `batas_bayar_ulang_jam` (menggunakan ulang `batas_bayar_jam`).
- Kolom `pembayaran.bukti_path` bersifat `NOT NULL` (pelunasan langsung admin menyimpan penanda `"DICATAT_ADMIN"`).
- Enum `pembayaran.metode_pembayaran` hanya memiliki `TRANSFER_BANK` dan `QRIS_SIMULASI` (belum ada `'TUNAI'`).
- Tabel `refund` belum memiliki `metode_refund` / `bukti_refund_path` (metode disimpan pada `transaksi.metode`).
- Tabel `booking` belum memiliki kolom `status_sebelum_pembatalan`; saat admin menolak pengajuan pembatalan pelanggan (`MENUNGGU_PEMBATALAN`), status aktif dipulihkan secara konsisten dari `status_pembayaran` (`DP_TERVERIFIKASI`/`LUNAS` → `DITERIMA`, selain itu → `MENUNGGU_KONFIRMASI`).
- Tabel `galeri` belum memiliki kolom `is_active` (status aktif/nonaktif foto belum dapat disimpan tanpa migrasi skema yang disetujui).

## Pembaruan Tahap 10 — Perbaikan Persetujuan DP, Galeri Foto, & Laporan Admin
1. **Perbaikan Bug `verifikasiSetujuiDp` (`PembayaranImple.java`)**: Saat `status_booking` adalah `MENUNGGU_PEMBATALAN`, persetujuan bukti DP hanya memperbarui `status_pembayaran` menjadi `DP_TERVERIFIKASI` (atau `LUNAS` untuk `PENUH`), mempertahankan `status_booking = 'MENUNGGU_PEMBATALAN'`, dan tidak menghapus `alasan_pembatalan`. Alur untuk status booking lainnya tetap dipertahankan seperti sebelumnya.
2. **Galeri Foto Admin (`GaleriInterface`, `GaleriImple`, `PanelGaleriAdmin`)**: Tampilan grid 3 kolom dengan pratinjau thumbnail, filter kata kunci dan kategori, tambah/edit metadata & tautan paket/konsep opsional, unggah gambar JPG/JPEG/PNG maks. 5 MB tervalidasi *magic bytes* dengan nama UUID ke `uploads/galeri/`, serta hapus aman (tidak menghapus file demo `assets/demo/` maupun file yang masih direferensikan baris lain).
3. **Laporan Admin (`LaporanInterface`, `LaporanImple`, `PanelLaporanAdmin`)**:
   - **Laporan Booking**: Total booking, diterima, menunggu konfirmasi, dibatalkan, selesai, dan daftar booking sesuai periode.
   - **Laporan Pendapatan**: Total pembayaran terverifikasi (`status_verifikasi = 'DISETUJUI'`), total refund selesai (`status_refund = 'SELESAI'`), pendapatan bersih (`pembayaran terverifikasi - refund selesai`), informasi refund `MENUNGGU`/`DIPROSES` (tidak mengurangi pendapatan bersih), serta rincian buku besar dari tabel `transaksi`.
   - Filter periode: **Hari Ini**, **Minggu Ini** (Senin–Minggu WITA), **Bulan Ini**, dan **Rentang Khusus** (`YYYY-MM-DD`).

## Pembaruan Tahap 11 — Galeri Foto untuk Pelanggan
1. **Halaman `GaleriPage` (tema *Soft Elegant*)**: Dapat diakses langsung melalui tombol **Galeri** pada `PaketFotoPage` tanpa login admin atau registrasi pelanggan, serta menyediakan tombol **← Kembali ke Paket**.
2. **Grid Responsif & Preview Besar**: Menampilkan gambar (rasio proporsional), judul, kategori, dan konsep terkait (jika tersedia) dalam grid 1–3 kolom responsif. Mengklik kartu foto membuka dialog pratinjau ukuran besar (dapat ditutup dengan tombol **Tutup** atau tombol `Esc`).
3. **Filter Kategori Aktual (`GaleriImple`)**: Menggunakan `getDaftarKategori()` dan `findAll("", kategori)` dari database dengan opsi **Semua** serta pesan kosong informatif; tidak ada fitur tambah/edit/hapus/upload maupun data dummy baru.
4. **Catatan Keterbatasan Skema**: Karena tabel `galeri` belum memiliki kolom `is_active` (skema tidak diubah), foto yang dihapus admin otomatis hilang, sedangkan penyaringan aktif/nonaktif menunggu persetujuan migrasi kolom `is_active`.


