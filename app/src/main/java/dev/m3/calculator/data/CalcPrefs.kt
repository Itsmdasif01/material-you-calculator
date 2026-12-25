package dev.m3.calculator.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.m3.calculator.engine.NumberFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.calcDataStore: DataStore<Preferences> by preferencesDataStore(name = "calc_settings_v5")

enum class ThemeMode(val id: Int, val label: String) {
    COCOA(0, "Warm Cocoa"),
    AMOLED(1, "AMOLED Black"),
    SLATE(2, "Ocean Slate"),
    LIGHT(3, "Light Material"),
    DYNAMIC(4, "Material You Dynamic");

    companion object {
        fun fromId(id: Int): ThemeMode = entries.firstOrNull { it.id == id } ?: COCOA
    }
}

enum class AccentPreset(val id: Int, val label: String) {
    PEACH(0, "Peach"),
    OLIVE(1, "Olive"),
    SKY(2, "Sky"),
    CORAL(3, "Coral");

    companion object {
        fun fromId(id: Int): AccentPreset = entries.firstOrNull { it.id == id } ?: PEACH
    }
}

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.COCOA,
    val accentPreset: AccentPreset = AccentPreset.PEACH,
    val numberFormat: Int = NumberFormatter.FORMAT_INDIAN,
    val precision: Int = NumberFormatter.PRECISION_AUTO,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val showMemoryRow: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val reduceMotion: Boolean = false,
    val expressivePress: Boolean = false,
    val degrees: Boolean = true, // DEG default
    val memoryValue: Double = 0.0,
    val fxJson: String = "",
    val fxDate: String = ""
)

class CalcPrefsRepository(private val context: Context) {

    private object Keys {
        val THEME = intPreferencesKey("theme_mode")
        val ACCENT = intPreferencesKey("accent_preset")
        val NUM_FORMAT = intPreferencesKey("num_format")
        val PRECISION = intPreferencesKey("dec_precision")
        val HAPTICS = booleanPreferencesKey("haptics_on")
        val SOUND = booleanPreferencesKey("sound_on")
        val SHOW_MEM = booleanPreferencesKey("show_memory_row")
        val KEEP_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val EXPRESSIVE_PRESS = booleanPreferencesKey("expressive_press")
        val DEGREES = booleanPreferencesKey("angle_degrees")
        val MEMORY = doublePreferencesKey("mem_value")
        val FX_JSON = stringPreferencesKey("fx_rates_json")
        val FX_DATE = stringPreferencesKey("fx_rates_date")
    }

    val prefsFlow: Flow<UserPrefs> = context.calcDataStore.data.map { p ->
        UserPrefs(
            themeMode = ThemeMode.fromId(p[Keys.THEME] ?: ThemeMode.COCOA.id),
            accentPreset = AccentPreset.fromId(p[Keys.ACCENT] ?: AccentPreset.PEACH.id),
            numberFormat = p[Keys.NUM_FORMAT] ?: NumberFormatter.FORMAT_INDIAN,
            precision = p[Keys.PRECISION] ?: NumberFormatter.PRECISION_AUTO,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            soundEnabled = p[Keys.SOUND] ?: false,
            showMemoryRow = p[Keys.SHOW_MEM] ?: false,
            keepScreenAwake = p[Keys.KEEP_AWAKE] ?: false,
            reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
            expressivePress = p[Keys.EXPRESSIVE_PRESS] ?: false,
            degrees = p[Keys.DEGREES] ?: true,
            memoryValue = p[Keys.MEMORY] ?: 0.0,
            fxJson = p[Keys.FX_JSON] ?: "",
            fxDate = p[Keys.FX_DATE] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.calcDataStore.edit { it[Keys.THEME] = mode.id }
    suspend fun setAccentPreset(accent: AccentPreset) = context.calcDataStore.edit { it[Keys.ACCENT] = accent.id }
    suspend fun setNumberFormat(fmt: Int) = context.calcDataStore.edit { it[Keys.NUM_FORMAT] = fmt }
    suspend fun setPrecision(prec: Int) = context.calcDataStore.edit { it[Keys.PRECISION] = prec }
    suspend fun setHaptics(on: Boolean) = context.calcDataStore.edit { it[Keys.HAPTICS] = on }
    suspend fun setSound(on: Boolean) = context.calcDataStore.edit { it[Keys.SOUND] = on }
    suspend fun setShowMemoryRow(on: Boolean) = context.calcDataStore.edit { it[Keys.SHOW_MEM] = on }
    suspend fun setKeepAwake(on: Boolean) = context.calcDataStore.edit { it[Keys.KEEP_AWAKE] = on }
    suspend fun setReduceMotion(on: Boolean) = context.calcDataStore.edit { it[Keys.REDUCE_MOTION] = on }
    suspend fun setExpressivePress(on: Boolean) = context.calcDataStore.edit { it[Keys.EXPRESSIVE_PRESS] = on }
    suspend fun setDegrees(deg: Boolean) = context.calcDataStore.edit { it[Keys.DEGREES] = deg }
    suspend fun setMemory(value: Double) = context.calcDataStore.edit { it[Keys.MEMORY] = value }
    suspend fun saveFx(json: String, date: String) = context.calcDataStore.edit {
        it[Keys.FX_JSON] = json
        it[Keys.FX_DATE] = date
    }
}
