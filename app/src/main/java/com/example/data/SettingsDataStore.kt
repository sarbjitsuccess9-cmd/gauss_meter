package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.AxisCalibration
import com.example.domain.InstrumentTheme
import com.example.domain.MagneticUnit
import com.example.domain.SensitivityMultiplier
import com.example.domain.SoundMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.gaussSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gauss_power_settings"
)

data class UserSettings(
    val unit: MagneticUnit = MagneticUnit.GAUSS,
    val timeConstantSec: Float = 0.18f,
    val updateIntervalMs: Int = 50,
    val theme: InstrumentTheme = InstrumentTheme.PHOSPHOR_DARK,
    val soundMode: SoundMode = SoundMode.HEARTBEAT_BEEP,
    val volume: Float = 0.65f,
    val soundThresholdUt: Float = 3.0f,
    val alarmThresholdUt: Float = 350f,
    val isMuted: Boolean = false,
    val keepScreenOn: Boolean = true,
    val flashlightAlarm: Boolean = false,
    val vibrationAlarm: Boolean = true,
    val rawAbsoluteMode: Boolean = false,
    val useUncalibratedSensor: Boolean = false,
    val sensitivity: SensitivityMultiplier = SensitivityMultiplier.X1,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val calibration: AxisCalibration = AxisCalibration()
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val UNIT = stringPreferencesKey("unit")
        val TIME_CONSTANT = floatPreferencesKey("time_constant_sec")
        val UPDATE_INTERVAL_MS = intPreferencesKey("update_interval_ms")
        val THEME = stringPreferencesKey("theme")
        val SOUND_MODE = stringPreferencesKey("sound_mode")
        val VOLUME = floatPreferencesKey("volume")
        val SOUND_THRESHOLD_UT = floatPreferencesKey("sound_threshold_ut")
        val ALARM_THRESHOLD_UT = floatPreferencesKey("alarm_threshold_ut")
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val FLASHLIGHT_ALARM = booleanPreferencesKey("flashlight_alarm")
        val VIBRATION_ALARM = booleanPreferencesKey("vibration_alarm")
        val RAW_ABSOLUTE_MODE = booleanPreferencesKey("raw_absolute_mode")
        val USE_UNCALIBRATED = booleanPreferencesKey("use_uncalibrated_sensor")
        val SENSITIVITY = stringPreferencesKey("sensitivity")
        val LANGUAGE = stringPreferencesKey("language")

        val CAL_OFFSET_X = floatPreferencesKey("cal_offset_x")
        val CAL_OFFSET_Y = floatPreferencesKey("cal_offset_y")
        val CAL_OFFSET_Z = floatPreferencesKey("cal_offset_z")
        val CAL_SCALE_X = floatPreferencesKey("cal_scale_x")
        val CAL_SCALE_Y = floatPreferencesKey("cal_scale_y")
        val CAL_SCALE_Z = floatPreferencesKey("cal_scale_z")
        val CAL_ENABLED = booleanPreferencesKey("cal_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.gaussSettingsDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e
        }
        .map { p ->
            UserSettings(
                unit = parseEnum(p[Keys.UNIT], MagneticUnit.GAUSS),
                timeConstantSec = (p[Keys.TIME_CONSTANT] ?: 0.18f).coerceIn(0f, 2.0f),
                updateIntervalMs = (p[Keys.UPDATE_INTERVAL_MS] ?: 50).coerceIn(16, 500),
                theme = parseEnum(p[Keys.THEME], InstrumentTheme.PHOSPHOR_DARK),
                soundMode = parseEnum(p[Keys.SOUND_MODE], SoundMode.HEARTBEAT_BEEP),
                volume = (p[Keys.VOLUME] ?: 0.65f).coerceIn(0f, 1f),
                soundThresholdUt = (p[Keys.SOUND_THRESHOLD_UT] ?: 3.0f).coerceIn(0f, 100f),
                alarmThresholdUt = (p[Keys.ALARM_THRESHOLD_UT] ?: 350f).coerceIn(20f, 1800f),
                isMuted = p[Keys.IS_MUTED] ?: false,
                keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
                flashlightAlarm = p[Keys.FLASHLIGHT_ALARM] ?: false,
                vibrationAlarm = p[Keys.VIBRATION_ALARM] ?: true,
                rawAbsoluteMode = p[Keys.RAW_ABSOLUTE_MODE] ?: false,
                useUncalibratedSensor = p[Keys.USE_UNCALIBRATED] ?: false,
                sensitivity = parseEnum(p[Keys.SENSITIVITY], SensitivityMultiplier.X1),
                language = parseEnum(p[Keys.LANGUAGE], AppLanguage.SYSTEM),
                calibration = AxisCalibration(
                    offsetX = p[Keys.CAL_OFFSET_X] ?: 0f,
                    offsetY = p[Keys.CAL_OFFSET_Y] ?: 0f,
                    offsetZ = p[Keys.CAL_OFFSET_Z] ?: 0f,
                    scaleX = p[Keys.CAL_SCALE_X] ?: 1f,
                    scaleY = p[Keys.CAL_SCALE_Y] ?: 1f,
                    scaleZ = p[Keys.CAL_SCALE_Z] ?: 1f,
                    isCalibrated = p[Keys.CAL_ENABLED] ?: false
                )
            )
        }

    suspend fun updateUnit(unit: MagneticUnit) = edit { it[Keys.UNIT] = unit.name }
    suspend fun updateTimeConstant(sec: Float) = edit { it[Keys.TIME_CONSTANT] = sec.coerceIn(0f, 2.0f) }
    suspend fun updateIntervalMs(ms: Int) = edit { it[Keys.UPDATE_INTERVAL_MS] = ms.coerceIn(16, 500) }
    suspend fun updateTheme(theme: InstrumentTheme) = edit { it[Keys.THEME] = theme.name }
    suspend fun updateSoundMode(mode: SoundMode) = edit { it[Keys.SOUND_MODE] = mode.name }
    suspend fun updateVolume(vol: Float) = edit { it[Keys.VOLUME] = vol.coerceIn(0f, 1f) }
    suspend fun updateSoundThresholdUt(ut: Float) = edit { it[Keys.SOUND_THRESHOLD_UT] = ut.coerceIn(0f, 100f) }
    suspend fun updateAlarmThresholdUt(ut: Float) = edit { it[Keys.ALARM_THRESHOLD_UT] = ut.coerceIn(20f, 1800f) }
    suspend fun updateMuted(muted: Boolean) = edit { it[Keys.IS_MUTED] = muted }
    suspend fun updateKeepScreenOn(keep: Boolean) = edit { it[Keys.KEEP_SCREEN_ON] = keep }
    suspend fun updateFlashlightAlarm(enabled: Boolean) = edit { it[Keys.FLASHLIGHT_ALARM] = enabled }
    suspend fun updateVibrationAlarm(enabled: Boolean) = edit { it[Keys.VIBRATION_ALARM] = enabled }
    suspend fun updateRawAbsoluteMode(raw: Boolean) = edit { it[Keys.RAW_ABSOLUTE_MODE] = raw }
    suspend fun updateUseUncalibrated(uncal: Boolean) = edit { it[Keys.USE_UNCALIBRATED] = uncal }
    suspend fun updateSensitivity(sens: SensitivityMultiplier) = edit { it[Keys.SENSITIVITY] = sens.name }
    suspend fun updateLanguage(lang: AppLanguage) = edit { it[Keys.LANGUAGE] = lang.name }

    suspend fun saveCalibration(cal: AxisCalibration) = edit {
        it[Keys.CAL_OFFSET_X] = cal.offsetX
        it[Keys.CAL_OFFSET_Y] = cal.offsetY
        it[Keys.CAL_OFFSET_Z] = cal.offsetZ
        it[Keys.CAL_SCALE_X] = cal.scaleX
        it[Keys.CAL_SCALE_Y] = cal.scaleY
        it[Keys.CAL_SCALE_Z] = cal.scaleZ
        it[Keys.CAL_ENABLED] = cal.isCalibrated
    }

    suspend fun resetCalibration() = saveCalibration(AxisCalibration())

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.gaussSettingsDataStore.edit(block)
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
