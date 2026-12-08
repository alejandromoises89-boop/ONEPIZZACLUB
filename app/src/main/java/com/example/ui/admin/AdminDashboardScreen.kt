package com.example.ui.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BusinessSettingsModel
import com.example.data.FulfillmentType
import com.example.data.OrderModel
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ReceiptImageHelper
import com.example.data.SystemLogLevel
import com.example.data.buildAdminCustomerThankYouMessage
import com.example.data.formatPyg
import com.example.ui.components.OrderStatusBadge
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenContainer
import com.example.viewmodel.AdminDashboardUiState
import com.example.viewmodel.AdminSalesKpis
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.OrderFilterTab
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    adminEmail: String,
    isBiometricEnabled: Boolean = false,
    onToggleBiometricLock: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedOrderFilter.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val systemLogs by viewModel.systemLogs.collectAsStateWithLifecycle()
    val errorLogCount = remember(systemLogs) { systemLogs.count { it.level == SystemLogLevel.ERROR } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var orderToConfirm by remember { mutableStateOf<OrderModel?>(null) }
    var orderToCancel by remember { mutableStateOf<OrderModel?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage!!)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Admin Header Bar
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Admin OnePizza Club", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = adminEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onToggleBiometricLock,
                            modifier = Modifier.testTag("admin_biometric_lock_button")
                        ) {
                            Icon(
                                imageVector = if (isBiometricEnabled) Icons.Rounded.Lock else Icons.Rounded.Face,
                                contentDescription = if (isBiometricEnabled) {
                                    "Bloquear con Face ID / Biometría"
                                } else {
                                    "Activar desbloqueo con Face ID / Biometría"
                                },
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("admin_signout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Cerrar sesión")
                        }
                    }

                    val tabs = listOf(
                        "Pedidos",
                        "Stock y Menú",
                        if (errorLogCount > 0) "Ajustes ($errorLogCount)" else "Ajustes"
                    )
                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                modifier = Modifier.testTag("admin_tab_$index"),
                                text = {
                                    Text(
                                        text = title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (index == 2 && errorLogCount > 0) DangerRed else Color.Unspecified
                                    )
                                }
                            )
                        }
                    }
                }
            }

            when (val state = uiState) {
                is AdminDashboardUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is AdminDashboardUiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is AdminDashboardUiState.Ready -> {
                    when (selectedTab) {
                        0 -> AdminOrdersTab(
                            orders = state.orders,
                            kpis = state.kpis,
                            settings = state.settings,
                            selectedFilter = selectedFilter,
                            isBusy = isBusy,
                            onSelectFilter = viewModel::setOrderFilter,
                            onJumpToStock = { selectedTab = 1 },
                            onRequestConfirmPayment = { orderToConfirm = it },
                            onAdvanceStatus = viewModel::advanceStatus,
                            onManualUpdate = viewModel::updateOrderManualState,
                            onRequestCancel = { orderToCancel = it },
                            onExportCsv = {
                                val csv = viewModel.buildOrdersCsv(state.orders)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "Pizza Club - Historial de Pedidos")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Exportar pedidos CSV"))
                            },
                            onOpenMaps = { url ->
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: Exception) { }
                            },
                            onSendWhatsAppThanks = { order ->
                                val phone = normalizeParaguayWhatsAppPhone(order.customerPhone)
                                val msg = buildAdminCustomerThankYouMessage(order, state.settings)
                                val encoded = URLEncoder.encode(msg, "UTF-8")
                                val url = "https://wa.me/$phone?text=$encoded"
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: Exception) { }
                            }
                        )
                        1 -> AdminInventoryAndProductsTab(
                            products = state.products,
                            inventory = state.inventory,
                            isBusy = isBusy,
                            onAdjustStock = viewModel::adjustStock,
                            onSaveProduct = viewModel::saveProduct
                        )
                        else -> AdminSettingsAndAuditTab(
                            settings = state.settings,
                            auditLogs = state.auditLogs,
                            systemLogs = systemLogs,
                            isCloudConnected = viewModel.isCloudConnected(),
                            isBusy = isBusy,
                            onSaveSettings = viewModel::saveBusinessSettings,
                            onRunDiagnostics = viewModel::runSupabaseDiagnostics,
                            onClearSystemLogs = viewModel::clearSystemLogs
                        )
                    }
                }
            }
        }
    }

    // Explicit Payment Confirmation Dialog (Prevents accidental or unverified approval)
    if (orderToConfirm != null) {
        val target = orderToConfirm!!
        var note by remember(target.id) { mutableStateOf("Transferencia Itaú verificada") }
        AlertDialog(
            onDismissRequest = { orderToConfirm = null },
            icon = { Icon(Icons.Rounded.Verified, contentDescription = null, tint = WhatsAppGreen) },
            title = { Text("Confirmar depósito bancario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "¿Verificaste en tu cuenta de ${target.paymentBank} (${target.paymentAlias}) el ingreso exacto de ${formatPyg(target.totalAmountPyg)} para el pedido ${target.orderNumber}?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Esta acción descontará el stock atómicamente y desbloqueará el botón de WhatsApp para ${target.customerName}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Nota de auditoría") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.confirmPayment(target.id, note)
                        orderToConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                    modifier = Modifier.testTag("dialog_confirm_payment_yes")
                ) {
                    Text("CONFIRMAR PAGO")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToConfirm = null }) {
                    Text("Volver")
                }
            }
        )
    }

    // Cancel Order Dialog
    if (orderToCancel != null) {
        val target = orderToCancel!!
        var reason by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { orderToCancel = null },
            title = { Text("Cancelar pedido ${target.orderNumber}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Motivo de cancelación") },
                    placeholder = { Text("Ej: No se recibió la transferencia") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelOrder(target, reason)
                        orderToCancel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White)
                ) {
                    Text("Cancelar Pedido")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToCancel = null }) {
                    Text("Volver")
                }
            }
        )
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminOrdersTab(
    orders: List<OrderModel>,
    kpis: AdminSalesKpis,
    settings: BusinessSettingsModel,
    selectedFilter: OrderFilterTab,
    isBusy: Boolean,
    onSelectFilter: (OrderFilterTab) -> Unit,
    onJumpToStock: () -> Unit,
    onRequestConfirmPayment: (OrderModel) -> Unit,
    onAdvanceStatus: (OrderModel, OrderStatus) -> Unit,
    onManualUpdate: (OrderModel, OrderStatus, Boolean) -> Unit,
    onRequestCancel: (OrderModel) -> Unit,
    onExportCsv: () -> Unit,
    onOpenMaps: (String) -> Unit,
    onSendWhatsAppThanks: (OrderModel) -> Unit
) {
    var zoomedReceiptData by remember { mutableStateOf<String?>(null) }
    val filtered = remember(orders, selectedFilter) {
        when (selectedFilter) {
            OrderFilterTab.ACTIVE -> orders.filter {
                it.status != OrderStatus.COMPLETED.rawValue && it.status != OrderStatus.CANCELLED.rawValue
            }
            OrderFilterTab.ALL -> orders
            OrderFilterTab.PENDING_PAYMENT -> orders.filter { it.status == OrderStatus.PENDING_PAYMENT.rawValue }
            OrderFilterTab.CONFIRMED -> orders.filter { it.status == OrderStatus.PAYMENT_CONFIRMED.rawValue }
            OrderFilterTab.IN_PROGRESS -> orders.filter {
                it.status in setOf(
                    OrderStatus.PREPARING.rawValue,
                    OrderStatus.READY_FOR_PICKUP.rawValue,
                    OrderStatus.OUT_FOR_DELIVERY.rawValue
                )
            }
            OrderFilterTab.COMPLETED -> orders.filter { it.status == OrderStatus.COMPLETED.rawValue }
            OrderFilterTab.CANCELLED -> orders.filter { it.status == OrderStatus.CANCELLED.rawValue }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiCard("Pendientes", "${kpis.pendingPaymentCount}", Modifier.weight(1f))
                KpiCard("En curso", "${kpis.activePipelineCount}", Modifier.weight(1f))
                KpiCard("Ingresos", formatPyg(kpis.totalRevenuePyg), Modifier.weight(1.3f), highlight = true)
            }
        }

        if (kpis.lowStockCount > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DangerRedContainer),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${kpis.lowStockCount} sabores con stock bajo",
                                style = MaterialTheme.typography.labelLarge,
                                color = DangerRed
                            )
                        }
                        TextButton(onClick = onJumpToStock) { Text("Ajustar") }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pedidos (${filtered.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = onExportCsv,
                    enabled = orders.isNotEmpty(),
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar CSV")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OrderFilterTab.entries) { tab ->
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { onSelectFilter(tab) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No hay pedidos en esta categoría.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                AdminOrderCard(
                    order = order,
                    isBusy = isBusy,
                    onConfirmPayment = { onRequestConfirmPayment(order) },
                    onAdvanceStatus = { next -> onAdvanceStatus(order, next) },
                    onManualUpdate = { nextStatus, nextWa -> onManualUpdate(order, nextStatus, nextWa) },
                    onCancel = { onRequestCancel(order) },
                    onOpenMaps = onOpenMaps,
                    onPreviewReceipt = { zoomedReceiptData = it },
                    onSendWhatsAppThanks = { onSendWhatsAppThanks(order) }
                )
            }
        }
    }

    if (!zoomedReceiptData.isNullOrBlank()) {
        val zoomedBitmap = remember(zoomedReceiptData) {
            ReceiptImageHelper.decodeReceiptImageBitmap(zoomedReceiptData)?.asImageBitmap()
        }
        if (zoomedBitmap != null) {
            Dialog(onDismissRequest = { zoomedReceiptData = null }) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Comprobante de Transferencia", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { zoomedReceiptData = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar comprobante")
                            }
                        }
                        Image(
                            bitmap = zoomedBitmap,
                            contentDescription = "Comprobante de Transferencia ampliado",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: OrderModel,
    isBusy: Boolean,
    onConfirmPayment: () -> Unit,
    onAdvanceStatus: (OrderStatus) -> Unit,
    onManualUpdate: (OrderStatus, Boolean) -> Unit,
    onCancel: () -> Unit,
    onOpenMaps: (String) -> Unit,
    onPreviewReceipt: (String) -> Unit,
    onSendWhatsAppThanks: () -> Unit
) {
    val status = order.statusEnum()
    val fulfillment = order.fulfillmentEnum()
    var statusMenuExpanded by remember(order.id) { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
                    Text("${order.customerName} · ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                }
                OrderStatusBadge(status = status)
            }

            Text(
                text = "${order.preparationMode} · ${fulfillment.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            if (fulfillment == FulfillmentType.DELIVERY) {
                Text(
                    text = "Dirección: ${order.neighborhood.orEmpty()}, ${order.streetAndNumber.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (!order.deliveryReference.isNullOrBlank()) {
                    Text("Ref.: ${order.deliveryReference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!order.googleMapsLink.isNullOrBlank()) {
                    TextButton(
                        onClick = { onOpenMaps(order.googleMapsLink) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Abrir ubicación en Maps")
                    }
                }
            } else {
                Text(
                    text = "Retiro: ${order.pickupDate ?: order.desiredDate} ${order.pickupTime.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (!order.additionalInstructions.isNullOrBlank()) {
                Text(
                    text = "Nota: ${order.additionalInstructions}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Pago: ${PaymentMethod.fromRaw(order.paymentMethod).label} · ${order.paymentBank} (${order.paymentAlias})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!order.transferReceiptImage.isNullOrBlank()) {
                val receiptThumb = remember(order.transferReceiptImage) {
                    ReceiptImageHelper.decodeReceiptImageBitmap(order.transferReceiptImage)?.asImageBitmap()
                }
                if (receiptThumb != null) {
                    Surface(
                        color = WhatsAppGreenContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPreviewReceipt(order.transferReceiptImage) }
                            .testTag("admin_receipt_thumb_${order.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = receiptThumb,
                                contentDescription = "Proof of Transfer de ${order.orderNumber}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Receipt, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "Comprobante de Transferencia",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = WhatsAppGreen
                                    )
                                }
                                Text(
                                    text = "Tocá para verificar foto ampliada",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            order.items.forEach { item ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodyMedium)
                    Text(formatPyg(item.lineTotalPyg), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", style = MaterialTheme.typography.titleSmall)
                Text(formatPyg(order.totalAmountPyg), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            }

            // Manual Status Dropdown + WhatsApp Unlocked Switch
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estado manual", style = MaterialTheme.typography.labelMedium)
                        Box {
                            OutlinedButton(
                                onClick = { statusMenuExpanded = true },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_manual_status_button_${order.id}")
                            ) {
                                Text(status.labelEs, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Cambiar estado")
                            }
                            DropdownMenu(
                                expanded = statusMenuExpanded,
                                onDismissRequest = { statusMenuExpanded = false }
                            ) {
                                OrderStatus.entries.forEach { target ->
                                    DropdownMenuItem(
                                        text = { Text(target.labelEs) },
                                        onClick = {
                                            statusMenuExpanded = false
                                            val autoWa = target != OrderStatus.PENDING_PAYMENT &&
                                                target != OrderStatus.CANCELLED &&
                                                (order.whatsappUnlocked || target == OrderStatus.PAYMENT_CONFIRMED)
                                            onManualUpdate(target, if (target == OrderStatus.CANCELLED) false else autoWa)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Desbloquear WhatsApp al cliente", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = if (order.whatsappUnlocked) "Habilitado (whatsapp_unlocked)" else "Bloqueado hasta aprobar",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (order.whatsappUnlocked) WhatsAppGreen else PendingAmber
                            )
                        }
                        Switch(
                            checked = order.whatsappUnlocked,
                            onCheckedChange = { unlocked ->
                                onManualUpdate(status, unlocked)
                            },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("admin_whatsapp_switch_${order.id}")
                        )
                    }
                }
            }

            if (status == OrderStatus.PENDING_PAYMENT) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Rechazar")
                    }
                    Button(
                        onClick = onConfirmPayment,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.6f)
                            .height(48.dp)
                            .testTag("admin_confirm_payment_${order.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CONFIRMAR PAGO")
                    }
                }
            } else if (status != OrderStatus.COMPLETED && status != OrderStatus.CANCELLED) {
                val nextStatus = when (status) {
                    OrderStatus.PAYMENT_CONFIRMED -> OrderStatus.PREPARING
                    OrderStatus.PREPARING -> if (fulfillment == FulfillmentType.DELIVERY) OrderStatus.OUT_FOR_DELIVERY else OrderStatus.READY_FOR_PICKUP
                    OrderStatus.READY_FOR_PICKUP, OrderStatus.OUT_FOR_DELIVERY -> OrderStatus.COMPLETED
                    else -> null
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Cancelar")
                    }
                    if (nextStatus != null) {
                        Button(
                            onClick = { onAdvanceStatus(nextStatus) },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1.6f).height(48.dp)
                        ) {
                            Text("Pasar a: ${nextStatus.labelEs}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (status in setOf(
                    OrderStatus.PAYMENT_CONFIRMED,
                    OrderStatus.PREPARING,
                    OrderStatus.READY_FOR_PICKUP,
                    OrderStatus.OUT_FOR_DELIVERY,
                    OrderStatus.COMPLETED
                )
            ) {
                OutlinedButton(
                    onClick = onSendWhatsAppThanks,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_send_wa_thanks_${order.id}"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppGreen)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Enviar agradecimiento WA")
                }
            }
        }
    }
}

private fun normalizeParaguayWhatsAppPhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("595") -> digits
        digits.startsWith("0") -> "595" + digits.drop(1)
        digits.length in 7..9 -> "595$digits"
        else -> digits
    }
}
