package com.example.ui.customer

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BusinessSettingsModel
import com.example.data.DeliveryMessageModel
import com.example.data.FulfillmentType
import com.example.data.LocalSavedOrder
import com.example.data.LoyaltyProgramCalculator
import com.example.data.LoyaltyProgramState
import com.example.data.OrderStatus
import com.example.data.OrderStatusTrackerModel
import com.example.data.PaymentMethod
import com.example.data.ReceiptImageHelper
import com.example.data.buildWhatsAppOrderMessage
import com.example.data.formatOrderCountdownLabel
import com.example.data.formatPyg
import com.example.data.instagramProfileUrl
import com.example.ui.components.DeliveryChatCard
import com.example.ui.components.InstagramLogoIcon
import com.example.ui.components.ItauTransferCard
import com.example.ui.components.LiveDeliveryMotoTrackerCard
import com.example.ui.components.OrderProgressStepper
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.highlightGratisText
import com.example.ui.theme.CheeseContainer
import com.example.ui.theme.CheeseSecondary
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.OnCheeseContainer
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer
import com.example.ui.theme.TomatoPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenContainer
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrderTrackerScreen(
    savedOrders: List<LocalSavedOrder>,
    selectedOrderId: String?,
    liveTracker: OrderStatusTrackerModel?,
    settings: BusinessSettingsModel,
    isRefreshingHistory: Boolean,
    pizzaClubPoints: Int = 0,
    loyaltyState: LoyaltyProgramState = LoyaltyProgramState(balance = pizzaClubPoints, totalEarned = pizzaClubPoints),
    onRedeemLoyaltyReward: () -> Unit = {},
    onSelectOrder: (String) -> Unit,
    onRefreshHistory: () -> Unit,
    onGoToMenu: () -> Unit,
    onOpenTreasureHunt: () -> Unit,
    onOpenSocialQr: () -> Unit,
    deliveryMessages: List<DeliveryMessageModel> = emptyList(),
    onSendDeliveryMessage: (orderId: String, orderNumber: String, customerName: String, message: String) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val requiresRuntimeNotifPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    var hasNotificationPermission by remember {
        mutableStateOf(
            !requiresRuntimeNotifPermission ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    LaunchedEffect(savedOrders.isNotEmpty(), hasNotificationPermission) {
        if (requiresRuntimeNotifPermission && savedOrders.isNotEmpty() && !hasNotificationPermission) {
            val prefs = context.getSharedPreferences("pizza_club_alert_prefs", Context.MODE_PRIVATE)
            val alreadyPrompted = prefs.getBoolean("prompted_post_notifications", false)
            if (!alreadyPrompted) {
                prefs.edit().putBoolean("prompted_post_notifications", true).apply()
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    if (savedOrders.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.widthIn(max = 360.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Todavía no realizaste pedidos",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Elegí tus sabores favoritos en el menú, generá tu preorden sin registrarte y seguí el estado en vivo desde acá.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onGoToMenu,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Explorar Menú")
                }
                OutlinedButton(
                    onClick = onOpenTreasureHunt,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Valorar en Google y Cupón")
                }
            }
        }
        return
    }

    val activeOrder = savedOrders.firstOrNull { it.orderId == selectedOrderId } ?: savedOrders.first()
    val activeTracker = liveTracker?.takeIf { it.id == activeOrder.orderId }
    val activeStageMillis = activeTracker?.updatedAt?.toDate()?.time ?: activeOrder.stageUpdatedAtMillis
    val effectiveStatus = activeTracker?.statusEnum()
        ?: OrderStatus.fromRaw(activeOrder.status)
    val effectiveWhatsappUnlocked = activeTracker?.whatsappUnlocked
        ?: activeOrder.whatsappUnlocked
    var zoomedReceiptData by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Estado de alertas sonoras y notificaciones locales
        item {
            OrderAlertsStatusBanner(
                notificationsEnabled = hasNotificationPermission,
                onEnableNotifications = {
                    if (requiresRuntimeNotifPermission) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }

        // Sección OnePizza Club Points (1 punto por cada pizza pagada + cupón 10+1 y bonus Google)
        item {
            PizzaClubPointsCard(
                loyaltyState = loyaltyState,
                savedOrders = savedOrders,
                onCopyCoupon = { code ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Cupón OnePizza Club", code))
                    Toast.makeText(context, "Cupón copiado: $code", Toast.LENGTH_SHORT).show()
                },
                onRedeemReward = onRedeemLoyaltyReward
            )
        }

        // Historial completo de pedidos guardados con estado de confirmación por Admin
        item {
            OrderHistorySection(
                savedOrders = savedOrders,
                selectedOrderId = activeOrder.orderId,
                liveTracker = liveTracker,
                isRefreshingHistory = isRefreshingHistory,
                onSelectOrder = onSelectOrder,
                onRefreshHistory = onRefreshHistory,
                onPreviewReceipt = { zoomedReceiptData = it }
            )
        }

        // PedidosYa-style Celebratory Confirmation + Box QR Secret Teaser
        item {
            OrderCelebrationBanner(
                orderNumber = activeOrder.orderNumber,
                customerName = activeOrder.customerName,
                status = effectiveStatus,
                settings = settings,
                onOpenTreasureHunt = onOpenTreasureHunt,
                onOpenSocialQr = onOpenSocialQr,
                onOpenInstagram = {
                    val igUrl = instagramProfileUrl(settings.instagramHandle)
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(igUrl)))
                    } catch (_: Exception) {
                        onOpenSocialQr()
                    }
                }
            )
        }

        // PedidosYa-style Live Moto Tracker Card
        if (effectiveStatus != OrderStatus.CANCELLED) {
            item {
                LiveDeliveryMotoTrackerCard(
                    orderNumber = activeOrder.orderNumber,
                    status = effectiveStatus,
                    fulfillmentType = FulfillmentType.fromRaw(activeOrder.fulfillmentType),
                    tracker = activeTracker,
                    stageUpdatedAtMillis = activeStageMillis,
                    onOpenDriverMaps = { lat, lng ->
                        val url = "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } catch (_: Exception) { }
                    }
                )
            }
        }

        // Status Header + Stepper
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Preorden ${activeOrder.orderNumber}",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = activeOrder.preparationMode,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OrderStatusBadge(status = effectiveStatus)
                    }

                    Spacer(Modifier.height(16.dp))
                    OrderProgressStepper(
                        status = effectiveStatus,
                        fulfillmentType = FulfillmentType.fromRaw(activeOrder.fulfillmentType),
                        stageUpdatedAtMillis = activeStageMillis,
                        etaMinutes = activeTracker?.etaMinutes ?: 45,
                        trackingNote = activeTracker?.trackingNote
                    )
                }
            }
        }

        // Live Chat with Delivery Driver
        if (effectiveStatus != OrderStatus.CANCELLED) {
            item {
                DeliveryChatCard(
                    orderNumber = activeOrder.orderNumber,
                    messages = deliveryMessages,
                    viewerRole = "CUSTOMER",
                    quickReplies = listOf(
                        "¡Ya salí a esperar!",
                        "Estoy en el portón",
                        "¿Por dónde venís?"
                    ),
                    onSendMessage = { text ->
                        onSendDeliveryMessage(
                            activeOrder.orderId,
                            activeOrder.orderNumber,
                            activeOrder.customerName,
                            text
                        )
                    },
                    testTagPrefix = "customer_delivery"
                )
            }
        }

        // Payment card (Bank Transfer for transfer/QR, or Cash/POS summary)
        item {
            val methodEnum = PaymentMethod.fromRaw(activeOrder.paymentMethod)
            if (methodEnum == PaymentMethod.BANK_TRANSFER || methodEnum == PaymentMethod.QR_TRANSFER) {
                ItauTransferCard(
                    bankName = activeOrder.paymentBank,
                    paymentAlias = activeOrder.paymentAlias,
                    totalAmountPyg = activeOrder.totalAmountPyg,
                    orderNumber = activeOrder.orderNumber,
                    onCopyAlias = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Alias Itaú", activeOrder.paymentAlias))
                        Toast.makeText(context, "Alias copiado: ${activeOrder.paymentAlias}", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Método de pago seleccionado",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${methodEnum.label} · ${formatPyg(activeOrder.totalAmountPyg)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // WhatsApp Gate Card (Unlocked ONLY after admin confirms payment)
        item {
            val methodEnum = PaymentMethod.fromRaw(activeOrder.paymentMethod)
            val isCashOrPos = methodEnum == PaymentMethod.CASH || methodEnum == PaymentMethod.CARD_POS
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (effectiveWhatsappUnlocked) WhatsAppGreenContainer else PendingAmberContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (effectiveWhatsappUnlocked) Icons.AutoMirrored.Rounded.Chat else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (effectiveWhatsappUnlocked) WhatsAppGreen else PendingAmber
                        )
                        Text(
                            text = if (effectiveWhatsappUnlocked) {
                                "¡Pago confirmado! Coordiná tu entrega por WhatsApp"
                            } else {
                                "Esperando confirmación del pedido"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (effectiveWhatsappUnlocked) WhatsAppGreen else PendingAmber
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (effectiveWhatsappUnlocked) {
                            "Nuestro equipo confirmó tu pedido (${methodEnum.label}). Presioná el botón para abrir WhatsApp con todo el detalle."
                        } else if (isCashOrPos) {
                            "Elegiste ${methodEnum.label}. Por seguridad, el botón de WhatsApp se desbloquea cuando el administrador confirma tu pedido."
                        } else {
                            "Realizá la transferencia al alias indicado arriba. Por seguridad, el botón de WhatsApp se desbloquea únicamente cuando nuestro administrador verifica el pago en ${activeOrder.paymentBank}."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val message = buildWhatsAppOrderMessage(
                                orderNumber = activeOrder.orderNumber,
                                customerName = activeOrder.customerName,
                                customerPhone = activeOrder.customerPhone,
                                items = activeOrder.items,
                                preparationMode = activeOrder.preparationMode,
                                fulfillmentType = activeOrder.fulfillmentType,
                                neighborhood = activeOrder.neighborhood,
                                streetAndNumber = activeOrder.streetAndNumber,
                                deliveryReference = activeOrder.deliveryReference,
                                googleMapsLink = activeOrder.googleMapsLink,
                                pickupDate = activeOrder.pickupDate,
                                pickupTime = activeOrder.pickupTime,
                                desiredDate = activeOrder.desiredDate,
                                additionalInstructions = activeOrder.additionalInstructions,
                                totalAmountPyg = activeOrder.totalAmountPyg,
                                paymentStatusLabel = effectiveStatus.labelEs,
                                paymentMethod = activeOrder.paymentMethod,
                                deliveryFeePyg = activeOrder.deliveryFeePyg
                            )
                            val encoded = URLEncoder.encode(message, "UTF-8")
                            val url = "https://wa.me/${activeOrder.whatsappNumber}?text=$encoded"
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            context.startActivity(intent)
                        },
                        enabled = effectiveWhatsappUnlocked && effectiveStatus != OrderStatus.CANCELLED,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("whatsapp_continue_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = if (effectiveWhatsappUnlocked) Icons.AutoMirrored.Rounded.Chat else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (effectiveWhatsappUnlocked) "Continuar por WhatsApp" else "WhatsApp bloqueado hasta confirmar pago",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (!effectiveWhatsappUnlocked && effectiveStatus != OrderStatus.CANCELLED) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRefreshHistory,
                            enabled = !isRefreshingHistory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("verify_order_status_button"),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, PendingAmber)
                        ) {
                            if (isRefreshingHistory) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = PendingAmber)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isRefreshingHistory) "Verificando estado..." else "Verificar confirmación ahora",
                                color = PendingAmber
                            )
                        }
                    }
                }
            }
        }

        // Complete Pre-order Summary
        item {
            val methodLabel = PaymentMethod.fromRaw(activeOrder.paymentMethod).label
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Detalle de la preorden", style = MaterialTheme.typography.titleMedium)
                    Text("Cliente: ${activeOrder.customerName} (${activeOrder.customerPhone})", style = MaterialTheme.typography.bodyMedium)
                    Text("Pago: $methodLabel · ${activeOrder.paymentBank}", style = MaterialTheme.typography.bodyMedium)
                    if (activeOrder.fulfillmentType == FulfillmentType.DELIVERY.rawValue) {
                        Text(
                            "Delivery: ${activeOrder.neighborhood}, ${activeOrder.streetAndNumber}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (activeOrder.deliveryReference.isNotBlank()) {
                            Text("Ref.: ${activeOrder.deliveryReference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Text(
                            "Retiro en local: ${activeOrder.pickupDate} ${activeOrder.pickupTime}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (activeOrder.additionalInstructions.isNotBlank()) {
                        Text("Instrucciones: ${activeOrder.additionalInstructions}", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    activeOrder.items.forEach { line ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${line.quantity}x ${line.productName}", style = MaterialTheme.typography.bodyMedium)
                            Text(formatPyg(line.lineTotalPyg), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    if (activeOrder.deliveryFeePyg > 0L) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal (pizzas)", style = MaterialTheme.typography.bodyMedium)
                            Text(formatPyg(activeOrder.subtotalPyg), style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "Costo de delivery",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = formatPyg(activeOrder.deliveryFeePyg),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleMedium)
                        Text(formatPyg(activeOrder.totalAmountPyg), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    if (!activeOrder.transferReceiptImage.isNullOrBlank()) {
                        val activeThumb = remember(activeOrder.transferReceiptImage) {
                            ReceiptImageHelper.decodeReceiptImageBitmap(activeOrder.transferReceiptImage)?.asImageBitmap()
                        }
                        if (activeThumb != null) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { zoomedReceiptData = activeOrder.transferReceiptImage }
                                    .padding(vertical = 4.dp)
                                    .testTag("detail_receipt_thumbnail"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    bitmap = activeThumb,
                                    contentDescription = "Comprobante de Transferencia (Proof of Transfer)",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column {
                                    Text(
                                        text = "Comprobante de Transferencia (Proof of Transfer)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Tocá para ver en tamaño completo",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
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
private fun OrderCelebrationBanner(
    orderNumber: String,
    customerName: String,
    status: OrderStatus,
    settings: BusinessSettingsModel,
    onOpenTreasureHunt: () -> Unit,
    onOpenSocialQr: () -> Unit,
    onOpenInstagram: () -> Unit
) {
    val firstName = customerName.trim().substringBefore(" ").ifBlank { "Cliente" }
    val statusHeadline = when (status) {
        OrderStatus.PENDING_PAYMENT -> "¡Gracias por tu preferencia, $firstName!"
        OrderStatus.PAYMENT_CONFIRMED -> "¡Gracias por tu preferencia, $firstName!"
        OrderStatus.PREPARING -> "¡Tu pizza ya está en el horno, $firstName!"
        OrderStatus.READY_FOR_PICKUP -> "¡Tu pedido está listo para retirar!"
        OrderStatus.OUT_FOR_DELIVERY -> "¡Tu pedido va en camino!"
        OrderStatus.COMPLETED -> "¡Disfrutá tu ${settings.brandName}, $firstName!"
        OrderStatus.CANCELLED -> "Pedido $orderNumber cancelado"
    }
    val statusSubtitle = when (status) {
        OrderStatus.PENDING_PAYMENT -> "Tu preorden $orderNumber fue registrada con éxito en ${settings.brandName}. Completá la transferencia y seguí cada paso acá."
        OrderStatus.CANCELLED -> "Este pedido fue cancelado. Si tenés consultas podés escribirnos directo por WhatsApp."
        else -> "Confirmamos tu compra en ${settings.brandName}. ¡Gracias por elegir masa madre artesanal!"
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = EspressoDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(EspressoDark, Color(0xFF281B14))
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CheeseSecondary,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = EspressoDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = orderNumber,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = EspressoDark
                        )
                    }
                }

                Surface(
                    color = TomatoPrimary,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = statusHeadline,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = statusSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }

            // Clean Single Google Review QR Callout
            Surface(
                color = CheeseContainer,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.5.dp, CheeseSecondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = TomatoPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = highlightGratisText("P.D.: Dentro de cada pizza te invitamos a usar el QR de Google para contarnos tu experiencia y seguir sumando puntos: sumando la compra de 10 pizzas, una GRATIS."),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = OnCheeseContainer
                        )
                    }
                    Button(
                        onClick = onOpenTreasureHunt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tracker_open_treasure_hunt"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TomatoPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Valorar en Google y Cupón")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenInstagram,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tracker_instagram_button"),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    InstagramLogoIcon(size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = settings.instagramHandle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenSocialQr,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tracker_social_qr_button"),
                    border = BorderStroke(1.dp, CheeseSecondary.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CheeseSecondary)
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Redes y Google", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun OrderHistorySection(
    savedOrders: List<LocalSavedOrder>,
    selectedOrderId: String,
    liveTracker: OrderStatusTrackerModel?,
    isRefreshingHistory: Boolean,
    onSelectOrder: (String) -> Unit,
    onRefreshHistory: () -> Unit,
    onPreviewReceipt: (String) -> Unit = {}
) {
    val dateFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(savedOrders) {
        nowMillis = System.currentTimeMillis()
        while (savedOrders.isNotEmpty()) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Historial de pedidos (${savedOrders.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tocá cualquier pedido para ver detalles y si el admin confirmó el pago.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onRefreshHistory,
                    enabled = !isRefreshingHistory,
                    modifier = Modifier.testTag("refresh_order_history_button")
                ) {
                    if (isRefreshingHistory) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar historial", modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Actualizar")
                }
            }

            savedOrders.forEach { order ->
                val isSelected = order.orderId == selectedOrderId
                val trackerMatch = liveTracker?.takeIf { it.id == order.orderId }
                val effectiveStatus = trackerMatch?.statusEnum() ?: OrderStatus.fromRaw(order.status)
                val isConfirmed = (trackerMatch?.whatsappUnlocked ?: order.whatsappUnlocked) ||
                    (effectiveStatus != OrderStatus.PENDING_PAYMENT && effectiveStatus != OrderStatus.CANCELLED)
                val itemsSummary = order.items.joinToString(", ") { "${it.quantity}x ${it.productName}" }
                val dateLabel = dateFormatter.format(Date(order.createdAtMillis))

                Surface(
                    onClick = { onSelectOrder(order.orderId) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_order_card_${order.orderNumber}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = order.orderNumber,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            OrderStatusBadge(status = effectiveStatus)
                        }

                        Text(
                            text = itemsSummary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val stageMillis = trackerMatch?.updatedAt?.toDate()?.time ?: order.stageUpdatedAtMillis
                        val countdownLabel = formatOrderCountdownLabel(
                            status = effectiveStatus,
                            fulfillmentType = FulfillmentType.fromRaw(order.fulfillmentType),
                            stageStartedAtMillis = stageMillis,
                            nowMillis = nowMillis,
                            etaMinutes = trackerMatch?.etaMinutes ?: 45,
                            trackingNote = trackerMatch?.trackingNote
                        )
                        if (countdownLabel.isNotBlank() && effectiveStatus != OrderStatus.CANCELLED) {
                            Surface(
                                color = if (isConfirmed) WhatsAppGreenContainer else CheeseContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = if (isConfirmed) WhatsAppGreen else OnCheeseContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = countdownLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isConfirmed) WhatsAppGreen else OnCheeseContainer
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isConfirmed) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isConfirmed) WhatsAppGreen else PendingAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when {
                                        effectiveStatus == OrderStatus.CANCELLED -> "Cancelado · $dateLabel"
                                        isConfirmed -> "Confirmado por Admin · $dateLabel"
                                        else -> "Esperando confirmación · $dateLabel"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isConfirmed) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatPyg(order.totalAmountPyg),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (!order.transferReceiptImage.isNullOrBlank()) {
                            val thumbBitmap = remember(order.transferReceiptImage) {
                                ReceiptImageHelper.decodeReceiptImageBitmap(order.transferReceiptImage)?.asImageBitmap()
                            }
                            if (thumbBitmap != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onPreviewReceipt(order.transferReceiptImage) }
                                        .padding(top = 4.dp)
                                        .testTag("history_receipt_thumb_${order.orderNumber}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        bitmap = thumbBitmap,
                                        contentDescription = "Proof of Transfer de ${order.orderNumber}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Receipt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Proof of Transfer · Tocá para ampliar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PizzaClubPointsCard(
    loyaltyState: LoyaltyProgramState,
    savedOrders: List<LocalSavedOrder>,
    onCopyCoupon: (String) -> Unit,
    onRedeemReward: () -> Unit
) {
    val goal = LoyaltyProgramCalculator.LOYALTY_GOAL
    val points = loyaltyState.balance
    val hasUnlockedReward = points >= goal && !loyaltyState.activeCouponCode.isNullOrBlank()
    val progress = if (hasUnlockedReward) 1f else (points.coerceIn(0, goal).toFloat() / goal.toFloat())
    val remaining = if (hasUnlockedReward) 0 else (goal - points).coerceAtLeast(0)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = CheeseContainer),
        border = BorderStroke(1.dp, CheeseSecondary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pizza_club_points_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = TomatoPrimary,
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "OnePizza Club Points",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnCheeseContainer
                        )
                        Text(
                            text = highlightGratisText("Sumando la compra de 10 pizzas, una GRATIS"),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnCheeseContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Surface(
                    color = EspressoDark,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "$points pts",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = CheeseSecondary,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("pizza_club_points_balance")
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = TomatoPrimary,
                trackColor = Color.White.copy(alpha = 0.65f)
            )

            Text(
                text = highlightGratisText(
                    if (hasUnlockedReward) {
                        "¡Alcanzaste $goal puntos! Ya tenés una pizza GRATIS esperándote en tu próximo pedido o por WhatsApp."
                    } else {
                        "Te faltan $remaining ${if (remaining == 1) "pizza" else "pizzas"} para disfrutar tu pizza GRATIS. Te invitamos a sumar puntos con tu valoración en Google desde el QR de tu caja."
                    }
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = OnCheeseContainer
            )

            if (!loyaltyState.googleReviewCouponCode.isNullOrBlank()) {
                Surface(
                    color = Color.White.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⭐ Bonus Google Reseña: ${loyaltyState.googleReviewCouponCode} (+${loyaltyState.googleReviewBonusPoints} pt sumado)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EspressoDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (hasUnlockedReward) {
                val couponCode = loyaltyState.activeCouponCode!!
                Surface(
                    color = EspressoDark,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loyalty_coupon_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = highlightGratisText("Cupón 10+1 · 1 pizza GRATIS"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = couponCode,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CheeseSecondary,
                                    modifier = Modifier.testTag("loyalty_coupon_code")
                                )
                            }
                            IconButton(
                                onClick = { onCopyCoupon(couponCode) },
                                modifier = Modifier.testTag("copy_loyalty_coupon_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copiar cupón",
                                    tint = CheeseSecondary
                                )
                            }
                        }
                        Button(
                            onClick = onRedeemReward,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("redeem_loyalty_reward_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Canjear por WhatsApp (Compra +1)")
                        }
                    }
                }
            }

            if (loyaltyState.redeemedCoupons.isNotEmpty()) {
                HorizontalDivider(color = CheeseSecondary.copy(alpha = 0.6f))
                Text(
                    text = "Cupones canjeados",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = OnCheeseContainer
                )
                loyaltyState.redeemedCoupons.take(2).forEach { redeemed ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎟️ ${redeemed.code}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = OnCheeseContainer
                        )
                        Text(
                            text = "-${redeemed.pointsCost} pts · Canjeado",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhatsAppGreen
                        )
                    }
                }
            }

            val recentEarned = savedOrders
                .filter { it.status != OrderStatus.CANCELLED.rawValue }
                .take(3)
            if (recentEarned.isNotEmpty()) {
                HorizontalDivider(color = CheeseSecondary.copy(alpha = 0.6f))
                recentEarned.forEach { order ->
                    val qty = order.items.sumOf { it.quantity.toInt().coerceAtLeast(0) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${order.orderNumber} ($qty ${if (qty == 1) "pizza" else "pizzas"})",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnCheeseContainer.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "+$qty pts",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = WhatsAppGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderAlertsStatusBanner(
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (notificationsEnabled) WhatsAppGreenContainer else PendingAmberContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (notificationsEnabled) WhatsAppGreen.copy(alpha = 0.45f) else PendingAmber.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_alerts_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (notificationsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = if (notificationsEnabled) WhatsAppGreen else PendingAmber,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (notificationsEnabled) {
                        "Alertas y sonido activos"
                    } else {
                        "Activá las notificaciones locales"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (notificationsEnabled) WhatsAppGreen else PendingAmber
                )
                Text(
                    text = if (notificationsEnabled) {
                        "Te avisamos con sonido cuando confirmen tu pago o tu pedido salga en camino."
                    } else {
                        "Enterate al instante cuando confirmen tu pago o salga tu delivery, incluso sin mirar la pantalla."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!notificationsEnabled) {
                Button(
                    onClick = onEnableNotifications,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("enable_order_notifications_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PendingAmber,
                        contentColor = Color.White
                    )
                ) {
                    Text("Activar")
                }
            }
        }
    }
}
