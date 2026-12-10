package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeliveryMessageModel
import com.example.data.FulfillmentType
import com.example.data.OrderStatus
import com.example.data.OrderStatusTrackerModel
import com.example.data.ReceiptImageHelper
import com.example.data.formatOrderCountdownLabel
import com.example.data.formatPyg
import kotlinx.coroutines.delay
import com.example.ui.theme.CheeseContainer
import com.example.ui.theme.CheeseSecondary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueContainer
import com.example.ui.theme.OnCheeseContainer
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer
import com.example.ui.theme.TomatoPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@DrawableRes
fun pizzaDrawableForKey(imageKey: String): Int = when (imageKey.trim().lowercase()) {
    "pepperoni" -> R.drawable.img_pizza_pepperoni
    "mozzarella" -> R.drawable.img_pizza_mozzarella
    "four_cheeses" -> R.drawable.img_pizza_four_cheeses
    "chicken_catupiry" -> R.drawable.img_pizza_chicken_catupiry
    "ham_cheese" -> R.drawable.img_pizza_ham_cheese
    "calabresa" -> R.drawable.img_pizza_calabresa
    "napolitana" -> R.drawable.img_pizza_napolitana
    "fugazzeta" -> R.drawable.img_pizza_fugazzeta
    "vegetariana" -> R.drawable.img_pizza_vegetariana
    "prosciutto_arugula" -> R.drawable.img_pizza_prosciutto_arugula
    "truffle_mushroom" -> R.drawable.img_pizza_truffle_mushroom
    "pesto_burrata" -> R.drawable.img_pizza_pesto_burrata
    else -> R.drawable.img_hero_pizzeria
}

