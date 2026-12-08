package com.youngemrys.wifirepeater

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.Inet4Address

class MainActivity : Activity() {
    private lateinit var report: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
        }

        val title = TextView(this).apply {
            text = "WiFi Repeater"
            textSize = 27f
            setTextColor(0xFF1565C0.toInt())
        }
        val subtitle = TextView(this).apply {
            text = "Device capability diagnostic · v0.1"
            textSize = 14f
            setPadding(0, 4, 0, 18)
        }
        val run = Button(this).apply {
            text = "Run diagnostics"
            setOnClickListener { runDiagnostics() }
        }
        report = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF202124.toInt())
            movementMethod = ScrollingMovementMethod()
            setTextIsSelectable(true)
        }
        val scroll = ScrollView(this).apply { addView(report) }

        root.addView(title)
        root.addView(subtitle)
        root.addView(run)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        runDiagnostics()
    }

    private fun runDiagnostics() {
        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val out = StringBuilder()

        fun line(label: String, value: Any?) {
            out.append(label).append(": ").append(value ?: "Unavailable").append("\n")
        }

        out.append("DEVICE\n")
        line("Manufacturer", Build.MANUFACTURER)
        line("Model", Build.MODEL)
        line("Android", Build.VERSION.RELEASE)
        line("SDK", Build.VERSION.SDK_INT)
        line("Build", Build.DISPLAY)
        out.append("\nWI-FI CAPABILITIES\n")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val staAp = try { wifi.isStaApConcurrencySupported } catch (e: Exception) { null }
            line("STA + AP concurrency reported", staAp?.let {
                if (it) "SUPPORTED" else "NOT REPORTED"
            } ?: "Could not query (${eSafe()})")
        } else {
            line("STA + AP concurrency reported", "API unavailable below Android 11")
        }

        line("Wi-Fi enabled", try { wifi.isWifiEnabled } catch (_: Exception) { "Permission/API restricted" })
        line("Wi-Fi interface property", getProp("wifi.interface"))
        line("Vendor concurrent interface property", getProp("vendor.wifi.dualconcurrent.interface"))

        out.append("\nACTIVE NETWORKS\n")
        val active = cm.activeNetwork
        val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
        line("Active network", if (active == null) "None" else "Present")
        line("Active network uses Wi-Fi", activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
        line("Active network uses cellular", activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
        line("Active network has validated internet",
            activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))

        out.append("\nNETWORK INTERFACES VISIBLE TO APP\n")
        try {
            val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
            if (interfaces != null) {
                while (interfaces.hasMoreElements()) {
                    val ni = interfaces.nextElement()
                    val addresses = ni.inetAddresses.toList()
                        .filterIsInstance<Inet4Address>()
                        .joinToString { it.hostAddress ?: "" }
                    out.append("- ").append(ni.name)
                        .append(if (addresses.isNotBlank()) " ($addresses)" else "")
                        .append("\n")
                }
            } else {
                out.append("No interfaces returned\n")
            }
        } catch (e: Exception) {
            out.append("Interface enumeration blocked: ").append(e.javaClass.simpleName).append("\n")
        }

        out.append("\nIMPORTANT\n")
        out.append("A positive STA + AP result means Android reports concurrency capability; ")
        out.append("it does not guarantee Samsung's tethering implementation will keep Wi-Fi connected ")
        out.append("or allow a third-party app to route hotspot traffic.\n")
        out.append("A negative result means the public Android API does not report STA + AP support. ")
        out.append("It is not proof that no vendor-specific/root method exists.\n")
        out.append("\nShare this entire report for the next development step.\n")

        report.text = out.toString()
    }

    private fun getProp(name: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("getprop", name))
            process.inputStream.bufferedReader().use { it.readText().trim() }
                .ifBlank { "Not exposed" }
        } catch (_: Exception) {
            "Not accessible"
        }
    }

    private fun eSafe() = "API query failed"
}
