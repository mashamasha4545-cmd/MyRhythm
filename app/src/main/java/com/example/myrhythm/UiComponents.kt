package com.example.myrhythm

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val RhythmPurple = Color(0xFF7247E8)
val RhythmBackground = Color(0xFFFCFBFF)
val RhythmInk = Color(0xFF201B32)
val RhythmMuted = Color(0xFF82798F)
val RhythmLilac = Color(0xFFEEE7FF)
val RhythmBorder = Color(0xFFEAE5F3)

@Composable
fun RhythmTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(
        primary = RhythmPurple, onPrimary = Color.White,
        secondaryContainer = RhythmLilac, onSecondaryContainer = RhythmPurple,
        background = RhythmBackground, onBackground = RhythmInk,
        surface = Color.White, onSurface = RhythmInk,
        surfaceVariant = RhythmLilac, onSurfaceVariant = RhythmMuted,
        outline = RhythmBorder
    ), typography = Typography(), content = content)
}

@Composable
fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
}

@Composable
fun ScreenHeading(title: String, subtitle: String = "") {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, fontSize = 29.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
        if (subtitle.isNotEmpty()) Text(subtitle, color = RhythmMuted, fontSize = 14.sp)
    }
}

@Composable
fun RhythmCard(tinted: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = if (tinted) RhythmLilac else Color.White)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = enabled,
        shape = RoundedCornerShape(15.dp), contentPadding = PaddingValues(14.dp)) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit) {
    FilledTonalButton(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(15.dp)) { Text(text, fontSize = 15.sp) }
}

@Composable
fun RhythmField(label: String, value: String, onChange: (String) -> Unit,
    modifier: Modifier = Modifier, numeric: Boolean = false, decimal: Boolean = false) {
    OutlinedTextField(value, onChange, modifier, label = { Text(label, fontSize = 13.sp) },
        singleLine = true, shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = when {
            decimal -> KeyboardType.Decimal
            numeric -> KeyboardType.Number
            else -> KeyboardType.Text
        }))
}

@Composable
fun RhythmIcon(name: String, color: Color = RhythmPurple) {
    Canvas(Modifier.size(24.dp)) {
        val unit = size.width / 24f
        fun point(x: Float, y: Float) = Offset(x * unit, y * unit)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, point(x1,y1), point(x2,y2), 1.7f * unit)
        when (name) {
            "home" -> {
                val path = Path().apply {
                    moveTo(3*unit,10*unit); lineTo(12*unit,3*unit); lineTo(21*unit,10*unit)
                    lineTo(21*unit,21*unit); lineTo(15*unit,21*unit); lineTo(15*unit,14*unit)
                    lineTo(9*unit,14*unit); lineTo(9*unit,21*unit); lineTo(3*unit,21*unit); close()
                }
                drawPath(path, color, style = Stroke(1.7f*unit))
            }
            "profile" -> {
                drawCircle(color, 3.5f * unit, point(12f, 7f), style = Stroke(1.7f * unit))
                val body = Path().apply {
                    moveTo(4f * unit, 22f * unit)
                    cubicTo(4f * unit, 11f * unit, 20f * unit, 11f * unit, 20f * unit, 22f * unit)
                }
                drawPath(body, color, style = Stroke(1.7f * unit))
            }
            "journal" -> for (y in listOf(5f,12f,19f)) {
                line(9f,y,21f,y); drawCircle(color, unit, point(4f,y))
            }
            else -> {
                drawRect(color, point(4f,5f), Size(16*unit,16*unit), style = Stroke(1.7f*unit))
                line(8f,2f,8f,8f); line(16f,2f,16f,8f)
                if (name == "calendar") {
                    line(4f,10f,20f,10f)
                    for (x in listOf(8f,13f)) for (y in listOf(14f,18f))
                        drawCircle(color, .8f*unit, point(x,y))
                } else { line(8f,12f,16f,12f); line(8f,16f,16f,16f) }
            }
        }
    }
}
