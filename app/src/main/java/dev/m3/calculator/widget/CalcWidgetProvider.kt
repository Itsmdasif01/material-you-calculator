package dev.m3.calculator.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import dev.m3.calculator.CalcApp
import dev.m3.calculator.MainActivity
import dev.m3.calculator.R
import dev.m3.calculator.data.UserPrefs
import dev.m3.calculator.engine.BigMathEngine
import dev.m3.calculator.engine.NumberFormatter
import dev.m3.calculator.ui.theme.resolveStaticPalette
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Resizable Android home-screen widget synced to app theme & exact BigDecimal precision.
 */
class CalcWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_KEY = "dev.m3.calculator.WIDGET_KEY"
        const val ACTION_THEME_CHANGED = "dev.m3.calculator.WIDGET_THEME_CHANGED"
        private const val EXTRA_KEY = "key"
        private const val PREF_FILE = "calc_widget_state"
        private const val PREF_EXPR = "widget_expr"
        private const val PREF_ERR = "widget_err"

        private val BTN_IDS = intArrayOf(
            R.id.w_c, R.id.w_bs, R.id.w_pct, R.id.w_div,
            R.id.w_7, R.id.w_8, R.id.w_9, R.id.w_mul,
            R.id.w_4, R.id.w_5, R.id.w_6, R.id.w_sub,
            R.id.w_1, R.id.w_2, R.id.w_3, R.id.w_add,
            R.id.w_0, R.id.w_dot, R.id.w_eq
        )

        private val BTN_KEYS = arrayOf(
            "C", "BS", "%", "\u00f7",
            "7", "8", "9", "\u00d7",
            "4", "5", "6", "\u2212",
            "1", "2", "3", "+",
            "0", ".", "="
        )
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = buildViews(context)
        appWidgetIds.forEach { manager.updateAppWidget(it, views) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_KEY || intent.action == ACTION_THEME_CHANGED) {
            if (intent.action == ACTION_KEY) {
                intent.getStringExtra(EXTRA_KEY)?.let { handleKey(context, it) }
            }
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, CalcWidgetProvider::class.java))
            val views = buildViews(context)
            ids.forEach { mgr.updateAppWidget(it, views) }
        }
    }

    private fun handleKey(ctx: Context, key: String) {
        val p = ctx.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        var expr = p.getString(PREF_EXPR, "") ?: ""
        var err = false
        when (key) {
            "C" -> expr = ""
            "BS" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
            "=" -> {
                if (expr.isNotEmpty()) {
                    val res = BigMathEngine.evaluate(expr, true)
                    if (res.isOk && res.formatted.isNotEmpty()) expr = res.formatted.replace('-', '\u2212')
                    else err = true
                }
            }
            "." -> {
                var i = expr.length - 1
                while (i >= 0 && expr[i].isDigit()) i--
                if (i < 0 || expr[i] != '.') {
                    expr += if (expr.isEmpty() || !expr.last().isDigit()) "0." else "."
                }
            }
            "+", "\u2212", "\u00d7", "\u00f7" -> {
                if (expr.isEmpty()) { if (key == "\u2212") expr = key }
                else if (expr.last() in "+−×÷") expr = expr.dropLast(1) + key
                else expr += key
            }
            else -> expr += key
        }
        p.edit().putString(PREF_EXPR, expr).putBoolean(PREF_ERR, err).apply()
    }

    private fun buildViews(ctx: Context): RemoteViews {
        val views = RemoteViews(ctx.packageName, R.layout.widget_calculator)
        val p = ctx.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        val expr = p.getString(PREF_EXPR, "") ?: ""
        val err = p.getBoolean(PREF_ERR, false)

        val userPrefs = try {
            runBlocking { (ctx.applicationContext as CalcApp).prefsRepository.prefsFlow.first() }
        } catch (_: Throwable) {
            UserPrefs()
        }
        val pal = resolveStaticPalette(userPrefs.themeMode, userPrefs.accentPreset)

        // Sync display colors to active theme
        views.setInt(R.id.widget_root, "setBackgroundColor", pal.appBg.toArgb())
        views.setTextColor(R.id.w_expr, pal.mutedText.toArgb())
        views.setTextColor(R.id.w_result, if (err) pal.danger.toArgb() else pal.primaryText.toArgb())

        views.setTextViewText(R.id.w_expr, NumberFormatter.formatExpression(expr, userPrefs.numberFormat))
        if (err) {
            views.setTextViewText(R.id.w_result, "Error")
        } else if (expr.isEmpty()) {
            views.setTextViewText(R.id.w_result, "0")
        } else {
            val res = BigMathEngine.evaluate(expr, true, userPrefs.precision)
            views.setTextViewText(
                R.id.w_result,
                if (res.isOk && res.formatted.isNotEmpty()) NumberFormatter.formatNumericString(res.formatted, userPrefs.numberFormat) else ""
            )
        }

        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPi = PendingIntent.getActivity(
            ctx, 900,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            piFlags
        )
        views.setOnClickPendingIntent(R.id.w_display, openPi)

        for (i in BTN_IDS.indices) {
            val ki = Intent(ctx, CalcWidgetProvider::class.java).apply {
                action = ACTION_KEY
                putExtra(EXTRA_KEY, BTN_KEYS[i])
            }
            views.setOnClickPendingIntent(BTN_IDS[i], PendingIntent.getBroadcast(ctx, i + 1, ki, piFlags))
        }
        return views
    }
}
