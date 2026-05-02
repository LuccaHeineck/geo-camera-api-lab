package com.lhein.geocamera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.lhein.geocamera.databinding.ActivityMainBinding
import android.view.View
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as Bitmap
            binding.imgPreview.setImageBitmap(imageBitmap)
        }
    }
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) openCamera()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurarMapa()

        binding.btnCamera.setOnClickListener {
            if (checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
            ) {
                openCamera()
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        binding.bottomNavigation.setOnItemSelectedListener {
            when (it.itemId) {

                R.id.nav_camera -> {
                    binding.textTitle.text = "Camera"
                    binding.layoutCamera.visibility = View.VISIBLE
                    binding.map.visibility = View.GONE
                    binding.layoutApi.visibility = View.GONE
                }

                R.id.nav_gps -> {
                    binding.textTitle.text = "Mapa"
                    binding.layoutCamera.visibility = View.GONE
                    binding.map.visibility = View.VISIBLE
                    binding.layoutApi.visibility = View.GONE
                }

                R.id.nav_api -> {
                    binding.textTitle.text = "API"
                    binding.layoutCamera.visibility = View.GONE
                    binding.map.visibility = View.GONE
                    binding.layoutApi.visibility = View.VISIBLE
                }
            }
            true
        }

        binding.btnApi.setOnClickListener {
            pesquisarCep()
        }
    }

    private fun openCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        cameraLauncher.launch(intent)
    }

    private fun configurarMapa() {
        Configuration.getInstance().load(
            applicationContext,
            getSharedPreferences("osmdroid", MODE_PRIVATE)
        )

        val map = binding.map
        map.setMultiTouchControls(true)

        // localizacao
        val point = GeoPoint(-30.0346, -51.2177)

        map.controller.setZoom(15.0)
        map.controller.setCenter(point)

        val marker = Marker(map)
        marker.position = point
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        marker.title = "Local fixo"

        map.overlays.add(marker)
    }

    private fun pesquisarCep() {
        val cep = binding.inputCep.text.toString()

        if (cep.isEmpty()) {
            binding.textResult.text = "Digite um CEP válido"
            return
        }

        thread {
            try {
                val url = URL("https://viacep.com.br/ws/$cep/json/")
                val response = url.readText()

                runOnUiThread {
                    if (response.contains("\"erro\": true")) {
                        binding.textResult.text = "CEP não encontrado"
                    } else {
                        binding.textResult.text = response
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.textResult.text = "Erro: ${e.message}"
                }
            }
        }
    }
}