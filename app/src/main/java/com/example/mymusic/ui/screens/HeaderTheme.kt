package com.example.mymusic.ui.screens

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.mymusic.ui.NowPlayingFace

/** Header colours of the library, search and settings screens. They follow the player face. */
data class HeaderTheme(val band: Color, val accent: Color)

fun headerThemeFor(face: NowPlayingFace): HeaderTheme = when (face) {
    NowPlayingFace.TURNTABLE -> HeaderTheme(Color(0xFF5A3418), Color(0xFFFFC46B))   // walnut and amber
    NowPlayingFace.IPOD -> HeaderTheme(Color(0xFF24406B), Color(0xFF8CC2FF))        // steel blue
    NowPlayingFace.CASSETTE -> HeaderTheme(Color(0xFF3F2466), Color(0xFFC9A2FF))    // violet
    NowPlayingFace.DVD -> HeaderTheme(Color(0xFF6B1730), Color(0xFFFF7A9C))         // crimson
    NowPlayingFace.TAPE -> HeaderTheme(Color(0xFF12504F), Color(0xFF74E0DC))        // tape teal
}

val LocalHeaderTheme = compositionLocalOf { headerThemeFor(NowPlayingFace.CASSETTE) }