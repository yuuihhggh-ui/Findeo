package com.finblack.calculator

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class BankRate(
    val id: String,
    val name: String,
    val usdBuy: Double,
    val usdSell: Double,
    val eurBuy: Double,
    val eurSell: Double
)

data class ArbitrageRoute(
    val title: String,
    val steps: List<String>,
    val resultAmount: Double,
    val unit: String,
    val diffAmount: Double,
    val diffPercent: Double
)

data class FxTrade(
    val isBuy: Boolean,
    val currency: String,
    val amount: Double,
    val rate: Double,
    val uzsTotal: Double,
    val bankName: String,
    val time: String
)

object FxRepository {
    val defaultBanks = listOf(
        BankRate("trust", "Трастбанк", 12060.0, 12170.0, 12600.0, 13100.0),
        BankRate("ipak", "Ipak Yuli Bank", 12055.0, 12155.0, 12410.0, 13020.0),
        BankRate("nbu", "НБУ (Узнацбанк)", 12040.0, 12179.0, 12820.0, 13050.0),
        BankRate("turon", "Туронбанк", 12060.0, 12140.0, 12000.0, 13000.0),
        BankRate("aab", "Asia Alliance", 12050.0, 12110.0, 12550.0, 13030.0),
        BankRate("aloqa", "Алокабанк", 12045.0, 12150.0, 12500.0, 13040.0),
        BankRate("agro", "Агробанк", 12050.0, 12160.0, 12520.0, 13060.0)
    )

