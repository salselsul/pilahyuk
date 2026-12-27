# Spesifikasi Desain UI/UX — PilahYuk

Dokumen ini merangkum seluruh sistem desain, arsitektur layar, komponen, aset visual, dan alur interaksi dari prototipe akhir **PilahYuk** (`pilahyuk_prototype.html`) sebagai acuan implementasi di **Figma**, **Flutter**, maupun **Android (Kotlin)**.

---

## 1. Identitas Visual & Design Tokens

### 1.1 Logo Aplikasi
- **Bentuk**: Ikon aplikasi *rounded-square* putih bersih dengan simbol daun melingkar bergradasi hijau tua → emerald → toska → kuning-hijau.
- **Aturan penggunaan**:
  - Header Beranda: `28 × 28 px` (radius `~7 px`) di kiri, sejajar dengan wordmark **PilahYuk**.
  - Splash Screen: `30 × 30 px` di pojok kiri atas.
  - Halaman Login/Daftar & popup Tentang PilahYuk: `32 × 32 px`.
  - Pastikan sudut *rounded* tetap transparan tanpa latar hitam atau bayangan berlebih.

### 1.2 Palet Warna

| Peran | Hex | Penggunaan |
| --- | --- | --- |
| Primary Splash | `#1CB275` | Latar solid Splash Screen (menyatu dengan latar foto tempat sampah *close-up*) |
| Primary Forest | `#1F6F54` | Header aktif, tombol utama aksen hijau, ikon tab navigasi aktif |
| Primary Deep | `#2D936C` | Gradasi kartu hero, focus ring input |
| Dark Ink / CTA | `#14211A` | Teks judul utama, tombol CTA utama (`Scan Sampah`, `Masuk`, `Simpan Perubahan`) |
| App Canvas Bg | `#F7FAF8` / `#F4F7F5` | Latar dasar halaman |
| Surface Card | `#FFFFFF` | Kartu konten, form, bottom sheet modal, bar navigasi bawah |
| Soft Neutral Bg | `#F6FAF7` / `#EFF5F1` | Input form, segmented tab control (`Masuk` / `Daftar`) |
| Warm Accent | `#FDE68A` | Avatar default, aksen dekoratif lingkaran header |
| Soft Yellow Bg | `#FFF3CD` / `#FEF3C7` | Badge notifikasi, highlight edukasi/tips |

### 1.3 Token Warna 4 Kategori Sampah (`SKPL-NF-008`)

| Kode | Kategori | Ikon (Lucide) | Bg Kartu | Soft Card | Warna Utama / Pill | Border |
| --- | --- | --- | --- | --- | --- | --- |
| `KTG-01` | **Organik** | `leaf` | `#E3F7EC` | `#F0FBF5` | `#1E7E53` | `#BCE8D0` |
| `KTG-02` | **Anorganik** | `recycle` | `#E3F2FD` | `#EFF7FE` | `#1967D2` | `#B9DCFB` |
| `KTG-03` | **B3** | `alert-triangle` | `#FFE8EA` | `#FFF2F3` | `#C62839` | `#FFC8CE` |
| `KTG-04` | **Residu** | `trash-2` | `#EFE8FA` | `#F6F2FC` | `#6A3BB5` | `#D8C7F3` |

> **Catatan desain**: Pada kartu kategori (Beranda, Edukasi, dan header modal detail kategori), gunakan **ikon vektor berwarna** di dalam *badge* warna solid (`c.pill`, ikon putih). Foto asli (*real cutout*) dipakai khusus untuk **16 contoh barang**, **banner Scan Jenis Sampah**, **3 artikel/ide daur ulang**, dan **riwayat scan**.