@Composable
fun PizzaProductImage(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val customBitmap = remember(imageKey) {
        if (imageKey.startsWith("data:image/", ignoreCase = true)) {
            ReceiptImageHelper.decodeReceiptImageBitmap(imageKey)?.asImageBitmap()
        } else {
            null
        }
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = pizzaDrawableForKey(imageKey)),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun OrderStatusBadge(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        OrderStatus.PENDING_PAYMENT -> Triple(PendingAmberContainer, PendingAmber, Icons.Rounded.Schedule)
        OrderStatus.PAYMENT_CONFIRMED -> Triple(WhatsAppGreenContainer, WhatsAppGreen, Icons.Rounded.Verified)
        OrderStatus.PREPARING -> Triple(CheeseContainer, OnCheeseContainer, Icons.Rounded.LocalFireDepartment)
        OrderStatus.READY_FOR_PICKUP -> Triple(InfoBlueContainer, InfoBlue, Icons.Rounded.Storefront)
        OrderStatus.OUT_FOR_DELIVERY -> Triple(InfoBlueContainer, InfoBlue, Icons.Rounded.DeliveryDining)
        OrderStatus.COMPLETED -> Triple(WhatsAppGreenContainer, WhatsAppGreen, Icons.Rounded.CheckCircle)
        OrderStatus.CANCELLED -> Triple(DangerRedContainer, DangerRed, Icons.Rounded.Cancel)
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.labelEs,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OrderProgressStepper(
    status: OrderStatus,
    fulfillmentType: FulfillmentType,
    modifier: Modifier = Modifier,
    stageUpdatedAtMillis: Long = System.currentTimeMillis(),
    etaMinutes: Int = 45,
    trackingNote: String? = null
) {
    if (status == OrderStatus.CANCELLED) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = DangerRedContainer,
            shape = MaterialTheme.shapes.medium
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Cancel, contentDescription = null, tint = DangerRed)
                Text(
                    text = "Este pedido fue cancelado.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = DangerRed
                )
            }
        }
        return
    }

    val steps = listOf(
        Triple("Preorden", Icons.AutoMirrored.Rounded.ReceiptLong, "Recibida"),
        Triple("Pago OK", Icons.Rounded.Verified, "Itaú OK"),
        Triple("Horno", Icons.Rounded.LocalFireDepartment, "Masa madre"),
        Triple(
            if (fulfillmentType == FulfillmentType.DELIVERY) "En camino" else "Retiro",
            if (fulfillmentType == FulfillmentType.DELIVERY) Icons.Rounded.DeliveryDining else Icons.Rounded.Storefront,
            if (fulfillmentType == FulfillmentType.DELIVERY) "Delivery" else "En local"
        ),
        Triple("Listo", Icons.Rounded.CheckCircle, "Disfrutalo")
    )
    val currentStep = status.stepIndex.coerceIn(0, 4)
    val animatedProgress by animateFloatAsState(
        targetValue = (currentStep + 1) / 5f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "orderProgress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasActiveCountdown = status == OrderStatus.PAYMENT_CONFIRMED ||
        status == OrderStatus.PREPARING ||
        status == OrderStatus.OUT_FOR_DELIVERY
    LaunchedEffect(status, stageUpdatedAtMillis) {
        nowMillis = System.currentTimeMillis()
        while (hasActiveCountdown) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val liveEtaCopy = formatOrderCountdownLabel(
        status = status,
        fulfillmentType = fulfillmentType,
        stageStartedAtMillis = stageUpdatedAtMillis,
        nowMillis = nowMillis,
        etaMinutes = etaMinutes,
        trackingNote = trackingNote
    )

    val accentColor = if (currentStep >= 1) WhatsAppGreen else TomatoPrimary

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = if (currentStep >= 1) WhatsAppGreenContainer else CheeseContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = if (currentStep >= 1) WhatsAppGreen else OnCheeseContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = liveEtaCopy,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (currentStep >= 1) WhatsAppGreen else OnCheeseContainer
                )
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
            strokeCap = StrokeCap.Round
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            steps.forEachIndexed { index, (label, icon, sub) ->
                val completed = index < currentStep || (index == 4 && currentStep == 4)
                val isActive = index == currentStep && currentStep < 4
                val reached = index <= currentStep
                val dotColor = if (reached) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .scale(if (isActive) pulseScale else 1f)
                            .clip(CircleShape)
                            .background(dotColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (completed) Icons.Rounded.Check else icon,
                            contentDescription = label,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ItauTransferCard(
    bankName: String,
    paymentAlias: String,
    totalAmountPyg: Long,
    orderNumber: String,
    onCopyAlias: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f), MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = CheeseContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = "Banco para transferencia",
                            tint = OnCheeseContainer
                        )
                    }
                }
                Column {
                    Text(
                        text = "Datos para Transferencia Bancaria",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pedido $orderNumber",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            TransferDetailRow("Banco", bankName)
            Spacer(Modifier.height(6.dp))
            TransferDetailRow("Alias", paymentAlias)
            Spacer(Modifier.height(6.dp))
            TransferDetailRow("Monto exacto", formatPyg(totalAmountPyg), highlight = true)

            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = onCopyAlias,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("copy_alias_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copiar alias ($paymentAlias)", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TransferDetailRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun GoogleSignInActionButton(
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("google_sign_in_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Text(
                text = "Iniciar sesión con Google",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun AppleSignInActionButton(
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("apple_sign_in_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF111111),
            contentColor = Color.White
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.PhoneIphone,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Iniciar sesión con Apple",
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun BiometricSignInActionButton(
    label: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("biometric_sign_in_button"),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(
            imageVector = Icons.Rounded.Face,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MetricPill(
    icon: ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(15.dp))
            Text(text = text, style = MaterialTheme.typography.labelMedium, color = contentColor)
        }
    }
}

@Composable
fun LiveDeliveryMotoTrackerCard(
    orderNumber: String,
    status: OrderStatus,
    fulfillmentType: FulfillmentType,
    tracker: OrderStatusTrackerModel?,
    stageUpdatedAtMillis: Long,
    onOpenDriverMaps: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    if (status == OrderStatus.CANCELLED) return

    val defaultProgress = when (status) {
        OrderStatus.PENDING_PAYMENT -> 8
        OrderStatus.PAYMENT_CONFIRMED -> 22
        OrderStatus.PREPARING -> 45
        OrderStatus.READY_FOR_PICKUP -> 85
        OrderStatus.OUT_FOR_DELIVERY -> 72
        OrderStatus.COMPLETED -> 100
        OrderStatus.CANCELLED -> 0
    }
    val effectiveProgress = (tracker?.deliveryProgress?.takeIf { it > 0 } ?: defaultProgress).coerceIn(0, 100)
    val animatedMotoFraction by animateFloatAsState(
        targetValue = effectiveProgress / 100f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "motoProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "motoPulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "motoPulseScale"
    )

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(status, stageUpdatedAtMillis) {
        nowMillis = System.currentTimeMillis()
        while (status != OrderStatus.COMPLETED) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val etaMinutes = tracker?.etaMinutes ?: 45
    val countdownCopy = formatOrderCountdownLabel(
        status = status,
        fulfillmentType = fulfillmentType,
        stageStartedAtMillis = stageUpdatedAtMillis,
        nowMillis = nowMillis,
        etaMinutes = etaMinutes,
        trackingNote = tracker?.trackingNote
    )

    val driverLat = tracker?.driverLat
    val driverLng = tracker?.driverLng
    val hasGps = driverLat != null && driverLng != null
    val driverName = tracker?.driverName?.ifBlank { null } ?: "Repartidor OnePizza"

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = EspressoDark),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_moto_tracker_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(EspressoDark, Color(0xFF261913))
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (status == OrderStatus.OUT_FOR_DELIVERY) WhatsAppGreen else TomatoPrimary,
                        shape = CircleShape,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (fulfillmentType == FulfillmentType.DELIVERY) Icons.Rounded.TwoWheeler else Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (fulfillmentType == FulfillmentType.DELIVERY) {
                                "Seguimiento en vivo · Moto"
                            } else {
                                "Seguimiento en vivo · Local"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "$driverName · $orderNumber",
                            style = MaterialTheme.typography.labelSmall,
                            color = CheeseSecondary
                        )
                    }
                }

                Surface(
                    color = if (hasGps) WhatsAppGreen else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (hasGps) "GPS EN VIVO · $effectiveProgress%" else "$effectiveProgress% ruta",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Live Route Road Canvas + Moving Motorcycle
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1F1612))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp)
            ) {
                val trackWidthDp = maxWidth
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val yMid = size.height * 0.56f
                    val startX = 24.dp.toPx()
                    val endX = (size.width - 24.dp.toPx()).coerceAtLeast(startX + 10f)
                    val currentX = startX + (endX - startX) * animatedMotoFraction

                    // Subtle grid lines for map-like depth
                    drawLine(
                        color = Color.White.copy(alpha = 0.05f),
                        start = Offset(0f, yMid - 22.dp.toPx()),
                        end = Offset(size.width, yMid - 22.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.05f),
                        start = Offset(0f, yMid + 22.dp.toPx()),
                        end = Offset(size.width, yMid + 22.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Base dashed road
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(startX, yMid),
                        end = Offset(endX, yMid),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                    )

                    // Completed live route
                    drawLine(
                        color = if (status == OrderStatus.OUT_FOR_DELIVERY || status == OrderStatus.COMPLETED) WhatsAppGreen else TomatoPrimary,
                        start = Offset(startX, yMid),
                        end = Offset(currentX, yMid),
                        strokeWidth = 7.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Origin & Destination dots
                    drawCircle(
                        color = CheeseSecondary,
                        radius = 7.dp.toPx(),
                        center = Offset(startX, yMid)
                    )
                    drawCircle(
                        color = if (effectiveProgress >= 95) WhatsAppGreen else Color.White.copy(alpha = 0.65f),
                        radius = 7.dp.toPx(),
                        center = Offset(endX, yMid)
                    )
                }

                // Store Marker
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Local",
                        style = MaterialTheme.typography.labelSmall,
                        color = CheeseSecondary
                    )
                }

                // Destination Marker
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (fulfillmentType == FulfillmentType.DELIVERY) "Tu casa" else "Retiro",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                // Animated Moto Marker
                val usableWidth = (trackWidthDp - 48.dp).coerceAtLeast(24.dp)
                val xOffset = usableWidth * animatedMotoFraction
                Box(
                    modifier = Modifier
                        .offset(x = xOffset, y = 12.dp)
                        .size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .scale(pulseRadius)
                            .clip(CircleShape)
                            .background(
                                (if (status == OrderStatus.OUT_FOR_DELIVERY) WhatsAppGreen else CheeseSecondary)
                                    .copy(alpha = 0.30f)
                            )
                    )
                    Surface(
                        color = if (status == OrderStatus.OUT_FOR_DELIVERY) WhatsAppGreen else TomatoPrimary,
                        shape = CircleShape,
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (fulfillmentType == FulfillmentType.DELIVERY) Icons.Rounded.TwoWheeler else Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Posición actual del pedido",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = CheeseSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = countdownCopy,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }

            if (hasGps && driverLat != null && driverLng != null) {
                OutlinedButton(
                    onClick = { onOpenDriverMaps(driverLat, driverLng) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("tracker_open_driver_maps_button"),
                    border = BorderStroke(1.dp, CheeseSecondary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CheeseSecondary)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Ver moto en Google Maps (${String.format(Locale.US, "%.4f, %.4f", driverLat, driverLng)})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeliveryChatCard(
    orderNumber: String,
    messages: List<DeliveryMessageModel>,
    viewerRole: String,
    quickReplies: List<String>,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "delivery"
) {
    var draftText by remember(orderNumber) { mutableStateOf("") }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_chat_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TwoWheeler,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (viewerRole == "DRIVER") {
                                "Chat en vivo con el cliente ($orderNumber)"
                            } else {
                                "Chat en vivo con tu Delivery"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Coordiná portón, timbre o ubicación en tiempo real",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = WhatsAppGreenContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${messages.size} msj",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = WhatsAppGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (messages.isEmpty()) {
                        Text(
                            text = if (viewerRole == "DRIVER") {
                                "Todavía no hay mensajes. Avisale al cliente cuando salgas con la pizza."
                            } else {
                                "Escribile al repartidor cualquier indicación (portón, timbre, piso o referencia)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        messages.takeLast(12).forEach { msg ->
                            val isSelf = msg.senderRole == viewerRole
                            val bubbleBg = when {
                                msg.senderRole == "DRIVER" && isSelf -> EspressoDark
                                msg.senderRole == "DRIVER" -> CheeseContainer
                                isSelf -> TomatoPrimary
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val bubbleFg = when {
                                msg.senderRole == "DRIVER" && isSelf -> Color.White
                                msg.senderRole == "DRIVER" -> OnCheeseContainer
                                isSelf -> Color.White
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = bubbleBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = if (!isSelf && msg.senderRole != "DRIVER") {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = "${msg.senderName.ifBlank { if (msg.senderRole == "DRIVER") "Repartidor" else "Cliente" }} · ${timeFormatter.format(Date(msg.createdAtMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = bubbleFg.copy(alpha = 0.78f)
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = msg.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = bubbleFg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (quickReplies.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickReplies.forEach { reply ->
                        AssistChip(
                            onClick = { onSendMessage(reply) },
                            label = { Text(reply, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(38.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it.take(400) },
                    placeholder = { Text("Escribí un mensaje...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_chat_input")
                )
                Button(
                    onClick = {
                        val toSend = draftText.trim()
                        if (toSend.isNotBlank()) {
                            onSendMessage(toSend)
                            draftText = ""
                        }
                    },
                    enabled = draftText.trim().isNotEmpty(),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("${testTagPrefix}_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Enviar mensaje",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

fun highlightGratisText(
    text: String,
    highlightForeground: Color = DangerRed,
    highlightBackground: Color = CheeseSecondary
): AnnotatedString = buildAnnotatedString {
    val keyword = "GRATIS"
    var startIndex = 0
    while (startIndex < text.length) {
        val matchIndex = text.indexOf(keyword, startIndex = startIndex, ignoreCase = false)
        if (matchIndex < 0) {
            append(text.substring(startIndex))
            break
        }
        if (matchIndex > startIndex) {
            append(text.substring(startIndex, matchIndex))
        }
        withStyle(
            SpanStyle(
                fontWeight = FontWeight.ExtraBold,
                color = highlightForeground,
                background = highlightBackground
            )
        ) {
            append(keyword)
        }
        startIndex = matchIndex + keyword.length
    }
}

