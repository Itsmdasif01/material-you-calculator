package dev.m3.calculator

import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.room.Room
import dev.m3.calculator.data.CalcDatabase
import dev.m3.calculator.data.CalcPrefsRepository
import dev.m3.calculator.data.HistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

class CalcApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: CalcDatabase by lazy {
        Room.databaseBuilder(this, CalcDatabase::class.java, "calculator_v5.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    val prefsRepository: CalcPrefsRepository by lazy {
        CalcPrefsRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        // One-time migration from legacy SharedPreferences v4.x history JSON
        appScope.launch {
            migrateLegacyHistoryIfNeeded()
        }
    }

    private suspend fun migrateLegacyHistoryIfNeeded() {
        val dao = database.historyDao()
        if (dao.count() > 0) return
        val legacyPrefs = getSharedPreferences("calc_prefs", Context.MODE_PRIVATE)
        if (legacyPrefs.getBoolean("migrated_to_room_v5", false)) return
        val rawJson = legacyPrefs.getString("history_json_v2", null)
        if (!rawJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(rawJson)
                val items = ArrayList<HistoryEntity>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    items.add(
                        HistoryEntity(
                            expression = o.optString("expr", ""),
                            result = o.optString("res", ""),
                            timestamp = o.optLong("ts", System.currentTimeMillis()),
                            note = o.optString("note", ""),
                            pinned = o.optBoolean("pinned", false)
                        )
                    )
                }
                if (items.isNotEmpty()) dao.insertAll(items)
            } catch (_: Throwable) {
                // ignore corrupt legacy entry
            }
        }
        legacyPrefs.edit().putBoolean("migrated_to_room_v5", true).apply()
    }
}

object SoundPlayer {
    private val audioExec = java.util.concurrent.Executors.newSingleThreadExecutor()
    @Volatile private var track: AudioTrack? = null

    fun playSoftClick() {
        audioExec.execute {
            try {
                val sr = 22050
                val count = (sr * 0.042).toInt()
                var t = track
                if (t == null) {
                    val pcm = ShortArray(count)
                    var phase = 0.0
                    for (i in 0 until count) {
                        val frac = i.toDouble() / count
                        val freq = 520.0 * (220.0 / 520.0).pow(frac)
                        phase += 2.0 * PI * freq / sr
                        val env = 1.0 - frac
                        pcm[i] = (sin(phase) * env * env * 2200.0).toInt().toShort()
                    }
                    val at = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sr)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(count * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    at.write(pcm, 0, pcm.size)
                    track = at
                    t = at
                }
                if (t.state == AudioTrack.STATE_INITIALIZED) {
                    t.stop()
                    t.setPlaybackHeadPosition(0)
                    t.play()
                }
            } catch (_: Throwable) {
            }
        }
    }
}
