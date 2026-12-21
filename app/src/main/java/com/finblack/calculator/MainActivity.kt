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
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Obsidian = Color(0xFF050507)
private val SurfaceDark = Color(0xFF0E1015)
private val BorderDark = Color(0xFF222633)
private val Emerald = Color(0xFF10B981)
private val Indigo = Color(0xFF6366F1)
private val Rose = Color(0xFFF43F5E)
private val Amber = Color(0xFFF59E0B)

private fun fmt(v: Double, dec: Int = 0): String {
    val sym = DecimalFormatSymbols(Locale("ru", "RU")).apply { groupingSeparator = ' ' }
    val pattern = if (dec > 0) "#,##0." + "0".repeat(dec) else "#,##0"
    return DecimalFormat(pattern, sym).format(v)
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
                FinBlackFxApp()
            }
        }
    }
}

@Composable
fun FinBlackFxApp() {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var banks by remember { mutableStateOf(FxRepository.defaultBanks) }
    var cbuUsd by remember { mutableDoubleStateOf(12118.67) }
    var cbuEur by remember { mutableDoubleStateOf(12982.73) }
    var statusMsg by remember { mutableStateOf("Данные на 21.12.2026") }

    var uzsBalance by remember { mutableDoubleStateOf(50_000_000.0) }
    var usdBalance by remember { mutableDoubleStateOf(1_000.0) }
    var eurBalance by remember { mutableDoubleStateOf(500.0) }
    var trades by remember { mutableStateOf(listOf<FxTrade>()) }

    Scaffold(
        containerColor = Obsidian,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Obsidian)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("FinBlack FX", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(statusMsg, color = Color(0xFF9CA3AF), fontSize = 11.sp)
                }
                IconButton(
                    onClick = {
                        statusMsg = "Обновление ЦБ..."
                        scope.launch {
                            val res = withContext(Dispatchers.IO) { FxRepository.fetchCbuRates() }
                            if (res != null) {
                                cbuUsd = res.first
                                cbuEur = res.second
                                statusMsg = "ЦБ РУз обновлён"
                            } else {
                                statusMsg = "Офлайн (21.12.2026)"
                            }
                        }
                    }
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Обновить", tint = Emerald)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF07080B)) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.AccountBalance, contentDescription = "Банки") },
                    label = { Text("Банки") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Emerald, selectedTextColor = Emerald,
                        indicatorColor = Emerald.copy(alpha = 0.16f)
                    )
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.CompareArrows, contentDescription = "Связки") },
                    label = { Text("Связки") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Emerald, selectedTextColor = Emerald,
                        indicatorColor = Emerald.copy(alpha = 0.16f)
                    )
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.SwapHoriz, contentDescription = "Сделка") },
                    label = { Text("Сделка") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Indigo, selectedTextColor = Indigo,
                        indicatorColor = Indigo.copy(alpha = 0.16f)
                    )
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // CBU Ticker
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TickerCard("ЦБ USD", fmt(cbuUsd, 2), Modifier.weight(1f))
                TickerCard("ЦБ EUR", fmt(cbuEur, 2), Modifier.weight(1f))
            }

            when (tab) {
                0 -> BanksTab(banks)
                1 -> RoutesTab(banks)
                2 -> TradeTab(
                    banks = banks,
                    uzs = uzsBalance,
                    usd = usdBalance,
                    eur = eurBalance,
                    trades = trades,
                    onTrade = { isBuy, curr, amt, bank ->
                        val rate = if (isBuy) {
                            if (curr == "USD") bank.usdSell else bank.eurSell
                        } else {
                            if (curr == "USD") bank.usdBuy else bank.eurBuy
                        }
                        val total = amt * rate
                        val ok = if (isBuy) uzsBalance >= total else {
                            if (curr == "USD") usdBalance >= amt else eurBalance >= amt
                        }
                        if (ok) {
                            if (isBuy) {
                                uzsBalance -= total
                                if (curr == "USD") usdBalance += amt else eurBalance += amt
                            } else {
                                if (curr == "USD") usdBalance -= amt else eurBalance -= amt
                                uzsBalance += total
                            }
                            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                            trades = listOf(FxTrade(isBuy, curr, amt, rate, total, bank.name, time)) + trades.take(30)
                        }
                    },
                    onReset = {
                        uzsBalance = 50_000_000.0
                        usdBalance = 1_000.0
                        eurBalance = 500.0
                        trades = emptyList()
                    }
                )
            }
        }
    }
}

