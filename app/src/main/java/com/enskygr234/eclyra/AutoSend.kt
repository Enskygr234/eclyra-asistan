package com.enskygr234.eclyra

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * WhatsApp'ta gönder tuşuna kullanıcının yerine basar (Erişilebilirlik izniyle).
 * Sadece WhatsApp ekranını görür (res/xml/auto_send.xml) ve sadece Eclyra'nın az önce hazırladığı
 * mesaj yazı kutusunda aynen duruyorsa, bir kez basar. Bekleyen mesaj yoksa ekrana hiç bakmaz.
 */
class AutoSend : AccessibilityService() {

    private class Job(val text: String, val done: CompletableDeferred<Boolean>) {
        var seen = 0
        var clickedAt = 0L
    }

    private val main = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit // ekranı olaylarla değil, mesaj beklerken yoklarız
    override fun onInterrupt() = Unit

    private fun watch(job: Job) {
        main.postDelayed({
            if (job.done.isActive) {
                try {
                    step(job)
                } catch (_: Exception) {
                }
                watch(job)
            }
        }, 200)
    }

    private fun step(job: Job) {
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        if (pkg !in PACKAGES) return
        val box = root.findAccessibilityNodeInfosByViewId("$pkg:id/entry").firstOrNull() ?: find(root) { it.isEditable }
        val same = box != null && clean(box.text) == clean(job.text)

        if (job.clickedAt > 0) {
            // kutu boşaldıysa mesaj gitmiştir; boşalmadıysa iki kez gönderme tehlikesi yüzünden yeniden basmayız
            if (box != null && !same) job.done.complete(true)
            else if (System.currentTimeMillis() - job.clickedAt > 4000) job.done.complete(false)
            return
        }
        if (!same) {
            job.seen = 0
            return
        }
        if (++job.seen < 3) return // ekran otursun
        val send = root.findAccessibilityNodeInfosByViewId("$pkg:id/send").firstOrNull()
            ?: find(root) { it.isClickable && clean(it.contentDescription).lowercase() in SEND_NAMES }
            ?: return
        var n: AccessibilityNodeInfo? = send
        while (n != null && !n.isClickable) n = n.parent
        if (n?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) job.clickedAt = System.currentTimeMillis()
    }

    private fun find(n: AccessibilityNodeInfo, ok: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (ok(n)) return n
        for (i in 0 until n.childCount) find(n.getChild(i) ?: continue, ok)?.let { return it }
        return null
    }

    companion object {
        val PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")
        private val SEND_NAMES = setOf("gönder", "send")
        private val turn = Mutex()

        /** Servis bağlıysa dolu. Eclyra arka plandayken ekran açabilmek için de kullanılır. */
        @Volatile
        var instance: AutoSend? = null
            private set

        fun allowed(ctx: Context): Boolean {
            val me = ComponentName(ctx, AutoSend::class.java)
            val on = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            return on.split(':').any { ComponentName.unflattenFromString(it) == me }
        }

        private fun clean(s: CharSequence?) = (s ?: "").replace(Regex("\\s+"), " ").trim()

        /** [open] WhatsApp sohbetini açar; mesaj gerçekten gönderildiyse true döner, sonra Eclyra'ya geri gelir. */
        suspend fun send(ctx: Context, text: String, open: () -> Unit): Boolean = turn.withLock {
            val service = instance ?: return@withLock false
            val job = Job(text, CompletableDeferred())
            open()
            service.watch(job)
            val sent = withTimeoutOrNull(15_000) { job.done.await() } ?: false
            job.done.cancel()
            if (sent) try {
                service.startActivity(
                    Intent(ctx, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                )
            } catch (_: Exception) {
            }
            sent
        }
    }
}
