package com.example.ui.customer

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.FulfillmentType
import com.example.data.LoyaltyProgramCalculator
import com.example.data.LoyaltyProgramState
import com.example.data.PaymentMethod
import com.example.data.PreparationMode
import com.example.data.ReceiptImageHelper
import com.example.data.formatPyg
import com.example.ui.components.highlightGratisText
import com.example.ui.theme.CheeseContainer
import com.example.ui.theme.CheeseSecondary
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.OnCheeseContainer
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenContainer
import com.example.viewmodel.CartStateCalculator
import com.example.viewmodel.CatalogUiState
import com.example.viewmodel.CheckoutFormState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CheckoutScreen(
    catalogState: CatalogUiState.Ready,
    form: CheckoutFormState,
    isSubmitting: Boolean,
    submitError: String?,
    onUpdateForm: ((CheckoutFormState) -> CheckoutFormState) -> Unit,
    onSubmitOrder: () -> Unit,
    onBack: () -> Unit,
    loyaltyState: LoyaltyProgramState = LoyaltyProgramState(),
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val selectedItems = catalogState.items.filter { it.cartQuantity > 0 }
    val paidPizzasCount = selectedItems.sumOf { it.cartQuantity }
    val hasLoyaltyRewardAvailable = loyaltyState.balance >= LoyaltyProgramCalculator.LOYALTY_GOAL &&
        !loyaltyState.activeCouponCode.isNullOrBlank()
    val canApplyFreePizza = hasLoyaltyRewardAvailable &&
        LoyaltyProgramCalculator.hasMinimumPaidPizzaForFreeReward(paidPizzasCount)
    val selectedGiftProduct = catalogState.items.firstOrNull { it.product.id == form.freeGiftProductId }?.product
        ?: catalogState.items.firstOrNull()?.product

    var showReceiptPreviewDialog by remember { mutableStateOf(false) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val encoded = ReceiptImageHelper.bitmapToReceiptDataUri(bitmap)
            if (!encoded.isNullOrBlank()) {
                onUpdateForm { it.copy(transferReceiptImage = encoded) }
            } else {
                Toast.makeText(context, "No se pudo procesar la foto del comprobante.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            takePhotoLauncher.launch(null)
        } else {
            Toast.makeText(
                context,
                "Permiso de cámara denegado. Podés elegir la foto desde tu galería.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = ReceiptImageHelper.uriToReceiptDataUri(context, uri)
            if (!encoded.isNullOrBlank()) {
                onUpdateForm { it.copy(transferReceiptImage = encoded) }
            } else {
                Toast.makeText(context, "No se pudo cargar la imagen seleccionada.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val receiptBitmap = remember(form.transferReceiptImage) {
        ReceiptImageHelper.decodeReceiptImageBitmap(form.transferReceiptImage)?.asImageBitmap()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Confirmar Preorden", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver al menú")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Order Summary Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Resumen de tu pedido", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Preparación: ${form.preparationMode.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    selectedItems.forEach { item ->
                        val unitPrice = CartStateCalculator.unitPriceFor(item.product, form.preparationMode)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.cartQuantity}x ${item.product.name} (${formatPyg(unitPrice)})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = formatPyg(unitPrice * item.cartQuantity),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    if (form.applyLoyaltyFreePizza && canApplyFreePizza && selectedGiftProduct != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "+1x ${selectedGiftProduct.name} (PREMIO 10+1)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = WhatsAppGreen
                            )
                            Text(
                                text = "GRATIS",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = WhatsAppGreen
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal (pizzas)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = formatPyg(catalogState.subtotalPyg),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (form.fulfillmentType == FulfillmentType.DELIVERY) {
                                "Costo de delivery"
                            } else {
                                "Envío (retiro en local)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (form.fulfillmentType == FulfillmentType.DELIVERY) MaterialTheme.colorScheme.onSurface else WhatsAppGreen
                        )
                        Text(
                            text = if (form.fulfillmentType == FulfillmentType.DELIVERY) {
                                formatPyg(catalogState.deliveryFeePyg)
                            } else {
                                "Gs. 0"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (form.fulfillmentType == FulfillmentType.DELIVERY) MaterialTheme.colorScheme.onSurface else WhatsAppGreen
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total a transferir / pagar", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = formatPyg(catalogState.totalWithDeliveryPyg),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (hasLoyaltyRewardAvailable) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = CheeseContainer),
                    border = BorderStroke(1.5.dp, CheeseSecondary),
                    modifier = Modifier.testTag("checkout_loyalty_10_plus_1_card")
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = OnCheeseContainer)
                                Column {
                                    Text(
                                        text = highlightGratisText("Premio 10+1: ¡1 pizza GRATIS!"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = OnCheeseContainer
                                    )
                                    Text(
                                        text = "Tenés ${loyaltyState.balance} pts · Cupón ${loyaltyState.activeCouponCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnCheeseContainer
                                    )
                                }
                            }
                            Switch(
                                checked = form.applyLoyaltyFreePizza && canApplyFreePizza,
                                onCheckedChange = { checked ->
                                    onUpdateForm { it.copy(applyLoyaltyFreePizza = checked) }
                                },
                                enabled = canApplyFreePizza,
                                modifier = Modifier.testTag("checkout_apply_free_pizza_switch")
                            )
                        }
                        Text(
                            text = highlightGratisText("Sumando la compra de 10 pizzas ya ganaste una pizza GRATIS para disfrutar en este pedido."),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnCheeseContainer
                        )
                        if (form.applyLoyaltyFreePizza && canApplyFreePizza) {
                            Text(
                                text = "Elegí el sabor de tu pizza gratis:",
                                style = MaterialTheme.typography.labelLarge,
                                color = EspressoDark
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                catalogState.items.forEach { catItem ->
                                    val selectedGift = (form.freeGiftProductId == catItem.product.id) ||
                                        (selectedGiftProduct?.id == catItem.product.id && form.freeGiftProductId.isBlank())
                                    FilterChip(
                                        selected = selectedGift,
                                        onClick = { onUpdateForm { it.copy(freeGiftProductId = catItem.product.id) } },
                                        label = { Text(catItem.product.name) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Preparation Mode Switch (Cooked vs Uncooked)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cocción de tus pizzas", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PreparationMode.entries.forEach { mode ->
                        val isSelected = form.preparationMode == mode
                        val isCooked = mode == PreparationMode.READY_TO_EAT
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(66.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clickable { onUpdateForm { it.copy(preparationMode = mode) } }
                                .testTag("checkout_prep_${mode.name.lowercase()}"),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isCooked) "Cocinada" else "Sin cocinar",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isCooked) "Gs. 40.000 c/u" else "Gs. 35.000 c/u",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCooked) MaterialTheme.colorScheme.primary else WhatsAppGreen
                                )
                            }
                        }
                    }
                }
            }

            // Delivery or Pickup Switch
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Modalidad de entrega", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FulfillmentType.entries.forEach { type ->
                        val isSelected = form.fulfillmentType == type
                        val isDelivery = type == FulfillmentType.DELIVERY
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(66.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clickable { onUpdateForm { it.copy(fulfillmentType = type) } }
                                .testTag("fulfillment_${type.rawValue.lowercase()}"),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isDelivery) Icons.Rounded.DeliveryDining else Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isDelivery) "Con Delivery" else "Retirar en el local",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isDelivery) {
                                            "+ ${formatPyg(catalogState.settings.deliveryFeePyg)} envío"
                                        } else {
                                            "Sin costo de envío"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Customer Info Fields (No registration required)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Tus datos (sin registro)", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = form.customerName,
                        onValueChange = { v -> onUpdateForm { it.copy(customerName = v) } },
                        label = { Text("Nombre y apellido *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_name_input")
                    )

                    OutlinedTextField(
                        value = form.customerPhone,
                        onValueChange = { v -> onUpdateForm { it.copy(customerPhone = v) } },
                        label = { Text("Teléfono / WhatsApp *") },
                        placeholder = { Text("Ej: 0981 123 456") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )

                    if (form.fulfillmentType == FulfillmentType.DELIVERY) {
                        OutlinedTextField(
                            value = form.desiredDate,
                            onValueChange = { v -> onUpdateForm { it.copy(desiredDate = v) } },
                            label = { Text("Fecha deseada de entrega *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = form.neighborhood,
                            onValueChange = { v -> onUpdateForm { it.copy(neighborhood = v) } },
                            label = { Text("Barrio (${catalogState.settings.deliveryCity}) *") },
                            placeholder = { Text("Ej: Área 1, Boquerón, Paraná Country Club") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_neighborhood_input")
                        )
                        OutlinedTextField(
                            value = form.streetAndNumber,
                            onValueChange = { v -> onUpdateForm { it.copy(streetAndNumber = v) } },
                            label = { Text("Calle y número de casa *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_street_input")
                        )
                        OutlinedTextField(
                            value = form.deliveryReference,
                            onValueChange = { v -> onUpdateForm { it.copy(deliveryReference = v) } },
                            label = { Text("Referencia para el repartidor") },
                            placeholder = { Text("Ej: Portón negro, frente a la plaza") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = form.googleMapsLink,
                            onValueChange = { v -> onUpdateForm { it.copy(googleMapsLink = v) } },
                            label = { Text("Link de ubicación Google Maps (opcional)") },
                            placeholder = { Text("https://maps.google.com/...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = form.pickupDate,
                            onValueChange = { v -> onUpdateForm { it.copy(pickupDate = v, desiredDate = v) } },
                            label = { Text("Fecha preferida de retiro *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = form.pickupTime,
                            onValueChange = { v -> onUpdateForm { it.copy(pickupTime = v) } },
                            label = { Text("Horario preferido de retiro *") },
                            placeholder = { Text("Ej: 20:00 hs") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = form.additionalInstructions,
                        onValueChange = { v -> onUpdateForm { it.copy(additionalInstructions = v.take(400)) } },
                        label = { Text("Instrucciones de entrega o alérgenos (opcional)") },
                        placeholder = { Text("Ej: Dejar en portería, no tocar timbre, alergia a lácteos/frutos secos...") },
                        supportingText = { Text("${form.additionalInstructions.length} / 400 caracteres · Se envía a cocina y reparto") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_instructions_input")
                    )
                }
            }

            // Payment Details Card (Stored in Supabase orders + payments tables)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Datos de Pago", style = MaterialTheme.typography.titleMedium)
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Banco destino: ${catalogState.settings.bankName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Alias: ${catalogState.settings.paymentAlias}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Text(
                        text = "Método de pago",
                        style = MaterialTheme.typography.labelLarge
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            val isSelected = form.paymentMethod == method
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onUpdateForm { current ->
                                        val defaultBank = when (method) {
                                            PaymentMethod.BANK_TRANSFER, PaymentMethod.QR_TRANSFER ->
                                                current.paymentBank.ifBlank { catalogState.settings.bankName }
                                            PaymentMethod.CASH -> "Efectivo Guaraníes"
                                            PaymentMethod.CARD_POS -> "POS Tarjeta"
                                        }
                                        current.copy(paymentMethod = method, paymentBank = defaultBank)
                                    }
                                },
                                label = { Text(method.label) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("checkout_payment_method_${method.rawValue.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = form.paymentBank,
                        onValueChange = { v -> onUpdateForm { it.copy(paymentBank = v.take(80)) } },
                        label = { Text("Banco / Billetera de origen") },
                        placeholder = { Text("Ej: Itaú, ueno, Eko, Mango, Efectivo...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_payment_bank_input")
                    )

                    OutlinedTextField(
                        value = form.payerName,
                        onValueChange = { v -> onUpdateForm { it.copy(payerName = v.take(100)) } },
                        label = { Text("Nombre del titular que paga (opcional)") },
                        placeholder = { Text("Si transfiere otra persona") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_payer_name_input")
                    )

                    OutlinedTextField(
                        value = form.payerDocument,
                        onValueChange = { v -> onUpdateForm { it.copy(payerDocument = v.take(40)) } },
                        label = { Text("C.I. / RUC del titular (opcional)") },
                        placeholder = { Text("Ej: 4.123.456") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_payer_document_input")
                    )

                    OutlinedTextField(
                        value = form.paymentReference,
                        onValueChange = { v -> onUpdateForm { it.copy(paymentReference = v.take(120)) } },
                        label = { Text("N° de comprobante o referencia (opcional)") },
                        placeholder = { Text("Ej: 98451230 / Transferencia SIPAP") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_payment_ref_input")
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Foto del comprobante de transferencia (opcional)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "Sacá una foto o adjuntá la captura para que el administrador verifique tu pago al instante.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    takePhotoLauncher.launch(null)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("checkout_take_receipt_photo_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tomar foto")
                        }
                        OutlinedButton(
                            onClick = {
                                pickGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("checkout_pick_receipt_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Galería")
                        }
                    }

                    if (receiptBitmap != null) {
                        Surface(
                            color = WhatsAppGreenContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    bitmap = receiptBitmap,
                                    contentDescription = "Vista previa del comprobante de transferencia",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showReceiptPreviewDialog = true }
                                        .testTag("checkout_receipt_thumbnail")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Comprobante adjunto",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = WhatsAppGreen
                                    )
                                    Text(
                                        text = "Tocá la imagen para ampliar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { onUpdateForm { it.copy(transferReceiptImage = null) } },
                                    modifier = Modifier.testTag("checkout_remove_receipt_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Quitar comprobante",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!submitError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = submitError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Button(
                onClick = onSubmitOrder,
                enabled = !isSubmitting && selectedItems.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_preorder_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = "Generar Preorden y Ver Datos de Pago",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showReceiptPreviewDialog && receiptBitmap != null) {
        Dialog(onDismissRequest = { showReceiptPreviewDialog = false }) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Comprobante de transferencia", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { showReceiptPreviewDialog = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cerrar vista previa")
                        }
                    }
                    Image(
                        bitmap = receiptBitmap,
                        contentDescription = "Comprobante ampliado",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    TextButton(
                        onClick = { showReceiptPreviewDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}
