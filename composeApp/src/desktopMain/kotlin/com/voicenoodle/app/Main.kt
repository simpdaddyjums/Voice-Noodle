package com.voicenoodle.app

import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.voicenoodle.app.ui.App
import java.awt.Dimension
import javax.imageio.ImageIO

fun main() {
    val model = AppModel(DesktopPlatform())
    application {
        val icon = remember { BitmapPainter(ImageIO.read(DesktopPlatform::class.java.getResource("/icon.png")).toComposeImageBitmap()) }
        Window(
            onCloseRequest = ::exitApplication, title = "Voice Noodle", icon = icon,
            state = rememberWindowState(size = DpSize(1120.dp, 780.dp), position = WindowPosition(Alignment.Center)),
        ) {
            window.minimumSize = Dimension(480, 640)
            App(model)
        }
    }
}
