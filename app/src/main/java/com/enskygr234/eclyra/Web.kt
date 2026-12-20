package com.enskygr234.eclyra

import android.text.Html
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.Charset

/** Gemini'nin Google araması kullanılamadığında da çalışan, anahtarsız internet erişimi. */
object Web {
    private const val MAX = 1_500_000

    private fun get(address: String): Pair<String, String> {
        var url = URL(address)
        repeat(6) {
            check(url)
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 12_000
            c.readTimeout = 15_000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) EclyraAsistan/1.0 (+https://github.com/Enskygr234/eclyra-asistan)")
            c.setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9,en;q=0.5")
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    url = URL(url, c.getHeaderField("Location") ?: throw ToolError("Sayfa açılamadı"))
                    return@repeat
                }
                if (code !in 200..299) throw ToolError("Sayfa açılamadı (hata $code)")
                val type = c.contentType.orEmpty()
                if (type.isNotEmpty() && !Regex("text|json|xml").containsMatchIn(type)) throw ToolError("Bu adres okunabilir bir sayfa değil")
                val buf = java.io.ByteArrayOutputStream()
                c.inputStream.use { s ->
                    val b = ByteArray(16 * 1024)
                    while (buf.size() < MAX) {
                        val n = s.read(b)
                        if (n < 0) break
                        buf.write(b, 0, n)
                    }
                }
                val bytes = buf.toByteArray()
                val cs = Regex("charset=[\"']?([\\w-]+)", RegexOption.IGNORE_CASE)
                    .find(type + " " + String(bytes, 0, minOf(bytes.size, 2048), Charsets.ISO_8859_1))?.groupValues?.get(1)
                val charset = try { Charset.forName(cs ?: "UTF-8") } catch (e: Exception) { Charsets.UTF_8 }
                return String(bytes, charset) to url.toString()
            } finally {
                c.disconnect()
            }
        }
        throw ToolError("Sayfa açılamadı")
    }

    /** Sadece internetteki sayfalar: ev ağındaki cihazlara (modem vb.) gitme. */
    private fun check(u: URL) {
        if (u.protocol != "http" && u.protocol != "https") throw ToolError("Bu adres açılamaz")
        for (a in java.net.InetAddress.getAllByName(u.host))
            if (a.isLoopbackAddress || a.isSiteLocalAddress || a.isLinkLocalAddress || a.isAnyLocalAddress) throw ToolError("Bu adres açılamaz")
    }

    private fun plain(html: String) = Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT).toString()
        .replace('\uFFFC', ' ').replace(Regex("[ \\t\\u00A0]+"), " ").replace(Regex("\\s*\\n\\s*"), "\n").trim()

    /** Sayfanın yazısı (menü, kod ve biçim atılmış). */
    fun read(address: String): JSONObject {
        val a = address.trim().let { if (it.startsWith("http", true)) it else "https://$it" }
        val (html, url) = get(a)
        val title = Regex("(?is)<title[^>]*>(.*?)</title>").find(html)?.groupValues?.get(1)?.let { plain(it) }.orEmpty()
        val drop = Regex("(?is)<(script|style|noscript|svg|nav|footer|header|form|head)\\b.*?</\\1\\s*>|<!--.*?-->")
        val text = plain(html.replace(drop, " "))
        if (text.length < 40) throw ToolError("Bu sayfanın yazısı okunamadı")
        return JSONObject().put("title", title).put("url", url).put("text", text.take(8000))
    }

    /** Vikipedi ve güncel haber başlıkları. */
    fun search(q: String): JSONArray {
        val e = URLEncoder.encode(q, "UTF-8")
        val out = JSONArray()
        var error: Exception? = null
        try {
            val (xml, _) = get("https://news.google.com/rss/search?q=$e&hl=tr&gl=TR&ceid=TR:tr")
            Regex("(?is)<item>(.*?)</item>").findAll(xml).take(6).forEach { m ->
                fun tag(n: String) = Regex("(?is)<$n[^>]*>(.*?)</$n>").find(m.groupValues[1])?.groupValues?.get(1).orEmpty()
                    .removePrefix("<![CDATA[").removeSuffix("]]>")
                out.put(JSONObject().put("title", plain(tag("title"))).put("source", plain(tag("source"))).put("date", tag("pubDate")).put("url", plain(tag("link"))))
            }
        } catch (x: Exception) {
            error = x
        }
        try {
            val (json, _) = get("https://tr.wikipedia.org/w/api.php?action=query&format=json&generator=search&gsrlimit=2&prop=extracts%7Cinfo&inprop=url&exintro=1&explaintext=1&exchars=900&gsrsearch=$e")
            val pages = JSONObject(json).optJSONObject("query")?.optJSONObject("pages")
            pages?.keys()?.forEach { k ->
                val p = pages.getJSONObject(k)
                out.put(JSONObject().put("title", p.optString("title")).put("source", "Vikipedi").put("text", p.optString("extract")).put("url", p.optString("fullurl")))
            }
        } catch (x: Exception) {
            error = error ?: x
        }
        if (out.length() == 0) throw error ?: ToolError("Aramadan sonuç çıkmadı")
        return out
    }
}
