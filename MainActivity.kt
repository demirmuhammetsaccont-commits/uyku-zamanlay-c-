package com.example.uykuzamanlayici

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: SharedPreferences
    private lateinit var tvCountdown: TextView
    private lateinit var tvSelected: TextView
    private lateinit var tvA11y: TextView
    private lateinit var btnMode: Button

    private var minutes = 60
    private var mode = SleepAccessibilityService.MODE_POWER_OFF

    private val refresh = object : Runnable {
        override fun run() {
            updateUi()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("uyku", MODE_PRIVATE)
        minutes = prefs.getInt("minutes", 60)
        mode = prefs.getInt("mode", SleepAccessibilityService.MODE_POWER_OFF)

        tvCountdown = findViewById(R.id.tvCountdown)
        tvSelected = findViewById(R.id.tvSelected)
        tvA11y = findViewById(R.id.tvA11y)
        btnMode = findViewById(R.id.btnMode)

        val presetRow = findViewById<LinearLayout>(R.id.presetRow)
        for (m in intArrayOf(1, 15, 30, 60, 90, 120)) {
            val b = Button(this)
            b.text = if (m == 1) "1 dk (test)" else "$m dk"
            b.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                .apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
            b.setOnClickListener { setMinutes(m) }
            presetRow.addView(b)
        }

        findViewById<Button>(R.id.btnMinus).setOnClickListener { setMinutes((minutes - 5).coerceAtLeast(1)) }
        findViewById<Button>(R.id.btnPlus).setOnClickListener { setMinutes((minutes + 5).coerceAtMost(600)) }

        findViewById<Button>(R.id.btnStart).setOnClickListener { startTimer() }
        findViewById<Button>(R.id.btnCancel).setOnClickListener {
            startService(Intent(this, TimerService::class.java).setAction(TimerService.ACTION_CANCEL))
            toast("Zamanlayıcı iptal edildi")
        }
        btnMode.setOnClickListener {
            mode = if (mode == SleepAccessibilityService.MODE_POWER_OFF)
                SleepAccessibilityService.MODE_LOCK else SleepAccessibilityService.MODE_POWER_OFF
            prefs.edit().putInt("mode", mode).apply()
            updateUi()
        }
        findViewById<Button>(R.id.btnA11y).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            } catch (e: ActivityNotFoundException) {
                toast("Bu cihazda erişilebilirlik ayarı yok. README'deki ADB komutlarını kullanın.")
            }
        }

        // Tüm düğmelere ortak, kumandayla (D-pad) görünür odak stili ver
        styleAll(window.decorView as ViewGroup)
        findViewById<Button>(R.id.btnStart).requestFocus()
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    private fun setMinutes(m: Int) {
        minutes = m
        prefs.edit().putInt("minutes", m).apply()
        updateUi()
    }

    private fun startTimer() {
        if (SleepAccessibilityService.instance == null) {
            toast("Önce erişilebilirlik hizmetini etkinleştirin")
            return
        }
        val i = Intent(this, TimerService::class.java)
            .setAction(TimerService.ACTION_START)
            .putExtra(TimerService.EXTRA_MINUTES, minutes)
        startForegroundService(i)
        toast("$minutes dk sonra kapanacak")
    }

    private fun updateUi() {
        val end = TimerService.endTimeMillis
        val remaining = end - SystemClock.elapsedRealtime()
        tvCountdown.text = if (end > 0 && remaining > 0) {
            val s = remaining / 1000
            "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
        } else {
            "Zamanlayıcı kapalı"
        }
        tvSelected.text = "$minutes dk"
        tvA11y.text = if (SleepAccessibilityService.instance != null)
            "Erişilebilirlik hizmeti: etkin" else "Erişilebilirlik hizmeti: ETKİN DEĞİL (aşağıdaki düğmeden açın)"
        btnMode.text = "Eylem: " + if (mode == SleepAccessibilityService.MODE_POWER_OFF)
            "Tamamen kapat (güç menüsü)" else "Yalnızca ekranı kapat (uyku)"
    }

    private fun styleAll(root: ViewGroup) {
        for (i in 0 until root.childCount) {
            val v = root.getChildAt(i)
            if (v is Button) style(v)
            if (v is ViewGroup) styleAll(v)
        }
    }

    private fun style(b: Button) {
        b.background = getDrawable(R.drawable.bg_button)
        b.setTextColor(getColorStateList(R.color.btn_text))
        b.textSize = 22f
        b.isAllCaps = false
        b.stateListAnimator = null
        b.setPadding(dp(16), dp(12), dp(16), dp(12))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
