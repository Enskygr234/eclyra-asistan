package com.enskygr234.eclyra

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.sqrt

/** Gemini'nin insan gibi konuşan sesi (TTS). Ses parça parça gelir, ilk parçada konuşma başlar. */
object NaturalVoice {

    private val MODELS = listOf(
        "gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts", "gemini-3.1-flash-tts-preview", "gemini-2.5-flash-preview-tts"
    )

    /** Ad → açıklama */
    val VOICES = listOf(
        "Sulafat" to "Kadın, sıcak",
        "Vindemiatrix" to "Kadın, yumuşak",
        "Aoede" to "Kadın, akıcı",
        "Leda" to "Kadın, genç",
        "Kore" to "Kadın, net",
        "Zephyr" to "Kadın, parlak",
        "Achird" to "Erkek, samimi",
        "Zubenelgenubi" to "Erkek, rahat",
        "Puck" to "Erkek, neşeli",
        "Charon" to "Erkek, tok",
        "Fenrir" to "Erkek, heyecanlı",
        "Orus" to "Erkek, sağlam",
    )

    class Style(val id: String, val label: String, val prompt: String)

    val STYLES = listOf(
        Style("samimi", "Samimi", "warm and conversational, like talking to a close friend"),
        Style("neseli", "Neşeli", "cheerful, playful and energetic"),
        Style("sakin", "Sakin", "calm, soft and unhurried"),
        Style("net", "Net", "clear, confident and concise"),
    )

    @Volatile
    private var workingModel: String? = null

    /**
     * Metni seslendirir. Her ses parçası geldikçe [onPcm] çağrılır (16 bit mono PCM, örnekleme hızı).
     * Hiç ses gelmeden hata olursa sıradaki modeli dener.
     */
    fun stream(
        apiKey: String, text: String, voice: String, styleId: String,
        cancelled: () -> Boolean, onPcm: (ByteArray, Int) -> Unit,
    ) {
        val style = (STYLES.firstOrNull { it.id == styleId } ?: STYLES[0]).prompt
        val order = listOfNotNull(workingModel) + MODELS.filter { it != workingModel }
        var last: Exception? = null
        for (m in order) {
            if (cancelled()) return
            var started = false
            try {
                request(apiKey, m, body(m, text, voice, style), cancelled) { pcm, rate ->
                    started = true
                    onPcm(pcm, rate)
                }
                if (started || cancelled()) {
                    workingModel = m
                    return
                }
                last = GeminiException("Ses gelmedi", 0)
            } catch (e: Exception) {
                if (started || cancelled()) return // yarıda kesildiyse baştan okuma
                last = e
                // model yok, istek biçimi farklı, kota dolu ya da sunucu yoğun: sıradaki model
                if (e is GeminiException && (e.code in listOf(400, 404, 429) || e.code >= 500)) continue
                throw e
            }
        }
        throw last ?: GeminiException("Ses modeli bulunamadı", 404)
    }

