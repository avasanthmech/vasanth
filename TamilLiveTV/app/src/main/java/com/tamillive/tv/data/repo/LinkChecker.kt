package com.tamillive.tv.data.repo

import com.tamillive.tv.data.local.ChannelEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Quickly tests whether a channel link answers with something that looks like a stream. */
class LinkChecker(base: OkHttpClient) {
    private val client = base.newBuilder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun isAlive(c: ChannelEntity): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(c.url)
                .header("User-Agent", c.userAgent ?: DEFAULT_UA)
                .apply { c.referrer?.let { header("Referer", it) } }
                .build()
            client.newCall(req).execute().use { r ->
                if (r.code !in 200..399) return@use false
                val type = r.header("Content-Type").orEmpty().lowercase()
                val buf = ByteArray(256)
                val n = r.body?.byteStream()?.read(buf) ?: -1
                val head = if (n > 0) String(buf, 0, n) else ""
                head.startsWith("#EXTM3U") || (n > 0 && !type.contains("text/html"))
            }
        }.getOrDefault(false)
    }

    companion object {
        const val DEFAULT_UA = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"
    }
}