### 1.4 Tipografi
- **Font Utama**: `Inter` (`400 Regular`, `500 Medium`, `600 SemiBold`, `700 Bold`, `800 ExtraBold`).
- **Skala Tipografi**:
  - Judul layar / Hero: `18–24 px`, `ExtraBold (800)`, `leading-tight`.
  - Judul kartu / section: `14–16 px`, `ExtraBold (800)` atau `Bold (700)`.
  - Teks isi / form input: `12–14 px`, `Medium–SemiBold`.
  - Label badge / bottom nav: `10–11 px`, `SemiBold–Bold`.

### 1.5 Elevasi, Radius & Layering
- **Radius**:
  - Header hero melengkung bawah: `rounded-b-[34px]`
  - Kartu utama / container form / menu profil: `rounded-[24px]`–`rounded-[28px]`
  - Ikon & thumbnail contoh barang: `rounded-xl` (`12 px`)–`rounded-2xl` (`16 px`)
  - Tombol CTA, filter chip, badge: `rounded-full`
- **Aturan z-index (penting untuk mencegah elemen terpotong)**:
  - Setiap wrapper konten yang memakai margin negatif (`-mt-6`) di bawah header `relative overflow-hidden` **wajib** diberi `relative z-10` agar kartu putih selalu tampil utuh di depan header hijau (khususnya pada layar **Login/Daftar** dan **Profil**).

---

## 2. Arsitektur Navigasi & Daftar Layar

Bottom Navigation Bar muncul pada 5 tab utama (**Beranda**, **Scan**, **Peta**, **Edukasi**, **Profil**) dan disembunyikan pada **Splash Screen** serta **Login/Daftar**.

```
Splash Screen
   ├── Mulai Sekarang → Login / Daftar (Masuk | Daftar | Lanjut sebagai Tamu) → Beranda
   └── Lewati → Beranda

Beranda (Home)
   ├── Header: Logo PilahYuk (kiri) + Tombol Notifikasi (kanan)
   ├── Sapaan Profil (bawah header): "Halo, {Nama}!"
   ├── Hero Banner AI Scan ("Scan Jenis Sampah") → Tab Scan
   ├── Grid 4 Kategori Sampah (Ikon Berwarna) → Bottom Sheet Detail Kategori
   └── Artikel & Ide Daur Ulang Terbaru → Bottom Sheet Detail Artikel
```

### 2.1 Layar 1 — Splash Screen (`splash`)
- **Latar**: Solid `#1CB275` penuh satu layar.
- **Atas**: Logo PilahYuk + nama aplikasi, tagline singkat, tombol utama **Mulai Sekarang**, dan tautan **Lewati**.
- **Bawah**: Foto *close-up* besar (*sepotong*, `w-[118%] -ml-[9%]` di dalam `overflow-hidden`) bagian atas tong sampah hijau tua dengan **logo daur ulang putih di tengah**, meluap dengan sampah campur (botol plastik, botol kaca, kaleng perak & kuning, koran, kardus, kulit pisang, sisa apel, daun, dan baterai), tanpa teks tambahan.

### 2.2 Layar 2 — Login / Daftar (`auth`)
- **Header hijau melengkung (`#1F6F54` → `#2D936C`)**: Logo PilahYuk, judul kontekstual (*Selamat Datang!* / *Buat Akun Baru*), dan deskripsi singkat.
- **Card Form (`-mt-6 relative z-10`)**:
  - Segmented tab: **Masuk** | **Daftar**.
  - Field **Masuk**: Email, Kata Sandi (dengan tombol *toggle* lihat/sembunyikan sandi).
  - Field **Daftar**: Nama Lengkap, Peran Utama (*Anak Kos* / *Ibu Rumah Tangga* / *Pengguna Umum*), Email, Kata Sandi. *(Tanpa kolom kecamatan/domisili karena lokasi diambil otomatis dari GPS HP.)*
  - Tombol CTA utama + pemisah `atau` + tombol **Lanjut sebagai Tamu**.

