package com.tamillive.tv.data.remote

data class ParsedChannel(
    val name: String,
    val logo: String,
    val group: String,
    val url: String,
    val userAgent: String?,
    val referrer: String?
)

/** Minimal M3U / M3U8 playlist parser (EXTINF + EXTVLCOPT headers). */
object M3uParser {
    private val logoRe = Regex("""tvg-logo="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val groupRe = Regex("""group-title="([^"]*)"""", RegexOption.IGNORE_CASE)

    fun parse(text: String): List<ParsedChannel> {
        val out = ArrayList<ParsedChannel>()
        var name = ""; var logo = ""; var group = ""; var ua: String? = null; var ref: String? = null
        var pending = false
        for (raw in text.removePrefix("﻿").lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTINF:", true) -> {
                    logo = logoRe.find(line)?.groupValues?.get(1).orEmpty()
                    group = groupRe.find(line)?.groupValues?.get(1)?.ifBlank { null } ?: "Other"
                    name = if (line.contains(',')) line.substringAfterLast(',').trim() else "Unknown channel"
                    ua = null; ref = null; pending = true
                }
                line.startsWith("#EXTVLCOPT:", true) && pending -> {
                    val opt = line.substringAfter(':')
                    val key = opt.substringBefore('=').lowercase()
                    val value = opt.substringAfter('=', "").trim()
                    if (key.contains("referrer") || key.contains("referer")) ref = value
                    else if (key.contains("user-agent")) ua = value
                }
                line.startsWith("#") -> Unit
                pending -> {
                    out += ParsedChannel(name.ifBlank { "Unknown" }, logo, group, line, ua, ref)
                    pending = false
                }
            }
        }
        return out.distinctBy { it.url }
    }
}
