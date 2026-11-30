
package com.purnama.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PurnamaApp() }
    }
}

private val Accent = Color(0xFF9B8CFF)

@Composable
fun PurnamaApp() {
    var darkMode by remember { mutableStateOf(true) }
    var scientific by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    val bg = if (darkMode) Color(0xFF080D19) else Color(0xFFF1F3FA)
    val surface = if (darkMode) Color(0xFF182238) else Color.White
    val foreground = if (darkMode) Color(0xFFF5F6FF) else Color(0xFF17213A)
    val muted = if (darkMode) Color(0xFF9BA8C5) else Color(0xFF68738A)

    var display by remember { mutableStateOf("0") }
    var expression by remember { mutableStateOf("") }
    var stored by remember { mutableStateOf<Double?>(null) }
    var operation by remember { mutableStateOf<String?>(null) }
    var resetInput by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(listOf<String>()) }

    fun format(value: Double): String {
        if (!value.isFinite()) return "Error"
        return DecimalFormat("0.##########").format(value)
    }

    fun number(): Double? = display.replace(",", ".").toDoubleOrNull()

    fun input(value: String) {
        if (display == "Error") display = "0"
        display = when {
            resetInput -> value
            display == "0" -> value
            display.length >= 15 -> display
            else -> display + value
        }
        resetInput = false
    }

    fun clear() {
        display = "0"
        expression = ""
        stored = null
        operation = null
        resetInput = false
    }

    fun calculate() {
        val first = stored ?: return
        val second = number() ?: return
        val op = operation ?: return

        val result = when (op) {
            "+" -> first + second
            "−" -> first - second
            "×" -> first * second
            "÷" -> if (second == 0.0) Double.NaN else first / second
            "^" -> first.pow(second)
            else -> second
        }

        val line = "${format(first)} $op ${format(second)} = ${format(result)}"
        history = (listOf(line) + history).take(50)
        expression = "${format(first)} $op ${format(second)} ="
        display = format(result)

        stored = null
        operation = null
        resetInput = true
    }

    fun chooseOperator(op: String) {
        val current = number() ?: return
        if (stored != null && operation != null && !resetInput) {
            calculate()
        }
        stored = number()
        operation = op
        expression = "${format(stored!!)} $op"
        resetInput = true
    }

    fun scientificAction(action: String) {
        val value = number() ?: return
        val result = when (action) {
            "sin" -> sin(Math.toRadians(value))
            "cos" -> cos(Math.toRadians(value))
            "tan" -> tan(Math.toRadians(value))
            "√" -> if (value >= 0) sqrt(value) else Double.NaN
            "x²" -> value * value
            "1/x" -> if (value != 0.0) 1.0 / value else Double.NaN
            "log" -> if (value > 0) log10(value) else Double.NaN
            "ln" -> if (value > 0) ln(value) else Double.NaN
            "π" -> Math.PI
            "!" -> {
                if (value < 0 || value > 170 || value % 1.0 != 0.0) Double.NaN
                else (1..value.toInt()).fold(1.0) { acc, n -> acc * n }
            }
            else -> value
        }
        expression = "$action($display)"
        display = format(result)
        resetInput = true
    }

    val basicRows = listOf(
        listOf("AC", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("+/−", "0", ".", "=")
    )

    val scientificRows = listOf(
        listOf("sin", "cos", "tan", "√"),
        listOf("x²", "1/x", "log", "ln"),
        listOf("π", "!", "^", "AC")
    )

    fun buttonAction(value: String) {
        when (value) {
            "AC" -> clear()
            "⌫" -> {
                if (!resetInput) {
                    display = if (display.length > 1) display.dropLast(1) else "0"
                }
            }
            "+", "−", "×", "÷", "^" -> chooseOperator(value)
            "=" -> calculate()
            "%" -> {
                display = format((number() ?: 0.0) / 100)
                resetInput = true
            }
            "+/−" -> {
                display = format(-(number() ?: 0.0))
            }
            "." -> {
                if (resetInput) {
                    display = "0."
                    resetInput = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> if (value in listOf("sin", "cos", "tan", "√", "x²", "1/x", "log", "ln", "π", "!")) {
                scientificAction(value)
            } else {
                input(value)
            }
        }
    }

    val animatedBg by animateColorAsState(bg, label = "background")
    val animatedSurface by animateColorAsState(surface, label = "surface")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (darkMode) Color(0xFF172440) else Color(0xFFE3E8FA),
                        animatedBg,
                        animatedBg
                    )
                )
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "PUR NAMA",
                    color = Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
                Text(
                    "Calculator 2.0",
                    color = foreground,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderButton(if (darkMode) "☀" else "☾", animatedSurface, foreground) {
                    darkMode = !darkMode
                }
                HeaderButton("◷", animatedSurface, foreground) {
                    showHistory = !showHistory
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModeButton(
                "Standard",
                !scientific,
                foreground,
                animatedSurface
            ) { scientific = false }

            ModeButton(
                "Scientific",
                scientific,
                foreground,
                animatedSurface
            ) { scientific = true }
        }

        if (showHistory) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(containerColor = animatedSurface),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Riwayat", color = foreground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Hapus",
                            color = Accent,
                            modifier = Modifier.clickable { history = emptyList() }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    if (history.isEmpty()) {
                        Text("Belum ada perhitungan", color = muted)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(history) { item ->
                                Text(item, color = foreground, fontSize = 15.sp)
                                HorizontalDivider(color = muted.copy(alpha = 0.2f))
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    expression,
                    color = muted,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    display,
                    color = foreground,
                    fontSize = if (display.length > 10) 38.sp else 52.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    overflow = TextOverflow.Clip
                )
            }

            if (scientific) {
                scientificRows.forEach { row ->
                    CalculatorRow(row, animatedSurface, foreground, darkMode, ::buttonAction)
                }
            }

            basicRows.forEach { row ->
                CalculatorRow(row, animatedSurface, foreground, darkMode, ::buttonAction)
            }
        }

        Text(
            "Made with care • Purnama",
            modifier = Modifier.fillMaxWidth(),
            color = muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HeaderButton(
    label: String,
    surface: Color,
    foreground: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(surface, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = foreground, fontSize = 20.sp)
    }
}

@Composable
private fun ModeButton(
    label: String,
    selected: Boolean,
    foreground: Color,
    surface: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(42.dp)
            .background(
                if (selected) Accent.copy(alpha = 0.9f) else surface,
                RoundedCornerShape(14.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF101426) else foreground,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun CalculatorRow(
    values: List<String>,
    surface: Color,
    foreground: Color,
    darkMode: Boolean,
    onClick: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        values.forEach { value ->
            val isEqual = value == "="
            val isOperator = value in listOf("÷", "×", "−", "+", "^")
            val isSpecial = value in listOf("AC", "⌫", "%", "+/−")

            val color = when {
                isEqual -> Accent
                isOperator -> if (darkMode) Color(0xFF34466B) else Color(0xFFDDE2F7)
                isSpecial -> if (darkMode) Color(0xFF26344C) else Color(0xFFE4E8F4)
                else -> surface
            }

            var pressed by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                if (pressed) 0.94f else 1f,
                label = "buttonScale"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .scale(scale)
                    .background(color, RoundedCornerShape(18.dp))
                    .clickable {
                        pressed = true
                        onClick(value)
                        pressed = false
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    value,
                    color = if (isEqual) Color(0xFF101426) else foreground,
                    fontSize = if (value.length > 3) 13.sp else 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