### 2.3 Layar 3 — Beranda (`home`)
- **Header tetap di atas**: Logo **PilahYuk** di kiri + ikon lonceng **Notifikasi** di kanan (membuka bottom sheet daftar notifikasi + badge jumlah *unread*).
- **Sapaan Profil di bawah header**: Menyapa nama pengguna aktif (contoh: *Halo, Salsabila!*) dan ajakan singkat memilah sampah dari rumah.
- **Hero Banner AI Scan**: Tombol **Scan Sampah** di kiri + thumbnail foto tumpukan sampah campur (`scan jenis sampah`) di kanan.
- **Grid 4 Kategori Sampah (4 kolom)**: Kotak pastel + *badge* ikon warna solid (`leaf`, `recycle`, `alert-triangle`, `trash-2`) untuk **Organik**, **Anorganik**, **B3**, dan **Residu**.
- **Bagian Artikel Terbaru**: Kartu ringkas menuju 3 panduan/ide daur ulang.

### 2.4 Layar 4 — AI Scan Sampah (`scan`)
- **Layar bersih tanpa label debug di dalam frame HP** *(panel simulator uji objek hanya ditaruh di luar frame HP pada demo desktop)*.
- **State Kamera**:
  - `idle`: Viewfinder kamera dengan bingkai sudut, toggle flash, dan tombol shutter ambil foto.
  - `loading`: Indikator pemindaian objek oleh model AI.
  - `result`: Kartu hasil klasifikasi menampilkan foto barang (`object-contain bg-white`), kode & badge kategori (`KTG-01` s.d. `KTG-04`), persentase akurasi (*confidence*), saran penanganan singkat, tombol simpan ke **Riwayat Scan**, dan tombol scan ulang.
  - `error`: Penanganan objek buram / tidak dikenali dengan ajakan foto ulang.

### 2.5 Layar 5 — Peta & Pencarian Bank Sampah (`map`)
- **Fitur**: Kolom pencarian teks, filter area/wilayah, dan daftar kartu titik Bank Sampah.
- **Data Terverifikasi (Kota Bandung & Kab. Bandung)**:

| Kode | Nama | Alamat | Jam Operasional | Kontak |
| --- | --- | --- | --- | --- |
| `BS-0001` | Bank Sampah Induk Kota Bandung (Cab. Sadang Serang) | Jl. Sadang Tengah No. 6, Sekeloa, Kec. Coblong, Kota Bandung 40133 | Senin–Jumat, 08.00–16.30 | `0859-2806-1940` |
| `BS-0002` | Bank Sampah Hijau Lestari | Jl. Jurang Gg. Akinari, Kel. Pasteur, Kec. Sukajadi, Kota Bandung | Hubungi pengelola di jam & hari kerja | — |
| `BS-0003` | Bank Sampah Bumi Inspirasi | Jl. Cisitu Indah VI No. 188, Dago, Kec. Coblong, Kota Bandung 40135 | Minggu, 12.30–14.30 | `(022) 2504040` |
| `BS-0004` | Bank Sampah Bersinar | Jl. Terusan Bojongsoang No. 174A, Baleendah, Kab. Bandung 40375 | Senin–Jumat 08.00–16.00, Sabtu 08.00–14.00 | `0851-8686-1856` |
| `BS-0005` | Bank Sampah Resik Babakan Sari | Jl. Babakan Sari No. 64, Kec. Kiaracondong, Kota Bandung 40272 | Senin–Jumat, 09.00–16.00 | `0812-1063-5356` |

- **Integrasi Maps Asli (Tahap Implementasi Android/Flutter)**:
  - Ambil GPS HP (`ACCESS_FINE_LOCATION` + `ACCESS_COARSE_LOCATION`).
  - Query **Overpass API (OpenStreetMap)** di `https://overpass-api.de/api/interpreter` radius `5000m` (`amenity=recycling` / `name~"Bank Sampah",i`), gabungkan dengan data lokal di atas sebagai *fallback*.
  - Hitung jarak dengan rumus **Haversine** dan urutkan dari terdekat.
  - Tombol arah rute membuka `https://www.google.com/maps/dir/?api=1&destination={lat},{lng}`.

