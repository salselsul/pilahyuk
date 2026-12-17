package com.example.pilahyuk

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class CategoryDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_category_detail)

        val category = intent.getStringExtra("CATEGORY") ?: "organic"

        val preferences = getSharedPreferences(
            "PilahYukSettings",
            MODE_PRIVATE
        )

        val isIndonesian =
            preferences.getString("language", "id") == "id"

        val title = findViewById<TextView>(R.id.detailTitle)
        val description = findViewById<TextView>(R.id.detailDescription)
        val examples = findViewById<TextView>(R.id.detailExamples)
        val sorting = findViewById<TextView>(R.id.detailSorting)
        val benefits = findViewById<TextView>(R.id.detailBenefits)

        when (category) {

            "organic" -> {
                title.text =
                    if (isIndonesian) "🌱 Sampah Organik"
                    else "🌱 Organic Waste"

                description.text =
                    if (isIndonesian)
                        "Sampah organik adalah sampah yang berasal dari makhluk hidup dan dapat terurai secara alami."
                    else
                        "Organic waste comes from living things and can naturally decompose."

                examples.text =
                    if (isIndonesian)
                        "• Kulit buah\n• Sisa makanan\n• Sayuran\n• Daun kering"
                    else
                        "• Fruit peels\n• Food scraps\n• Vegetables\n• Dry leaves"

                sorting.text =
                    if (isIndonesian)
                        "Pisahkan sampah organik dari plastik dan bahan lainnya. Kumpulkan untuk diolah menjadi kompos."
                    else
                        "Separate organic waste from plastic and other materials. Collect it for composting."

                benefits.text =
                    if (isIndonesian)
                        "Sampah organik dapat diolah menjadi kompos yang membantu menyuburkan tanah."
                    else
                        "Organic waste can be turned into compost to help enrich soil."
            }

            "plastic" -> {
                title.text =
                    if (isIndonesian) "♻️ Sampah Plastik"
                    else "♻️ Plastic Waste"

                description.text =
                    if (isIndonesian)
                        "Sampah plastik berasal dari berbagai produk berbahan plastik yang membutuhkan waktu lama untuk terurai."
                    else
                        "Plastic waste comes from plastic products that can take a long time to break down."

                examples.text =
                    if (isIndonesian)
                        "• Botol plastik\n• Gelas plastik\n• Kemasan makanan\n• Kantong plastik"
                    else
                        "• Plastic bottles\n• Plastic cups\n• Food packaging\n• Plastic bags"

                sorting.text =
                    if (isIndonesian)
                        "Kosongkan, bersihkan, dan keringkan kemasan plastik sebelum dipilah atau disetorkan ke tempat daur ulang."
                    else
                        "Empty, clean, and dry plastic packaging before sorting or taking it to a recycling center."

                benefits.text =
                    if (isIndonesian)
                        "Plastik tertentu dapat didaur ulang menjadi bahan atau produk baru."
                    else
                        "Certain types of plastic can be recycled into new materials or products."
            }

            "paper" -> {
                title.text =
                    if (isIndonesian) "📄 Sampah Kertas"
                    else "📄 Paper Waste"

                description.text =
                    if (isIndonesian)
                        "Sampah kertas merupakan limbah berbahan dasar kertas yang masih dapat dimanfaatkan kembali."
                    else
                        "Paper waste consists of discarded paper materials that can often be reused or recycled."

                examples.text =
                    if (isIndonesian)
                        "• Koran bekas\n• Kardus\n• Buku bekas\n• Kertas tulis"
                    else
                        "• Newspapers\n• Cardboard\n• Used books\n• Writing paper"

                sorting.text =
                    if (isIndonesian)
                        "Pisahkan kertas dari sampah lain. Pastikan kertas tidak basah atau terkena minyak dan sisa makanan."
                    else
                        "Separate paper from other waste. Keep it dry and free from oil or food residue."

                benefits.text =
                    if (isIndonesian)
                        "Kertas yang masih layak dapat didaur ulang untuk mengurangi kebutuhan bahan baku baru."
                    else
                        "Reusable paper can be recycled to reduce the need for new raw materials."
            }

            "residual" -> {
                title.text =
                    if (isIndonesian) "🗑️ Sampah Residu"
                    else "🗑️ Residual Waste"

                description.text =
                    if (isIndonesian)
                        "Sampah residu adalah sampah yang umumnya sulit didaur ulang atau tidak dapat dimanfaatkan kembali melalui pengolahan biasa."
                    else
                        "Residual waste generally cannot be easily recycled or reused through ordinary processing."

                examples.text =
                    if (isIndonesian)
                        "• Tisu kotor\n• Popok sekali pakai\n• Pembalut bekas\n• Puntung rokok"
                    else
                        "• Dirty tissues\n• Disposable diapers\n• Used sanitary pads\n• Cigarette butts"

                sorting.text =
                    if (isIndonesian)
                        "Pisahkan dari sampah yang dapat didaur ulang. Bungkus dengan aman dan buang sesuai aturan pengelolaan sampah setempat."
                    else
                        "Separate it from recyclable waste. Wrap it safely and dispose of it according to local waste management rules."

                benefits.text =
                    if (isIndonesian)
                        "Memisahkan residu membantu menjaga sampah yang masih bisa didaur ulang agar tidak tercampur."
                    else
                        "Separating residual waste helps prevent recyclable materials from becoming contaminated."
            }
        }

        findViewById<TextView>(R.id.detailDescriptionTitle).text =
            if (isIndonesian) "Apa itu sampah ini?"
            else "What is this waste?"

        findViewById<TextView>(R.id.detailExamplesTitle).text =
            if (isIndonesian) "Contoh sampah"
            else "Waste examples"

        findViewById<TextView>(R.id.detailSortingTitle).text =
            if (isIndonesian) "Cara memilah"
            else "How to sort"

        findViewById<TextView>(R.id.detailBenefitsTitle).text =
            if (isIndonesian) "Manfaat pengelolaan"
            else "Benefits of proper management"

        findViewById<TextView>(R.id.videoTitle).text =
            if (isIndonesian) "🎬 Video Edukasi"
            else "🎬 Educational Video"

        findViewById<TextView>(R.id.videoDescription).text =
            if (isIndonesian)
                "Video edukasi tentang jenis sampah dan cara pengolahannya akan hadir di sini."
            else
                "Educational videos about waste types and how to manage them will appear here."

        findViewById<TextView>(R.id.videoStatus).text =
            if (isIndonesian) "Video segera hadir"
            else "Video coming soon"

        // Tombol kembali ke beranda
        findViewById<TextView>(R.id.btnBackHome).setOnClickListener {
            finish()
        }
    }

    // Transisi ketika halaman edukasi ditutup
    override fun finish() {
        super.finish()

        overridePendingTransition(
            android.R.anim.fade_in,
            android.R.anim.fade_out
        )
    }
}
