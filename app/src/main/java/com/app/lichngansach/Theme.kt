package com.app.lichngansach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale

val BgLight = Color(0xFFF4F5FA)
val CardWhite = Color(0xFFFFFFFF)
val DarkInputBg = Color(0xFF1E1E2E)
val SoftRowBg = Color(0xFFF2F3F8)
val TextPrimary = Color(0xFF141522)
val TextSecondary = Color(0xFF8A8D9F)
val WeekendRed = Color(0xFFE86A7A)
val AccentPurple = Color(0xFF635BFF)
val AccentCyan = Color(0xFF00C9B7)

val PrimaryGradient = Brush.horizontalGradient(
    colors = listOf(AccentPurple, AccentCyan)
)

val EventPalette = listOf(
    0xFFF28B82, 0xFFE67C5B, 0xFFF59E0B, 0xFFFCD34D,
    0xFF10B981, 0xFF06B6D4, 0xFF60A5FA, 0xFF2563EB,
    0xFF6366F1, 0xFF9399FF, 0xFFEC4899, 0xFFF472B6,
    0xFF64748B, 0xFF262B31
)

fun formatVnd(amount: Long): String {
    val nf = NumberFormat.getInstance(Locale("vi", "VN"))
    return "${nf.format(amount)} đ"
}

@Composable
fun PastelScreenContainer(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgLight)
    ) {
        Box(
            modifier = Modifier
                .size(180.dp)
                .offset(x = (-40).dp, y = (-40).dp)
                .background(Color(0xFFDAD7FE).copy(alpha = 0.55f), CircleShape)
                .blur(20.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(170.dp)
                .offset(x = 40.dp, y = (-30).dp)
                .background(Color(0xFFC2F3EC).copy(alpha = 0.65f), CircleShape)
                .blur(20.dp)
        )
        content()
    }
}
