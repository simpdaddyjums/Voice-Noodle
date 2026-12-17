package com.voicenoodle.app

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.voicenoodle.app.audio.AudioHub
import com.voicenoodle.app.game.Chart
import com.voicenoodle.app.game.RandomRound
import com.voicenoodle.app.game.RoundSummary
import com.voicenoodle.app.music.SongBook
import com.voicenoodle.app.platform.PlatformServices
import com.voicenoodle.app.ui.screens.FreeSingingScreen
import com.voicenoodle.app.ui.screens.HomeScreen
import com.voicenoodle.app.ui.screens.PlayScreen
import com.voicenoodle.app.ui.screens.ResultsScreen
import com.voicenoodle.app.ui.screens.SettingsScreen
import com.voicenoodle.app.ui.screens.SongsScreen
import com.voicenoodle.app.ui.theme.AppTheme
import com.voicenoodle.app.ui.theme.colors

/** Where the app is. A round carries how to build its chart, so "Sing again" makes a fresh one. */
sealed interface Screen {
    data object Home : Screen
    data object Songs : Screen
    data object Free : Screen
    data object Settings : Screen
    data class Play(val songId: String?, val serial: Int) : Screen
    data class Results(val summary: RoundSummary, val from: Play) : Screen
}

@Composable
fun App(services: PlatformServices) {
    var settings by remember { mutableStateOf(AppSettings.load(services.storage)) }
    val hub = remember { AudioHub(services.microphone, services.speaker) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var serial by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) { hub.startSpeaker() }
    LaunchedEffect(settings.input) { hub.startListening(settings.input) }
    DisposableEffect(Unit) { onDispose { hub.stop() } }

    fun update(s: AppSettings) { settings = s; s.save(services.storage) }
    fun play(songId: String?) { serial++; screen = Screen.Play(songId, serial) }

    val dark = when (settings.look) {
        Look.LIGHT -> false
        Look.DARK -> true
        Look.SYSTEM -> isSystemInDarkTheme()
    }

    AppTheme(dark) {
        Box(Modifier.fillMaxSize().background(colors.canvas)) {
            // key() makes each screen arrive fresh, so its parts bounce in every time.
            key(screen) {
                when (val s = screen) {
                    Screen.Home -> HomeScreen(
                        hub = hub,
                        onRandom = { play(null) },
                        onSongs = { screen = Screen.Songs },
                        onFree = { screen = Screen.Free },
                        onSettings = { screen = Screen.Settings },
                    )
                    Screen.Songs -> SongsScreen(onBack = { screen = Screen.Home }, onPick = { play(it.id) })
                    Screen.Free -> FreeSingingScreen(hub, settings, onBack = { screen = Screen.Home })
                    Screen.Settings -> SettingsScreen(hub, settings, ::update, onBack = { screen = Screen.Home })
                    is Screen.Play -> {
                        val chart = remember(s) {
                            val song = s.songId?.let { SongBook.byId(it) }
                            if (song != null) Chart.fromSong(song, settings.speed.factor)
                            else RandomRound.chart(speed = settings.speed.factor)
                        }
                        PlayScreen(
                            chart = chart, hub = hub, settings = settings, onSettings = ::update,
                            onBack = { screen = if (s.songId == null) Screen.Home else Screen.Songs },
                            onFinished = { screen = Screen.Results(it, s) },
                        )
                    }
                    is Screen.Results -> ResultsScreen(
                        summary = s.summary,
                        onAgain = { play(s.from.songId) },
                        onDone = { screen = if (s.from.songId == null) Screen.Home else Screen.Songs },
                    )
                }
            }
        }
    }
}
