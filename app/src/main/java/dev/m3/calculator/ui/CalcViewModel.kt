package dev.m3.calculator.ui

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.m3.calculator.CalcApp
import dev.m3.calculator.SoundPlayer
import dev.m3.calculator.data.AccentPreset
import dev.m3.calculator.data.HistoryEntity
import dev.m3.calculator.data.ThemeMode
import dev.m3.calculator.data.UserPrefs
import dev.m3.calculator.engine.BigMathEngine
import dev.m3.calculator.engine.NumberFormatter
import dev.m3.calculator.engine.ToolsMath
import dev.m3.calculator.widget.CalcWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class AppMode {
    STANDARD,
    SCIENTIFIC,
    CONVERTER,
    DISCOUNT,
    GST,
    SPLIT,
    EMI,
    DATE
}

@Immutable
data class CalcUiState(
    val rawExpr: String = "",
    val cursor: Int = 0,
    val liveResultFormatted: String = "",
    val liveResultRaw: String = "",
    val errorMessage: String? = null,
    val justEvaluated: Boolean = false,
    val mode: AppMode = AppMode.STANDARD,
    val invMode: Boolean = false,
    val evalAnimSeq: Int = 0,
    val clearAnimSeq: Int = 0,
    val showModeSheet: Boolean = false,
    val showHistorySheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val historyQuery: String = "",
    val fxRates: List<Double> = ToolsMath.UNIT_FACTORS[7].toList(),
    val fxStatus: String = "Offline sample rates"
)

class CalcViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CalcApp
    private val dao = app.database.historyDao()
    private val prefsRepo = app.prefsRepository

    val prefs: StateFlow<UserPrefs> = prefsRepo.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPrefs())

    private val _ui = MutableStateFlow(CalcUiState())
    val ui: StateFlow<CalcUiState> = _ui.asStateFlow()

    private val _query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val history: StateFlow<List<HistoryEntity>> = _query
        .flatMapLatest { q ->
            if (q.isBlank()) dao.observeAll() else dao.search(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var lastClearedSnapshot: List<HistoryEntity> = emptyList()
    private var lastDeletedItem: HistoryEntity? = null

    init {
        var lastFxJson = ""
        var lastDeg = prefs.value.degrees
        var lastPrec = prefs.value.precision
        var lastFmt = prefs.value.numberFormat
        viewModelScope.launch {
            prefs.collect { p ->
                if (p.fxJson.isNotBlank() && p.fxJson != lastFxJson) {
                    lastFxJson = p.fxJson
                    try {
                        val obj = JSONObject(p.fxJson)
                        val codes = ToolsMath.UNIT_NAMES[7]
                        val list = ToolsMath.UNIT_FACTORS[7].toMutableList()
                        for (i in codes.indices) {
                            if (obj.has(codes[i])) list[i] = obj.getDouble(codes[i])
                        }
                        _ui.update { it.copy(fxRates = list, fxStatus = "Updated ${p.fxDate}") }
                    } catch (_: Throwable) { }
                }
                if (p.degrees != lastDeg || p.precision != lastPrec || p.numberFormat != lastFmt) {
                    lastDeg = p.degrees
                    lastPrec = p.precision
                    lastFmt = p.numberFormat
                    recomputeLive(p)
                }
            }
        }
    }

    fun playKeySoundIfEnabled() {
        if (prefs.value.soundEnabled) SoundPlayer.playSoftClick()
    }

    private fun recomputeLive(p: UserPrefs = prefs.value) {
        val st = _ui.value
        if (st.rawExpr.isEmpty()) {
            _ui.update { it.copy(liveResultFormatted = "", liveResultRaw = "", errorMessage = null) }
            return
        }
        if (st.errorMessage != null && st.justEvaluated) return
        val res = BigMathEngine.evaluate(st.rawExpr, p.degrees, p.precision)
        if (res.isOk && res.formatted.isNotEmpty()) {
            val formatted = NumberFormatter.formatNumericString(res.formatted, p.numberFormat)
            _ui.update {
                it.copy(
                    liveResultRaw = res.formatted.replace('-', '\u2212'),
                    liveResultFormatted = formatted,
                    errorMessage = null
                )
            }
        } else {
            _ui.update { it.copy(liveResultRaw = "", liveResultFormatted = "") }
        }
    }

    fun insertToken(token: String, clearAfterEval: Boolean = true) {
        _ui.update { st ->
            val base = if (st.justEvaluated && clearAfterEval) "" else st.rawExpr
            val cur = if (st.justEvaluated && clearAfterEval) 0 else st.cursor.coerceIn(0, base.length)
            val next = StringBuilder(base).insert(cur, token).toString()
            st.copy(rawExpr = next, cursor = cur + token.length, justEvaluated = false, errorMessage = null)
        }
        recomputeLive()
    }

    fun insertDecimal() {
        _ui.update { st ->
            val base = if (st.justEvaluated) "" else st.rawExpr
            val cur = if (st.justEvaluated) 0 else st.cursor.coerceIn(0, base.length)
            var left = cur - 1
            while (left >= 0 && base[left].isDigit()) left--
            if (left >= 0 && base[left] == '.') return@update st
            var right = cur
            while (right < base.length && base[right].isDigit()) right++
            if (right < base.length && base[right] == '.') return@update st

            val insert = if (cur == 0 || !base[cur - 1].isDigit()) "0." else "."
            val next = StringBuilder(base).insert(cur, insert).toString()
            st.copy(rawExpr = next, cursor = cur + insert.length, justEvaluated = false, errorMessage = null)
        }
        recomputeLive()
    }

    fun insertOperator(op: String) {
        _ui.update { st ->
            val base = st.rawExpr
            val cur = st.cursor.coerceIn(0, base.length)
            if (cur == 0 && base.isEmpty()) {
                return@update if (op == "\u2212") {
                    st.copy(rawExpr = op, cursor = 1, justEvaluated = false, errorMessage = null)
                } else st
            }
            if (cur > 0) {
                val prev = base[cur - 1]
                if (isBinaryOp(prev)) {
                    if (cur == 1 && prev == '\u2212' && base.length == 1) return@update st
                    val next = base.substring(0, cur - 1) + op + base.substring(cur)
                    return@update st.copy(rawExpr = next, cursor = cur, justEvaluated = false, errorMessage = null)
                }
                if (prev == '(' && op != "\u2212") return@update st
            }
            val next = StringBuilder(base).insert(cur, op).toString()
            st.copy(rawExpr = next, cursor = cur + op.length, justEvaluated = false, errorMessage = null)
        }
        recomputeLive()
    }

    fun insertPostfix(sym: String) {
        _ui.update { st ->
            val base = st.rawExpr
            val cur = st.cursor.coerceIn(0, base.length)
            if (cur == 0) return@update st
            val prev = base[cur - 1]
            if (prev.isDigit() || prev == ')' || prev == '\u03c0' || prev == 'e' || prev == '!' || prev == '%') {
                val next = StringBuilder(base).insert(cur, sym).toString()
                st.copy(rawExpr = next, cursor = cur + sym.length, justEvaluated = false, errorMessage = null)
            } else st
        }
        recomputeLive()
    }

    fun insertSmartParen() {
        _ui.update { st ->
            val base = if (st.justEvaluated) "" else st.rawExpr
            val cur = if (st.justEvaluated) 0 else st.cursor.coerceIn(0, base.length)
            var open = 0
            for (i in 0 until cur) {
                if (base[i] == '(') open++ else if (base[i] == ')') open--
            }
            val ch = if (cur > 0 && open > 0 && (base[cur - 1].isDigit() || base[cur - 1] in ")πe%!")) ')' else '('
            val next = StringBuilder(base).insert(cur, ch).toString()
            st.copy(rawExpr = next, cursor = cur + 1, justEvaluated = false, errorMessage = null)
        }
        recomputeLive()
    }

    fun backspace() {
        _ui.update { st ->
            val cur = st.cursor.coerceIn(0, st.rawExpr.length)
            if (cur == 0 || st.rawExpr.isEmpty()) return@update st
            val before = st.rawExpr.substring(0, cur)
            val tokens = listOf("sin\u207b\u00b9(", "cos\u207b\u00b9(", "tan\u207b\u00b9(", "sin(", "cos(", "tan(", "log(", "ln(", "\u221a(", "10^(", "e^(")
            val match = tokens.firstOrNull { before.endsWith(it) }
            val delLen = match?.length ?: 1
            val next = st.rawExpr.removeRange(cur - delLen, cur)
            st.copy(rawExpr = next, cursor = cur - delLen, justEvaluated = false, errorMessage = null)
        }
        recomputeLive()
    }

    fun clearAll() {
        _ui.update {
            it.copy(
                rawExpr = "",
                cursor = 0,
                liveResultFormatted = "",
                liveResultRaw = "",
                errorMessage = null,
                justEvaluated = false,
                clearAnimSeq = it.clearAnimSeq + 1
            )
        }
    }

    fun setCursor(pos: Int) {
        _ui.update { it.copy(cursor = pos.coerceIn(0, it.rawExpr.length)) }
    }

    fun pasteSanitized(sanitized: String) {
        insertToken(sanitized, clearAfterEval = true)
    }

    fun evaluate() {
        val st = _ui.value
        val p = prefs.value
        if (st.rawExpr.isEmpty() || st.justEvaluated) return
        val res = BigMathEngine.evaluate(st.rawExpr, p.degrees, p.precision)
        if (!res.isOk) {
            _ui.update { it.copy(errorMessage = res.errorMessage ?: "Format error", liveResultFormatted = "", liveResultRaw = "") }
            return
        }
        val normalized = res.formatted.replace('-', '\u2212')
        val exprSaved = st.rawExpr
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteDuplicates(exprSaved, normalized)
            dao.insert(
                HistoryEntity(
                    expression = exprSaved,
                    result = normalized,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        _ui.update {
            it.copy(
                rawExpr = normalized,
                cursor = normalized.length,
                liveResultRaw = normalized,
                liveResultFormatted = NumberFormatter.formatNumericString(normalized, p.numberFormat),
                justEvaluated = true,
                errorMessage = null,
                evalAnimSeq = it.evalAnimSeq + 1
            )
        }
    }

    fun reuseFromHistory(value: String) {
        _ui.update {
            it.copy(
                rawExpr = value,
                cursor = value.length,
                justEvaluated = false,
                errorMessage = null,
                showHistorySheet = false
            )
        }
        recomputeLive()
    }

    // --- Memory ---
    fun memoryClear() { viewModelScope.launch { prefsRepo.setMemory(0.0) } }
    fun memoryRecall() {
        val m = prefs.value.memoryValue
        insertToken(BigMathEngine.formatNumber(m).replace('-', '\u2212'), clearAfterEval = false)
    }
    fun memoryAdd(sign: Int) {
        val expr = _ui.value.rawExpr
        if (expr.isEmpty()) return
        val res = BigMathEngine.evaluate(expr, prefs.value.degrees)
        if (res.isOk) {
            viewModelScope.launch { prefsRepo.setMemory(prefs.value.memoryValue + sign * res.value) }
        }
    }

    // --- Modes & Sheets ---
    fun setMode(mode: AppMode) { _ui.update { it.copy(mode = mode, showModeSheet = false) } }
    fun toggleInv() { _ui.update { it.copy(invMode = !it.invMode) } }
    fun toggleDegrees() { viewModelScope.launch { prefsRepo.setDegrees(!prefs.value.degrees) } }
    fun setModeSheetVisible(v: Boolean) { _ui.update { it.copy(showModeSheet = v) } }
    fun setHistorySheetVisible(v: Boolean) { _ui.update { it.copy(showHistorySheet = v) } }
    fun setSettingsSheetVisible(v: Boolean) { _ui.update { it.copy(showSettingsSheet = v) } }

    // --- History Actions ---
    fun setHistoryQuery(q: String) {
        _query.value = q
        _ui.update { it.copy(historyQuery = q) }
    }
    fun togglePin(entry: HistoryEntity) { viewModelScope.launch(Dispatchers.IO) { dao.setPinned(entry.id, !entry.pinned) } }
    fun updateNote(entry: HistoryEntity, note: String) { viewModelScope.launch(Dispatchers.IO) { dao.updateNote(entry.id, note.trim()) } }
    fun deleteEntry(entry: HistoryEntity) {
        lastDeletedItem = entry
        lastClearedSnapshot = emptyList()
        viewModelScope.launch(Dispatchers.IO) { dao.deleteById(entry.id) }
    }
    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            lastClearedSnapshot = dao.getAllOnce()
            lastDeletedItem = null
            dao.clearAll()
        }
    }
    fun undoHistoryAction() {
        viewModelScope.launch(Dispatchers.IO) {
            when {
                lastClearedSnapshot.isNotEmpty() -> {
                    dao.insertAll(lastClearedSnapshot)
                    lastClearedSnapshot = emptyList()
                }
                lastDeletedItem != null -> {
                    dao.insert(lastDeletedItem!!)
                    lastDeletedItem = null
                }
            }
        }
    }

    // --- Preferences ---
    fun setThemeMode(m: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(m)
            notifyWidgetThemeChanged()
        }
    }
    fun setAccent(a: AccentPreset) {
        viewModelScope.launch {
            prefsRepo.setAccentPreset(a)
            if (prefs.value.themeMode == ThemeMode.DYNAMIC) prefsRepo.setThemeMode(ThemeMode.COCOA)
            notifyWidgetThemeChanged()
        }
    }
    fun setNumberFormat(fmt: Int) { viewModelScope.launch { prefsRepo.setNumberFormat(fmt) } }
    fun setPrecision(prec: Int) { viewModelScope.launch { prefsRepo.setPrecision(prec) } }
    fun setMemoryRow(on: Boolean) { viewModelScope.launch { prefsRepo.setShowMemoryRow(on) } }
    fun setKeepAwake(on: Boolean) { viewModelScope.launch { prefsRepo.setKeepAwake(on) } }
    fun setSound(on: Boolean) { viewModelScope.launch { prefsRepo.setSound(on) } }
    fun setHaptics(on: Boolean) { viewModelScope.launch { prefsRepo.setHaptics(on) } }
    fun setReduceMotion(on: Boolean) { viewModelScope.launch { prefsRepo.setReduceMotion(on) } }
    fun setExpressivePress(on: Boolean) { viewModelScope.launch { prefsRepo.setExpressivePress(on) } }

    private fun notifyWidgetThemeChanged() {
        val intent = Intent(app, CalcWidgetProvider::class.java).apply {
            action = CalcWidgetProvider.ACTION_THEME_CHANGED
        }
        app.sendBroadcast(intent)
    }

    // --- Live FX ---
    fun refreshFxRates(onStatus: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val conn = (URL("https://open.er-api.com/v6/latest/INR").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val rates = JSONObject(body).getJSONObject("rates")
                val codes = ToolsMath.UNIT_NAMES[7]
                val next = ToolsMath.UNIT_FACTORS[7].toMutableList()
                val json = JSONObject()
                for (i in codes.indices) {
                    val perInr = rates.getDouble(codes[i])
                    if (perInr > 0) {
                        next[i] = 1.0 / perInr
                        json.put(codes[i], next[i])
                    }
                }
                val date = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Calendar.getInstance().time)
                prefsRepo.saveFx(json.toString(), date)
                _ui.update { it.copy(fxRates = next, fxStatus = "Live rates • $date") }
                onStatus("Live rates updated")
            } catch (_: Throwable) {
                onStatus("Offline — using cached rates")
            }
        }
    }

    private fun isBinaryOp(c: Char): Boolean = c == '+' || c == '\u2212' || c == '\u00d7' || c == '\u00f7' || c == '^'
}
