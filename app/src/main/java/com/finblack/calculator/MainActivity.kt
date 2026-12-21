package com.finblack.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val Obsidian = Color(0xFF050507)
private val SurfaceDark = Color(0xFF0E1015)
private val BorderDark = Color(0xFF222633)
private val Emerald = Color(0xFF10B981)
private val Indigo = Color(0xFF6366F1)
private val Amber = Color(0xFFF59E0B)
private val Rose = Color(0xFFF43F5E)

private fun fmtMoney(value: Double, currency: String): String {
    val symbols = DecimalFormatSymbols(Locale("ru", "RU")).apply { groupingSeparator = ' ' }
    val df = DecimalFormat("#,##0", symbols)
    val n = df.format(value)
    return if (currency == "USD") "$$n" else "$n сум"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Obsidian,
                    surface = SurfaceDark,
                    primary = Emerald,
                    secondary = Indigo,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                FinBlackApp()
            }
        }
    }
}

@Composable
fun FinBlackApp() {
    var tab by remember { mutableIntStateOf(0) }
    var currency by remember { mutableStateOf("UZS") }

    Scaffold(
        containerColor = Obsidian,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Obsidian)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("FinBlack", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Депозиты и кредиты", color = Color(0xFF9CA3AF), fontSize = 12.sp)
                }
                TextButton(
                    onClick = { currency = if (currency == "UZS") "USD" else "UZS" },
                    colors = ButtonDefaults.textButtonColors(contentColor = Emerald)
                ) {
                    Text(currency, fontWeight = FontWeight.Bold)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF07080B)) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Savings, contentDescription = "Депозит") },
                    label = { Text("Депозит") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Emerald,
                        selectedTextColor = Emerald,
                        indicatorColor = Emerald.copy(alpha = 0.16f)
                    )
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.AccountBalance, contentDescription = "Кредит") },
                    label = { Text("Кредит") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Indigo,
                        selectedTextColor = Indigo,
                        indicatorColor = Indigo.copy(alpha = 0.16f)
                    )
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (tab == 0) DepositScreen(currency) else LoanScreen(currency)
        }
    }
}

@Composable
fun DarkInput(label: String, value: String, accent: Color = Emerald, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF07080B),
            unfocusedContainerColor = Color(0xFF07080B),
            focusedBorderColor = accent,
            unfocusedBorderColor = BorderDark,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}

