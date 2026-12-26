package com.example

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppRoute
import com.example.game.HapticPulse
import com.example.game.TeamHockeyViewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.PositionSelectScreen
import com.example.ui.theme.GlacierFuryTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val vm: TeamHockeyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyImmersiveFullscreen()

        setContent {
            GlacierFuryTheme {
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                val view = LocalView.current

                LaunchedEffect(vm) {
                    vm.haptics.collect { pulse ->
                        when (pulse) {
                            HapticPulse.LIGHT -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            HapticPulse.HEAVY -> view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            HapticPulse.GOAL -> {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                delay(110)
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = uiState.route,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut()
                    },
                    label = "app_route"
                ) { route ->
                    when (route) {
                        AppRoute.MENU -> {
                            MenuScreen(
                                settings = uiState.settings,
                                onSelectMode = vm::selectGameMode,
                                onSelectArena = vm::selectArena,
                                onToggleSound = vm::toggleSound,
                                onPlayClick = vm::openPlayFlow
                            )
                        }

                        AppRoute.POSITION_SELECT -> {
                            PositionSelectScreen(
                                settings = uiState.settings,
                                onSelectPosition = vm::selectPosition,
                                onSelectDifficulty = vm::selectDifficulty,
                                onSelectPeriodSeconds = vm::selectPeriodSeconds,
                                onBack = vm::backToMenu,
                                onEnterIce = vm::startMatch
                            )
                        }

                        AppRoute.PLAYING -> {
                            GameScreen(
                                snapshot = uiState.snapshot,
                                settings = uiState.settings,
                                isNewSpeedRecord = uiState.isNewSpeedRecord,
                                engine = vm.engine,
                                onStepFrame = vm::stepFrame,
                                onPause = vm::pauseMatch,
                                onResume = vm::resumeMatch,
                                onNextPeriod = vm::nextPeriod,
                                onRestart = vm::restartMatch,
                                onReturnToMenu = vm::backToMenu,
                                onToggleSound = vm::toggleSound
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.onAppResume()
        applyImmersiveFullscreen()
    }

    override fun onPause() {
        super.onPause()
        vm.onAppPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullscreen()
        }
    }

    private fun applyImmersiveFullscreen() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
