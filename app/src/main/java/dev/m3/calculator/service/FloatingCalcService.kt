package dev.m3.calculator.service

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import dev.m3.calculator.CalcApp
import dev.m3.calculator.MainActivity
import dev.m3.calculator.data.UserPrefs
import dev.m3.calculator.engine.BigMathEngine
import dev.m3.calculator.engine.NumberFormatter
import dev.m3.calculator.ui.theme.resolveStaticPalette
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Draggable Floating Mini-Calc overlay synced with the user's selected theme.
 */
class FloatingCalcService : Service() {

    private var wm: WindowManager? = null
    private var overlay: View? = null
    private lateinit var params: WindowManager.LayoutParams
    private val expr = StringBuilder()
    private lateinit var tvRes: TextView
    private lateinit var panelBody: View
    private lateinit var bubbleIcon: View
    private var minimized = false
    private var userPrefs = UserPrefs()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val app = application as CalcApp
        userPrefs = try { runBlocking { app.prefsRepository.prefsFlow.first() } } catch (_: Throwable) { UserPrefs() }
        buildOverlay()
    }

    private fun buildOverlay() {
        val pal = resolveStaticPalette(userPrefs.themeMode, userPrefs.accentPreset)
        val appBg = pal.appBg.toArgb()
        val dispBg = pal.displayBg.toArgb()
        val digitBg = pal.digitBg.toArgb()
        val digitFg = pal.digitText.toArgb()
        val opBg = pal.opBg.toArgb()
        val opFg = pal.opText.toArgb()
        val acBg = pal.acBg.toArgb()
        val acFg = pal.acText.toArgb()
        val acc = pal.accent.toArgb()
        val accFg = pal.accentText.toArgb()
        val muted = pal.mutedText.toArgb()
        val prim = pal.primaryText.toArgb()

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(24)
            y = dp(120)
        }

        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val bubble = TextView(this).apply {
            text = "±"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(accFg)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(acc) }
            elevation = dp(8).toFloat()
            visibility = View.GONE
            setOnClickListener { toggleMinimize(false) }
        }
        bubbleIcon = bubble
        attachDrag(bubble)
        container.addView(bubble, LinearLayout.LayoutParams(dp(54), dp(54)))

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor((dispBg and 0x00FFFFFF) or 0xF2000000.toInt())
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), if (pal.isLight) 0x22000000 else ((acc and 0x00FFFFFF) or 0x44000000))
            }
            elevation = dp(12).toFloat()
        }
        panelBody = card

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(8), dp(8))
        }
        attachDrag(header)
        header.addView(View(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(acc) }
        }, LinearLayout.LayoutParams(dp(8), dp(8)).apply { rightMargin = dp(7) })
        header.addView(TextView(this).apply {
            text = "Mini Calc"
            textSize = 11f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(muted)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(headerBtn("−", muted) { toggleMinimize(true) })
        header.addView(headerBtn("↗", muted) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            stopSelf()
        })
        header.addView(headerBtn("×", muted) { stopSelf() })
        card.addView(header)

        card.addView(View(this).apply { setBackgroundColor(if (pal.isLight) 0x1A000000 else 0x1AFFFFFF) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))

        tvRes = TextView(this).apply {
            text = "0"
            setTextColor(prim)
            textSize = 22f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.END
            isSingleLine = true
            setPadding(dp(12), dp(10), dp(12), dp(6))
        }
        card.addView(tvRes, LinearLayout.LayoutParams(dp(240), ViewGroup.LayoutParams.WRAP_CONTENT))

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(2), dp(10), dp(10))
        }
        fun miniBtn(label: String, fill: Int, fg: Int) = TextView(this).apply {
            text = if (label == "DEL") "⌫" else label
            textSize = if (label == ".") 20f else 14f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(fg)
            background = GradientDrawable().apply { cornerRadius = dp(10).toFloat(); setColor(fill) }
            setOnClickListener { onKey(label) }
        }
        fun row(keys: List<String>) = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            keys.forEach { k ->
                val (f, fg) = when (k) {
                    "C" -> acBg to acFg
                    "÷", "×", "−", "+", "DEL" -> opBg to opFg
                    else -> digitBg to digitFg
                }
                addView(miniBtn(k, f, fg), LinearLayout.LayoutParams(dp(51), dp(36)).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            }
        }
        grid.addView(row(listOf("C", "÷", "×", "DEL")))
        grid.addView(row(listOf("7", "8", "9", "−")))
        grid.addView(row(listOf("4", "5", "6", "+")))

        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        left.addView(row(listOf("1", "2", "3")))
        val r5 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r5.addView(miniBtn("0", digitBg, digitFg), LinearLayout.LayoutParams(dp(108), dp(36)).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
        r5.addView(miniBtn(".", digitBg, digitFg), LinearLayout.LayoutParams(dp(51), dp(36)).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
        left.addView(r5)
        bottom.addView(left)
        bottom.addView(miniBtn("=", acc, accFg), LinearLayout.LayoutParams(dp(51), dp(78)).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
        grid.addView(bottom)
        card.addView(grid)
        container.addView(card)

        // Avoid unused appBg warning
        if (appBg == Color.TRANSPARENT) card.alpha = 1f

        overlay = container
        try { wm?.addView(overlay, params) } catch (_: Throwable) { stopSelf() }
    }

    private fun headerBtn(label: String, fg: Int, click: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 15f
        gravity = Gravity.CENTER
        setTextColor(fg)
        setOnClickListener { click() }
        layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
    }

    private fun attachDrag(handle: View) {
        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f; var moved = false
        handle.setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> { ix = params.x; iy = params.y; tx = ev.rawX; ty = ev.rawY; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = Math.round(ev.rawX - tx); val dy = Math.round(ev.rawY - ty)
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) moved = true
                    params.x = ix + dx; params.y = iy + dy
                    try { wm?.updateViewLayout(overlay, params) } catch (_: Throwable) { }
                    true
                }
                MotionEvent.ACTION_UP -> { if (!moved && minimized) v.performClick(); true }
                else -> false
            }
        }
    }

    private fun toggleMinimize(min: Boolean) {
        minimized = min
        panelBody.visibility = if (min) View.GONE else View.VISIBLE
        bubbleIcon.visibility = if (min) View.VISIBLE else View.GONE
    }

    private fun onKey(k: String) {
        when (k) {
            "C" -> expr.setLength(0)
            "DEL" -> if (expr.isNotEmpty()) expr.deleteCharAt(expr.length - 1)
            "=" -> {
                if (expr.isEmpty()) return
                val res = BigMathEngine.evaluate(expr.toString(), userPrefs.degrees)
                if (res.isOk && res.formatted.isNotEmpty()) {
                    expr.setLength(0); expr.append(res.formatted.replace('-', '\u2212'))
                } else {
                    tvRes.text = res.errorMessage ?: "Error"
                    return
                }
            }
            "." -> {
                var i = expr.length - 1
                while (i >= 0 && expr[i].isDigit()) i--
                if (i >= 0 && expr[i] == '.') return
                expr.append(if (expr.isEmpty() || !expr[expr.length - 1].isDigit()) "0." else ".")
            }
            "+", "\u2212", "\u00d7", "\u00f7" -> {
                if (expr.isEmpty()) { if (k == "\u2212") expr.append(k) else return }
                else if (expr[expr.length - 1] in "+−×÷") expr.setCharAt(expr.length - 1, k[0])
                else expr.append(k)
            }
            else -> expr.append(k)
        }
        tvRes.text = if (expr.isEmpty()) "0" else NumberFormatter.formatExpression(expr.toString(), userPrefs.numberFormat)
    }

    override fun onDestroy() {
        super.onDestroy()
        overlay?.let { try { wm?.removeView(it) } catch (_: Throwable) { } }
    }

    private fun dp(v: Int): Int = Math.round(v * resources.displayMetrics.density)
}
