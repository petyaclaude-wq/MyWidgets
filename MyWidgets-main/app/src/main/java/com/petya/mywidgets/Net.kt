package com.petya.mywidgets

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Сеть: только HTTPS, только известные адреса, с ограничением размера ответа. */
object Net {
    private val API_HOSTS = setOf("api.github.com", "api.open-meteo.com", "api.bigdatacloud.net")
    private val DOWNLOAD_HOSTS = setOf(
        "github.com", "objects.githubusercontent.com", "release-assets.githubusercontent.com"
    )
    private const val MAX_JSON = 2L * 1024 * 1024
    private const val MAX_APK = 80L * 1024 * 1024

    private fun open(url: String, hosts: Set<String>): HttpURLConnection {
        val u = URL(url)
        if (u.protocol != "https" || u.host !in hosts) throw IOException("Адрес не разрешён: ${u.host}")
        val c = u.openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", "MyWidgets")
        return c
    }

    private fun check(c: HttpURLConnection, hosts: Set<String>) {
        if (c.responseCode !in 200..299) throw IOException("Ответ сервера ${c.responseCode}")
        // после перенаправлений адрес всё ещё должен быть из белого списка
        if (c.url.protocol != "https" || c.url.host !in hosts) throw IOException("Перенаправление на ${c.url.host}")
    }

    private fun copyLimited(input: java.io.InputStream, out: java.io.OutputStream, limit: Long) {
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (total > limit) throw IOException("Ответ слишком большой")
            out.write(buf, 0, n)
        }
    }

    fun get(url: String): String {
        val c = open(url, API_HOSTS)
        try {
            check(c, API_HOSTS)
            val bos = ByteArrayOutputStream()
            c.inputStream.use { copyLimited(it, bos, MAX_JSON) }
            return bos.toString("UTF-8")
        } finally {
            c.disconnect()
        }
    }

    fun download(url: String, to: File) {
        val c = open(url, DOWNLOAD_HOSTS)
        try {
            check(c, DOWNLOAD_HOSTS)
            to.delete()
            c.inputStream.use { input -> to.outputStream().use { out -> copyLimited(input, out, MAX_APK) } }
        } catch (e: Exception) {
            to.delete()
            throw e
        } finally {
            c.disconnect()
        }
    }
}
