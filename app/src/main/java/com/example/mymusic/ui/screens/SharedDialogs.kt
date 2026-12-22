package com.example.mymusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymusic.ui.NowPlayingFace
import com.example.mymusic.ui.PlayerSkin
import com.example.mymusic.ui.PlayerUiState
import com.example.mymusic.ui.ThemeMode

/** The one Theme & appearance screen, opened from both Now Playing and Settings. */
@Composable
internal fun ThemeAppearanceDialog(
    uiState: PlayerUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSelectFace: (NowPlayingFace) -> Unit,
    onSetSkin: (PlayerSkin) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1D1F24),
        title = { Text("Theme & appearance", color = Color.White) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SectionTitle("App mode")
                ThemeMode.entries.forEach { m ->
                    DialogAction(
                        label = m.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = uiState.themeMode == m
                    ) { onSetThemeMode(m) }
                }
                Spacer(Modifier.height(10.dp))
                SectionTitle("Player face")
                NowPlayingFace.entries.sortedBy { it.premium }.forEach { face ->
                    if (face == NowPlayingFace.entries.first { it.premium }) {
                        Spacer(Modifier.height(6.dp))
                        Text("✦ PREMIUM", color = Color(0xFFFFC46B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    DialogAction(label = face.label, selected = uiState.nowPlayingFace == face) { onSelectFace(face) }
                }
                Spacer(Modifier.height(10.dp))
                SectionTitle("Background skin")
                PlayerSkin.entries.forEach { skin ->
                    DialogAction(label = skin.label, selected = uiState.skin == skin) { onSetSkin(skin) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
internal fun SleepTimerDialog(
    activeLabel: String?,
    onStart: (Int) -> Unit,
    onStartEndOfSong: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1D1F24),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFFFFD59A), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sleep timer", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column {
                Text("Pause playback automatically.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                listOf(15, 30, 45, 60).forEach { mins ->
                    DialogAction("$mins minutes") { onStart(mins); onDismiss() }
                }
                DialogAction("End of current song") { onStartEndOfSong(); onDismiss() }
                if (activeLabel != null) {
                    Spacer(Modifier.height(8.dp))
                    DialogAction("Cancel timer ($activeLabel)") { onCancel(); onDismiss() }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
}

@Composable
internal fun DialogAction(label: String, selected: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .background(if (selected) Color.White.copy(alpha = 0.10f) else Color.Transparent)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color(0xFF7CFF8A), modifier = Modifier.size(18.dp))
        } else {
            Spacer(Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.92f),
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}