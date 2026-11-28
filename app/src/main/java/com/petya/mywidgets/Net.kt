package com.petya.mywidgets

import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Net {
    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", "MyWidgets")
        return c
    }

    fun get(url: String): String =
        open(url).inputStream.bufferedReader().use { it.readText() }

    fun download(url: String, to: File) {
        open(url).inputStream.use { input ->
            to.outputStream().use { out -> input.copyTo(out) }
        }
    }
}
