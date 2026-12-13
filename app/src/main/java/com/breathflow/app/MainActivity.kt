package com.breathflow.app

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.breathflow.app.ui.BreathFlowTheme
import com.breathflow.app.ui.HomeScreen
import com.breathflow.app.ui.SessionScreen

class MainActivity : ComponentActivity() {

    private lateinit var voice: CueVoice
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge-to-edge: the starfield bleeds under the system bars while
        // content keeps clear of them via safe-drawing insets padding.
        // The screen is kept awake only during a live session (StageContent).
        enableEdgeToEdge()

        prefs = Prefs(this)
        voice = CueVoice(this).apply {
            voiceEnabled = prefs.voiceOn
            soundEnabled = prefs.soundOn
        }

        // Respect the system's reduce-motion setting (animator scale 0).
        val reduceMotion = Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f

        setContent {
            BreathFlowTheme {
                BreathFlowApp(voice, prefs, reduceMotion)
            }
        }
    }

    override fun onDestroy() {
        voice.shutdown()
        super.onDestroy()
    }
}

@Composable
fun BreathFlowApp(voice: CueVoice, prefs: Prefs, reduceMotion: Boolean) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var autoStart by rememberSaveable { mutableStateOf(false) }
    val technique = allTechniques.firstOrNull { it.id == selectedId }

    // Android back button: from a practice return home, rather than closing the app.
    BackHandler(enabled = technique != null) {
        selectedId = null
        autoStart = false
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF07060F)) {
        // Screens flow into each other — eased slide + crossfade, never a hard cut.
        AnimatedContent(
            targetState = technique,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                } else if (targetState != null) {
                    (fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 3 }) togetherWith
                        (fadeOut(tween(240)) +
                            slideOutHorizontally(tween(240)) { -it / 3 })
                } else {
                    (fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { -it / 3 }) togetherWith
                        (fadeOut(tween(240)) +
                            slideOutHorizontally(tween(240)) { it / 3 })
                }
            },
            label = "screenTransition"
        ) { current ->
            if (current == null) {
                HomeScreen(
                    prefs = prefs,
                    voice = voice,
                    onSelect = {
                        prefs.lastTechniqueId = it.id
                        autoStart = false
                        selectedId = it.id
                    },
                    onDailyBegin = {
                        prefs.lastTechniqueId = it.id
                        autoStart = true
                        selectedId = it.id
                    }
                )
            } else {
                SessionScreen(
                    technique = current,
                    voice = voice,
                    prefs = prefs,
                    autoStart = autoStart,
                    reduceMotion = reduceMotion,
                    onBack = {
                        selectedId = null
                        autoStart = false
                    }
                )
            }
        }
    }
}
