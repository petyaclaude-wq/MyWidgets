package com.petya.mywidgets

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Build
import java.util.Locale

data class NetworkSnapshot(
    val connected: Boolean,
    val validated: Boolean,
    val kind: String,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val signal: Int,
    val history: List<Float>
)

object NetworkStats {
    fun snapshot(context: Context): NetworkSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val connected = caps != null
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val kind = when {
            caps == null -> "Нет сети"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Мобильная сеть"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Подключено"
        }
        val signalDbm = if (Build.VERSION.SDK_INT >= 29) caps?.signalStrength ?: Int.MIN_VALUE else Int.MIN_VALUE
        val signal = when {
            !connected -> 0
            signalDbm == Int.MIN_VALUE -> 3
            signalDbm >= -55 -> 4
            signalDbm >= -67 -> 3
            signalDbm >= -78 -> 2
            else -> 1
        }

        val now = System.currentTimeMillis()
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val prevAt = Store.long(context, "net_sample_at", 0L)
        val prevRx = Store.long(context, "net_sample_rx", -1L)
        val prevTx = Store.long(context, "net_sample_tx", -1L)
        if (rx >= 0L && tx >= 0L && prevAt > 0L && now - prevAt >= 5000L && prevRx >= 0L && prevTx >= 0L) {
            val seconds = ((now - prevAt) / 1000.0).coerceAtLeast(1.0)
            val down = (((rx - prevRx).coerceAtLeast(0L) * 8.0) / seconds / 1_000_000.0)
            val up = (((tx - prevTx).coerceAtLeast(0L) * 8.0) / seconds / 1_000_000.0)
            Store.setLong(context, "net_rate_down", (down * 1000.0).toLong())
            Store.setLong(context, "net_rate_up", (up * 1000.0).toLong())
            val history = Store.str(context, "net_history_down").split(',')
                .mapNotNull { it.toFloatOrNull() }.takeLast(41).toMutableList()
            history.add(maxOf(down, up).toFloat())
            Store.setStr(context, "net_history_down", history.joinToString(",") { "%.3f".format(Locale.US, it) })
            Store.setLong(context, "net_sample_rx", rx)
            Store.setLong(context, "net_sample_tx", tx)
            Store.setLong(context, "net_sample_at", now)
        } else if (prevAt == 0L || rx < 0L || tx < 0L) {
            Store.setLong(context, "net_sample_rx", rx)
            Store.setLong(context, "net_sample_tx", tx)
            Store.setLong(context, "net_sample_at", now)
        }
        // Values are stored as Mbit/s × 1000 to preserve three decimals without SharedPreferences floats.
        val downMbps = Store.long(context, "net_rate_down", 0L) / 1000.0
        val upMbps = Store.long(context, "net_rate_up", 0L) / 1000.0
        val history = Store.str(context, "net_history_down").split(',')
            .mapNotNull { it.toFloatOrNull() }.takeLast(42)
        return NetworkSnapshot(connected, validated, kind, downMbps, upMbps, signal, history)
    }

    fun speed(value: Double): String = when {
        value < 0.05 -> "0.0"
        value >= 1000 -> String.format(Locale.getDefault(), "%.1f Гбит/с", value / 1000.0)
        else -> String.format(Locale.getDefault(), "%.1f Мбит/с", value)
    }
}
