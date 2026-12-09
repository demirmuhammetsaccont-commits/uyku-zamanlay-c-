package com.example.uykuzamanlayici

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Root gerektirmeden projektörü kapatmak için kullanılır.
 *  MODE_POWER_OFF: Güç menüsünü açar, "Kapat" düğmesine basar (bulunamazsa ekranı kilitler).
 *  MODE_LOCK     : Yalnızca ekranı kilitler (uyku).
 */
class SleepAccessibilityService : AccessibilityService() {

    companion object {
        const val MODE_POWER_OFF = 0
        const val MODE_LOCK = 1

        @Volatile
        var instance: SleepAccessibilityService? = null

        private val TARGET = Regex("(?i)(power ?off|shut ?down|turn off|kapat|\\bok\\b|tamam)")
        private val EXCLUDE = Regex("(?i)(restart|reboot|yeniden|emergency|acil|cancel|iptal|screenshot|ekran görüntüsü)")
    }

    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    fun shutdown(mode: Int) {
        if (mode == MODE_LOCK) {
            lockScreen()
            return
        }
        performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
        attempt(0, false)
    }

    private fun lockScreen() {
        performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
    }

    private fun attempt(tries: Int, confirmPhase: Boolean) {
        handler.postDelayed({
            val clicked = candidates().any { findAndClick(it) }
            when {
                confirmPhase -> Unit                       // onay denemesi yapıldı, bitti
                clicked -> attempt(tries + 1, true)         // varsa onay penceresi için bir deneme daha
                tries >= 6 -> lockScreen()                  // Kapat düğmesi bulunamadı: yedek olarak kilitle
                else -> attempt(tries + 1, false)
            }
        }, 1200)
    }

    private fun candidates(): List<AccessibilityNodeInfo> {
        val list = mutableListOf<AccessibilityNodeInfo>()
        rootInActiveWindow?.let { list.add(it) }
        windows?.forEach { w -> w.root?.let { list.add(it) } }
        return list
    }

    private fun findAndClick(root: AccessibilityNodeInfo): Boolean {
        val queue = java.util.ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val n = queue.poll() ?: break
            val label = (n.text ?: n.contentDescription)?.toString().orEmpty()
            if (label.isNotEmpty() && TARGET.containsMatchIn(label) && !EXCLUDE.containsMatchIn(label)) {
                var c: AccessibilityNodeInfo? = n
                while (c != null && !c.isClickable) c = c.parent
                if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            }
            for (i in 0 until n.childCount) {
                n.getChild(i)?.let { queue.add(it) }
            }
        }
        return false
    }
}
