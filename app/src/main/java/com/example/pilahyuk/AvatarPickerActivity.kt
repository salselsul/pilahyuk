package com.example.pilahyuk

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.yalantis.ucrop.UCrop
import java.io.File

class AvatarPickerActivity : AppCompatActivity() {

    private val preferences by lazy {
        getSharedPreferences("PilahYukSettings", MODE_PRIVATE)
    }

    // Membuka hasil crop
    private val cropLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val croppedUri = result.data?.let {
                    UCrop.getOutput(it)
                }

                if (croppedUri != null) {

                    preferences.edit()
                        .putString(
                            "profile_image_uri",
                            croppedUri.toString()
                        )
                        .remove("profile_avatar")
                        .apply()

                    Toast.makeText(
                        this,
                        "Foto profil berhasil diganti",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()

                } else {
                    Toast.makeText(
                        this,
                        "Gagal menyimpan foto",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } else if (result.resultCode == UCrop.RESULT_ERROR) {

                val error = result.data?.let {
                    UCrop.getError(it)
                }

                Toast.makeText(
                    this,
                    error?.message ?: "Gagal memotong foto",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    // Memilih foto dari galeri
    private val pickImage =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->

            if (uri != null) {

                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }

                openCropScreen(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_avatar_picker)

        findViewById<ImageView>(R.id.avatarBumi)
            .setOnClickListener {
                selectAvatar("avatar_bumi")
            }

        findViewById<ImageView>(R.id.avatarOrganik)
            .setOnClickListener {
                selectAvatar("avatar_organik")
            }

        findViewById<ImageView>(R.id.avatarPlastik)
            .setOnClickListener {
                selectAvatar("avatar_plastik")
            }

        findViewById<ImageView>(R.id.avatarKertas)
            .setOnClickListener {
                selectAvatar("avatar_kertas")
            }

        findViewById<ImageView>(R.id.avatarKaca)
            .setOnClickListener {
                selectAvatar("avatar_kaca")
            }

        findViewById<ImageView>(R.id.avatarRecycle)
            .setOnClickListener {
                selectAvatar("avatar_recycle")
            }

        // Pilih foto dari galeri
        findViewById<Button>(R.id.btnChooseGallery)
            .setOnClickListener {
                pickImage.launch(arrayOf("image/*"))
            }

        // Tombol kembali
        findViewById<Button>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }
    }

    // Membuka halaman crop berbentuk lingkaran
    private fun openCropScreen(sourceUri: Uri) {

        val destinationFile = File(
            filesDir,
            "profile_cropped.jpg"
        )

        if (destinationFile.exists()) {
            destinationFile.delete()
        }

        val destinationUri = Uri.fromFile(destinationFile)

        val options = UCrop.Options().apply {

            setCircleDimmedLayer(true)

            setShowCropFrame(false)
            setShowCropGrid(false)

            setHideBottomControls(false)

            setToolbarTitle("Atur Foto Profil")
            setToolbarColor(
                android.graphics.Color.parseColor("#216B50")
            )
            setStatusBarColor(
                android.graphics.Color.parseColor("#174B38")
            )
            setActiveControlsWidgetColor(
                android.graphics.Color.parseColor("#216B50")
            )

            setCompressionQuality(95)
            setCompressionFormat(
                android.graphics.Bitmap.CompressFormat.JPEG
            )
        }

        val cropIntent = UCrop.of(
            sourceUri,
            destinationUri
        )
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(1024, 1024)
            .withOptions(options)
            .getIntent(this)

        cropLauncher.launch(cropIntent)
    }

    // Menyimpan avatar bawaan PilahYuk
    private fun selectAvatar(avatarName: String) {

        preferences.edit()
            .putString("profile_avatar", avatarName)
            .remove("profile_image_uri")
            .apply()

        Toast.makeText(
            this,
            "Avatar berhasil dipilih",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }
}
