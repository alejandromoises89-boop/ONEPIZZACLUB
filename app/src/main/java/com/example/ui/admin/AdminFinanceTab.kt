package com.example.ui.admin

import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FinanceBreakdownSummary
import com.example.data.FinanceCalculator
import com.example.data.FinanceDailyBucket
import com.example.data.FinanceEntryModel
import com.example.data.FinanceEntryType
import com.example.data.FinancePeriodFilter
import com.example.data.FinancePieMode
import com.example.data.FinancePieSlice
import com.example.data.FinanceSliceTone
import com.example.data.OrderModel
import com.example.data.formatPyg
import com.example.ui.theme.ChartOrange
import com.example.ui.theme.ChartPurple
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.CheeseContainer
import com.example.ui.theme.CheeseSecondary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.OnCheeseContainer
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer
import com.example.ui.theme.TomatoContainer
import com.example.ui.theme.TomatoPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFinanceTab(
    orders: List<OrderModel>,
    financeEntries: List<FinanceEntryModel>,
    selectedPeriod: FinancePeriodFilter,
    isBusy: Boolean,
    onSelectPeriod: (FinancePeriodFilter) -> Unit,
    onAddEntry: (type: FinanceEntryType, category: String, description: String, amountPyg: Long) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var entryToDelete by remember { mutableStateOf<FinanceEntryModel?>(null) }
    var pieMode by remember { mutableStateOf(FinancePieMode.DISTRIBUTION) }

    val summary = remember(orders, financeEntries, selectedPeriod) {
        FinanceCalculator.computeSummary(
            orders = orders,
            financeEntries = financeEntries,
            periodFilter = selectedPeriod
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Balance y Reparto 50/50",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Ingresos, egresos y ganancia Ale & Isa",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val report = FinanceCalculator.buildShareSummaryText(summary)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "OnePizza Club — Balance Ale & Isa")
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(intent, "Compartir Balance 50/50"))
                            },
                            modifier = Modifier.testTag("finance_share_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Compartir balance", modifier = Modifier.size(18.dp))
                        }
                        Button(
                            onClick = { showAddDialog = true },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("finance_add_entry_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Registrar")
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FinancePeriodFilter.entries) { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { onSelectPeriod(period) },
                            modifier = Modifier.testTag("finance_period_${period.name.lowercase()}"),
                            label = { Text(period.labelEs) }
                        )
                    }
                }
            }
        }

        // KPI Summary Cards
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinanceKpiCard(
                        title = "Ingresos",
                        value = formatPyg(summary.totalIncomePyg),
                        subtitle = "${summary.confirmedOrdersCount} pedidos" +
                            if (summary.manualIncomePyg > 0L) " + extras" else "",
                        containerColor = WhatsAppGreenContainer,
                        accentColor = WhatsAppGreen,
                        modifier = Modifier.weight(1f)
                    )
                    FinanceKpiCard(
                        title = "Gastos / Egresos",
                        value = formatPyg(summary.totalExpensesPyg),
                        subtitle = "${summary.filteredEntries.count { it.type == FinanceEntryType.EXPENSE }} movs.",
                        containerColor = DangerRedContainer,
                        accentColor = DangerRed,
                        modifier = Modifier.weight(1f)
                    )
                }

                val netPositive = summary.netProfitPyg >= 0L
                FinanceKpiCard(
                    title = "Ganancia Neta (${selectedPeriod.labelEs})",
                    value = formatPyg(summary.netProfitPyg),
                    subtitle = buildString {
                        append("Margen: ${String.format(Locale.US, "%.1f%%", summary.profitMarginPercent)}")
                        if (summary.pendingOrdersRevenuePyg > 0L) {
                            append(" · Por confirmar: ${formatPyg(summary.pendingOrdersRevenuePyg)}")
                        }
                    },
                    containerColor = if (netPositive) CheeseContainer else DangerRedContainer,
                    accentColor = if (netPositive) OnCheeseContainer else DangerRed,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 50% / 50% Ale & Isa Split Card
        item {
            SiblingProfitSplitCard(
                summary = summary,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            )
        }

        // Statistical Reference Pie Chart ("Torta de Referencia Estadística")
        item {
            StatisticalPieChartCard(
                summary = summary,
                pieMode = pieMode,
                onSelectPieMode = { pieMode = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            )
        }

        // Bar Charts: Comparative & Last 7 Days Cashflow
        item {
            FinancialBarChartCard(
                summary = summary,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            )
        }

        // Movements Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Movimientos (${summary.filteredEntries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("finance_add_inline_button")
                ) {
                    Text("+ Nuevo movimiento")
                }
            }
        }

        if (summary.filteredEntries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Sin gastos o ingresos extras en este período",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Las ventas de pedidos confirmados se suman automáticamente. Tocá '+ Registrar' para cargar insumos, delivery, servicios o ingresos extras.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(summary.filteredEntries, key = { it.id }) { entry ->
                FinanceEntryRowCard(
                    entry = entry,
                    onRequestDelete = { entryToDelete = entry },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddDialog) {
        AddFinanceEntryDialog(
            onDismiss = { showAddDialog = false },
            onSave = { type, category, description, amountPyg ->
                onAddEntry(type, category, description, amountPyg)
                showAddDialog = false
            }
        )
    }

    if (entryToDelete != null) {
        val target = entryToDelete!!
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text("Eliminar movimiento") },
            text = {
                Text("¿Eliminar '${target.description}' (${formatPyg(target.amountPyg)}) del balance?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(target.id)
                        entryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                    modifier = Modifier.testTag("finance_confirm_delete_button")
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun FinanceKpiCard(
    title: String,
    value: String,
    subtitle: String,
    containerColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SiblingProfitSplitCard(
    summary: FinanceBreakdownSummary,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = EspressoDark),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reparto 50% / 50% — Ale & Isa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CheeseSecondary
                    )
                    Text(
                        text = if (summary.netProfitPyg > 0L) {
                            "Ganancia neta lista para dividir en partes iguales"
                        } else {
                            "Sin saldo positivo para repartir en este período"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
                Surface(
                    color = CheeseSecondary.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "50 / 50",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CheeseSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = TomatoPrimary.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TomatoPrimary.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "ALE (50%)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CheeseSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatPyg(summary.aleSharePyg),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    color = WhatsAppGreen.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "ISA (50%)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CheeseSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatPyg(summary.isaSharePyg),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }

            // Breakdown caption line
            Text(
                text = "Pedidos: ${formatPyg(summary.autoOrderRevenuePyg)} + Extras: ${formatPyg(summary.manualIncomePyg)} − Gastos: ${formatPyg(summary.totalExpensesPyg)}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun StatisticalPieChartCard(
    summary: FinanceBreakdownSummary,
    pieMode: FinancePieMode,
    onSelectPieMode: (FinancePieMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val slices = if (pieMode == FinancePieMode.DISTRIBUTION) {
        summary.distributionPieSlices
    } else {
        summary.expenseCategoryPieSlices
    }
    val sweepAnimation by animateFloatAsState(
        targetValue = if (slices.isNotEmpty()) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "pieSweepAnim"
    )
    val surfaceColor = MaterialTheme.colorScheme.surface

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.PieChart, contentDescription = null, tint = TomatoPrimary)
                Column {
                    Text(
                        text = "Torta de Referencia Estadística",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Proporción porcentual sobre el período seleccionado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FinancePieMode.entries) { mode ->
                    FilterChip(
                        selected = pieMode == mode,
                        onClick = { onSelectPieMode(mode) },
                        modifier = Modifier.testTag("finance_pie_mode_${mode.name.lowercase()}"),
                        label = { Text(mode.labelEs) }
                    )
                }
            }

            if (slices.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pieMode == FinancePieMode.EXPENSE_CATEGORIES) {
                            "Todavía no hay gastos registrados en este período para graficar categorías."
                        } else {
                            "Aún no hay ingresos o egresos en este período para graficar la torta."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                val centerLabel = if (pieMode == FinancePieMode.DISTRIBUTION) {
                    "Ingresos"
                } else {
                    "Gastos"
                }
                val centerValue = if (pieMode == FinancePieMode.DISTRIBUTION) {
                    formatPyg(summary.totalIncomePyg)
                } else {
                    formatPyg(summary.totalExpensesPyg)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val resolvedSliceColors = slices.map { sliceColorFor(it.tone) }
                    Canvas(modifier = Modifier.size(196.dp)) {
                        val diameter = min(size.width, size.height)
                        val strokeWidth = diameter * 0.25f
                        val inset = strokeWidth / 2f
                        val topLeft = Offset((size.width - diameter) / 2f + inset, (size.height - diameter) / 2f + inset)
                        val arcSize = Size(diameter - strokeWidth, diameter - strokeWidth)
                        val total = slices.sumOf { it.amountPyg }.coerceAtLeast(1L).toFloat()

                        var startAngle = -90f
                        slices.forEachIndexed { index, slice ->
                            val rawSweep = (slice.amountPyg.toFloat() / total) * 360f
                            val animatedSweep = (rawSweep * sweepAnimation).coerceAtLeast(1f)
                            val gap = if (slices.size > 1) 2.2f else 0f
                            drawArc(
                                color = resolvedSliceColors[index],
                                startAngle = startAngle,
                                sweepAngle = (animatedSweep - gap).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += rawSweep * sweepAnimation
                        }
                        drawCircle(
                            color = surfaceColor,
                            radius = (diameter - strokeWidth * 2f) / 2f
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = centerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = centerValue,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slices.forEach { slice ->
                        val color = sliceColorFor(slice.tone)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = color.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", slice.percentage),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = formatPyg(slice.amountPyg),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinancialBarChartCard(
    summary: FinanceBreakdownSummary,
    modifier: Modifier = Modifier
) {
    val maxOverview = maxOf(
        summary.totalIncomePyg,
        summary.totalExpensesPyg,
        summary.netProfitPyg.coerceAtLeast(0L),
        1L
    ).toFloat()

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Gráfica Comparativa y Flujo (7 días)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // 1. Overview horizontal bars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OverviewProgressRow(
                    label = "Ingresos totales",
                    amountPyg = summary.totalIncomePyg,
                    fraction = (summary.totalIncomePyg / maxOverview).coerceIn(0f, 1f),
                    barColor = WhatsAppGreen
                )
                OverviewProgressRow(
                    label = "Gastos / Egresos",
                    amountPyg = summary.totalExpensesPyg,
                    fraction = (summary.totalExpensesPyg / maxOverview).coerceIn(0f, 1f),
                    barColor = DangerRed
                )
                OverviewProgressRow(
                    label = "Ganancia Neta (Ale + Isa)",
                    amountPyg = summary.netProfitPyg,
                    fraction = (summary.netProfitPyg.coerceAtLeast(0L) / maxOverview).coerceIn(0f, 1f),
                    barColor = CheeseSecondary
                )
            }

            HorizontalDivider()

            Text(
                text = "Flujo diario últimos 7 días (Verde: Ingresos · Rojo: Gastos)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            DailySevenDayBarCanvas(
                buckets = summary.dailyBuckets,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                summary.dailyBuckets.forEach { bucket ->
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewProgressRow(
    label: String,
    amountPyg: Long,
    fraction: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text(formatPyg(amountPyg), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = barColor)
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun DailySevenDayBarCanvas(
    buckets: List<FinanceDailyBucket>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val maxVal = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.incomePyg, it.expensePyg) }?.coerceAtLeast(1L) ?: 1L
    }
    val animScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "barAnim"
    )

    Canvas(modifier = modifier) {
        val count = buckets.size.coerceAtLeast(1)
        val chartHeight = size.height - 8f
        // Horizontal guide lines
        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
            val y = chartHeight * (1f - ratio) + 4f
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.2f
            )
        }

        val groupWidth = size.width / count
        val barWidth = (groupWidth * 0.28f).coerceAtLeast(8f)
        val gapBetweenBars = 4f

        buckets.forEachIndexed { index, bucket ->
            val centerX = groupWidth * index + groupWidth / 2f
            val incHeight = ((bucket.incomePyg.toFloat() / maxVal.toFloat()) * chartHeight * animScale)
            val expHeight = ((bucket.expensePyg.toFloat() / maxVal.toFloat()) * chartHeight * animScale)

            if (bucket.incomePyg > 0L) {
                val h = incHeight.coerceAtLeast(6f)
                drawRoundRect(
                    color = WhatsAppGreen,
                    topLeft = Offset(centerX - barWidth - gapBetweenBars / 2f, chartHeight - h + 4f),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            if (bucket.expensePyg > 0L) {
                val h = expHeight.coerceAtLeast(6f)
                drawRoundRect(
                    color = DangerRed,
                    topLeft = Offset(centerX + gapBetweenBars / 2f, chartHeight - h + 4f),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
    }
}

@Composable
private fun FinanceEntryRowCard(
    entry: FinanceEntryModel,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isIncome = entry.type == FinanceEntryType.INCOME
    val accent = if (isIncome) WhatsAppGreen else DangerRed
    val container = if (isIncome) WhatsAppGreenContainer else DangerRedContainer
    val dateLabel = remember(entry.entryDateMillis) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PY")).apply {
            timeZone = TimeZone.getTimeZone("America/Asuncion")
        }.format(Date(entry.entryDateMillis))
    }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = container,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isIncome) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = accent
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.category} · $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (isIncome) "+ " else "- ") + formatPyg(entry.amountPyg),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.testTag("finance_delete_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar movimiento",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFinanceEntryDialog(
    onDismiss: () -> Unit,
    onSave: (type: FinanceEntryType, category: String, description: String, amountPyg: Long) -> Unit
) {
    var entryType by remember { mutableStateOf(FinanceEntryType.EXPENSE) }
    var category by remember { mutableStateOf(FinanceCalculator.expenseCategoryPresets.first()) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val presets = if (entryType == FinanceEntryType.EXPENSE) {
        FinanceCalculator.expenseCategoryPresets
    } else {
        FinanceCalculator.incomeCategoryPresets
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar Movimiento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = entryType == FinanceEntryType.EXPENSE,
                        onClick = {
                            entryType = FinanceEntryType.EXPENSE
                            category = FinanceCalculator.expenseCategoryPresets.first()
                        },
                        label = { Text("Gasto / Egreso") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("finance_dialog_type_expense")
                    )
                    FilterChip(
                        selected = entryType == FinanceEntryType.INCOME,
                        onClick = {
                            entryType = FinanceEntryType.INCOME
                            category = FinanceCalculator.incomeCategoryPresets.first()
                        },
                        label = { Text("Ingreso extra") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("finance_dialog_type_income")
                    )
                }

                Text("Categoría", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = category == preset,
                            onClick = { category = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        errorText = null
                    },
                    label = { Text("Concepto / Descripción *") },
                    placeholder = {
                        Text(
                            if (entryType == FinanceEntryType.EXPENSE) "Ej: Queso mozzarella 10 kg"
                            else "Ej: Venta bebidas evento"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("finance_dialog_description_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it.isDigit() }
                        errorText = null
                    },
                    label = { Text("Monto en Gs. *") },
                    placeholder = { Text("Ej: 150000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("finance_dialog_amount_input")
                )

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toLongOrNull() ?: 0L
                    when {
                        description.trim().isBlank() -> errorText = "Ingresá un concepto o descripción."
                        amount <= 0L -> errorText = "Ingresá un monto mayor a 0 Gs."
                        else -> onSave(entryType, category, description.trim(), amount)
                    }
                },
                modifier = Modifier.testTag("finance_dialog_save_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun sliceColorFor(tone: FinanceSliceTone): Color = when (tone) {
    FinanceSliceTone.INCOME_GREEN -> WhatsAppGreen
    FinanceSliceTone.EXPENSE_RED -> DangerRed
    FinanceSliceTone.ALE_TOMATO -> TomatoPrimary
    FinanceSliceTone.ISA_GREEN -> WhatsAppGreen
    FinanceSliceTone.GOLD -> CheeseSecondary
    FinanceSliceTone.BLUE -> InfoBlue
    FinanceSliceTone.PURPLE -> ChartPurple
    FinanceSliceTone.TEAL -> ChartTeal
    FinanceSliceTone.ORANGE -> ChartOrange
}
