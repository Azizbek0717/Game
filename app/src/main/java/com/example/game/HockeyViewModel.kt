package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.GamePreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HapticPulse {
    LIGHT,
    HEAVY,
    GOAL
}

data class HockeyUiState(
    val route: GameScreenRoute = GameScreenRoute.MENU,
    val stats: PlayerStats = PlayerStats(),
    val snapshot: GameSnapshot = GameSnapshot(),
    val isNewRecordSpeed: Boolean = false
)

class HockeyViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = GamePreferences(application.applicationContext)
    val soundEngine = SoundEngine()

    private val _uiState = MutableStateFlow(HockeyUiState())
    val uiState: StateFlow<HockeyUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<HapticPulse>(extraBufferCapacity = 8)
    val haptics: SharedFlow<HapticPulse> = _haptics.asSharedFlow()

    val engine = HockeyEngine(onEvent = ::handleGameEvent)

    init {
        viewModelScope.launch {
            prefs.statsFlow.collect { stats ->
                soundEngine.enabled = stats.soundEnabled
                engine.configure(
                    arena = stats.selectedArena,
                    mode = stats.selectedMode,
                    difficulty = stats.selectedDifficulty,
                    targetScore = stats.targetScore
                )
                _uiState.update { it.copy(stats = stats) }
            }
        }
    }

    fun selectArena(arena: ArenaTheme) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setArena(arena) }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setDifficulty(difficulty) }
    }

    fun selectMode(mode: GameMode) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setMode(mode) }
    }

    fun selectTargetScore(score: Int) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setTargetScore(score) }
    }

    fun toggleSound() {
        val next = !_uiState.value.stats.soundEnabled
        soundEngine.enabled = next
        if (next) soundEngine.playClick()
        viewModelScope.launch { prefs.setSoundEnabled(next) }
    }

    fun toggleHaptics() {
        soundEngine.playClick()
        val next = !_uiState.value.stats.hapticsEnabled
        viewModelScope.launch { prefs.setHapticsEnabled(next) }
    }

    fun startMatch() {
        soundEngine.playClick()
        val stats = _uiState.value.stats
        engine.configure(
            arena = stats.selectedArena,
            mode = stats.selectedMode,
            difficulty = stats.selectedDifficulty,
            targetScore = stats.targetScore
        )
        engine.startNewMatch()
        _uiState.update {
            it.copy(
                route = GameScreenRoute.PLAYING,
                snapshot = engine.snapshot(),
                isNewRecordSpeed = false
            )
        }
    }

    fun restartMatch() {
        soundEngine.playClick()
        engine.startNewMatch()
        _uiState.update {
            it.copy(
                snapshot = engine.snapshot(),
                isNewRecordSpeed = false
            )
        }
    }

    fun pauseMatch() {
        engine.pause()
        _uiState.update { it.copy(snapshot = engine.snapshot()) }
    }

    fun resumeMatch() {
        soundEngine.playClick()
        engine.resume()
        _uiState.update { it.copy(snapshot = engine.snapshot()) }
    }

    fun returnToMenu() {
        soundEngine.playClick()
        engine.pause()
        _uiState.update { it.copy(route = GameScreenRoute.MENU) }
    }

    fun onWorldMeasured(width: Float, height: Float) {
        engine.configureWorld(width, height)
    }

    fun stepFrame(dt: Float) {
        val next = engine.step(dt)
        _uiState.update { it.copy(snapshot = next) }
    }

    private fun handleGameEvent(event: GameEvent) {
        val stats = _uiState.value.stats
        when (event) {
            is GameEvent.MalletHit -> {
                soundEngine.playMalletHit(event.intensity, event.isSuperShot)
                if (stats.hapticsEnabled) {
                    _haptics.tryEmit(if (event.isSuperShot) HapticPulse.HEAVY else HapticPulse.LIGHT)
                }
            }

            is GameEvent.WallBounce -> {
                soundEngine.playWallBounce(event.intensity)
                if (stats.hapticsEnabled && event.intensity > 0.65f) {
                    _haptics.tryEmit(HapticPulse.LIGHT)
                }
            }

            is GameEvent.GoalScored -> {
                soundEngine.playGoalHorn()
                if (stats.hapticsEnabled) {
                    _haptics.tryEmit(HapticPulse.GOAL)
                }
            }

            is GameEvent.SaveMade -> {
                soundEngine.playSave()
                if (stats.hapticsEnabled) {
                    _haptics.tryEmit(HapticPulse.HEAVY)
                }
            }

            is GameEvent.CountdownTick -> {
                soundEngine.playCountdown(event.isGo)
                if (stats.hapticsEnabled && event.isGo) {
                    _haptics.tryEmit(HapticPulse.LIGHT)
                }
            }

            is GameEvent.MatchFinished -> {
                soundEngine.playVictory()
                val wonAi = stats.selectedMode == GameMode.VS_AI && event.winner == 1
                val newSpeedRecord = event.fastestKmh > stats.fastestShotKmh
                _uiState.update { it.copy(isNewRecordSpeed = newSpeedRecord) }
                viewModelScope.launch {
                    prefs.recordMatchResult(
                        wonAgainstAi = wonAi,
                        fastestKmh = event.fastestKmh,
                        matchStreak = event.bestStreak
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
