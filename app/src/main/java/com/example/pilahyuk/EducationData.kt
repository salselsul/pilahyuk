package com.example.pilahyuk

import androidx.annotation.DrawableRes

data class EduExampleItem(
    val name: String,
    @param:DrawableRes val imageRes: Int
)

data class EduCategory(
    val code: String,
    val name: String,
    val summary: String,
    val definition: String,
    val primaryHex: String,
    val bgHex: String,
    val borderHex: String,
    @param:DrawableRes val iconRes: Int,
    val examples: List<EduExampleItem>,
    val steps: List<String>
)

data class EduArticle(
    val id: String,
    val title: String,
    val tag: String,
    val readTime: String,
    val categoryCode: String,
    val accentHex: String,
    val badgeBgHex: String,
    @param:DrawableRes val imageRes: Int,
    val intro: String,
    val points: List<String>
) {
    val metaText: String get() = "$tag • $readTime"
}

data class EduTip(
    val title: String,
    val body: String,
    val isYellowTheme: Boolean,
    @param:DrawableRes val iconRes: Int
)

object EducationData {

    val FILTER_CHIPS = listOf(
        "Semua" to "ALL",
        "Organik" to "KTG-01",
        "Anorganik" to "KTG-02",
        "B3" to "KTG-03",
        "Residu" to "KTG-04"
    )

    val categories: List<EduCategory> = listOf(
        EduCategory(
            code = "KTG-01",
            name = "Organik",
            summary = "Sisa makanan, daun",
            definition = "Sampah yang berasal dari sisa makhluk hidup dan mudah terurai secara alami oleh mikroorganisme. Sangat ideal untuk diolah kembali menjadi kompos atau pakan maggot.",
            primaryHex = "#1E7E53",
            bgHex = "#E3F7EC",
            borderHex = "#BCE8D0",
            iconRes = R.drawable.ic_edu_leaf,
            examples = listOf(
                EduExampleItem("Kulit Buah", R.drawable.scan_item_kulit_buah),
                EduExampleItem("Sisa Sayuran", R.drawable.ic_edu_item_sayuran),
                EduExampleItem("Daun Kering", R.drawable.ic_edu_item_daun),
                EduExampleItem("Sisa Makanan", R.drawable.img_organik)
            ),
            steps = listOf(
                "Pisahkan sampah organik dari plastik, tisu, atau pembungkus makanan.",
                "Tiriskan air berlebih agar wadah tidak cepat berbau dan lembap.",
                "Potong kecil kulit buah atau sisa sayuran supaya lebih cepat terurai.",
                "Kumpulkan dalam wadah tertutup untuk dijadikan kompos atau disetor ke tempat pengolahan organik."
            )
        ),
        EduCategory(
            code = "KTG-02",
            name = "Anorganik",
            summary = "Plastik, kaca, logam",
            definition = "Sampah berbahan non-hayati yang sulit terurai di alam namun masih memiliki nilai ekonomis tinggi untuk didaur ulang melalui bank sampah atau pengepul.",
            primaryHex = "#1967D2",
            bgHex = "#E3F2FD",
            borderHex = "#B9DCFB",
            iconRes = R.drawable.ic_edu_recycle,
            examples = listOf(
                EduExampleItem("Botol Plastik", R.drawable.scan_item_botol_plastik),
                EduExampleItem("Kaleng Minuman", R.drawable.ic_edu_item_kaleng),
                EduExampleItem("Kardus & Kertas", R.drawable.img_kertas),
                EduExampleItem("Botol Kaca", R.drawable.ic_edu_item_kaca)
            ),
            steps = listOf(
                "Kosongkan isi botol, kaleng, atau wadah sebelum dipilah.",
                "Bilas dengan sedikit air dan keringkan agar tidak berjamur atau menarik serangga.",
                "Remas botol plastik atau pipihkan kardus supaya hemat ruang penyimpanan.",
                "Pisahkan kaca dari jenis lain dan setorkan secara rutin ke bank sampah terdekat."
            )
        ),
        EduCategory(
            code = "KTG-03",
            name = "B3",
            summary = "Baterai, lampu, cat",
            definition = "Sampah Bahan Berbahaya dan Beracun yang mengandung zat kimia berbahaya bagi kesehatan manusia serta dapat mencemari tanah dan air jika dibuang sembarangan.",
            primaryHex = "#C62839",
            bgHex = "#FFE8EA",
            borderHex = "#FFC8CE",
            iconRes = R.drawable.ic_edu_alert,
            examples = listOf(
                EduExampleItem("Baterai Bekas", R.drawable.scan_item_baterai_bekas),
                EduExampleItem("Lampu Neon", R.drawable.ic_edu_item_lampu),
                EduExampleItem("Obat Kedaluwarsa", R.drawable.ic_edu_item_obat),
                EduExampleItem("Kaleng Cat/Aerosol", R.drawable.ic_edu_item_cat)
            ),
            steps = listOf(
                "Jangan pernah mencampur sampah B3 dengan sampah organik atau rumah tangga biasa.",
                "Simpan dalam wadah kokoh dan tertutup di tempat sejuk serta jauh dari jangkauan anak-anak.",
                "Tutup kutub baterai bekas dengan selotip agar tidak memicu korsleting, dan bungkus lampu neon supaya tidak pecah.",
                "Serahkan ke dropbox khusus B3, apotek penerima obat bekas, atau fasilitas pengelolaan resmi pemerintah."
            )
        ),
        EduCategory(
            code = "KTG-04",
            name = "Residu",
            summary = "Sulit didaur ulang",
            definition = "Sampah sisa yang tidak dapat dikomposkan dan sangat sulit atau belum ekonomis untuk didaur ulang melalui pengolahan rumah tangga biasa.",
            primaryHex = "#6A3BB5",
            bgHex = "#EFE8FA",
            borderHex = "#D8C7F3",
            iconRes = R.drawable.ic_edu_trash,
            examples = listOf(
                EduExampleItem("Tisu Bekas", R.drawable.ic_edu_item_tisu),
                EduExampleItem("Spons Bekas", R.drawable.ic_edu_item_spons),
                EduExampleItem("Kemasan Multilapis", R.drawable.ic_edu_item_multilapis),
                EduExampleItem("Popok Sekali Pakai", R.drawable.ic_edu_item_popok)
            ),
            steps = listOf(
                "Pastikan hanya barang yang benar-benar tidak dapat didaur ulang yang masuk kategori ini.",
                "Bersihkan kotoran padat dari popok sebelum dibungkus rapat dalam kantong terpisah.",
                "Ikat rapat kantong sampah residu agar tidak mencemari sampah bernilai daur ulang.",
                "Buang sesuai jadwal pengangkutan petugas kebersihan menuju TPA resmi."
            )
        )
    )