@Composable
fun TickerCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(SurfaceDark, RoundedCornerShape(14.dp))
            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, color = Color(0xFF9CA3AF), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text("$value сум", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun BanksTab(banks: List<BankRate>) {
    val bestUsdBuy = banks.maxByOrNull { it.usdBuy }
    val bestUsdSell = banks.minByOrNull { it.usdSell }
    val bestEurBuy = banks.maxByOrNull { it.eurBuy }
    val bestEurSell = banks.minByOrNull { it.eurSell }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (bestUsdSell != null && bestUsdBuy != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BestBox("Купить USD", fmt(bestUsdSell.usdSell), bestUsdSell.name, Indigo, Modifier.weight(1f))
                BestBox("Продать USD", fmt(bestUsdBuy.usdBuy), bestUsdBuy.name, Emerald, Modifier.weight(1f))
            }
        }
        if (bestEurSell != null && bestEurBuy != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BestBox("Купить EUR", fmt(bestEurSell.eurSell), bestEurSell.name, Indigo, Modifier.weight(1f))
                BestBox("Продать EUR", fmt(bestEurBuy.eurBuy), bestEurBuy.name, Emerald, Modifier.weight(1f))
            }
        }
        Text("Курсы банков", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
        banks.forEach { b ->
            Column(
                Modifier.fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(14.dp))
                    .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(b.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("USD: ${fmt(b.usdBuy)} / ${fmt(b.usdSell)}", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("EUR: ${fmt(b.eurBuy)} / ${fmt(b.eurSell)}", color = Indigo, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun BestBox(title: String, price: String, bank: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .background(color.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(title, color = Color(0xFFD1D5DB), fontSize = 10.sp)
        Text("$price сум", color = color, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(bank, color = Color(0xFF9CA3AF), fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
fun RoutesTab(banks: List<BankRate>) {
    var startAmt by remember { mutableStateOf("1000") }
    var startCurr by remember { mutableStateOf("USD") }
    var eurUsd by remember { mutableStateOf("1.0700") }
    var fee by remember { mutableStateOf("0") }

    val routes = FxRepository.buildRoutes(
        banks = banks,
        startAmount = startAmt.toDoubleOrNull() ?: 1000.0,
        startCurrency = startCurr,
        eurToUsd = eurUsd.toDoubleOrNull() ?: 1.07,
        feePercent = fee.toDoubleOrNull() ?: 0.0
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("USD", "EUR", "UZS").forEach { c ->
                FilterChip(
                    selected = startCurr == c,
                    onClick = { startCurr = c },
                    modifier = Modifier.weight(1f),
                    label = { Text(c, fontSize = 12.sp) }
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DarkField("Сумма", startAmt, Modifier.weight(1f)) { startAmt = it }
            DarkField("EUR/USD", eurUsd, Modifier.weight(1f)) { eurUsd = it }
            DarkField("Ком. %", fee, Modifier.weight(0.8f)) { fee = it }
        }
        routes.forEachIndexed { idx, r ->
            val profit = r.diffAmount >= 0
            val col = if (profit) Emerald else Rose
            Column(
                Modifier.fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(16.dp))
                    .border(1.dp, if (idx == 0) col.copy(alpha = 0.6f) else BorderDark, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(r.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "${if (profit) "+" else ""}${String.format(Locale.US, "%.2f", r.diffPercent)}%",
                        color = col, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                r.steps.forEach { s -> Text("• $s", color = Color(0xFF9CA3AF), fontSize = 11.sp) }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Итого: ${fmt(r.resultAmount, if (r.unit == "UZS") 0 else 2)} ${r.unit}",
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun TradeTab(
    banks: List<BankRate>,
    uzs: Double,
    usd: Double,
    eur: Double,
    trades: List<FxTrade>,
    onTrade: (Boolean, String, Double, BankRate) -> Unit,
    onReset: () -> Unit
) {
    var isBuy by remember { mutableStateOf(true) }
    var curr by remember { mutableStateOf("USD") }
    var bankIdx by remember { mutableIntStateOf(0) }
    var amtText by remember { mutableStateOf("100") }

    val bank = banks[bankIdx.coerceIn(0, banks.lastIndex)]
    val rate = if (isBuy) (if (curr == "USD") bank.usdSell else bank.eurSell) else (if (curr == "USD") bank.usdBuy else bank.eurBuy)
    val amt = amtText.toDoubleOrNull() ?: 0.0

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Демо-счёт: сделки выполняются на виртуальном балансе",
            color = Amber, fontSize = 11.sp
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TickerCard("UZS", fmt(uzs), Modifier.weight(1.3f))
            TickerCard("USD", fmt(usd, 0), Modifier.weight(1f))
            TickerCard("EUR", fmt(eur, 0), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = isBuy, onClick = { isBuy = true }, modifier = Modifier.weight(1f), label = { Text("Купить") })
            FilterChip(selected = !isBuy, onClick = { isBuy = false }, modifier = Modifier.weight(1f), label = { Text("Продать") })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = curr == "USD", onClick = { curr = "USD" }, modifier = Modifier.weight(1f), label = { Text("USD ($)") })
            FilterChip(selected = curr == "EUR", onClick = { curr = "EUR" }, modifier = Modifier.weight(1f), label = { Text("EUR (€)") })
        }
        TextButton(onClick = { bankIdx = (bankIdx + 1) % banks.size }) {
            Text("Банк: ${bank.name}  (нажми для смены)", color = Emerald, fontWeight = FontWeight.Bold)
        }
        DarkField("Сумма ($curr)", amtText, Modifier.fillMaxWidth()) { amtText = it }
        Text("Курс: ${fmt(rate)} сум  ·  Итого: ${fmt(amt * rate)} сум", color = Color(0xFFD1D5DB), fontSize = 12.sp)
        Button(
            onClick = { if (amt > 0) onTrade(isBuy, curr, amt, bank) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = if (isBuy) Emerald else Indigo)
        ) {
            Text(if (isBuy) "Купить $curr" else "Продать $curr", color = if (isBuy) Color.Black else Color.White, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onReset, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Сбросить демо-баланс", color = Color(0xFF9CA3AF), fontSize = 11.sp)
        }
        trades.forEach { t ->
            Row(
                Modifier.fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(12.dp))
                    .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("${if (t.isBuy) "Покупка" else "Продажа"} ${t.currency} · ${t.bankName}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${t.time} · курс ${fmt(t.rate)}", color = Color(0xFF9CA3AF), fontSize = 10.sp)
                }
                Text("${if (t.isBuy) "+" else "−"}${fmt(t.amount, 2)} ${t.currency}", color = if (t.isBuy) Emerald else Indigo, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DarkField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF07080B),
            unfocusedContainerColor = Color(0xFF07080B),
            focusedBorderColor = Emerald,
            unfocusedBorderColor = BorderDark,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}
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
