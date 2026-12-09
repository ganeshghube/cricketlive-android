package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

// Light Console Palette (matching frontend/css/app.css & frontend/admin.html)
val NavyPrimary = Color(0xFF1A3A5C)
val NavySecondary = Color(0xFF264A70)
val NavyDeep = Color(0xFF0D2238)
val ConsoleBackground = Color(0xFFEEF1F5)
val CardWhite = Color(0xFFFFFFFF)
val CardMuted = Color(0xFFF8FAFC)
val BorderLight = Color(0xFFD1D9E0)
val BorderMedium = Color(0xFFB8C5D0)
val TextPrimary = Color(0xFF1A2535)
val TextSecondary = Color(0xFF4A5568)
val TextMuted = Color(0xFF8090A0)

val CricketGreen = Color(0xFF1A7A3C)
val CricketGreenBright = Color(0xFF06D6A0)
val WicketRed = Color(0xFFC41E3A)
val WicketRedBright = Color(0xFFE63946)
val GoldAccent = Color(0xFFD4920A)
val GoldBright = Color(0xFFF5C518)
val SixPurple = Color(0xFF6D3BB5)
val SixPurpleBright = Color(0xFF9B72CF)
val BoundaryBlue = Color(0xFF118AB2)
val ExtraOrange = Color(0xFFD35400)
val ActiveBatCream = Color(0xFFFFFBEB)
val ActiveBatBorder = Color(0xFFFCD34D)
val LiveGreenTint = Color(0xFFF0FDF4)
val WicketBgTint = Color(0xFFFFF5F5)
val TestModeAmberBg = Color(0xFFFFF4D6)
val TestModeAmberText = Color(0xFF7A5A00)

// Broadcast Overlay Dark Palette (matching frontend/index.html)
val BroadcastDarkBg = Color(0xF506060E)
val BroadcastDarkPanel = Color(0xF70E0E1C)
val BroadcastBarBorder = Color(0x1FFFFFFF)
val BroadcastMutedText = Color(0xFFAAAAAA)
val BroadcastDivider = Color(0x14FFFFFF)

fun resolveTeamColor(teamName: String, fallback: Color = Color(0xFF1A56B0)): Color {
    val n = teamName.uppercase()
    return when {
        "INDIA" in n -> Color(0xFF003893)
        "PAKISTAN" in n -> Color(0xFF006747)
        "AUSTRALIA" in n -> Color(0xFFC8902A)
        "ENGLAND" in n -> Color(0xFFCF142B)
        "SRI LANKA" in n -> Color(0xFF003478)
        "SOUTH AFRICA" in n -> Color(0xFF007A4D)
        "NEW ZEALAND" in n -> Color(0xFF2A2A2A)
        "WEST INDIES" in n -> Color(0xFF7B0041)
        "BANGLADESH" in n -> Color(0xFF006A4E)
        "ZIMBABWE" in n -> Color(0xFFD40000)
        "AFGHANISTAN" in n -> Color(0xFF0032A0)
        "IRELAND" in n -> Color(0xFF169B62)
        n.isBlank() -> fallback
        else -> {
            var hash = 0
            for (ch in n) {
                hash = ch.code + ((hash shl 5) - hash)
            }
            val hue = (abs(hash) % 360).toFloat()
            Color.hsl(hue, 0.62f, 0.36f)
        }
    }
}
