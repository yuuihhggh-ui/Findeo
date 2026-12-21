package com.finblack.calculator

import kotlin.math.max
import kotlin.math.pow

enum class Capitalization(val label: String) {
    MONTHLY("Ежемесячно"),
    QUARTERLY("Ежеквартально"),
    YEARLY("Ежегодно"),
    NONE("В конце срока")
}

enum class LoanType(val label: String) {
    ANNUITY("Аннуитетный"),
    DIFF("Дифференцированный")
}

data class DepositResult(
    val finalTotal: Double,
    val invested: Double,
    val profit: Double,
    val effectiveRate: Double
)

data class LoanResult(
    val firstPayment: Double,
    val lastPayment: Double,
    val totalInterest: Double,
    val totalPayment: Double,
    val actualMonths: Int,
    val savedInterest: Double,
    val savedMonths: Int
)

object FinanceMath {
    fun calculateDeposit(
        principal: Double,
        annualRatePercent: Double,
        months: Int,
        monthlyTopUp: Double,
        cap: Capitalization,
        taxPercent: Double
    ): DepositResult {
        val r = (annualRatePercent.coerceAtLeast(0.0)) / 100.0
        val tax = (taxPercent.coerceIn(0.0, 99.0)) / 100.0
        val mTotal = months.coerceIn(1, 360)

        var balance = principal.coerceAtLeast(0.0)
        var invested = balance
        var unpaid = 0.0
        var totalProfit = 0.0

        for (m in 1..mTotal) {
            val add = if (m == 1) 0.0 else monthlyTopUp.coerceAtLeast(0.0)
            balance += add
            invested += add
            val netInt = balance * (r / 12.0) * (1.0 - tax)
            when (cap) {
                Capitalization.MONTHLY -> balance += netInt
                Capitalization.QUARTERLY -> {
                    unpaid += netInt
                    if (m % 3 == 0 || m == mTotal) { balance += unpaid; unpaid = 0.0 }
                }
                Capitalization.YEARLY -> {
                    unpaid += netInt
                    if (m % 12 == 0 || m == mTotal) { balance += unpaid; unpaid = 0.0 }
                }
                Capitalization.NONE -> unpaid += netInt
            }
            totalProfit += netInt
        }

        val freq = when (cap) {
            Capitalization.MONTHLY -> 12.0
            Capitalization.QUARTERLY -> 4.0
            Capitalization.YEARLY -> 1.0
            Capitalization.NONE -> 0.0
        }
        val eff = if (freq > 0.0) {
            ((1.0 + (r * (1.0 - tax)) / freq).pow(freq) - 1.0) * 100.0
        } else {
            r * (1.0 - tax) * 100.0
        }

        return DepositResult(invested + totalProfit, invested, totalProfit, eff)
    }

    private fun simulateLoan(
        principal: Double,
        annualRatePercent: Double,
        months: Int,
        type: LoanType,
        extraMonthly: Double
    ): Triple<List<Double>, Double, Double> {
        val p = principal.coerceAtLeast(0.0)
        val mTotal = months.coerceIn(1, 360)
        if (p <= 0.0) return Triple(emptyList(), 0.0, 0.0)

        val r = (annualRatePercent.coerceAtLeast(0.0)) / 100.0 / 12.0
        val annuity = if (r > 0.0) {
            p * (r * (1.0 + r).pow(mTotal)) / ((1.0 + r).pow(mTotal) - 1.0)
        } else p / mTotal
        val diffPart = p / mTotal

        var balance = p
        var totalInterest = 0.0
        var totalPayment = 0.0
        val payments = mutableListOf<Double>()

        for (m in 1..mTotal) {
            if (balance <= 0.5) break
            val interest = balance * r
            val basePay = if (type == LoanType.ANNUITY) annuity else diffPart + interest
            var paidPrincipal = basePay - interest + extraMonthly.coerceAtLeast(0.0)
            if (paidPrincipal > balance) paidPrincipal = balance
            val payment = paidPrincipal + interest
            balance = max(0.0, balance - paidPrincipal)
            totalInterest += interest
            totalPayment += payment
            payments.add(payment)
        }
        return Triple(payments, totalInterest, totalPayment)
    }

    fun calculateLoan(
        price: Double,
        downPayment: Double,
        annualRatePercent: Double,
        months: Int,
        type: LoanType,
        extraMonthly: Double
    ): LoanResult {
        val principal = max(0.0, price - downPayment.coerceAtLeast(0.0))
        val (basePay, baseInt, _) = simulateLoan(principal, annualRatePercent, months, type, 0.0)
        val (pay, totalInt, totalPay) = simulateLoan(principal, annualRatePercent, months, type, extraMonthly)
        return LoanResult(
            firstPayment = pay.firstOrNull() ?: 0.0,
            lastPayment = pay.lastOrNull() ?: 0.0,
            totalInterest = totalInt,
            totalPayment = totalPay,
            actualMonths = pay.size,
            savedInterest = max(0.0, baseInt - totalInt),
            savedMonths = max(0, basePay.size - pay.size)
        )
    }
}