    val articles: List<EduArticle> = listOf(
        EduArticle(
            id = "art-1",
            title = "Cara membuat kompos dari sisa dapur di kos",
            tag = "Kompos Praktis",
            readTime = "3 menit baca",
            categoryCode = "KTG-01",
            accentHex = "#1E7E53",
            badgeBgHex = "#E3F7EC",
            imageRes = R.drawable.article_kompos,
            intro = "Tinggal di kamar kos bukan halangan untuk mulai mengolah sisa buah dan sayur. Dengan wadah kecil yang tertutup rapat, kamu bisa membuat kompos tanpa bau mengganggu.",
            points = listOf(
                "Siapkan ember atau toples bertutup ukuran 5–10 liter lalu beri beberapa lubang udara kecil di bagian atas.",
                "Isi dasar wadah dengan tanah atau sekam setinggi 3–5 cm untuk menyerap kelembapan dan bau.",
                "Masukkan sisa kulit buah, ampas kopi, atau potongan sayur kecil setiap hari (hindari daging berlemak dan santan).",
                "Tutupi lapisan sampah basah dengan daun kering, sobekan tisu polos, atau tanah tipis setiap selesai menambahkan.",
                "Aduk seminggu sekali dan tunggu 3–6 minggu hingga berubah menjadi tanah hitam gembur siap pakai untuk tanaman."
            )
        ),
        EduArticle(
            id = "art-2",
            title = "Mengenal kode angka pada botol plastik (PET–HDPE)",
            tag = "Panduan 5R",
            readTime = "4 menit baca",
            categoryCode = "KTG-02",
            accentHex = "#1967D2",
            badgeBgHex = "#E3F2FD",
            imageRes = R.drawable.article_kode_plastik,
            intro = "Di bagian bawah botol atau kemasan plastik terdapat segitiga panah berisi angka 1 hingga 7. Memahami artinya membantu kamu memilah lebih akurat dan aman.",
            points = listOf(
                "Kode 1 — PET / PETE (botol air mineral bening): sangat mudah didaur ulang di bank sampah, sebaiknya hanya dipakai sekali.",
                "Kode 2 — HDPE (botol susu, jerigen, botol sampo buram): kuat, tahan panas ringan, dan bernilai jual tinggi saat disetor bersih.",
                "Kode 3 — PVC (pipa, kemasan kaku tertentu): sulit didaur ulang di rumah tangga; hindari memakainya untuk wadah makanan.",
                "Kode 4 — LDPE (kantong kresek, plastik pembungkus): fleksibel dan masih bisa dikumpulkan bersih ke titik daur ulang khusus.",
                "Kode 5 — PP (gelas minum tebal, wadah makanan tahan panas): relatif aman digunakan ulang dan banyak diterima bank sampah.",
                "Kode 6 (PS/Styrofoam) & Kode 7 (Other/Multilapis): umumnya sulit didaur ulang sehingga kurangi penggunaannya sejak awal."
            )
        ),
        EduArticle(
            id = "art-3",
            title = "Ide daur ulang botol plastik jadi pot gantung",
            tag = "Ide Daur Ulang",
            readTime = "5 menit baca",
            categoryCode = "KTG-02",
            accentHex = "#1967D2",
            badgeBgHex = "#E3F2FD",
            imageRes = R.drawable.article_pot_gantung,
            intro = "Daripada langsung dibuang, botol plastik bekas ukuran 600 ml hingga 1,5 L bisa diubah menjadi pot gantung estetik untuk menghiasi jendela atau balkon rumah.",
            points = listOf(
                "Cuci bersih botol plastik bekas, lepaskan labelnya, lalu keringkan seluruh permukaan botol.",
                "Tandai garis potong melingkar atau setengah sisi badan botol sesuai ukuran tanaman hias yang diinginkan.",
                "Gunting mengikuti pola dengan rapi, lalu buat 3–4 lubang drainase kecil di bagian dasar agar air tidak menggenang.",
                "Buat 2–3 lubang di tepi atas untuk mengikat tali rami atau kawat penggantung secara seimbang.",
                "Masukkan lapisan kerikil tipis di dasar, tambahkan tanah subur, tanam bibit sirih gading atau sukulen, lalu gantung di area bercahaya."
            )
        )
    )

    val tips: List<EduTip> = listOf(
        EduTip(
            title = "Bawa Botol & Tas Sendiri",
            body = "Kurangi sampah plastik sekali pakai dengan selalu membawa tumbler dan tote bag.",
            isYellowTheme = true,
            iconRes = R.drawable.ic_edu_tip_bag
        ),
        EduTip(
            title = "Bilas Sebelum Disetor",
            body = "Bilas dan keringkan botol atau wadah plastik agar bernilai lebih di bank sampah.",
            isYellowTheme = false,
            iconRes = R.drawable.ic_edu_tip_drop
        ),
        EduTip(
            title = "Pisahkan Sejak dari Rumah",
            body = "Siapkan 2–3 wadah kecil terpisah supaya sampah organik tidak mencemari yang lain.",
            isYellowTheme = true,
            iconRes = R.drawable.ic_edu_tip_layers
        ),
        EduTip(
            title = "Manfaatkan Wadah Bekas",
            body = "Gunakan ulang toples kaca atau botol 1,5 L menjadi tempat penyimpanan atau pot tanaman.",
            isYellowTheme = false,
            iconRes = R.drawable.ic_edu_tip_box
        )
    )
}
