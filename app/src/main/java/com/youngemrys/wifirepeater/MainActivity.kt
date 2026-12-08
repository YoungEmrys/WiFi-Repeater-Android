package com.youngemrys.wifirepeater

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var statusView: TextView
    private lateinit var logView: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private lateinit var wifiManager: WifiManager
    private lateinit var connectivityManager: ConnectivityManager
    private var reservation: WifiManager.LocalOnlyHotspotReservation? = null
    private val handler = Handler(Looper.getMainLooper())
    private val permissionCode = 401

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        buildUi()
        refreshStatus()
        log("Ready. First connect this phone to the upstream Wi-Fi.")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 22)
        }
        root.addView(TextView(this).apply {
            text = "WiFi Repeater"
            textSize = 27f
            setTextColor(0xFF1565C0.toInt())
        })
        root.addView(TextView(this).apply {
            text = "LocalOnlyHotspot concurrency test · v0.2"
            textSize = 14f
            setPadding(0, 4, 0, 14)
        })
        statusView = TextView(this).apply {
            textSize = 15f
            setPadding(0, 8, 0, 12)
            setTextIsSelectable(true)
        }
        startButton = Button(this).apply {
            text = "Request test hotspot"
            setOnClickListener { requestHotspot() }
        }
        stopButton = Button(this).apply {
            text = "Stop test hotspot"
            isEnabled = false
            setOnClickListener { stopHotspot() }
        }
        root.addView(statusView)
        root.addView(startButton)
        root.addView(stopButton)
        root.addView(Button(this).apply {
            text = "Refresh network status"
            setOnClickListener { refreshStatus() }
        })
        root.addView(TextView(this).apply {
            text = "TEST ONLY: LocalOnlyHotspot creates a local Wi-Fi network. It does NOT share upstream internet. This test checks whether Wi-Fi stays connected while Android starts an access point."
            textSize = 13f
            setPadding(0, 12, 0, 12)
        })
        logView = TextView(this).apply {
            textSize = 13f
            setTextIsSelectable(true)
        }
        root.addView(ScrollView(this).apply { addView(logView) },
            LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun requestHotspot() {
        if (reservation != null) {
            log("A test hotspot reservation is already active.")
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            log("LocalOnlyHotspot requires Android 8.0 or newer.")
            return
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), permissionCode)
            return
        }
        log("Requesting Android LocalOnlyHotspot…")
        refreshStatus()
        try {
            wifiManager.startLocalOnlyHotspot(object : WifiManager.LocalOnlyHotspotCallback() {
                override fun onStarted(res: WifiManager.LocalOnlyHotspotReservation) {
                    reservation = res
                    val config = try { res.wifiConfiguration } catch (_: Exception) { null }
                    log("HOTSPOT STARTED.")
                    log("SSID: ${config?.SSID ?: "Not exposed"}")
                    log("Password: ${config?.preSharedKey ?: "Not exposed"}")
                    log("Check whether the upstream Wi-Fi remains connected.")
                    startButton.isEnabled = false
                    stopButton.isEnabled = true
                    refreshStatus()
                }

                override fun onStopped() {
                    reservation = null
                    log("Android reports that the test hotspot stopped.")
                    startButton.isEnabled = true
                    stopButton.isEnabled = false
                    refreshStatus()
                }

                override fun onFailed(reason: Int) {
                    reservation = null
                    val reasonText = when (reason) {
                        ERROR_NO_CHANNEL -> "No suitable Wi-Fi channel"
                        ERROR_GENERIC -> "Generic failure"
                        ERROR_INCOMPATIBLE_MODE -> "Incompatible Wi-Fi mode"
                        else -> "Other/system error"
                    }
                    log("HOTSPOT REQUEST FAILED: $reasonText (code $reason)")
                    startButton.isEnabled = true
                    stopButton.isEnabled = false
                    refreshStatus()
                }
            }, handler)
        } catch (e: Exception) {
            log("Request error: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun stopHotspot() {
        try {
            reservation?.close()
            reservation = null
            log("Requested test hotspot shutdown.")
        } catch (e: Exception) {
            log("Stop error: ${e.message}")
        }
        startButton.isEnabled = true
        stopButton.isEnabled = false
        refreshStatus()
    }

    private fun refreshStatus() {
        val network = connectivityManager.activeNetwork
        val caps = network?.let { connectivityManager.getNetworkCapabilities(it) }
        val wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val cellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val enabled = try { wifiManager.isWifiEnabled } catch (_: Exception) { false }
        statusView.text = "CURRENT STATUS\n" +
            "Wi-Fi radio enabled: $enabled\n" +
            "Active network: ${if (network == null) "None" else "Present"}\n" +
            "Active network is Wi-Fi: $wifi\n" +
            "Active network is cellular: $cellular\n" +
            "Internet validated: $validated\n" +
            "App hotspot reservation: ${if (reservation != null) "Active" else "Inactive"}\n\n" +
            "Mobile data must be manually OFF during this test."
    }

    private fun log(message: String) {
        if (!::logView.isInitialized) return
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        logView.append("[$time] $message\n")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionCode) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                log("Location permission granted. Tap Request test hotspot again.")
            } else {
                log("Location permission denied. Android 11 requires it for this test.")
            }
        }
    }

    override fun onDestroy() {
        try { reservation?.close() } catch (_: Exception) {}
        reservation = null
        super.onDestroy()
    }
}
