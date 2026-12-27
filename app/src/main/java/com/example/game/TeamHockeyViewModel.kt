package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MenuMusicEngine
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

data class TeamUiState(
    val route: AppRoute = AppRoute.MENU,
    val settings: TeamSettings = TeamSettings(),
    val snapshot: TeamMatchSnapshot = TeamMatchSnapshot(),
    val isNewSpeedRecord: Boolean = false
)

class TeamHockeyViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = GamePreferences(application.applicationContext)
    val soundEngine = SoundEngine()
    val menuMusic = MenuMusicEngine()

    private val _uiState = MutableStateFlow(TeamUiState())
    val uiState: StateFlow<TeamUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<HapticPulse>(extraBufferCapacity = 10)
    val haptics: SharedFlow<HapticPulse> = _haptics.asSharedFlow()

    val engine = TeamHockeyEngine(onEvent = ::handleGameEvent)

    private var isAppInForeground = true

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { s ->
                soundEngine.enabled = s.soundEnabled && s.sfxVolume > 0
                soundEngine.volume = s.sfxVolume / 100f
                val musicActive = s.soundEnabled && s.musicVolume > 0
                menuMusic.setEnabled(musicActive)
                menuMusic.setVolume((s.musicVolume / 100f) * 0.85f)
                engine.configure(
                    mode = s.selectedMode,
                    arena = s.selectedArena,
                    difficulty = s.selectedDifficulty,
                    position = s.selectedPosition,
                    periodSeconds = s.periodSeconds
                )
                _uiState.update { it.copy(settings = s) }
                syncMusicPlayback()
            }
        }
    }

    fun onAppResume() {
        isAppInForeground = true
        syncMusicPlayback()
    }

    fun onAppPause() {
        isAppInForeground = false
        menuMusic.stop()
    }

    private fun syncMusicPlayback() {
        val state = _uiState.value
        val vol = (state.settings.musicVolume / 100f) * 0.85f
        val shouldPlayMusic = isAppInForeground &&
            state.settings.soundEnabled &&
            state.settings.musicVolume > 0 &&
            (state.route == AppRoute.MENU || state.route == AppRoute.POSITION_SELECT)
        if (shouldPlayMusic) {
            menuMusic.setVolume(vol)
            menuMusic.start(volume = vol)
        } else {
            menuMusic.stop()
        }
    }

    fun openPlayFlow() {
        val mode = _uiState.value.settings.selectedMode
        if (mode == GameMode.MODE_6V6) {
            soundEngine.playClick()
            _uiState.update { it.copy(route = AppRoute.POSITION_SELECT) }
            syncMusicPlayback()
        } else {
            startMatch()
        }
    }

    fun selectGameMode(mode: GameMode) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setGameMode(mode) }
    }

    fun backToMenu() {
        soundEngine.playClick()
        engine.pause()
        _uiState.update { it.copy(route = AppRoute.MENU) }
        syncMusicPlayback()
    }

    fun selectArena(arena: ArenaTheme) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setArena(arena) }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setDifficulty(difficulty) }
    }

    fun selectPosition(position: PlayerPosition) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setPosition(position) }
    }

    fun selectPeriodSeconds(seconds: Int) {
        soundEngine.playClick()
        viewModelScope.launch { prefs.setPeriodSeconds(seconds) }
    }

    fun toggleSound() {
        val next = !_uiState.value.settings.soundEnabled
        val s = _uiState.value.settings
        soundEngine.enabled = next && s.sfxVolume > 0
        soundEngine.volume = s.sfxVolume / 100f
        menuMusic.setEnabled(next && s.musicVolume > 0)
        if (next && s.sfxVolume > 0) soundEngine.playClick()
        viewModelScope.launch { prefs.setSoundEnabled(next) }
    }

    fun setMusicVolume(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val scaled = (clamped / 100f) * 0.85f
        menuMusic.setEnabled(clamped > 0)
        menuMusic.setVolume(scaled)
        _uiState.update {
            it.copy(settings = it.settings.copy(musicVolume = clamped, soundEnabled = if (clamped > 0) true else it.settings.soundEnabled))
        }
        syncMusicPlayback()
        viewModelScope.launch {
            prefs.setMusicVolume(clamped)
            if (clamped > 0 && !_uiState.value.settings.soundEnabled) {
                prefs.setSoundEnabled(true)
            }
        }
    }

    fun setSfxVolume(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        soundEngine.volume = clamped / 100f
        soundEngine.enabled = clamped > 0
        _uiState.update {
            it.copy(settings = it.settings.copy(sfxVolume = clamped, soundEnabled = if (clamped > 0) true else it.settings.soundEnabled))
        }
        viewModelScope.launch {
            prefs.setSfxVolume(clamped)
            if (clamped > 0 && !_uiState.value.settings.soundEnabled) {
                prefs.setSoundEnabled(true)
            }
        }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.settings.hapticsEnabled
        _uiState.update { it.copy(settings = it.settings.copy(hapticsEnabled = next)) }
        viewModelScope.launch { prefs.setHapticsEnabled(next) }
    }

    fun startMatch() {
        soundEngine.playClick()
        val s = _uiState.value.settings
        engine.configure(
            mode = s.selectedMode,
            arena = s.selectedArena,
            difficulty = s.selectedDifficulty,
            position = s.selectedPosition,
            periodSeconds = s.periodSeconds
        )
        engine.startNewMatch()
        _uiState.update {
            it.copy(
                route = AppRoute.PLAYING,
                snapshot = engine.snapshot(),
                isNewSpeedRecord = false
            )
        }
        syncMusicPlayback()
    }

    fun nextPeriod() {
        soundEngine.playClick()
        engine.startNextPeriod()
        _uiState.update { it.copy(snapshot = engine.snapshot()) }
    }

    fun restartMatch() {
        soundEngine.playClick()
        engine.startNewMatch()
        _uiState.update {
            it.copy(
                snapshot = engine.snapshot(),
                isNewSpeedRecord = false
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

    fun stepFrame(dt: Float) {
        val next = engine.step(dt)
        _uiState.update { it.copy(snapshot = next) }
    }

    private fun handleGameEvent(event: TeamGameEvent) {
        val s = _uiState.value.settings
        when (event) {
            is TeamGameEvent.ShotFired -> {
                soundEngine.playMalletHit(event.power, event.isSuper)
                if (s.hapticsEnabled) {
                    _haptics.tryEmit(if (event.isSuper) HapticPulse.HEAVY else HapticPulse.LIGHT)
                }
            }

            is TeamGameEvent.PassMade -> {
                soundEngine.playPass()
                if (s.hapticsEnabled && event.isUser) _haptics.tryEmit(HapticPulse.LIGHT)
            }

            is TeamGameEvent.BodyCheck -> {
                soundEngine.playBodyCheck()
                if (s.hapticsEnabled) _haptics.tryEmit(HapticPulse.HEAVY)
            }

            is TeamGameEvent.SaveMade -> {
                soundEngine.playSave()
                if (s.hapticsEnabled) _haptics.tryEmit(HapticPulse.HEAVY)
            }

            is TeamGameEvent.WallBounce -> {
                soundEngine.playWallBounce(event.intensity)
            }

            is TeamGameEvent.GoalScored -> {
                soundEngine.playGoalHorn()
                if (s.hapticsEnabled) _haptics.tryEmit(HapticPulse.GOAL)
            }

            is TeamGameEvent.CountdownTick -> {
                soundEngine.playCountdown(event.isGo)
                if (s.hapticsEnabled && event.isGo) _haptics.tryEmit(HapticPulse.LIGHT)
            }

            TeamGameEvent.PeriodEnded -> {
                soundEngine.playWhistle()
                if (s.hapticsEnabled) _haptics.tryEmit(HapticPulse.HEAVY)
            }

            is TeamGameEvent.MatchFinished -> {
                soundEngine.playVictory()
                val won = event.winnerTeam == 1
                val newRec = event.fastestKmh > s.fastestShotKmh
                _uiState.update { it.copy(isNewSpeedRecord = newRec) }
                viewModelScope.launch {
                    prefs.recordMatchResult(won = won, fastestKmh = event.fastestKmh)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        menuMusic.release()
        soundEngine.release()
    }
}
