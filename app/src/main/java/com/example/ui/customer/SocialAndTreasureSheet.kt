package com.example.ui.customer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.BusinessSettingsModel
import com.example.data.GoogleReviewCouponResult
import com.example.data.GoogleReviewRewardHelper
import com.example.data.buildBoxWebQrUrl
import com.example.data.instagramProfileUrl
import com.example.ui.components.GoogleLogoIcon
import com.example.ui.components.InstagramLogoIcon
import com.example.ui.components.QrBoxScannerView
import com.example.ui.components.QrCodeCard
import com.example.ui.components.SocialSection
import com.example.ui.components.WhatsAppLogoIcon
import com.example.ui.components.highlightGratisText
import com.example.ui.theme.CheeseContainer
import com.example.ui.theme.CheeseSecondary
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.OnCheeseContainer
import com.example.ui.theme.TomatoPrimary
import com.example.ui.theme.WhatsAppGreen
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialAndTreasureBottomSheet(
    settings: BusinessSettingsModel,
    initialTab: Int,
    onClaimGoogleReview: ((Int, (GoogleReviewCouponResult) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = settings.brandName,
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar")
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("QR Valoración Google") },
                    icon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Redes y Google") },
                    icon = { Icon(Icons.Rounded.Share, contentDescription = null) }
                )
            }

            if (selectedTab == 0) {
                GoogleReviewQrExperience(
                    settings = settings,
                    onClaimGoogleReview = onClaimGoogleReview
                )
            } else {
                SocialAndQrHub(settings = settings)
            }
        }
    }
}

