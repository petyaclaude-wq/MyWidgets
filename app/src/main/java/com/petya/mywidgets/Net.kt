package com.petya.mywidgets

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** HTTPS-only networking with host allowlists, redirect validation, and response limits. */
object Net {
    private val API_HOSTS = setOf("api.github.com", "api.open-meteo.com", "api.bigdatacloud.net")
    private val DOWNLOAD_HOSTS = setOf(
        "github.com", "objects.githubusercontent.com", "release-assets.githubusercontent.com"
    )
    private const val MAX_JSON = 2L * 1024 * 1024
    private const val MAX_APK = 80L * 1024 * 1024
    private const val MAX_DOWNLOAD_REDIRECTS = 5

    private fun isHttps443(url: URL): Boolean =
        url.protocol.equals("https", true) && (url.port == -1 || url.port == 443) &&
            url.userInfo == null

    private fun open(url: String, hosts: Set<String>): HttpURLConnection {
        val u = URL(url)
        if (!isHttps443(u) || u.host.lowercase() !in hosts) {
            throw IOException("Адрес не разрешён: ${u.host}")
        }
        val c = u.openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", "MyWidgets")
        return c
    }

    private fun check(c: HttpURLConnection, hosts: Set<String>) {
        if (c.responseCode !in 200..299) throw IOException("Ответ сервера ${c.responseCode}")
        val finalUrl = c.url
        if (!isHttps443(finalUrl) || finalUrl.host.lowercase() !in hosts) {
            throw IOException("Перенаправление на недоверенный адрес: ${finalUrl.host}")
        }
    }

    private fun openReleaseDownload(rawUrl: String): HttpURLConnection {
        val initial = URL(rawUrl)
        val releasePath = Regex(
            "^/petyaclaude-wq/MyWidgets/releases/download/(?:build-[0-9]{1,6}|v[0-9]+\\.[0-9]+\\.[0-9]+-build-[0-9]{1,6})/MyWidgets\\.apk$"
        )
        if (!isHttps443(initial) || initial.host.lowercase() != "github.com" ||
            !releasePath.matches(initial.path)) {
            throw IOException("Разрешены только APK из официальных релизов MyWidgets")
        }

        var current = initial
        for (redirect in 0..MAX_DOWNLOAD_REDIRECTS) {
            if (!isHttps443(current) || current.host.lowercase() !in DOWNLOAD_HOSTS) {
                throw IOException("Перенаправление на недоверенный адрес: ${current.host}")
            }
            val connection = current.openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.setRequestProperty("User-Agent", "MyWidgets")
            val code = try { connection.responseCode } catch (e: Exception) {
                connection.disconnect()
                throw e
            }

            if (code in 200..299) {
                val finalUrl = connection.url
                if (!isHttps443(finalUrl) || finalUrl.host.lowercase() !in DOWNLOAD_HOSTS) {
                    connection.disconnect()
                    throw IOException("Перенаправление на недоверенный адрес: ${finalUrl.host}")
                }
                val length = connection.contentLengthLong
                if (length > MAX_APK) {
                    connection.disconnect()
                    throw IOException("APK превышает допустимый размер")
                }
                return connection
            }

            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) throw IOException("Сервер вернул редирект без адреса")
                if (redirect == MAX_DOWNLOAD_REDIRECTS) throw IOException("Слишком много перенаправлений")
                current = URL(current, location)
                if (!isHttps443(current) || current.host.lowercase() !in DOWNLOAD_HOSTS) {
                    throw IOException("Перенаправление на недоверенный адрес: ${current.host}")
                }
            } else {
                connection.disconnect()
                throw IOException("Ответ сервера $code")
            }
        }
        throw IOException("Не удалось открыть APK")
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
        to.parentFile?.mkdirs()
        val c = openReleaseDownload(url)
        try {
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
