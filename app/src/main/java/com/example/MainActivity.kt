package com.example

import android.content.Context
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.RetroAudioEngine
import com.example.audio.SfxType
import com.example.game.Difficulty
import com.example.game.EPISODE_LIST
import com.example.game.GameEngine
import com.example.game.HERO_ROSTER
import com.example.game.ScreenMode
import com.example.ui.MenuScreen
import com.example.ui.OutcomeOverlayScreen
import com.example.ui.PlayScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private var activeEngine: GameEngine? = null
    private var isPlayingScreen: Boolean = false

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val eng = activeEngine
        if (eng != null && isPlayingScreen) {
            val down = event.action == KeyEvent.ACTION_DOWN
            val up = event.action == KeyEvent.ACTION_UP
            if (down || up) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                        eng.keyLeft = down
                        return true
                    }
                    KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        eng.keyRight = down
                        return true
                    }
                    KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
                        eng.keyUp = down
                        return true
                    }
                    KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                        eng.keyDown = down
                        return true
                    }
                    KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_Z -> {
                        eng.keyFireHeld = down
                        return true
                    }
                    KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT,
                    KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_X -> {
                        if (down && event.repeatCount == 0) eng.triggerDash()
                        return true
                    }
                    KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_ENTER -> {
                        if (down && event.repeatCount == 0) eng.triggerSuper()
                        return true
                    }
                    KeyEvent.KEYCODE_P -> {
                        if (down && event.repeatCount == 0) eng.isPaused = !eng.isPaused
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Immersive full-screen arcade framing
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        val prefs = getSharedPreferences("eggdog_cup_prefs", Context.MODE_PRIVATE)

        setContent {
            MyApplicationTheme {
                val initialSound = remember { prefs.getBoolean("sound_on", true) }
                val audio = remember { RetroAudioEngine(initialEnabled = initialSound) }
                val lifecycleOwner = LocalLifecycleOwner.current

                var screen by remember { mutableStateOf(ScreenMode.MENU) }
                var soundEnabled by remember { mutableStateOf(initialSound) }
                var selectedHeroId by remember {
                    mutableStateOf(prefs.getString("hero_id", HERO_ROSTER.first().id) ?: HERO_ROSTER.first().id)
                }
                var selectedEpisodeIndex by remember {
                    mutableIntStateOf(prefs.getInt("episode_idx", 0).coerceIn(0, EPISODE_LIST.lastIndex))
                }
                var classicUnlocked by remember {
                    mutableIntStateOf(prefs.getInt("classic_unlocked", 1).coerceIn(1, 8))
                }
                var bugUnlocked by remember {
                    mutableIntStateOf(prefs.getInt("bug_unlocked", 1).coerceIn(1, 8))
                }
                fun isEpisodeLocked(index: Int): Boolean {
                    return if (index < 8) {
                        index >= classicUnlocked
                    } else {
                        (index - 8) >= bugUnlocked
                    }
                }
                // Make sure selected episode starts on an unlocked level
                if (isEpisodeLocked(selectedEpisodeIndex)) {
                    selectedEpisodeIndex = if (selectedEpisodeIndex < 8) 0 else 8
                }

                var difficulty by remember {
                    mutableStateOf(Difficulty.NORMAL)
                }
                val bestScores = remember {
                    mutableStateMapOf<Int, Int>().apply {
                        EPISODE_LIST.forEach { ep ->
                            put(ep.index, prefs.getInt("best_${ep.index}", 0))
                        }
                    }
                }

                var lastScore by remember { mutableIntStateOf(0) }
                var lastKills by remember { mutableIntStateOf(0) }
                var lastRank by remember { mutableStateOf("A") }

                val engine = remember {
                    GameEngine(
                        audio = audio,
                        onVictory = { s, k, rank ->
                            lastScore = s
                            lastKills = k
                            lastRank = rank
                            val prev = bestScores[selectedEpisodeIndex] ?: 0
                            if (s > prev) {
                                bestScores[selectedEpisodeIndex] = s
                                prefs.edit().putInt("best_$selectedEpisodeIndex", s).apply()
                            }
                            // Unlock next level in that track!
                            if (selectedEpisodeIndex < 8 && selectedEpisodeIndex + 1 >= classicUnlocked) {
                                classicUnlocked = (selectedEpisodeIndex + 2).coerceAtMost(8)
                                prefs.edit().putInt("classic_unlocked", classicUnlocked).apply()
                            } else if (selectedEpisodeIndex >= 8 && (selectedEpisodeIndex - 8) + 1 >= bugUnlocked) {
                                bugUnlocked = ((selectedEpisodeIndex - 8) + 2).coerceAtMost(8)
                                prefs.edit().putInt("bug_unlocked", bugUnlocked).apply()
                            }
                            screen = ScreenMode.VICTORY
                        },
                        onGameOver = { s, k ->
                            lastScore = s
                            lastKills = k
                            val prev = bestScores[selectedEpisodeIndex] ?: 0
                            if (s > prev) {
                                bestScores[selectedEpisodeIndex] = s
                                prefs.edit().putInt("best_$selectedEpisodeIndex", s).apply()
                            }
                            screen = ScreenMode.GAME_OVER
                        }
                    ).also { activeEngine = it }
                }
                isPlayingScreen = (screen == ScreenMode.PLAYING)

                // Safely pause/resume audio when app backgrounds
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE -> {
                                audio.setGameplayActive(false)
                                if (screen == ScreenMode.PLAYING) engine.isPaused = true
                            }
                            Lifecycle.Event.ON_RESUME -> {
                                if (screen == ScreenMode.PLAYING && !engine.isPaused) {
                                    audio.setGameplayActive(true)
                                }
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        audio.release()
                    }
                }

                val selectedHero = HERO_ROSTER.find { it.id == selectedHeroId } ?: HERO_ROSTER.first()
                val activeEpisode = EPISODE_LIST.getOrElse(selectedEpisodeIndex) { EPISODE_LIST.first() }

                fun launchEpisode(epIndex: Int) {
                    selectedEpisodeIndex = epIndex.coerceIn(0, EPISODE_LIST.lastIndex)
                    prefs.edit().putInt("episode_idx", selectedEpisodeIndex).apply()
                    val ep = EPISODE_LIST[selectedEpisodeIndex]
                    engine.startEpisode(ep, selectedHero, difficulty, bestScores[selectedEpisodeIndex] ?: 0)
                    screen = ScreenMode.PLAYING
                }

                when (screen) {
                    ScreenMode.MENU -> MenuScreen(
                        selectedHero = selectedHero,
                        selectedEpisodeIndex = selectedEpisodeIndex,
                        classicUnlocked = classicUnlocked,
                        bugUnlocked = bugUnlocked,
                        bestScores = bestScores,
                        difficulty = difficulty,
                        soundEnabled = soundEnabled,
                        onSelectHero = { hero ->
                            selectedHeroId = hero.id
                            prefs.edit().putString("hero_id", hero.id).apply()
                            audio.play(SfxType.BUTTON)
                        },
                        onSelectEpisode = { idx ->
                            selectedEpisodeIndex = idx
                            prefs.edit().putInt("episode_idx", idx).apply()
                            audio.play(SfxType.BUTTON, 1.08f)
                        },
                        onSelectDifficulty = { diff ->
                            difficulty = diff
                            audio.play(SfxType.BUTTON, 0.94f)
                        },
                        onToggleSound = {
                            soundEnabled = !soundEnabled
                            audio.isEnabled = soundEnabled
                            prefs.edit().putBoolean("sound_on", soundEnabled).apply()
                            if (soundEnabled) audio.play(SfxType.BUTTON)
                        },
                        onPlay = { launchEpisode(selectedEpisodeIndex) }
                    )

                    ScreenMode.PLAYING -> PlayScreen(
                        engine = engine,
                        hero = selectedHero,
                        episode = activeEpisode,
                        soundEnabled = soundEnabled,
                        onToggleSound = {
                            soundEnabled = !soundEnabled
                            audio.isEnabled = soundEnabled
                            prefs.edit().putBoolean("sound_on", soundEnabled).apply()
                            if (soundEnabled) audio.play(SfxType.BUTTON)
                        },
                        onRestart = { launchEpisode(selectedEpisodeIndex) },
                        onExitToMenu = {
                            audio.setGameplayActive(false)
                            audio.play(SfxType.BUTTON)
                            screen = ScreenMode.MENU
                        }
                    )

                    ScreenMode.VICTORY -> OutcomeOverlayScreen(
                        isVictory = true,
                        episode = activeEpisode,
                        score = lastScore,
                        kills = lastKills,
                        rank = lastRank,
                        hasNextEpisode = selectedEpisodeIndex < EPISODE_LIST.lastIndex,
                        onNextEpisode = { launchEpisode(selectedEpisodeIndex + 1) },
                        onRestart = { launchEpisode(selectedEpisodeIndex) },
                        onMenu = {
                            audio.play(SfxType.BUTTON)
                            screen = ScreenMode.MENU
                        }
                    )

                    ScreenMode.GAME_OVER -> OutcomeOverlayScreen(
                        isVictory = false,
                        episode = activeEpisode,
                        score = lastScore,
                        kills = lastKills,
                        rank = lastRank,
                        hasNextEpisode = false,
                        onNextEpisode = {},
                        onRestart = { launchEpisode(selectedEpisodeIndex) },
                        onMenu = {
                            audio.play(SfxType.BUTTON)
                            screen = ScreenMode.MENU
                        }
                    )
                }
            }
        }
    }
}
