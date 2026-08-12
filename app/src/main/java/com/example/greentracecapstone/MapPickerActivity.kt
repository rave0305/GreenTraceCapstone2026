package com.example.greentracecapstone

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import java.util.Locale

class MapPickerActivity : AppCompatActivity() {

    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map_picker)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<MaterialButton>(R.id.btnConfirmLocation).setOnClickListener {
            val latitude = selectedLatitude
            val longitude = selectedLongitude
            if (latitude == null || longitude == null) {
                Toast.makeText(this, R.string.tap_map_first, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            setResult(
                RESULT_OK,
                Intent()
                    .putExtra(EXTRA_LATITUDE, latitude)
                    .putExtra(EXTRA_LONGITUDE, longitude)
            )
            finish()
        }

        val initialLatitude = intent.getDoubleExtra(EXTRA_LATITUDE, DEFAULT_LATITUDE)
        val initialLongitude = intent.getDoubleExtra(EXTRA_LONGITUDE, DEFAULT_LONGITUDE)
        val hasExistingSelection = intent.hasExtra(EXTRA_LATITUDE) && intent.hasExtra(EXTRA_LONGITUDE)
        if (hasExistingSelection) updateSelection(initialLatitude, initialLongitude)

        findViewById<WebView>(R.id.mapWebView).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            addJavascriptInterface(MapBridge(), "Android")
            loadUrl(
                "file:///android_asset/map_picker.html?lat=$initialLatitude&lng=$initialLongitude" +
                    "&selected=$hasExistingSelection"
            )
        }
    }

    private fun updateSelection(latitude: Double, longitude: Double) {
        selectedLatitude = latitude
        selectedLongitude = longitude
        findViewById<TextView>(R.id.tvSelectedCoordinates).text = String.format(
            Locale.US,
            getString(R.string.coordinate_preview),
            latitude,
            longitude
        )
    }

    private inner class MapBridge {
        @JavascriptInterface
        fun onLocationSelected(latitude: Double, longitude: Double) {
            runOnUiThread { updateSelection(latitude, longitude) }
        }
    }

    companion object {
        const val EXTRA_LATITUDE = "selected_latitude"
        const val EXTRA_LONGITUDE = "selected_longitude"
        private const val DEFAULT_LATITUDE = 14.6760
        private const val DEFAULT_LONGITUDE = 120.5360
    }
}