    fun fetchCbuRates(): Pair<Double, Double>? {
        return try {
            val conn = URL("https://cbu.uz/ru/arkhiv-kursov-valyut/json/").openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 5000
            conn.requestMethod = "GET"
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val arr = JSONArray(body)
            var usd = 0.0
            var eur = 0.0
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                when (obj.optString("Ccy")) {
                    "USD" -> usd = obj.optString("Rate").toDoubleOrNull() ?: 0.0
                    "EUR" -> eur = obj.optString("Rate").toDoubleOrNull() ?: 0.0
                }
            }
            if (usd > 0.0 && eur > 0.0) Pair(usd, eur) else null
        } catch (_: Exception) {
            null
        }
    }

    fun buildRoutes(
        banks: List<BankRate>,
        startAmount: Double,
        startCurrency: String,
        eurToUsd: Double,
        feePercent: Double
    ): List<ArbitrageRoute> {
        if (banks.isEmpty() || startAmount <= 0.0 || eurToUsd <= 0.0) return emptyList()
        val bestUsdBuy = banks.maxByOrNull { it.usdBuy }!!
        val bestUsdSell = banks.minByOrNull { it.usdSell }!!
        val bestEurBuy = banks.maxByOrNull { it.eurBuy }!!
        val bestEurSell = banks.minByOrNull { it.eurSell }!!
        val m = (1.0 - (feePercent.coerceIn(0.0, 10.0) / 100.0))

        val list = mutableListOf<ArbitrageRoute>()
        when (startCurrency) {
            "USD" -> {
                val uzs = startAmount * bestUsdBuy.usdBuy * m
                val back1 = (uzs / bestUsdSell.usdSell) * m
                list.add(
                    ArbitrageRoute(
                        "USD → UZS → USD",
                        listOf(
                            "Продать в ${bestUsdBuy.name} (${bestUsdBuy.usdBuy.toInt()})",
                            "Купить в ${bestUsdSell.name} (${bestUsdSell.usdSell.toInt()})"
                        ),
                        back1, "USD", back1 - startAmount, ((back1 - startAmount) / startAmount) * 100.0
                    )
                )
                val eur = (uzs / bestEurSell.eurSell) * m
                val back2 = eur * eurToUsd * m
                list.add(
                    ArbitrageRoute(
                        "USD → UZS → EUR → USD",
                        listOf(
                            "Продать USD в ${bestUsdBuy.name} (${bestUsdBuy.usdBuy.toInt()})",
                            "Купить EUR в ${bestEurSell.name} (${bestEurSell.eurSell.toInt()})",
                            "EUR → USD по $eurToUsd"
                        ),
                        back2, "USD", back2 - startAmount, ((back2 - startAmount) / startAmount) * 100.0
                    )
                )
                val eurDirect = (startAmount / eurToUsd) * m
                val uzs2 = eurDirect * bestEurBuy.eurBuy * m
                val back3 = (uzs2 / bestUsdSell.usdSell) * m
                list.add(
                    ArbitrageRoute(
                        "USD → EUR → UZS → USD",
                        listOf(
                            "USD → EUR по $eurToUsd",
                            "Продать EUR в ${bestEurBuy.name} (${bestEurBuy.eurBuy.toInt()})",
                            "Купить USD в ${bestUsdSell.name} (${bestUsdSell.usdSell.toInt()})"
                        ),
                        back3, "USD", back3 - startAmount, ((back3 - startAmount) / startAmount) * 100.0
                    )
                )
            }
            "EUR" -> {
                val uzs = startAmount * bestEurBuy.eurBuy * m
                val back1 = (uzs / bestEurSell.eurSell) * m
                list.add(
                    ArbitrageRoute(
                        "EUR → UZS → EUR",
                        listOf(
                            "Продать в ${bestEurBuy.name} (${bestEurBuy.eurBuy.toInt()})",
                            "Купить в ${bestEurSell.name} (${bestEurSell.eurSell.toInt()})"
                        ),
                        back1, "EUR", back1 - startAmount, ((back1 - startAmount) / startAmount) * 100.0
                    )
                )
                val usd = (uzs / bestUsdSell.usdSell) * m
                val back2 = (usd / eurToUsd) * m
                list.add(
                    ArbitrageRoute(
                        "EUR → UZS → USD → EUR",
                        listOf(
                            "Продать EUR в ${bestEurBuy.name} (${bestEurBuy.eurBuy.toInt()})",
                            "Купить USD в ${bestUsdSell.name} (${bestUsdSell.usdSell.toInt()})",
                            "USD → EUR по $eurToUsd"
                        ),
                        back2, "EUR", back2 - startAmount, ((back2 - startAmount) / startAmount) * 100.0
                    )
                )
            }
            else -> {
                val usd = (startAmount / bestUsdSell.usdSell) * m
                val back1 = usd * bestUsdBuy.usdBuy * m
                list.add(
                    ArbitrageRoute(
                        "UZS → USD → UZS",
                        listOf(
                            "Купить USD в ${bestUsdSell.name} (${bestUsdSell.usdSell.toInt()})",
                            "Продать USD в ${bestUsdBuy.name} (${bestUsdBuy.usdBuy.toInt()})"
                        ),
                        back1, "UZS", back1 - startAmount, ((back1 - startAmount) / startAmount) * 100.0
                    )
                )
                val eur = (usd / eurToUsd) * m
                val back2 = eur * bestEurBuy.eurBuy * m
                list.add(
                    ArbitrageRoute(
                        "UZS → USD → EUR → UZS",
                        listOf(
                            "Купить USD в ${bestUsdSell.name} (${bestUsdSell.usdSell.toInt()})",
                            "USD → EUR по $eurToUsd",
                            "Продать EUR в ${bestEurBuy.name} (${bestEurBuy.eurBuy.toInt()})"
                        ),
                        back2, "UZS", back2 - startAmount, ((back2 - startAmount) / startAmount) * 100.0
                    )
                )
                val eur2 = (startAmount / bestEurSell.eurSell) * m
                val usd2 = eur2 * eurToUsd * m
                val back3 = usd2 * bestUsdBuy.usdBuy * m
                list.add(
                    ArbitrageRoute(
                        "UZS → EUR → USD → UZS",
                        listOf(
                            "Купить EUR в ${bestEurSell.name} (${bestEurSell.eurSell.toInt()})",
                            "EUR → USD по $eurToUsd",
                            "Продать USD в ${bestUsdBuy.name} (${bestUsdBuy.usdBuy.toInt()})"
                        ),
                        back3, "UZS", back3 - startAmount, ((back3 - startAmount) / startAmount) * 100.0
                    )
                )
            }
        }
        return list.sortedByDescending { it.diffPercent }
    }
}
