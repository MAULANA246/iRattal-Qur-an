package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentPalette
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ArabicFontChoice
import com.example.data.model.RepeatMode
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "irattal_prefs")

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val LANGUAGE = stringPreferencesKey("language")
        val SELECTED_RECITER_ID = intPreferencesKey("selected_reciter_id")
        val SELECTED_MOSHAF_ID = intPreferencesKey("selected_moshaf_id")
        val LAST_SURAH_NUMBER = intPreferencesKey("last_surah_number")
        val LAST_RECITER_ID = intPreferencesKey("last_reciter_id")
        val LAST_MOSHAF_ID = intPreferencesKey("last_moshaf_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val LAST_DURATION_MS = longPreferencesKey("last_duration_ms")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val ARABIC_FONT_SIZE_SP = floatPreferencesKey("arabic_font_size_sp")
        val TRANSLATION_FONT_SIZE_SP = floatPreferencesKey("translation_font_size_sp")
        val SHOW_LATIN_TEXT = booleanPreferencesKey("show_latin_text")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
        val ARABIC_FONT = stringPreferencesKey("arabic_font")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            accentPalette = runCatching {
                AccentPalette.valueOf(prefs[Keys.ACCENT_PALETTE] ?: AccentPalette.EMERALD.name)
            }.getOrDefault(AccentPalette.EMERALD),
            language = runCatching {
                AppLanguage.valueOf(prefs[Keys.LANGUAGE] ?: AppLanguage.ID.name)
            }.getOrDefault(AppLanguage.ID),
            selectedReciterId = prefs[Keys.SELECTED_RECITER_ID] ?: -1,
            selectedMoshafId = prefs[Keys.SELECTED_MOSHAF_ID] ?: -1,
            lastSurahNumber = prefs[Keys.LAST_SURAH_NUMBER] ?: 1,
            lastReciterId = prefs[Keys.LAST_RECITER_ID] ?: -1,
            lastMoshafId = prefs[Keys.LAST_MOSHAF_ID] ?: -1,
            lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
            lastDurationMs = prefs[Keys.LAST_DURATION_MS] ?: 0L,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = runCatching {
                RepeatMode.valueOf(prefs[Keys.REPEAT_MODE] ?: RepeatMode.OFF.name)
            }.getOrDefault(RepeatMode.OFF),
            arabicFontSizeSp = prefs[Keys.ARABIC_FONT_SIZE_SP] ?: 26f,
            translationFontSizeSp = prefs[Keys.TRANSLATION_FONT_SIZE_SP] ?: 14f,
            showLatinText = prefs[Keys.SHOW_LATIN_TEXT] ?: false,
            showTranslation = prefs[Keys.SHOW_TRANSLATION] ?: true,
            arabicFont = runCatching {
                ArabicFontChoice.valueOf(prefs[Keys.ARABIC_FONT] ?: ArabicFontChoice.AMIRI.name)
            }.getOrDefault(ArabicFontChoice.AMIRI)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setSelectedReciter(reciterId: Int, moshafId: Int) {
        context.dataStore.edit {
            it[Keys.SELECTED_RECITER_ID] = reciterId
            it[Keys.SELECTED_MOSHAF_ID] = moshafId
        }
    }

    suspend fun saveLastPlayed(
        surahNumber: Int,
        reciterId: Int,
        moshafId: Int,
        positionMs: Long,
        durationMs: Long
    ) {
        context.dataStore.edit {
            it[Keys.LAST_SURAH_NUMBER] = surahNumber
            it[Keys.LAST_RECITER_ID] = reciterId
            it[Keys.LAST_MOSHAF_ID] = moshafId
            it[Keys.LAST_POSITION_MS] = positionMs
            it[Keys.LAST_DURATION_MS] = durationMs
        }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatMode) {
        context.dataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun setArabicFontSizeSp(sizeSp: Float) {
        context.dataStore.edit { it[Keys.ARABIC_FONT_SIZE_SP] = sizeSp.coerceIn(18f, 40f) }
    }

    suspend fun setTranslationFontSizeSp(sizeSp: Float) {
        context.dataStore.edit { it[Keys.TRANSLATION_FONT_SIZE_SP] = sizeSp.coerceIn(12f, 22f) }
    }

    suspend fun setShowLatinText(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_LATIN_TEXT] = show }
    }

    suspend fun setShowTranslation(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TRANSLATION] = show }
    }

    suspend fun setArabicFont(font: ArabicFontChoice) {
        context.dataStore.edit { it[Keys.ARABIC_FONT] = font.name }
    }
}
