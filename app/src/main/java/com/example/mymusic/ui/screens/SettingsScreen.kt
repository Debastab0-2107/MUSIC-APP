package com.example.mymusic.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymusic.ui.PlayerUiState
import com.example.mymusic.ui.PlayerViewModel

/** Opens the phone's own sound settings. */
internal fun openSoundSettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
        .onFailure { Toast.makeText(context, "Sound settings are not available", Toast.LENGTH_SHORT).show() }
}

@Composable
fun SettingsScreen(uiState: PlayerUiState, viewModel: PlayerViewModel) {
    val context = LocalContext.current
    var showTheme by rememberSaveable { mutableStateOf(false) }
    var showEq by rememberSaveable { mutableStateOf(false) }
    var showSleep by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF191A1E), Color(0xFF0F1012), Color(0xFF0B0C0E))))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text("Settings", color = LocalHeaderTheme.current.accent, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(4.dp))
        Spacer(Modifier.height(8.dp))
        SettingsRow(Icons.Default.Palette, "Theme & appearance", uiState.nowPlayingFace.label) { showTheme = true }
        SettingsRow(Icons.Default.GraphicEq, "Equalizer", if (uiState.eqEnabled) "On" else "Off") { showEq = true }
        SettingsRow(Icons.Default.VolumeUp, "Audio settings", "Phone sound and volume") { openSoundSettings(context) }
        SettingsRow(Icons.Default.Timer, "Sleep timer", uiState.sleepTimerLabel ?: "Off") { showSleep = true }
        SettingsRow(Icons.Default.Refresh, "Rescan library", "${uiState.songs.size} songs") { viewModel.refreshSongs() }

        Spacer(Modifier.height(18.dp))
        BuiltByCard()
        Spacer(Modifier.height(24.dp))
    }

    if (showTheme) {
        ThemeAppearanceDialog(
            uiState = uiState,
            onSelectFace = viewModel::setFace,
            onDismiss = { showTheme = false }
        )
    }
    if (showEq) {
        EqualizerSheet(
            state = uiState,
            onDismiss = { showEq = false },
            onSetEnabled = viewModel::setEqEnabled,
            onSetPreset = viewModel::setEqPreset,
            onSetBand = viewModel::setEqBand,
            onSetBass = viewModel::setBassBoost,
            onSetReverb = viewModel::setReverbPreset
        )
    }
    if (showSleep) {
        SleepTimerDialog(
            activeLabel = uiState.sleepTimerLabel,
            onStart = viewModel::startSleepTimer,
            onStartEndOfSong = viewModel::startSleepTimerEndOfSong,
            onCancel = viewModel::cancelSleepTimer,
            onDismiss = { showSleep = false }
        )
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = Color.White, fontSize = 15.sp)
            Text(detail, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
        }
    }
}


/** A small thank-you to the developer. */
@Composable
private fun BuiltByCard() {
    val theme = LocalHeaderTheme.current
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(theme.band, Color(0xFF17181C))))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("BUILT BY", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, letterSpacing = 3.sp)
        Spacer(Modifier.height(4.dp))
        Text("Debastab & Souptik", color = theme.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Feel free to use this and thanks for choosing us.",
            color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, textAlign = TextAlign.Center
        )
    }
}