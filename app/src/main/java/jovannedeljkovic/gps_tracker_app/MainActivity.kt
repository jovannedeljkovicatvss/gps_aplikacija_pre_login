package jovannedeljkovic.gps_tracker_app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.webkit.*
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationServices
import jovannedeljkovic.gps_tracker_app.data.*
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var db: PointDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = PointDatabase.getDatabase(this)
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        webView = findViewById(R.id.webView)
        webView.settings.javaScriptEnabled = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(JSBridge(), "AndroidInterface")
        webView.loadUrl("file:///android_asset/map.html")

        // Učitaj sve tačke iz baze i dodaj ih na mapu
        lifecycleScope.launch {
            val points = db.pointDao().getAll()
            for (point in points) {
                val js = "addEditableMarker(${point.lat}, ${point.lon}, '${point.name.replace("'", "\\'")}')"
                webView.evaluateJavascript(js, null)
            }
        }

        findViewById<ImageButton>(R.id.btnMyLocation).setOnClickListener {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
                return@setOnClickListener
            }

            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                location?.let {
                    val js = "centerOnUser(${it.latitude}, ${it.longitude});"
                    webView.evaluateJavascript(js, null)
                } ?: Toast.makeText(this, "Lokacija nije dostupna", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<ImageButton>(R.id.btnShowPoints).setOnClickListener {
            lifecycleScope.launch {
                val points = db.pointDao().getAll()
                if (points.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Nema sačuvanih tačaka", Toast.LENGTH_SHORT).show()
                } else {
                    val message = points.joinToString("\n\n") {
                        "${it.name}\nLat: ${it.lat}\nLon: ${it.lon}"
                    }
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Sačuvane tačke")
                        .setMessage(message)
                        .setPositiveButton("Zatvori", null)
                        .show()
                }
            }
        }

        findViewById<ImageButton>(R.id.btnReset).setOnClickListener {
            webView.reload()
        }

        findViewById<ImageButton>(R.id.btnExport).setOnClickListener {
            Toast.makeText(this, "Eksportovanje tačaka (uskoro)", Toast.LENGTH_SHORT).show()
        }
    }

    inner class JSBridge {
        @JavascriptInterface
        fun requestPointName(lat: Double, lon: Double) {
            runOnUiThread {
                val input = android.widget.EditText(this@MainActivity)
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Unesi ime tačke")
                    .setView(input)
                    .setPositiveButton("Dodaj") { _, _ ->
                        val name = input.text.toString()
                        val js = "addEditableMarker($lat, $lon, '${name.replace("'", "\\'")}')"
                        webView.evaluateJavascript(js, null)

                        lifecycleScope.launch {
                            db.pointDao().insert(Point(name = name, lat = lat, lon = lon))
                        }
                    }
                    .setNegativeButton("Otkaži", null)
                    .show()
            }
        }

        @JavascriptInterface
        fun requestRename(lat: Double, lon: Double) {
            runOnUiThread {
                val input = android.widget.EditText(this@MainActivity)
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Izmeni ime tačke")
                    .setView(input)
                    .setPositiveButton("Sačuvaj") { _, _ ->
                        val newName = input.text.toString()
                        val js = "updateMarker($lat, $lon, '${newName.replace("'", "\\'")}')"
                        webView.evaluateJavascript(js, null)

                        lifecycleScope.launch {
                            val point = db.pointDao().findByCoordinates(lat, lon)
                            point?.let {
                                db.pointDao().update(it.copy(name = newName))
                            }
                        }
                    }
                    .setNegativeButton("Otkaži", null)
                    .show()
            }
        }

        @JavascriptInterface
        fun deletePoint(lat: Double, lon: Double) {
            runOnUiThread {
                Toast.makeText(this@MainActivity, "Tačka obrisana", Toast.LENGTH_SHORT).show()
                lifecycleScope.launch {
                    val point = db.pointDao().findByCoordinates(lat, lon)
                    point?.let {
                        db.pointDao().delete(it)
                    }
                }
            }
        }
    }
}