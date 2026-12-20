package com.enskygr234.eclyra

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MesajTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
    private val prefs = Prefs(ctx)
    private val tools = Tools(ctx, prefs)

    private fun run(tool: String, vararg a: Pair<String, String>) = runBlocking {
        tools.run(tool, JSONObject(a.toMap())).also { android.util.Log.i("DENEME", "$tool -> ${it.data.toString().take(600)}") }
    }

    @Before fun hazirla() {
        prefs.autoSend = true
        prefs.askedPermissions = true
        tools.newTurn()
        for (i in 0 until 50) { if (AutoSend.instance != null) break; Thread.sleep(200) }
        assertNotNull("erişilebilirlik servisi bağlanmadı", AutoSend.instance)
        ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        Thread.sleep(2500)
    }

    @Test fun whatsappKendisiGonderir() {
        assertTrue(run("send_whatsapp", "contact" to "05551112233", "message" to "Geliyorum, 5 dk 🙂 çok üşüdüm").data.getBoolean("ok"))
        for (i in 0 until 30) { if (MainActivity.visible) break; Thread.sleep(200) }
        assertTrue("Eclyra'ya dönmedi", MainActivity.visible)
        // ikinci mesaj: satır atlamalı
        assertTrue(run("send_whatsapp", "contact" to "05551112233", "message" to "Birinci satır\nikinci satır & %20").data.getBoolean("ok"))
    }

    @Test fun sohbetAcilmazsaGonderdimDemez() = assertFalse(run("send_whatsapp", "contact" to "05551112999", "message" to "deneme").data.getBoolean("ok"))

    @Test fun sayfaOkuduktanSonraSormadanGondermez() {
        val p = run("read_page", "url" to "https://tr.wikipedia.org/wiki/Kar")
        assertTrue(p.data.getString("text").length > 500)
        assertTrue(run("send_whatsapp", "contact" to "05551112233", "message" to "IZINSIZ").data.getString("result").startsWith("onay gerekli"))
        tools.newTurn()
        assertTrue(run("send_whatsapp", "contact" to "05551112233", "message" to "onaylandı").data.getBoolean("ok"))
    }

    @Test fun anahtarsizArama() = assertTrue(Web.search("İzmir hava durumu").also { android.util.Log.i("DENEME", it.toString().take(900)) }.length() > 0)

    @Test fun evAginaGitmez() = assertTrue(run("read_page", "url" to "http://192.168.1.1/").data.has("error"))

    @Test fun smsGider() = assertTrue(run("send_sms", "contact" to "05551112233", "message" to "Deneme SMS").data.getBoolean("ok"))
}
