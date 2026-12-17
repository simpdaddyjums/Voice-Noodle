package com.voicenoodle.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.ui.components.BackIcon
import com.voicenoodle.app.ui.components.RoundIconButton
import com.voicenoodle.app.ui.components.bounceIn
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors

/** A back button in the section's colour, with the screen title beside it. */
@Composable
fun ScreenHeader(title: String, color: Color, onBack: () -> Unit, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RoundIconButton(color, "Back", onClick = onBack) { BackIcon() }
        Text(title, style = Type.titleCompact(), color = colors.head, modifier = Modifier.weight(1f), maxLines = 1)
        trailing()
    }
}