@Composable
private fun GoogleReviewQrExperience(
    settings: BusinessSettingsModel,
    onClaimGoogleReview: ((Int, (GoogleReviewCouponResult) -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedStars by remember { mutableIntStateOf(5) }
    var openedGooglePage by remember { mutableStateOf(false) }
    var reviewCouponResult by remember { mutableStateOf<GoogleReviewCouponResult?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val reviewUrl = remember(settings) { buildBoxWebQrUrl(settings) }

    fun openGoogleReviews() {
        openedGooglePage = true
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(reviewUrl)))
        } catch (_: Exception) {
            Toast.makeText(context, "Buscá ${settings.brandName} en Google", Toast.LENGTH_SHORT).show()
        }
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = EspressoDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(EspressoDark, Color(0xFF2D1E16))
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = CheeseSecondary,
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleLogoIcon(size = 22.dp)
                    }
                }
                Column {
                    Text(
                        text = "Valoranos en Google y sumá cupones",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CheeseSecondary
                    )
                    Text(
                        text = "QR único directo a Google Reseñas",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Text(
                text = highlightGratisText("Dentro de cada pizza te invitamos a usar nuestro QR de Google para compartir tu opinión y acumular puntos: sumando la compra de 10 pizzas, una GRATIS."),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = CheeseContainer),
        border = BorderStroke(1.5.dp, CheeseSecondary)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoogleLogoIcon(size = 20.dp)
                Text(
                    text = "1. Abrí Google y dejá tu valoración",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = EspressoDark
                )
            }

            Button(
                onClick = { openGoogleReviews() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_google_review_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TomatoPrimary,
                    contentColor = Color.White
                )
            ) {
                GoogleLogoIcon(size = 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(if (openedGooglePage) "Google abierto ✓ (Volver a abrir)" else "Ir directo a Valorar en Google")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                (1..5).forEach { star ->
                    IconButton(
                        onClick = { selectedStars = star },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (star <= selectedStars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "$star estrellas",
                            tint = if (star <= selectedStars) TomatoPrimary else OnCheeseContainer.copy(alpha = 0.5f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            if (reviewCouponResult == null) {
                Button(
                    onClick = {
                        if (onClaimGoogleReview != null) {
                            onClaimGoogleReview(selectedStars) { res ->
                                reviewCouponResult = res
                            }
                        } else {
                            reviewCouponResult = GoogleReviewCouponResult(
                                couponCode = GoogleReviewRewardHelper.generateCouponCode(selectedStars),
                                stars = selectedStars,
                                rewardDescription = GoogleReviewRewardHelper.rewardDescriptionForStars(selectedStars),
                                bonusPointsAwarded = 1
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_google_review_coupon_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EspressoDark, contentColor = CheeseSecondary)
                ) {
                    Text("2. Confirmar $selectedStars★ y Acumular (+1 pt 10+1)")
                }
            } else {
                val gRes = reviewCouponResult!!
                Surface(
                    color = EspressoDark,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "⭐ CUPÓN GOOGLE ${gRes.stars}★: ${gRes.couponCode}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CheeseSecondary
                        )
                        Text(
                            text = gRes.rewardDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Cupón Google", gRes.couponCode))
                                    Toast.makeText(context, "Cupón ${gRes.couponCode} copiado", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                border = BorderStroke(1.dp, CheeseSecondary)
                            ) {
                                Text("Copiar", color = CheeseSecondary)
                            }
                            Button(
                                onClick = {
                                    val waMsg = "⭐ *VALORACIÓN EN GOOGLE (${gRes.stars}★) — OnePizza Club*\n" +
                                        "🎟️ Cupón: *${gRes.couponCode}*\n" +
                                        "🎁 Acumulando puntos: sumando la compra de 10 pizzas, una *GRATIS*."
                                    val url = "https://wa.me/${settings.whatsappNumber}?text=${URLEncoder.encode(waMsg, "UTF-8")}"
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White)
                            ) {
                                WhatsAppLogoIcon(size = 16.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Usar en WA")
                            }
                        }
                    }
                }
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "¿Tenés el QR de tu caja?",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Escanealo acá y se abre directo en la valoración de Google.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            QrBoxScannerView(
                onQrScanned = { rawQr ->
                    val scanned = rawQr.trim()
                    if (scanned.startsWith("http://", ignoreCase = true) || scanned.startsWith("https://", ignoreCase = true)) {
                        scanError = null
                        openedGooglePage = true
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(scanned)))
                        } catch (_: Exception) {
                            openGoogleReviews()
                        }
                    } else if (scanned.uppercase().contains("PIZZACLUB") || scanned.uppercase().contains("GOOGLE")) {
                        scanError = null
                        openGoogleReviews()
                    } else {
                        scanError = "Escaneá el QR de Google que vino en tu caja de ${settings.brandName}."
                    }
                },
                onScanError = { msg -> scanError = msg }
            )
            if (!scanError.isNullOrBlank()) {
                Text(
                    text = scanError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SocialAndQrHub(settings: BusinessSettingsModel) {
    val context = LocalContext.current
    val waUrl = "https://wa.me/${settings.whatsappNumber}"
    val igUrl = instagramProfileUrl(settings.instagramHandle)
    val reviewUrl = remember(settings) { buildBoxWebQrUrl(settings) }
    val shareUrl = settings.pwaInstallUrl.trim().ifBlank { "https://gen-lang-client-0684931110.web.app" }

    SocialSection(
        instagramHandle = settings.instagramHandle,
        whatsappNumber = settings.whatsappNumber,
        brandName = settings.brandName
    )

    // Single Scannable QR Card → Direct Google Review
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = CheeseContainer),
        border = BorderStroke(1.5.dp, CheeseSecondary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrCodeCard(
                content = reviewUrl,
                contentDescription = "QR único directo a valoración en Google de ${settings.brandName}",
                size = 118.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoogleLogoIcon(size = 20.dp)
                    Text("QR Valoración Google", style = MaterialTheme.typography.titleMedium, color = OnCheeseContainer)
                }
                Text(
                    text = highlightGratisText("Te invitamos a dejarnos tu opinión en Google y sumar puntos: sumando la compra de 10 pizzas, una GRATIS."),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnCheeseContainer
                )
                Button(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(reviewUrl)))
                        } catch (_: Exception) { }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EspressoDark, contentColor = Color.White)
                ) {
                    Text("Valorar en Google")
                }
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Accesos directos", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(igUrl))) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TomatoPrimary, contentColor = Color.White)
                ) {
                    InstagramLogoIcon(size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Instagram")
                }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    WhatsAppLogoIcon(size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", color = WhatsAppGreen)
                }
            }
            OutlinedButton(
                onClick = {
                    val shareText = "🍕 ¡Pedí en ${settings.brandName} (${settings.deliveryCity})! $shareUrl · Sumando la compra de 10 pizzas, una GRATIS."
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "${settings.brandName} App")
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Compartir ${settings.brandName}"))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_cross_platform_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Compartir Link Web")
            }
        }
    }
}
