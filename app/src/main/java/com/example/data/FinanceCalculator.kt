package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object FinanceCalculator {

    val expenseCategoryPresets = listOf(
        "Insumos (Harina / Queso)",
        "Delivery / Combustible",
        "Servicios (Gas / Luz)",
        "Cajas / QR / Marketing",
        "Personal / Ayuda",
        "Otro gasto"
    )

    val incomeCategoryPresets = listOf(
        "Eventos / Catering",
        "Bebidas / Extras",
        "Aporte / Caja",
        "Otro ingreso"
    )

    private val paidOrderStatuses = setOf(
        OrderStatus.PAYMENT_CONFIRMED.rawValue,
        OrderStatus.PREPARING.rawValue,
        OrderStatus.READY_FOR_PICKUP.rawValue,
        OrderStatus.OUT_FOR_DELIVERY.rawValue,
        OrderStatus.COMPLETED.rawValue
    )

    private val expenseCategoryTones = listOf(
        FinanceSliceTone.EXPENSE_RED,
        FinanceSliceTone.GOLD,
        FinanceSliceTone.BLUE,
        FinanceSliceTone.PURPLE,
        FinanceSliceTone.TEAL,
        FinanceSliceTone.ORANGE
    )

    fun periodStartMillis(
        periodFilter: FinancePeriodFilter,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getTimeZone("America/Asuncion")
    ): Long {
        if (periodFilter == FinancePeriodFilter.ALL) return Long.MIN_VALUE
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (periodFilter) {
            FinancePeriodFilter.TODAY -> Unit
            FinancePeriodFilter.WEEK -> cal.add(Calendar.DAY_OF_YEAR, -6)
            FinancePeriodFilter.MONTH -> cal.set(Calendar.DAY_OF_MONTH, 1)
            FinancePeriodFilter.ALL -> Unit
        }
        return cal.timeInMillis
    }

    fun computeSummary(
        orders: List<OrderModel>,
        financeEntries: List<FinanceEntryModel>,
        periodFilter: FinancePeriodFilter,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getTimeZone("America/Asuncion")
    ): FinanceBreakdownSummary {
        val startMillis = periodStartMillis(periodFilter, nowMillis, timeZone)

        var confirmedCount = 0
        var autoOrderRevenue = 0L
        var pendingRevenue = 0L

        for (order in orders) {
            val orderTs = (order.paymentConfirmedAt ?: order.createdAt)?.toDate()?.time ?: 0L
            if (orderTs < startMillis) continue
            if (order.status in paidOrderStatuses) {
                confirmedCount++
                autoOrderRevenue += order.totalAmountPyg.coerceAtLeast(0L)
            } else if (order.status == OrderStatus.PENDING_PAYMENT.rawValue) {
                pendingRevenue += order.totalAmountPyg.coerceAtLeast(0L)
            }
        }

        val entriesInPeriod = financeEntries
            .filter { it.entryDateMillis >= startMillis }
            .sortedByDescending { it.entryDateMillis }

        var manualIncome = 0L
        var totalExpenses = 0L
        val expenseByCategory = linkedMapOf<String, Long>()

        for (entry in entriesInPeriod) {
            val amount = entry.amountPyg.coerceAtLeast(0L)
            when (entry.type) {
                FinanceEntryType.INCOME -> manualIncome += amount
                FinanceEntryType.EXPENSE -> {
                    totalExpenses += amount
                    val cleanCat = entry.category.trim().ifBlank { "Otro gasto" }
                    expenseByCategory[cleanCat] = (expenseByCategory[cleanCat] ?: 0L) + amount
                }
            }
        }

        val totalIncome = autoOrderRevenue + manualIncome
        val netProfit = totalIncome - totalExpenses
        val aleShare = if (netProfit > 0L) netProfit / 2L else 0L
        val isaShare = if (netProfit > 0L) netProfit - aleShare else 0L
        val marginPercent = if (totalIncome > 0L) {
            (netProfit.toDouble() / totalIncome.toDouble()) * 100.0
        } else {
            0.0
        }

        val distributionSlices = buildDistributionPieSlices(
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            aleShare = aleShare,
            isaShare = isaShare
        )

        val categorySlices = buildExpenseCategorySlices(
            expenseByCategory = expenseByCategory,
            totalExpenses = totalExpenses
        )

        val dailyBuckets = buildDailyBuckets(
            orders = orders,
            financeEntries = financeEntries,
            nowMillis = nowMillis,
            timeZone = timeZone
        )

        return FinanceBreakdownSummary(
            periodFilter = periodFilter,
            confirmedOrdersCount = confirmedCount,
            autoOrderRevenuePyg = autoOrderRevenue,
            pendingOrdersRevenuePyg = pendingRevenue,
            manualIncomePyg = manualIncome,
            totalIncomePyg = totalIncome,
            totalExpensesPyg = totalExpenses,
            netProfitPyg = netProfit,
            aleSharePyg = aleShare,
            isaSharePyg = isaShare,
            profitMarginPercent = marginPercent,
            distributionPieSlices = distributionSlices,
            expenseCategoryPieSlices = categorySlices,
            dailyBuckets = dailyBuckets,
            filteredEntries = entriesInPeriod
        )
    }

    private fun buildDistributionPieSlices(
        totalIncome: Long,
        totalExpenses: Long,
        aleShare: Long,
        isaShare: Long
    ): List<FinancePieSlice> {
        val netProfit = totalIncome - totalExpenses
        if (netProfit > 0L) {
            val baseTotal = (totalExpenses + aleShare + isaShare).coerceAtLeast(1L)
            return listOfNotNull(
                if (aleShare > 0L) {
                    FinancePieSlice(
                        label = "Ganancia Ale (50%)",
                        amountPyg = aleShare,
                        percentage = aleShare * 100.0 / baseTotal,
                        tone = FinanceSliceTone.ALE_TOMATO
                    )
                } else null,
                if (isaShare > 0L) {
                    FinancePieSlice(
                        label = "Ganancia Isa (50%)",
                        amountPyg = isaShare,
                        percentage = isaShare * 100.0 / baseTotal,
                        tone = FinanceSliceTone.ISA_GREEN
                    )
                } else null,
                if (totalExpenses > 0L) {
                    FinancePieSlice(
                        label = "Gastos / Egresos",
                        amountPyg = totalExpenses,
                        percentage = totalExpenses * 100.0 / baseTotal,
                        tone = FinanceSliceTone.EXPENSE_RED
                    )
                } else null
            )
        }

        val combined = totalIncome + totalExpenses
        if (combined <= 0L) return emptyList()
        return listOfNotNull(
            if (totalIncome > 0L) {
                FinancePieSlice(
                    label = "Ingresos",
                    amountPyg = totalIncome,
                    percentage = totalIncome * 100.0 / combined,
                    tone = FinanceSliceTone.INCOME_GREEN
                )
            } else null,
            if (totalExpenses > 0L) {
                FinancePieSlice(
                    label = "Gastos / Egresos",
                    amountPyg = totalExpenses,
                    percentage = totalExpenses * 100.0 / combined,
                    tone = FinanceSliceTone.EXPENSE_RED
                )
            } else null
        )
    }

    private fun buildExpenseCategorySlices(
        expenseByCategory: Map<String, Long>,
        totalExpenses: Long
    ): List<FinancePieSlice> {
        if (totalExpenses <= 0L || expenseByCategory.isEmpty()) return emptyList()
        return expenseByCategory.entries
            .sortedByDescending { it.value }
            .mapIndexed { index, entry ->
                FinancePieSlice(
                    label = entry.key,
                    amountPyg = entry.value,
                    percentage = entry.value * 100.0 / totalExpenses,
                    tone = expenseCategoryTones[index % expenseCategoryTones.size]
                )
            }
    }

    private fun buildDailyBuckets(
        orders: List<OrderModel>,
        financeEntries: List<FinanceEntryModel>,
        nowMillis: Long,
        timeZone: TimeZone
    ): List<FinanceDailyBucket> {
        val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val dayLabelFormat = SimpleDateFormat("dd/MM", Locale.US).apply { this.timeZone = timeZone }

        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }

        val bucketKeys = mutableListOf<String>()
        val bucketLabels = mutableMapOf<String, String>()
        val incomeMap = mutableMapOf<String, Long>()
        val expenseMap = mutableMapOf<String, Long>()

        repeat(7) {
            val d = Date(cal.timeInMillis)
            val key = dayKeyFormat.format(d)
            bucketKeys.add(key)
            bucketLabels[key] = dayLabelFormat.format(d)
            incomeMap[key] = 0L
            expenseMap[key] = 0L
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        for (order in orders) {
            if (order.status !in paidOrderStatuses) continue
            val ts = (order.paymentConfirmedAt ?: order.createdAt)?.toDate()?.time ?: continue
            val key = dayKeyFormat.format(Date(ts))
            if (key in incomeMap) {
                incomeMap[key] = (incomeMap[key] ?: 0L) + order.totalAmountPyg.coerceAtLeast(0L)
            }
        }

        for (entry in financeEntries) {
            val key = dayKeyFormat.format(Date(entry.entryDateMillis))
            if (key !in incomeMap) continue
            val amount = entry.amountPyg.coerceAtLeast(0L)
            when (entry.type) {
                FinanceEntryType.INCOME -> incomeMap[key] = (incomeMap[key] ?: 0L) + amount
                FinanceEntryType.EXPENSE -> expenseMap[key] = (expenseMap[key] ?: 0L) + amount
            }
        }

        return bucketKeys.map { key ->
            val inc = incomeMap[key] ?: 0L
            val exp = expenseMap[key] ?: 0L
            FinanceDailyBucket(
                label = bucketLabels[key] ?: key,
                incomePyg = inc,
                expensePyg = exp,
                netProfitPyg = inc - exp
            )
        }
    }

    fun buildShareSummaryText(summary: FinanceBreakdownSummary): String {
        val marginStr = String.format(Locale.US, "%.1f%%", summary.profitMarginPercent)
        return buildString {
            appendLine("🍕 *OnePizza Club — Balance (${summary.periodFilter.labelEs})*")
            appendLine("• Ingresos pedidos (${summary.confirmedOrdersCount}): ${formatPyg(summary.autoOrderRevenuePyg)}")
            if (summary.manualIncomePyg > 0L) {
                appendLine("• Ingresos extras: ${formatPyg(summary.manualIncomePyg)}")
            }
            appendLine("• *Ingresos totales:* ${formatPyg(summary.totalIncomePyg)}")
            appendLine("• *Gastos / Egresos:* ${formatPyg(summary.totalExpensesPyg)}")
            appendLine("• *Ganancia Neta:* ${formatPyg(summary.netProfitPyg)} (Margen: $marginStr)")
            appendLine()
            appendLine("🤝 *Reparto 50% / 50% Hermanos:*")
            appendLine("• *Ale (50%):* ${formatPyg(summary.aleSharePyg)}")
            append("• *Isa (50%):* ${formatPyg(summary.isaSharePyg)}")
        }
    }
}