@Composable
fun DepositScreen(currency: String) {
    var amount by remember { mutableStateOf("50000000") }
    var rate by remember { mutableStateOf("22") }
    var months by remember { mutableStateOf("24") }
    var topUp by remember { mutableStateOf("2000000") }
    var tax by remember { mutableStateOf("0") }
    var cap by remember { mutableStateOf(Capitalization.MONTHLY) }

    val mCount = (months.toIntOrNull() ?: 1).coerceIn(1, 360)
    val principalVal = amount.toDoubleOrNull() ?: 0.0
    val rateVal = rate.toDoubleOrNull() ?: 0.0
    val taxVal = (tax.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 99.0)

    val result = FinanceMath.calculateDeposit(
        principal = principalVal,
        annualRatePercent = rateVal,
        months = mCount,
        monthlyTopUp = topUp.toDoubleOrNull() ?: 0.0,
        cap = cap,
        taxPercent = taxVal
    )
    val avgMonthly = result.profit / mCount
    val firstMonth = principalVal * (rateVal / 100.0 / 12.0) * (1.0 - taxVal / 100.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0D1713), RoundedCornerShape(18.dp))
                .border(1.dp, Emerald.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text("ИТОГОВАЯ СУММА", color = Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(fmtMoney(result.finalTotal, currency), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Вложено всего", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                    Text(fmtMoney(result.invested, currency), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Column {
                    Text("Общий доход", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                    Text("+" + fmtMoney(result.profit, currency), color = Emerald, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF080F0C), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF1A2E25), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Доход в месяц (ср.)", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                    Text("+" + fmtMoney(avgMonthly, currency), color = Emerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Column {
                    Text("Эффект. ставка", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                    Text(String.format(Locale.US, "%.2f%%", result.effectiveRate), color = Amber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "За 1-й месяц: +" + fmtMoney(firstMonth, currency),
                color = Color(0xFF9CA3AF),
                fontSize = 11.sp
            )
        }

        DarkInput("Начальная сумма", amount) { amount = it }
        DarkInput("Ставка (% годовых)", rate) { rate = it }
        DarkInput("Срок (месяцев)", months) { months = it }
        DarkInput("Пополнение в месяц", topUp) { topUp = it }
        DarkInput("Налог (%)", tax) { tax = it }

        Text(
            "Варианты капитализации",
            color = Color(0xFFD1D5DB),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Capitalization.MONTHLY, Capitalization.QUARTERLY).forEach { mode ->
                    FilterChip(
                        selected = cap == mode,
                        onClick = { cap = mode },
                        modifier = Modifier.weight(1f),
                        label = { Text(mode.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald.copy(alpha = 0.2f),
                            selectedLabelColor = Emerald,
                            containerColor = Color(0xFF0E1015),
                            labelColor = Color(0xFFD1D5DB)
                        )
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Capitalization.YEARLY, Capitalization.NONE).forEach { mode ->
                    FilterChip(
                        selected = cap == mode,
                        onClick = { cap = mode },
                        modifier = Modifier.weight(1f),
                        label = { Text(mode.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald.copy(alpha = 0.2f),
                            selectedLabelColor = Emerald,
                            containerColor = Color(0xFF0E1015),
                            labelColor = Color(0xFFD1D5DB)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun LoanScreen(currency: String) {
    var price by remember { mutableStateOf("150000000") }
    var down by remember { mutableStateOf("30000000") }
    var rate by remember { mutableStateOf("24") }
    var months by remember { mutableStateOf("36") }
    var extra by remember { mutableStateOf("0") }
    var loanType by remember { mutableStateOf(LoanType.ANNUITY) }

    val result = FinanceMath.calculateLoan(
        price = price.toDoubleOrNull() ?: 0.0,
        downPayment = down.toDoubleOrNull() ?: 0.0,
        annualRatePercent = rate.toDoubleOrNull() ?: 0.0,
        months = months.toIntOrNull() ?: 1,
        type = loanType,
        extraMonthly = extra.toDoubleOrNull() ?: 0.0
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101223), RoundedCornerShape(18.dp))
                .border(1.dp, Indigo.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text(
                if (loanType == LoanType.ANNUITY) "ЕЖЕМЕСЯЧНЫЙ ПЛАТЁЖ" else "ПЕРВЫЙ ПЛАТЁЖ",
                color = Indigo,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(fmtMoney(result.firstPayment, currency), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            if (loanType == LoanType.DIFF) {
                Text("Последний платёж: " + fmtMoney(result.lastPayment, currency), color = Color(0xFF9CA3AF), fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Переплата", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                    Text(fmtMoney(result.totalInterest, currency), color = Rose, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Column {
                    Text("Общая выплата", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                    Text(fmtMoney(result.totalPayment, currency), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            if (result.savedInterest > 10.0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Экономия: ${fmtMoney(result.savedInterest, currency)} (${result.savedMonths} мес.)",
                    color = Emerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        DarkInput("Сумма кредита / стоимость", price, Indigo) { price = it }
        DarkInput("Первоначальный взнос", down, Indigo) { down = it }
        DarkInput("Ставка (% годовых)", rate, Indigo) { rate = it }
        DarkInput("Срок (месяцев)", months, Indigo) { months = it }
        DarkInput("Досрочное погашение в мес.", extra, Indigo) { extra = it }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LoanType.entries.forEach { t ->
                FilterChip(
                    selected = loanType == t,
                    onClick = { loanType = t },
                    modifier = Modifier.weight(1f),
                    label = { Text(t.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Indigo.copy(alpha = 0.2f),
                        selectedLabelColor = Indigo,
                        containerColor = Color(0xFF0E1015),
                        labelColor = Color(0xFFD1D5DB)
                    )
                )
            }
        }
    }
}
