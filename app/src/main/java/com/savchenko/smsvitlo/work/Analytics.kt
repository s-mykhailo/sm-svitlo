package com.savchenko.smsvitlo.work

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** Анонімний пінг використання: лише випадковий installId, без прив'язки до пристрою. */
object Analytics {
    private const val COUNTER_URL = "https://example.com/ping/sm-svitlo"

    private fun installId(c: Context): String {
        val p = c.applicationContext.getSharedPreferences("analytics", Context.MODE_PRIVATE)
        return p.getString("installId", null) ?: UUID.randomUUID().toString().also {
            p.edit().putString("installId", it).apply()
        }
    }

    fun ping(c: Context) {
        val id = installId(c)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val conn = (URL(COUNTER_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }
                conn.outputStream.use { it.write("{\"id\":\"$id\"}".toByteArray()) }
                conn.inputStream.close()
                conn.disconnect()
            } catch (_: Exception) {
                // мовчки ігноруємо — пінг не критичний
            }
        }
    }
}