### 2.6 Layar 6 — Edukasi & Ide Daur Ulang (`edu`)
- Filter kategori (`Semua`, `Organik`, `Anorganik`, `B3`, `Residu`).
- Grid `2 × 2` kartu kategori dengan ikon vektor berwarna (`c.pill`).
- Modal **Detail Kategori** menampilkan definisi, panduan penanganan, dan daftar **4 contoh barang** lengkap dengan foto bersih (`object-contain p-1 bg-white`).
- Daftar **3 Artikel & Ide Daur Ulang** (`object-cover` penuh):
  1. *Cara membuat kompos dari sisa dapur di kos* (foto: `kompos.jfif`)
  2. *Mengenal kode angka pada botol plastik (PET–HDPE)* (foto: `no botol.jfif`)
  3. *Ide daur ulang botol plastik jadi pot gantung* (foto: `pot.jfif`)

### 2.7 Layar 7 — Profil (`profile`)
- **Header hijau melengkung**: Avatar inisial berwarna dinamis, Nama Lengkap, Email, badge Peran Utama, dan tombol kaca **Edit** di kanan atas.
- **Kartu Statistik (`-mt-6 relative z-10`)**: Jumlah **Riwayat Scan** dan jumlah **Titik Bank Sampah**.
- **Menu Pengaturan**:
  - **Edit Profil** → Bottom sheet ubah **Warna Avatar** (5 pilihan pastel: `#FDE68A`, `#BBF7D0`, `#BFDBFE`, `#DDD6FE`, `#FECDD3`), **Nama Lengkap** (sinkron ke sapaan Beranda), **Email**, dan **Peran Utama**.
  - **Riwayat Scan** → Bottom sheet daftar hasil scan sebelumnya beserta foto item.
  - **Notifikasi Pengingat** → Toggle *Aktif / Nonaktif*.
  - **Tentang PilahYuk** → Informasi versi & tim proyek RPL2 UNIKOM.
  - **Ganti Akun / Daftar** → Kembali ke layar Auth.
  - **Keluar** → Logout kembali ke layar Auth.

---

## 3. Daftar 16 Aset Foto Contoh Barang

Semua foto barang menggunakan latar bersih/transparan (`object-contain`) agar serasi di atas kartu putih maupun pastel:

| Kategori | Item 1 | Item 2 | Item 3 | Item 4 |
| --- | --- | --- | --- | --- |
| **Organik (`KTG-01`)** | Kulit Buah *(potongan buah campur)* | Sisa Sayuran | Daun Kering | Sisa Makanan *(bukan apel)* |
| **Anorganik (`KTG-02`)** | Botol Plastik | Kaleng Minuman | Kardus & Kertas | Botol Kaca |
| **B3 (`KTG-03`)** | Baterai Bekas | Lampu Neon | Obat Kedaluwarsa | Kaleng Cat / Aerosol |
| **Residu (`KTG-04`)** | Tisu Bekas | Spons Bekas | Kemasan Multilapis | Popok Sekali Pakai |

---

## 4. Checklist Implementasi (Handover ke Dev / Figma)
- [ ] Pastikan file logo, 16 foto contoh barang, 1 foto banner scan, 1 foto splash *close-up*, dan 3 foto artikel diekspor ke folder `assets/images/`.
- [ ] Buat *Component* di Figma untuk: `CategoryBadge`, `WasteItemCard`, `BankSampahCard`, `ArticleCard`, `BottomNav`, dan `BottomSheetModal`.
- [ ] Terapkan *constraint* **z-index / stacking** yang benar pada layar **Login/Daftar** dan **Profil** agar kartu statistik/form mengambang rapi di atas lengkungan header hijau.
- [ ] Tambahkan `INTERNET`, `ACCESS_FINE_LOCATION`, dan `ACCESS_COARSE_LOCATION` di `AndroidManifest.xml` saat mulai implementasi fitur lokasi & Overpass API.
