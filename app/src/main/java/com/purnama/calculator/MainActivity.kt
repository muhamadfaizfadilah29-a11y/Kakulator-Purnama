package com.purnama.calculator

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PurnamaCalculatorApp()
        }
    }
}

@Composable
fun PurnamaCalculatorApp() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("purnama_calculator", Context.MODE_PRIVATE)
    }

    var darkTheme by remember {
        mutableStateOf(preferences.getBoolean("dark_theme", true))
    }

    var scientificMode by remember {
        mutableStateOf(false)
    }

    var degreeMode by remember {
        mutableStateOf(preferences.getBoolean("degree_mode", true))
    }

    var display by remember { mutableStateOf("0") }
    var expression by remember { mutableStateOf("") }

    var storedNumber by remember { mutableStateOf<Double?>(null) }
    var pendingOperator by remember { mutableStateOf<String?>(null) }
    var resetInput by remember { mutableStateOf(false) }

    var memory by remember { mutableDoubleStateOf(0.0) }
    var lastOperator by remember { mutableStateOf<String?>(null) }
    var lastOperand by remember { mutableDoubleStateOf(0.0) }

    var showHistory by remember { mutableStateOf(false) }

    val history = remember {
        mutableStateListOf<String>().apply {
            val saved = preferences.getString("history", "") ?: ""
            if (saved.isNotBlank()) {
                addAll(saved.split("|||").filter { it.isNotBlank() })
            }
        }
    }

    val clipboard = LocalClipboardManager.current

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF8B9CFF),
            secondary = Color(0xFFB9C4FF),
            background = Color(0xFF080D1B),
            surface = Color(0xFF121A2D),
            onPrimary = Color.White,
            onBackground = Color.White,
            onSurface = Color.White
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF5268D9),
            secondary = Color(0xFF7889E8),
            background = Color(0xFFF1F3FA),
            surface = Color.White,
            onPrimary = Color.White,
            onBackground = Color(0xFF17203A),
            onSurface = Color(0xFF17203A)
        )
    }

    fun savePreferences() {
        preferences.edit()
            .putBoolean("dark_theme", darkTheme)
            .putBoolean("degree_mode", degreeMode)
            .apply()
    }

    fun formatNumber(number: Double): String {
        if (number.isNaN() || number.isInfinite()) return "Error"

        if (number == 0.0) return "0"

        return DecimalFormat(
            "0.##########",
            DecimalFormatSymbols(Locale.US)
        ).format(number)
    }

    fun currentNumber(): Double {
        return display.toDoubleOrNull() ?: 0.0
    }

    fun saveHistory(item: String) {
        history.add(0, item)

        while (history.size > 100) {
            history.removeAt(history.lastIndex)
        }

        preferences.edit()
            .putString("history", history.joinToString("|||"))
            .apply()
    }

    fun input(value: String) {
        if (value == ".") {
            if (resetInput) {
                display = "0."
                resetInput = false
                return
            }

            if (!display.contains(".")) {
                display += "."
            }
            return
        }

        if (resetInput || display == "0" || display == "Error") {
            display = value
            resetInput = false
        } else if (display.length < 16) {
            display += value
        }
    }

    fun applyBinary(a: Double, b: Double, op: String): Double {
        return when (op) {
            "+" -> a + b
            "−" -> a - b
            "×" -> a * b
            "÷" -> {
                if (b == 0.0) throw ArithmeticException("Tidak bisa dibagi nol")
                a / b
            }
            "^" -> a.pow(b)
            else -> b
        }
    }

    fun calculate() {
        val left = storedNumber ?: return
        val op = pendingOperator ?: return
        val right = currentNumber()

        try {
            val result = applyBinary(left, right, op)

            if (result.isNaN() || result.isInfinite()) {
                throw ArithmeticException("Hasil tidak valid")
            }

            val resultText = formatNumber(result)
            val calculation = "${formatNumber(left)} $op ${formatNumber(right)} ="

            expression = calculation
            display = resultText

            lastOperator = op
            lastOperand = right

            saveHistory("$calculation $resultText")

            storedNumber = null
            pendingOperator = null
            resetInput = true
        } catch (e: Exception) {
            display = "Error"
            expression = e.message ?: "Perhitungan gagal"
            storedNumber = null
            pendingOperator = null
            resetInput = true
        }
    }

    fun chooseOperator(op: String) {
        if (storedNumber != null && pendingOperator != null && !resetInput) {
            calculate()
        }

        storedNumber = currentNumber()
        pendingOperator = op
        expression = "${formatNumber(storedNumber ?: 0.0)} $op"
        resetInput = true
    }

    fun repeatEquals() {
        val op = lastOperator ?: return

        try {
            val left = currentNumber()
            val result = applyBinary(left, lastOperand, op)

            val calculation =
                "${formatNumber(left)} $op ${formatNumber(lastOperand)} ="

            display = formatNumber(result)
            expression = calculation

            saveHistory("$calculation ${formatNumber(result)}")
            resetInput = true
        } catch (e: Exception) {
            display = "Error"
            expression = e.message ?: "Perhitungan gagal"
        }
    }

    fun factorial(number: Double): Double {
        if (number < 0 || number % 1.0 != 0.0 || number > 170) {
            throw ArithmeticException("Faktorial hanya untuk bilangan bulat 0–170")
        }

        var result = 1.0
        for (i in 1..number.toInt()) {
            result *= i
        }
        return result
    }

    fun unary(action: String) {
        val value = currentNumber()

        try {
            val result = when (action) {
                "sin" -> sin(
                    if (degreeMode) Math.toRadians(value) else value
                )

                "cos" -> cos(
                    if (degreeMode) Math.toRadians(value) else value
                )

                "tan" -> {
                    val angle = if (degreeMode) Math.toRadians(value) else value
                    if (abs(cos(angle)) < 1e-12) {
                        throw ArithmeticException("Hasil tangen tidak terdefinisi")
                    }
                    tan(angle)
                }

                "√" -> {
                    if (value < 0) throw ArithmeticException("Tidak bisa akar bilangan negatif")
                    sqrt(value)
                }

                "x²" -> value.pow(2)
                "x³" -> value.pow(3)

                "1/x" -> {
                    if (value == 0.0) throw ArithmeticException("Tidak bisa membagi nol")
                    1.0 / value
                }

                "log" -> {
                    if (value <= 0) throw ArithmeticException("Log harus lebih dari nol")
                    log10(value)
                }

                "ln" -> {
                    if (value <= 0) throw ArithmeticException("Ln harus lebih dari nol")
                    ln(value)
                }

                "10ˣ" -> 10.0.pow(value)
                "eˣ" -> exp(value)
                "π" -> Math.PI
                "e" -> Math.E
                "!" -> factorial(value)
                "abs" -> abs(value)

                else -> value
            }

            if (result.isNaN() || result.isInfinite()) {
                throw ArithmeticException("Hasil tidak valid")
            }

            val resultText = formatNumber(result)
            expression = "$action(${formatNumber(value)}) ="
            display = resultText

            saveHistory("$expression $resultText")
            resetInput = true
        } catch (e: Exception) {
            display = "Error"
            expression = e.message ?: "Operasi gagal"
            resetInput = true
        }
    }

    fun buttonAction(value: String) {
        when (value) {
            "AC" -> {
                display = "0"
                expression = ""
                storedNumber = null
                pendingOperator = null
                lastOperator = null
                lastOperand = 0.0
                resetInput = false
            }

            "⌫" -> {
                if (!resetInput && display.length > 1 && display != "Error") {
                    display = display.dropLast(1)
                    if (display == "-") display = "0"
                } else {
                    display = "0"
                }
            }

            "+/−" -> {
                if (display != "0" && display != "Error") {
                    display = if (display.startsWith("-")) {
                        display.drop(1)
                    } else {
                        "-$display"
                    }
                }
            }

            "%" -> {
                display = formatNumber(currentNumber() / 100.0)
                resetInput = true
            }

            "=" -> {
                if (pendingOperator != null) {
                    calculate()
                } else {
                    repeatEquals()
                }
            }

            "+", "−", "×", "÷", "^" -> chooseOperator(value)

            "sin", "cos", "tan", "√",
            "x²", "x³", "1/x",
            "log", "ln", "10ˣ", "eˣ",
            "π", "e", "!", "abs" -> unary(value)

            else -> input(value)
        }
    }

    MaterialTheme(colorScheme = colorScheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (darkTheme) {
                                listOf(
                                    Color(0xFF080D1B),
                                    Color(0xFF111A30),
                                    Color(0xFF080D1B)
                                )
                            } else {
                                listOf(
                                    Color(0xFFF1F3FA),
                                    Color(0xFFE5E9F8),
                                    Color(0xFFF1F3FA)
                                )
                            }
                        )
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {

                // HEADER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "KALKULATOR",
                            fontSize = 12.sp,
                            letterSpacing = 3.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Purnama",
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Text(
                            text = "Ultimate Edition",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeaderButton(
                            text = "☷",
                            description = "Riwayat",
                            onClick = { showHistory = true }
                        )

                        HeaderButton(
                            text = if (darkTheme) "☀" else "☾",
                            description = "Tema",
                            onClick = {
                                darkTheme = !darkTheme
                                savePreferences()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // DISPLAY
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(28.dp)
                        )
                        .background(
                            color = if (darkTheme) {
                                Color(0xFF151F36)
                            } else {
                                Color.White
                            },
                            shape = RoundedCornerShape(28.dp)
                        )
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = expression,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(15.dp))

                    Text(
                        text = display,
                        fontSize = if (display.length > 12) 34.sp else 46.sp,
                        fontWeight = FontWeight.Light,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                clipboard.setText(AnnotatedString(display))
                            }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Ketuk angka untuk menyalin hasil",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // MODE SELECTOR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeButton(
                        text = "Standar",
                        selected = !scientificMode,
                        onClick = { scientificMode = false }
                    )

                    ModeButton(
                        text = "Ilmiah",
                        selected = scientificMode,
                        onClick = { scientificMode = true }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // SCIENTIFIC KEYS
                if (scientificMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallMemoryButton("MC") {
                            memory = 0.0
                        }
                        SmallMemoryButton("MR") {
                            display = formatNumber(memory)
                            resetInput = true
                        }
                        SmallMemoryButton("M+") {
                            memory += currentNumber()
                        }
                        SmallMemoryButton("M−") {
                            memory -= currentNumber()
                        }
                        SmallMemoryButton(if (degreeMode) "DEG" else "RAD") {
                            degreeMode = !degreeMode
                            savePreferences()
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    CalculatorRow(
                        listOf("sin", "cos", "tan", "√", "x²"),
                        ::buttonAction,
                        darkTheme,
                        scientific = true
                    )

                    CalculatorRow(
                        listOf("log", "ln", "x³", "1/x", "abs"),
                        ::buttonAction,
                        darkTheme,
                        scientific = true
                    )

                    CalculatorRow(
                        listOf("10ˣ", "eˣ", "π", "e", "!"),
                        ::buttonAction,
                        darkTheme,
                        scientific = true
                    )

                    CalculatorRow(
                        listOf("(", ")", "^", "⌫", "AC"),
                        { key ->
                            when (key) {
                                "(" , ")" -> Unit
                                else -> buttonAction(key)
                            }
                        },
                        darkTheme,
                        scientific = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallMemoryButton("MC") { memory = 0.0 }
                        SmallMemoryButton("MR") {
                            display = formatNumber(memory)
                            resetInput = true
                        }
                        SmallMemoryButton("M+") { memory += currentNumber() }
                        SmallMemoryButton("M−") { memory -= currentNumber() }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // STANDARD KEYPAD
                CalculatorRow(
                    listOf("AC", "+/−", "%", "÷"),
                    ::buttonAction,
                    darkTheme
                )

                CalculatorRow(
                    listOf("7", "8", "9", "×"),
                    ::buttonAction,
                    darkTheme
                )

                CalculatorRow(
                    listOf("4", "5", "6", "−"),
                    ::buttonAction,
                    darkTheme
                )

                CalculatorRow(
                    listOf("1", "2", "3", "+"),
                    ::buttonAction,
                    darkTheme
                )

                CalculatorRow(
                    listOf("0", ".", "⌫", "="),
                    ::buttonAction,
                    darkTheme
                )

                Spacer(modifier = Modifier.height(18.dp))

                // FOOTER
                Text(
                    text = "KALKULATOR PURNAMA • 3.0",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // HISTORY DIALOG
        if (showHistory) {
            AlertDialog(
                onDismissRequest = { showHistory = false },
                title = {
                    Text(
                        text = "Riwayat Perhitungan",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    if (history.isEmpty()) {
                        Text(
                            text = "Belum ada riwayat perhitungan.",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 400.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            history.forEach { item ->
                                Text(
                                    text = item,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val result = item.substringAfterLast(" ")
                                            if (result.toDoubleOrNull() != null) {
                                                display = result
                                                expression = item.substringBeforeLast(" ")
                                                resetInput = true
                                            }
                                            showHistory = false
                                        }
                                        .padding(vertical = 12.dp),
                                    fontSize = 14.sp
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { showHistory = false }
                    ) {
                        Text("Tutup")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            history.clear()
                            preferences.edit().remove("history").apply()
                        }
                    ) {
                        Text("Hapus Riwayat")
                    }
                }
            )
        }
    }
}

// BUTTON ROW
@Composable
private fun CalculatorRow(
    buttons: List<String>,
    onClick: (String) -> Unit,
    darkTheme: Boolean,
    scientific: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        buttons.forEach { value ->
            CalcButton(
                text = value,
                onClick = { onClick(value) },
                darkTheme = darkTheme,
                scientific = scientific,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// CALCULATOR BUTTON
@Composable
private fun RowScope.CalcButton(
    text: String,
    onClick: () -> Unit,
    darkTheme: Boolean,
    scientific: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isOperator = text in listOf("+", "−", "×", "÷", "=", "^")
    val isSpecial = text in listOf("AC", "+/−", "%", "⌫")

    val backgroundColor = when {
        text == "=" -> Color(0xFF5268D9)
        isOperator -> if (darkTheme) Color(0xFF283A68) else Color(0xFFDCE3FF)
        isSpecial -> if (darkTheme) Color(0xFF26314A) else Color(0xFFE4E8F5)
        scientific -> if (darkTheme) Color(0xFF1B2942) else Color(0xFFE9EDFA)
        else -> if (darkTheme) Color(0xFF19243A) else Color.White
    }

    val contentColor = when {
        text == "=" -> Color.White
        isOperator -> if (darkTheme) Color(0xFFB8C6FF) else Color(0xFF4058C7)
        isSpecial -> if (darkTheme) Color(0xFFB9C6E8) else Color(0xFF405078)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Button(
        onClick = onClick,
        modifier = modifier
            .height(if (scientific) 48.dp else 62.dp),
        shape = RoundedCornerShape(19.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(2.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (darkTheme) 2.dp else 1.dp,
            pressedElevation = 0.dp
        )
    ) {
        Text(
            text = text,
            fontSize = when {
                scientific -> 13.sp
                text.length > 3 -> 14.sp
                else -> 21.sp
            },
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

// MODE BUTTON
@Composable
private fun RowScope.ModeButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .height(44.dp),
        shape = RoundedCornerShape(15.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            contentColor = if (selected) {
                Color.White
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (selected) 3.dp else 0.dp
        )
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// MEMORY BUTTON
@Composable
private fun RowScope.SmallMemoryButton(
    text: String,
    onClick: () -> Unit
) {
    Text(
        text = text,
        modifier = Modifier
            .weight(1f)
            .clickable { onClick() }
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(vertical = 11.dp),
        textAlign = TextAlign.Center,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

// HEADER BUTTON
@Composable
private fun HeaderButton(
    text: String,
    description: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .size(44.dp)
                .clickable { onClick() },
            shape = RoundedCornerShape(15.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = description,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
        )
    }
}
