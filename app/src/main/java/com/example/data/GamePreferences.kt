package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.ArenaTheme
import com.example.game.Difficulty
import com.example.game.GameMode
import com.example.game.PlayerPosition
import com.example.game.TeamSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.hockeyDataStore: DataStore<Preferences> by preferencesDataStore(name = "glacier_fury_6v6_prefs")

class GamePreferences(private val context: Context) {

    private object Keys {
        val TOTAL_WINS = intPreferencesKey("total_wins")
        val FASTEST_SHOT = intPreferencesKey("fastest_shot_kmh")
        val GAME_MODE = stringPreferencesKey("game_mode")
        val ARENA_THEME = stringPreferencesKey("arena_theme")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val POSITION = stringPreferencesKey("selected_position")
        val PERIOD_SECONDS = intPreferencesKey("period_seconds")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_VOLUME = intPreferencesKey("music_volume")
        val SFX_VOLUME = intPreferencesKey("sfx_volume")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val settingsFlow: Flow<TeamSettings> = context.hockeyDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            TeamSettings(
                selectedMode = runCatching {
                    GameMode.valueOf(prefs[Keys.GAME_MODE] ?: GameMode.MODE_6V6.name)
                }.getOrDefault(GameMode.MODE_6V6),
                selectedArena = runCatching {
                    ArenaTheme.valueOf(prefs[Keys.ARENA_THEME] ?: ArenaTheme.OLYMPIC.name)
                }.getOrDefault(ArenaTheme.OLYMPIC),
                selectedDifficulty = runCatching {
                    Difficulty.valueOf(prefs[Keys.DIFFICULTY] ?: Difficulty.MEDIUM.name)
                }.getOrDefault(Difficulty.MEDIUM),
                selectedPosition = runCatching {
                    PlayerPosition.valueOf(prefs[Keys.POSITION] ?: PlayerPosition.C.name)
                }.getOrDefault(PlayerPosition.C),
                periodSeconds = prefs[Keys.PERIOD_SECONDS] ?: 45,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 50).coerceIn(0, 100),
                sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 100).coerceIn(0, 100),
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                totalWins = prefs[Keys.TOTAL_WINS] ?: 0,
                fastestShotKmh = prefs[Keys.FASTEST_SHOT] ?: 0
            )
        }

    suspend fun setGameMode(mode: GameMode) {
        context.hockeyDataStore.edit { it[Keys.GAME_MODE] = mode.name }
    }

    suspend fun setArena(arena: ArenaTheme) {
        context.hockeyDataStore.edit { it[Keys.ARENA_THEME] = arena.name }
    }

    suspend fun setDifficulty(difficulty: Difficulty) {
        context.hockeyDataStore.edit { it[Keys.DIFFICULTY] = difficulty.name }
    }

    suspend fun setPosition(position: PlayerPosition) {
        context.hockeyDataStore.edit { it[Keys.POSITION] = position.name }
    }

    suspend fun setPeriodSeconds(seconds: Int) {
        context.hockeyDataStore.edit { it[Keys.PERIOD_SECONDS] = seconds }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.hockeyDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicVolume(percent: Int) {
        context.hockeyDataStore.edit { it[Keys.MUSIC_VOLUME] = percent.coerceIn(0, 100) }
    }

    suspend fun setSfxVolume(percent: Int) {
        context.hockeyDataStore.edit { it[Keys.SFX_VOLUME] = percent.coerceIn(0, 100) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.hockeyDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun recordMatchResult(won: Boolean, fastestKmh: Int) {
        context.hockeyDataStore.edit { prefs ->
            if (won) {
                prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + 1
            }
            val current = prefs[Keys.FASTEST_SHOT] ?: 0
            if (fastestKmh > current) {
                prefs[Keys.FASTEST_SHOT] = fastestKmh
            }
        }
    }
}
