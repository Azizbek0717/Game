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
import com.example.game.PlayerStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.hockeyDataStore: DataStore<Preferences> by preferencesDataStore(name = "glacier_fury_prefs")

class GamePreferences(private val context: Context) {

    private object Keys {
        val TOTAL_WINS = intPreferencesKey("total_wins")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val FASTEST_SHOT = intPreferencesKey("fastest_shot_kmh")
        val ARENA_THEME = stringPreferencesKey("arena_theme")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val GAME_MODE = stringPreferencesKey("game_mode")
        val TARGET_SCORE = intPreferencesKey("target_score")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val statsFlow: Flow<PlayerStats> = context.hockeyDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            PlayerStats(
                totalWins = prefs[Keys.TOTAL_WINS] ?: 0,
                bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
                fastestShotKmh = prefs[Keys.FASTEST_SHOT] ?: 0,
                selectedArena = runCatching {
                    ArenaTheme.valueOf(prefs[Keys.ARENA_THEME] ?: ArenaTheme.OLYMPIC.name)
                }.getOrDefault(ArenaTheme.OLYMPIC),
                selectedDifficulty = runCatching {
                    Difficulty.valueOf(prefs[Keys.DIFFICULTY] ?: Difficulty.MEDIUM.name)
                }.getOrDefault(Difficulty.MEDIUM),
                selectedMode = runCatching {
                    GameMode.valueOf(prefs[Keys.GAME_MODE] ?: GameMode.VS_AI.name)
                }.getOrDefault(GameMode.VS_AI),
                targetScore = prefs[Keys.TARGET_SCORE] ?: 7,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
            )
        }

    suspend fun setArena(arena: ArenaTheme) {
        context.hockeyDataStore.edit { it[Keys.ARENA_THEME] = arena.name }
    }

    suspend fun setDifficulty(difficulty: Difficulty) {
        context.hockeyDataStore.edit { it[Keys.DIFFICULTY] = difficulty.name }
    }

    suspend fun setMode(mode: GameMode) {
        context.hockeyDataStore.edit { it[Keys.GAME_MODE] = mode.name }
    }

    suspend fun setTargetScore(score: Int) {
        context.hockeyDataStore.edit { it[Keys.TARGET_SCORE] = score }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.hockeyDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.hockeyDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun recordMatchResult(wonAgainstAi: Boolean, fastestKmh: Int, matchStreak: Int) {
        context.hockeyDataStore.edit { prefs ->
            if (wonAgainstAi) {
                prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + 1
            }
            val currentFastest = prefs[Keys.FASTEST_SHOT] ?: 0
            if (fastestKmh > currentFastest) {
                prefs[Keys.FASTEST_SHOT] = fastestKmh
            }
            val currentStreak = prefs[Keys.BEST_STREAK] ?: 0
            if (matchStreak > currentStreak) {
                prefs[Keys.BEST_STREAK] = matchStreak
            }
        }
    }
}
