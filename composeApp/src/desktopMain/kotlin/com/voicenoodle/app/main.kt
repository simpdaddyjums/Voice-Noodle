package com.voicenoodle.app

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.voicenoodle.app.ui.components.LogoPainter

fun main() {
    val services = desktopServices()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Voice Noodle",
            icon = LogoPainter(),
            state = rememberWindowState(size = DpSize(1180.dp, 800.dp)),
        ) {
            window.minimumSize = java.awt.Dimension(820, 620)
            App(services)
        }
    }
}
