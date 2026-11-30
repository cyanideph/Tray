package com.example

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.TrayBendViewModel
import com.example.ui.screens.MainScreen
import com.example.ui.theme.TrayBendTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TrayBendViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val launchStartMs = SystemClock.uptimeMillis()
        val minRevealMs = if (savedInstanceState == null) 460L else 0L

        splashScreen.setKeepOnScreenCondition {
            val prefsReady = viewModel.uiState.value.isPrefsLoaded
            val elapsed = SystemClock.uptimeMillis() - launchStartMs
            !prefsReady || elapsed < minRevealMs
        }

        splashScreen.setOnExitAnimationListener { splashProvider ->
            val containerFade = ObjectAnimator.ofFloat(splashProvider.view, View.ALPHA, 1f, 0f)
            val animators = mutableListOf<android.animation.Animator>(containerFade)

            runCatching { splashProvider.iconView }.getOrNull()?.let { iconView ->
                animators += ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.14f)
                animators += ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.14f)
                animators += ObjectAnimator.ofFloat(iconView, View.TRANSLATION_Y, 0f, -24f)
            }

            AnimatorSet().apply {
                playTogether(animators)
                duration = 260L
                interpolator = DecelerateInterpolator()
                doOnEnd { splashProvider.remove() }
                start()
            }
        }

        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.darkBlueprint) {
                val style = if (state.darkBlueprint) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            TrayBendTheme(darkTheme = state.darkBlueprint) {
                MainScreen(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }
}
