
package com.purnama.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PurnamaCalculator()
        }
    }
}

private val Background = Color(0xFF080D19)
private val SurfaceDark = Color(0xFF151E30)
private val Accent = Color(0xFF8B9DFF)
private val TextWhite = Color(0xFFF4F6FF)

@Composable
fun PurnamaCalculator() {
    var display by remember { mutableStateOf("0") }
    var stored by remember { mutableStateOf<Double?>(null) }
    var operation by remember { mutableStateOf<String?>(null) }
    var newNumber by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf("") }

    fun input(value: String) {
        display = when {
            newNumber -> value
            display == "0" -> value
            else -> display + value
        }
        newNumber = false
    }

    fun calculate() {
        val first = stored ?: return
        val second = display.toDoubleOrNull() ?: return

        val result = when (operation) {
            "+" -> first + second
            "−" -> first - second
            "×" -> first * second
            "÷" -> if (second != 0.0) first / second else null
            else -> second
        }

        history = "$first ${operation ?: ""} $second ="
        display = result?.let {
            DecimalFormat("0.##########").format(it)
        } ?: "Error"

        stored = null
        operation = null
        newNumber = true
    }

    fun chooseOperation(op: String) {
        stored = display.toDoubleOrNull()
        operation = op
        newNumber = true
    }

    fun clear() {
        display = "0"
        stored = null
        operation = null
        newNumber = false
        history = ""
    }

    fun buttonAction(value: String) {
        when (value) {
            "AC" -> clear()
            "⌫" -> {
                display = if (display.length > 1)
                    display.dropLast(1) else "0"
            }
            "+", "−", "×", "÷" -> chooseOperation(value)
            "=" -> calculate()
            "%" -> {
                display = ((display.toDoubleOrNull() ?: 0.0) / 100).toString()
                newNumber = true
            }
            "+/−" -> {
                display = (-(display.toDoubleOrNull() ?: 0.0)).toString()
            }
            "." -> {
                if (!display.contains(".")) display += "."
            }
            else -> input(value)
        }
    }

    val rows = listOf(
        listOf("AC", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("+/−", "0", ".", "=")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF101A32),
                        Background,
                        Color(0xFF080D19)
                    )
                )
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                "KALKULATOR",
                color = Accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )

            Text(
                "Purnama",
                color = TextWhite,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                history,
                color = Color.Gray,
                fontSize = 17.sp
            )

            Spacer(Modifier.height(12.dp))

            Text(
                display,
                color = TextWhite,
                fontSize = 52.sp,
                fontWeight = FontWeight.Light,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { value ->
                        val isOperator = value in listOf(
                            "÷", "×", "−", "+", "="
                        )
                        val isSpecial = value in listOf(
                            "AC", "⌫", "%", "+/−"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(
                                    color = when {
                                        value == "=" -> Accent
                                        isOperator -> Color(0xFF29395A)
                                        isSpecial -> Color(0xFF202B40)
                                        else -> SurfaceDark
                                    },
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .clickable {
                                    buttonAction(value)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                value,
                                color = if (value == "=")
                                    Background else TextWhite,
                                fontSize = if (value.length > 2) 19.sp else 25.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Text(
            "Made with care • Purnama",
            modifier = Modifier.fillMaxWidth(),
            color = Color.Gray,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}
