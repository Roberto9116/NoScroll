package com.noscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.noscroll.app.R
import com.noscroll.app.data.AppGraph

class BlockOverlay(private val service: AccessibilityService) {

    private val handler = Handler(Looper.getMainLooper())
    private var view: View? = null
    private val removeRunnable = Runnable { hide() }

    fun show(title: String, subtitle: String?) {
        val settings = AppGraph.settings.get()
        if (!settings.overlayEnabled) return

        handler.removeCallbacks(removeRunnable)
        hide()

        val density = service.resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val cardColor = ContextCompat.getColor(service, R.color.noscroll_foreground)
        val textColor = ContextCompat.getColor(service, R.color.noscroll_background)

        val row = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(cardColor)
            }
            elevation = dp(6).toFloat()
        }

        val dot = View(service).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }
        val dotDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(textColor)
        }
        dot.background = dotDrawable
        row.addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)).apply {
            marginEnd = dp(10)
        })

        val column = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
        }
        val titleView = TextView(service).apply {
            text = title
            setTextColor(textColor)
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                accessibilityPaneTitle = title
            }
        }
        column.addView(titleView)
        if (!subtitle.isNullOrBlank()) {
            val subtitleView = TextView(service).apply {
                text = subtitle
                setTextColor(textColor)
                alpha = 0.7f
                textSize = 12f
            }
            column.addView(subtitleView)
        }
        row.addView(column)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            row.accessibilityPaneTitle = title
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(96)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
            windowAnimations = android.R.style.Animation_Toast
        }

        val wm = service.getSystemService(WindowManager::class.java)
        try {
            wm.addView(row, params)
            view = row
        } catch (_: RuntimeException) {
            view = null
            return
        }

        if (settings.hapticsEnabled) {
            runCatching {
                val vibrator = service.getSystemService(Vibrator::class.java)
                if (vibrator?.hasVibrator() == true) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(28, 120))
                    }
                }
            }
        }

        handler.postDelayed(removeRunnable, 1_900L)
    }

    fun hide() {
        handler.removeCallbacks(removeRunnable)
        val current = view ?: return
        view = null
        runCatching {
            service.getSystemService(WindowManager::class.java)?.removeViewImmediate(current)
        }
    }

    fun destroy() {
        handler.removeCallbacksAndMessages(null)
        hide()
    }
}
