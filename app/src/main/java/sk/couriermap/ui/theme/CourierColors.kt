package sk.couriermap.ui.theme

import androidx.compose.ui.graphics.Color

private val PALETTE = listOf(
    Color(0xFF0000F0),
    Color(0xFF960000),
    Color(0xFFE100FF),
    Color(0xFF007800),
    Color(0xFFFF2D69),
    Color(0xFF780096),
    Color(0xFF4B78FF),
    Color(0xFFB46900),
    Color(0xFF005A96),
    Color(0xFFA55A96),
    Color(0xFF8700FF),
    Color(0xFF69A53C),
    Color(0xFF0096C3),
    Color(0xFFD20F00),
    Color(0xFFA50069),
    Color(0xFFE100A5),
    Color(0xFF003C0F),
    Color(0xFF1E0F87),
    Color(0xFFC387FF),
    Color(0xFF5A003C),
    Color(0xFFF08769),
    Color(0xFF694B00),
    Color(0xFFFF69C3),
    Color(0xFF00C3A5),
    Color(0xFF5A3C69),
    Color(0xFFC3A53C),
    Color(0xFF694BC3),
    Color(0xFF78A5FF),
    Color(0xFFA51EC3),
    Color(0xFF1E7878),
    Color(0xFF4B00C3),
    Color(0xFFA55AFF),
    Color(0xFF964B4B),
    Color(0xFF5A1E00),
    Color(0xFF003C69),
    Color(0xFF0F5A3C),
    Color(0xFF787800),
    Color(0xFF4B3CFF),
    Color(0xFF00C300),
    Color(0xFF7878C3),
    Color(0xFFC37887),
    Color(0xFFFF4B00),
    Color(0xFF4B0078),
    Color(0xFF3C9678),
    Color(0xFFD25AD2),
    Color(0xFFD21E69),
    Color(0xFF005AD2),
    Color(0xFF009600),
)

fun courierColor(index: Int, dark: Boolean): Color {
    val color = PALETTE[index.mod(PALETTE.size)]
    return if (dark) lerpToWhite(color) else color
}

private fun lerpToWhite(color: Color): Color = Color(
    red = color.red + (1f - color.red) * 0.4f,
    green = color.green + (1f - color.green) * 0.4f,
    blue = color.blue + (1f - color.blue) * 0.4f,
)
