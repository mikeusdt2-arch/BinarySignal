package com.example.binarysignal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Candle(
    val openTime: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
)

/** ดึงแท่งเทียนจริงจาก Binance public market data (ไม่ต้องใช้ API key) */
object MarketApi {
    private val hosts = listOf(
        "https://api.binance.com",
        "https://data-api.binance.vision",
    )

    suspend fun klines(symbol: String, interval: String, limit: Int = 300): List<Candle> =
        withContext(Dispatchers.IO) {
            var lastError: Exception? = null
            for (host in hosts) {
                try {
                    val url = URL("$host/api/v3/klines?symbol=$symbol&interval=$interval&limit=$limit")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    try {
                        if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val arr = JSONArray(body)
                        return@withContext List(arr.length()) { i ->
                            val k = arr.getJSONArray(i)
                            Candle(
                                openTime = k.getLong(0),
                                open = k.getString(1).toDouble(),
                                high = k.getString(2).toDouble(),
                                low = k.getString(3).toDouble(),
                                close = k.getString(4).toDouble(),
                                volume = k.getString(5).toDouble(),
                            )
                        }
                    } finally {
                        conn.disconnect()
                    }
                } catch (e: Exception) {
                    lastError = e
                }
            }
            throw lastError ?: IOException("unknown error")
        }
}
