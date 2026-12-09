package com.example

import com.example.data.EpochTimestamp
import com.example.data.FinanceCalculator
import com.example.data.FinanceEntryModel
import com.example.data.FinanceEntryType
import com.example.data.FinancePeriodFilter
import com.example.data.OrderModel
import com.example.data.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class FinanceCalculatorTest {

    private val tz = TimeZone.getTimeZone("America/Asuncion")
    private val fixedNow = 1_733_750_000_000L // fixed timestamp

    private fun order(
        id: String,
        status: OrderStatus,
        totalPyg: Long,
        createdMillis: Long = fixedNow - 60_000L
    ) = OrderModel(
        id = id,
        orderNumber = "PC-$id",
        status = status.rawValue,
        totalAmountPyg = totalPyg,
        createdAt = EpochTimestamp(createdMillis),
        paymentConfirmedAt = if (status != OrderStatus.PENDING_PAYMENT && status != OrderStatus.CANCELLED) {
            EpochTimestamp(createdMillis)
        } else null
    )

    @Test
    fun `excludes pending and cancelled orders and splits net profit 50-50 between Ale and Isa`() {
        val orders = listOf(
            order("1", OrderStatus.PAYMENT_CONFIRMED, 100_000L),
            order("2", OrderStatus.COMPLETED, 150_000L),
            order("3", OrderStatus.PENDING_PAYMENT, 80_000L),
            order("4", OrderStatus.CANCELLED, 60_000L)
        )
        val entries = listOf(
            FinanceEntryModel(
                id = "e1",
                type = FinanceEntryType.INCOME,
                category = "Bebidas / Extras",
                description = "Gaseosas evento",
                amountPyg = 50_000L,
                entryDateMillis = fixedNow - 30_000L
            ),
            FinanceEntryModel(
                id = "e2",
                type = FinanceEntryType.EXPENSE,
                category = "Insumos (Harina / Queso)",
                description = "Mozzarella",
                amountPyg = 90_000L,
                entryDateMillis = fixedNow - 20_000L
            ),
            FinanceEntryModel(
                id = "e3",
                type = FinanceEntryType.EXPENSE,
                category = "Delivery / Combustible",
                description = "Nafta moto",
                amountPyg = 10_000L,
                entryDateMillis = fixedNow - 10_000L
            )
        )

        val summary = FinanceCalculator.computeSummary(
            orders = orders,
            financeEntries = entries,
            periodFilter = FinancePeriodFilter.ALL,
            nowMillis = fixedNow,
            timeZone = tz
        )

        assertEquals(2, summary.confirmedOrdersCount)
        assertEquals(250_000L, summary.autoOrderRevenuePyg)
        assertEquals(80_000L, summary.pendingOrdersRevenuePyg)
        assertEquals(50_000L, summary.manualIncomePyg)
        assertEquals(300_000L, summary.totalIncomePyg)
        assertEquals(100_000L, summary.totalExpensesPyg)
        assertEquals(200_000L, summary.netProfitPyg)
        assertEquals(100_000L, summary.aleSharePyg)
        assertEquals(100_000L, summary.isaSharePyg)

        // Distribution pie slices sum ~100%
        val distPctSum = summary.distributionPieSlices.sumOf { it.percentage }
        assertEquals(100.0, distPctSum, 0.01)

        // Expense category pie slices sorted descending: 90% and 10%
        assertEquals(2, summary.expenseCategoryPieSlices.size)
        assertEquals("Insumos (Harina / Queso)", summary.expenseCategoryPieSlices[0].label)
        assertEquals(90.0, summary.expenseCategoryPieSlices[0].percentage, 0.01)
        assertEquals(10.0, summary.expenseCategoryPieSlices[1].percentage, 0.01)
    }

    @Test
    fun `handles negative net profit safely with zero brother payout`() {
        val orders = listOf(order("1", OrderStatus.COMPLETED, 50_000L))
        val entries = listOf(
            FinanceEntryModel(
                id = "e1",
                type = FinanceEntryType.EXPENSE,
                category = "Insumos (Harina / Queso)",
                description = "Compra grande",
                amountPyg = 120_000L,
                entryDateMillis = fixedNow - 1_000L
            )
        )

        val summary = FinanceCalculator.computeSummary(
            orders = orders,
            financeEntries = entries,
            periodFilter = FinancePeriodFilter.TODAY,
            nowMillis = fixedNow,
            timeZone = tz
        )

        assertEquals(-70_000L, summary.netProfitPyg)
        assertEquals(0L, summary.aleSharePyg)
        assertEquals(0L, summary.isaSharePyg)
        assertEquals(2, summary.distributionPieSlices.size)
    }

    @Test
    fun `respects period filter and builds 7 daily buckets`() {
        val tenDaysAgo = fixedNow - 10L * 86_400_000L
        val orders = listOf(
            order("recent", OrderStatus.COMPLETED, 50_000L, fixedNow - 3_600_000L),
            order("old", OrderStatus.COMPLETED, 90_000L, tenDaysAgo)
        )
        val entries = listOf(
            FinanceEntryModel(
                id = "oldExp",
                type = FinanceEntryType.EXPENSE,
                category = "Servicios (Gas / Luz)",
                description = "Luz",
                amountPyg = 30_000L,
                entryDateMillis = tenDaysAgo
            )
        )

        val weekSummary = FinanceCalculator.computeSummary(
            orders = orders,
            financeEntries = entries,
            periodFilter = FinancePeriodFilter.WEEK,
            nowMillis = fixedNow,
            timeZone = tz
        )

        assertEquals(50_000L, weekSummary.totalIncomePyg)
        assertEquals(0L, weekSummary.totalExpensesPyg)
        assertEquals(25_000L, weekSummary.aleSharePyg)
        assertEquals(25_000L, weekSummary.isaSharePyg)
        assertEquals(7, weekSummary.dailyBuckets.size)
        assertTrue(weekSummary.dailyBuckets.last().incomePyg >= 50_000L)
    }
}