    private fun body(model: String, text: String, voice: String, style: String): JSONObject {
        // 3.8 modelleri "text" alanını harfi harfine okur; tarz ayrı alanda gider.
        // Eski modellerde tarz, metnin başına yazılan talimatla verilir.
        val verbatim = model.startsWith("gemini-3.8")
        val part = if (verbatim) JSONObject().put("text", text).put("speech_metadata", JSONObject().put("style", style))
        else JSONObject().put("text", "Say the following Turkish text in a $style tone: $text")
        val voiceCfg = if (verbatim) JSONObject().put("voice", voice)
        else JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voice))
        return JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(part))))
            .put(
                "generationConfig", JSONObject()
                    .put("responseModalities", JSONArray().put("AUDIO"))
                    .put("speechConfig", JSONObject().put("voiceConfig", voiceCfg))
            )
    }

    private fun request(
        apiKey: String, model: String, body: JSONObject,
        cancelled: () -> Boolean, onPcm: (ByteArray, Int) -> Unit,
    ) {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:streamGenerateContent?alt=sse")
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 10_000
            conn.readTimeout = 30_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("x-goog-api-key", apiKey)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val msg = try {
                    JSONObject(err).getJSONObject("error").getString("message")
                } catch (e: Exception) {
                    err.take(300)
                }
                throw GeminiException(msg, code)
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                while (!cancelled()) {
                    val line = r.readLine() ?: break
                    if (line.startsWith("data:")) parse(JSONObject(line.substring(5).trim()), onPcm)
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(resp: JSONObject, onPcm: (ByteArray, Int) -> Unit) {
        val parts = resp.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: return
        for (i in 0 until parts.length()) {
            val p = parts.getJSONObject(i)
            val d = p.optJSONObject("inlineData") ?: p.optJSONObject("inline_data") ?: continue
            val mime = d.optString("mimeType", d.optString("mime_type", ""))
            val bytes = Base64.decode(d.getString("data"), Base64.DEFAULT)
            val rate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
            if (bytes.size > 44 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF") wav(bytes, onPcm)
            else if (bytes.isNotEmpty()) onPcm(bytes, rate)
        }
    }

    /** WAV gelirse başlığı atlar. */
    private fun wav(b: ByteArray, onPcm: (ByteArray, Int) -> Unit) {
        val rate = le32(b, 24)
        var off = 12
        while (off + 8 <= b.size) {
            val len = le32(b, off + 4)
            if (String(b, off, 4, Charsets.US_ASCII) == "data") {
                val end = if (len <= 0 || len > b.size - off - 8) b.size else off + 8 + len
                onPcm(b.copyOfRange(off + 8, end), rate)
                return
            }
            if (len < 0) return
            off += 8 + len
        }
    }

    private fun le32(b: ByteArray, o: Int) =
        (b[o].toInt() and 0xff) or ((b[o + 1].toInt() and 0xff) shl 8) or
            ((b[o + 2].toInt() and 0xff) shl 16) or ((b[o + 3].toInt() and 0xff) shl 24)
}

/**
 * Tek bir konuşmayı geldikçe çalar. Çalınan anın ses şiddetini [onLevel] ile bildirir,
 * böylece ekrandaki tutulma gerçekten Eclyra'nın sesiyle hareket eder.
 */
class PcmStream(private val speed: Float, private val onLevel: (Float) -> Unit) {

    @Volatile
    private var track: AudioTrack? = null

    @Volatile
    private var stopped = false

    private var bufBytes = 0
    private var frames = 0
    private var block = 1200 // 50 ms
    private var carry: Byte? = null
    private val levels = ArrayList<Float>()

    fun write(chunk: ByteArray, rate: Int) {
        if (stopped) return
        val t = track ?: open(rate)
        // parçalar örneğin ortasından bölünebilir: tek kalan baytı sonrakine ekle
        var data = carry?.let { byteArrayOf(it) + chunk } ?: chunk
        carry = null
        if (data.size % 2 == 1) {
            carry = data.last()
            data = data.copyOf(data.size - 1)
        }
        var off = 0
        while (off < data.size && !stopped) {
            val len = minOf(block * 2, data.size - off)
            measure(data, off, len)
            val n = t.write(data, off, len)
            if (n <= 0) return
            off += n
            frames += n / 2
            report(t)
        }
    }

    /** Kalan sesi sonuna kadar çalar ve kapatır. */
    fun finish() {
        val t = track ?: return
        try {
            // Kısa cümlelerde tampon dolmadan çalma başlamaz; sessizlikle doldur
            if (!stopped) t.write(ByteArray(bufBytes), 0, bufBytes)
            var guard = 0
            while (!stopped && t.playbackHeadPosition < frames && guard++ < 400) {
                report(t)
                Thread.sleep(40)
            }
        } catch (_: Exception) {
        } finally {
            track = null
            try {
                t.stop()
            } catch (_: Exception) {
            }
            t.release()
            onLevel(0f)
        }
    }

    fun stop() {
        stopped = true
        try {
            track?.pause()
            track?.flush()
        } catch (_: Exception) {
        }
    }

    private fun open(rate: Int): AudioTrack {
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        bufBytes = maxOf(min * 2, rate / 2) // en az ~0,25 sn
        bufBytes += bufBytes % 2
        block = rate / 20
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(bufBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        if (speed != 1f) {
            try {
                t.playbackParams = PlaybackParams().setSpeed(speed)
            } catch (_: Exception) {
            }
        }
        t.play()
        track = t
        return t
    }

    private fun measure(b: ByteArray, off: Int, len: Int) {
        var sum = 0.0
        var k = off
        while (k + 1 < off + len) {
            val s = ((b[k + 1].toInt() shl 8) or (b[k].toInt() and 0xff)) / 32768.0
            sum += s * s
            k += 2
        }
        val level = (sqrt(sum / (len / 2).coerceAtLeast(1)) * 5.0).coerceIn(0.0, 1.0).toFloat()
        val slot = frames / block
        while (levels.size <= slot) levels.add(level)
        levels[slot] = maxOf(levels[slot], level)
    }

    private fun report(t: AudioTrack) {
        onLevel(levels.getOrElse(t.playbackHeadPosition / block) { 0f })
    }
}
