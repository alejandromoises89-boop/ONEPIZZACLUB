package com.example.data

import java.text.NumberFormat
import java.util.Date
import java.util.Locale

data class EpochTimestamp(val millis: Long = System.currentTimeMillis()) {
    fun toDate(): Date = Date(millis)
}

enum class PreparationMode(val label: String, val shortDesc: String) {
    READY_TO_EAT("Lista para comer", "Recién salida del horno, caliente y lista para servir."),
    READY_TO_BAKE("Lista para hornear en casa", "Pre-horneada artesanal para terminar en tu horno en 8 min.");

    companion object {
        fun fromRaw(raw: String?): PreparationMode =
            entries.firstOrNull { it.label == raw } ?: READY_TO_EAT
    }
}

enum class FulfillmentType(val rawValue: String, val label: String) {
    DELIVERY("DELIVERY", "Con Delivery"),
    PICKUP("PICKUP", "Retirar en el local");

    companion object {
        fun fromRaw(raw: String?): FulfillmentType =
            entries.firstOrNull { it.rawValue == raw } ?: DELIVERY
    }
}

enum class PaymentMethod(val rawValue: String, val label: String) {
    BANK_TRANSFER("BANK_TRANSFER", "Transferencia Bancaria / Alias"),
    QR_TRANSFER("QR_TRANSFER", "Pago QR / SIPAP"),
    CASH("CASH", "Efectivo contra entrega"),
    CARD_POS("CARD_POS", "Tarjeta / POS en entrega");

    fun confirmationPhraseEs(): String = when (this) {
        BANK_TRANSFER -> "por Transferencia Bancaria"
        QR_TRANSFER -> "por Pago QR / SIPAP"
        CASH -> "en Efectivo contra entrega"
        CARD_POS -> "con Tarjeta / POS en entrega"
    }

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.rawValue == raw } ?: BANK_TRANSFER
    }
}

enum class OrderStatus(
    val rawValue: String,
    val labelEs: String,
    val stepIndex: Int
) {
    PENDING_PAYMENT("PENDING_PAYMENT", "Pendiente de pago", 0),
    PAYMENT_CONFIRMED("PAYMENT_CONFIRMED", "Pago confirmado", 1),
    PREPARING("PREPARING", "En preparación", 2),
    READY_FOR_PICKUP("READY_FOR_PICKUP", "Lista para retiro", 3),
    OUT_FOR_DELIVERY("OUT_FOR_DELIVERY", "En camino", 3),
    COMPLETED("COMPLETED", "Completado", 4),
    CANCELLED("CANCELLED", "Cancelado", -1);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.rawValue == raw } ?: PENDING_PAYMENT
    }
}

data class ProductModel(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val pricePyg: Long = 40_000L,
    val active: Boolean = true,
    val imageKey: String = "pepperoni",
    val sortOrder: Long = 0L,
    val createdAt: EpochTimestamp? = null,
    val updatedAt: EpochTimestamp? = null
)

data class InventoryModel(
    val id: String = "",
    val productName: String = "",
    val stock: Long = 20L,
    val lowStockThreshold: Long = 5L,
    val updatedBy: String = "",
    val updatedAt: EpochTimestamp? = null
)

data class OrderLineItem(
    val productId: String = "",
    val productName: String = "",
    val unitPricePyg: Long = 0L,
    val quantity: Long = 0L,
    val lineTotalPyg: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "unitPricePyg" to unitPricePyg,
        "quantity" to quantity,
        "lineTotalPyg" to lineTotalPyg
    )
}

data class OrderModel(
    val id: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val desiredDate: String = "",
    val additionalInstructions: String? = null,
    val preparationMode: String = PreparationMode.READY_TO_EAT.label,
    val fulfillmentType: String = FulfillmentType.DELIVERY.rawValue,
    val neighborhood: String? = null,
    val streetAndNumber: String? = null,
    val deliveryReference: String? = null,
    val googleMapsLink: String? = null,
    val pickupDate: String? = null,
    val pickupTime: String? = null,
    val items: List<OrderLineItem> = emptyList(),
    val subtotalPyg: Long = 0L,
    val deliveryFeePyg: Long = 0L,
    val totalAmountPyg: Long = 0L,
    val status: String = OrderStatus.PENDING_PAYMENT.rawValue,
    val whatsappUnlocked: Boolean = false,
    val paymentMethod: String = "BANK_TRANSFER",
    val paymentBank: String = "Itaú Paraguay",
    val paymentAlias: String = "alejandromoises89@gmail.com",
    val transferReceiptImage: String? = null,
    val paymentConfirmedAt: EpochTimestamp? = null,
    val confirmedByAdminId: String? = null,
    val confirmedByAdminEmail: String? = null,
    val cancellationReason: String? = null,
    val driverName: String? = null,
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val customerLat: Double? = null,
    val customerLng: Double? = null,
    val etaMinutes: Int = 45,
    val deliveryProgress: Int = 0,
    val trackingNote: String? = null,
    val driverUpdatedAtMillis: Long? = null,
    val createdAt: EpochTimestamp? = null,
    val updatedAt: EpochTimestamp? = null
) {
    fun statusEnum(): OrderStatus = OrderStatus.fromRaw(status)
    fun fulfillmentEnum(): FulfillmentType = FulfillmentType.fromRaw(fulfillmentType)
}

data class OrderStatusTrackerModel(
    val id: String = "",
    val orderNumber: String = "",
    val status: String = OrderStatus.PENDING_PAYMENT.rawValue,
    val whatsappUnlocked: Boolean = false,
    val totalAmountPyg: Long = 0L,
    val fulfillmentType: String = FulfillmentType.DELIVERY.rawValue,
    val driverName: String? = null,
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val customerLat: Double? = null,
    val customerLng: Double? = null,
    val etaMinutes: Int = 45,
    val deliveryProgress: Int = 0,
    val trackingNote: String? = null,
    val driverUpdatedAtMillis: Long? = null,
    val createdAt: EpochTimestamp? = null,
    val updatedAt: EpochTimestamp? = null
) {
    fun statusEnum(): OrderStatus = OrderStatus.fromRaw(status)
}

data class DeliveryMessageModel(
    val id: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val senderRole: String = "CUSTOMER",
    val senderName: String = "",
    val message: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class BusinessSettingsModel(
    val id: String = "default",
    val brandName: String = "OnePizza Club",
    val instagramHandle: String = "@Pizza.Club1",
    val whatsappNumber: String = "59593551936",
    val bankName: String = "Itaú Paraguay",
    val paymentAlias: String = "alejandromoises89@gmail.com",
    val deliveryCity: String = "Ciudad del Este",
    val deliveryFeePyg: Long = 10_000L,
    val currency: String = "PYG",
    val acceptingOrders: Boolean = true,
    val treasureCode: String = "PIZZACLUB-ORO",
    val treasureReward: String = "Dip Artesanal + 10% OFF en tu próxima pizza",
    val googleReviewUrl: String = "https://www.google.com/maps/search/?api=1&query=Pizza+Club+Ciudad+del+Este+Paraguay",
    val pwaInstallUrl: String = "https://github.com",
    val updatedAt: EpochTimestamp? = null
)

data class PaymentAuditLogModel(
    val id: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val amountPyg: Long = 0L,
    val note: String? = null,
    val createdAt: EpochTimestamp? = null
)

enum class FinanceEntryType(val rawValue: String, val labelEs: String) {
    INCOME("INCOME", "Ingreso extra"),
    EXPENSE("EXPENSE", "Gasto / Egreso");

    companion object {
        fun fromRaw(raw: String?): FinanceEntryType =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class FinancePeriodFilter(val labelEs: String) {
    TODAY("Hoy"),
    WEEK("7 días"),
    MONTH("Este mes"),
    ALL("Todo")
}

enum class FinancePieMode(val labelEs: String) {
    DISTRIBUTION("Reparto 50/50 y Gastos"),
    EXPENSE_CATEGORIES("Gastos por Categoría")
}

enum class FinanceSliceTone {
    INCOME_GREEN,
    EXPENSE_RED,
    ALE_TOMATO,
    ISA_GREEN,
    GOLD,
    BLUE,
    PURPLE,
    TEAL,
    ORANGE
}

data class FinanceEntryModel(
    val id: String = "",
    val type: FinanceEntryType = FinanceEntryType.EXPENSE,
    val category: String = "",
    val description: String = "",
    val amountPyg: Long = 0L,
    val entryDateMillis: Long = System.currentTimeMillis(),
    val createdBy: String = "admin_local",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class FinancePieSlice(
    val label: String,
    val amountPyg: Long,
    val percentage: Double,
    val tone: FinanceSliceTone
)

data class FinanceDailyBucket(
    val label: String,
    val incomePyg: Long,
    val expensePyg: Long,
    val netProfitPyg: Long
)

data class FinanceBreakdownSummary(
    val periodFilter: FinancePeriodFilter,
    val confirmedOrdersCount: Int,
    val autoOrderRevenuePyg: Long,
    val pendingOrdersRevenuePyg: Long,
    val manualIncomePyg: Long,
    val totalIncomePyg: Long,
    val totalExpensesPyg: Long,
    val netProfitPyg: Long,
    val aleSharePyg: Long,
    val isaSharePyg: Long,
    val profitMarginPercent: Double,
    val distributionPieSlices: List<FinancePieSlice>,
    val expenseCategoryPieSlices: List<FinancePieSlice>,
    val dailyBuckets: List<FinanceDailyBucket>,
    val filteredEntries: List<FinanceEntryModel>
)


data class LocalSavedOrder(
    val orderId: String,
    val orderNumber: String,
    val customerName: String,
    val customerPhone: String,
    val desiredDate: String,
    val additionalInstructions: String,
    val preparationMode: String,
    val fulfillmentType: String,
    val neighborhood: String,
    val streetAndNumber: String,
    val deliveryReference: String,
    val googleMapsLink: String,
    val pickupDate: String,
    val pickupTime: String,
    val items: List<OrderLineItem>,
    val totalAmountPyg: Long,
    val paymentMethod: String = PaymentMethod.BANK_TRANSFER.rawValue,
    val paymentBank: String,
    val paymentAlias: String,
    val whatsappNumber: String,
    val status: String,
    val whatsappUnlocked: Boolean,
    val createdAtMillis: Long,
    val stageUpdatedAtMillis: Long = createdAtMillis,
    val transferReceiptImage: String? = null,
    val subtotalPyg: Long = totalAmountPyg,
    val deliveryFeePyg: Long = 0L
)

object DefaultCatalogDefaults {
    const val BOOTSTRAP_ADMIN_EMAIL = "alejandromoises89@gmail.com"
    const val INITIAL_STOCK = 20L
    const val DEFAULT_COOKED_PRICE_PYG = 40_000L
    const val UNCOOKED_DISCOUNT_PYG = 5_000L
    const val DEFAULT_DELIVERY_FEE_PYG = 10_000L

    fun unitPriceForPreparation(
        basePricePyg: Long,
        preparationMode: PreparationMode = PreparationMode.READY_TO_EAT
    ): Long {
        return when (preparationMode) {
            PreparationMode.READY_TO_EAT -> basePricePyg.coerceAtLeast(0L)
            PreparationMode.READY_TO_BAKE -> (basePricePyg - UNCOOKED_DISCOUNT_PYG).coerceAtLeast(0L)
        }
    }

    fun unitPriceForFulfillment(basePricePyg: Long, fulfillmentType: FulfillmentType): Long {
        return basePricePyg.coerceAtLeast(0L)
    }

    fun deliveryFeeFor(
        fulfillmentType: FulfillmentType,
        settings: BusinessSettingsModel = defaultSettings
    ): Long {
        return if (fulfillmentType == FulfillmentType.DELIVERY) {
            settings.deliveryFeePyg.coerceAtLeast(0L)
        } else {
            0L
        }
    }

    val defaultSettings = BusinessSettingsModel(
        id = "default",
        brandName = "OnePizza Club",
        instagramHandle = "@Pizza.Club1",
        whatsappNumber = "59593551936",
        bankName = "Itaú Paraguay",
        paymentAlias = "alejandromoises89@gmail.com",
        deliveryCity = "Ciudad del Este",
        deliveryFeePyg = DEFAULT_DELIVERY_FEE_PYG,
        currency = "PYG",
        acceptingOrders = true,
        treasureCode = "PIZZACLUB-ORO",
        treasureReward = "Dip Artesanal + 10% OFF en tu próxima pizza",
        googleReviewUrl = "https://www.google.com/maps/search/?api=1&query=Pizza+Club+Ciudad+del+Este+Paraguay",
        pwaInstallUrl = "https://github.com"
    )

    data class PizzaPhotoPreset(val key: String, val label: String)

    val seasonalProductIds = setOf(
        "prosciutto_arugula",
        "truffle_mushroom",
        "pesto_burrata"
    )

    fun isSeasonalFlavor(productId: String): Boolean = productId in seasonalProductIds

    val presetPizzaPhotos = listOf(
        PizzaPhotoPreset("pepperoni", "Pepperoni"),
        PizzaPhotoPreset("mozzarella", "Mozzarella"),
        PizzaPhotoPreset("four_cheeses", "Cuatro quesos"),
        PizzaPhotoPreset("chicken_catupiry", "Pollo Catupiri"),
        PizzaPhotoPreset("ham_cheese", "Jamón y queso"),
        PizzaPhotoPreset("calabresa", "Calabresa"),
        PizzaPhotoPreset("napolitana", "Napolitana"),
        PizzaPhotoPreset("fugazzeta", "Fugazzeta"),
        PizzaPhotoPreset("vegetariana", "Vegetariana"),
        PizzaPhotoPreset("prosciutto_arugula", "Prosciutto & Rúcula"),
        PizzaPhotoPreset("truffle_mushroom", "Hongos & Trufa"),
        PizzaPhotoPreset("pesto_burrata", "Pesto & Confitados")
    )

    val defaultProducts = listOf(
        ProductModel(
            id = "pepperoni",
            name = "Pepperoni",
            description = "Salsa de tomate San Marzano, mozzarella fior di latte y pepperoni artesanal crocante.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "pepperoni",
            sortOrder = 1L
        ),
        ProductModel(
            id = "mozzarella",
            name = "Mozzarella",
            description = "Clásica italiana con doble mozzarella cremosa, tomate natural, albahaca fresca y oliva.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "mozzarella",
            sortOrder = 2L
        ),
        ProductModel(
            id = "four_cheeses",
            name = "Cuatro quesos",
            description = "Mozzarella, gorgonzola, parmesano estacionado y provolone con pimienta negra.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "four_cheeses",
            sortOrder = 3L
        ),
        ProductModel(
            id = "chicken_catupiry",
            name = "Pollo Catupiri",
            description = "Pollo desmenuzado sazonado, queso cremoso Catupiry original, mozzarella y orégano.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "chicken_catupiry",
            sortOrder = 4L
        ),
        ProductModel(
            id = "ham_cheese",
            name = "Jamón y queso",
            description = "Jamón cocido artesanal, mozzarella fior di latte fundida, salsa San Marzano y morrón asado.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "ham_cheese",
            sortOrder = 5L
        ),
        ProductModel(
            id = "calabresa",
            name = "Calabresa",
            description = "Rodajas de calabresa ahumada, cebolla morada en pluma, mozzarella, aceitunas negras y orégano.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "calabresa",
            sortOrder = 6L
        ),
        ProductModel(
            id = "napolitana",
            name = "Napolitana",
            description = "Mozzarella cremosa, rodajas de tomate fresco, láminas de ajo dorado, albahaca y oliva extra virgen.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "napolitana",
            sortOrder = 7L
        ),
        ProductModel(
            id = "fugazzeta",
            name = "Fugazzeta",
            description = "Abundante mozzarella gratinada, cebollas dulces caramelizadas al horno de piedra y orégano fresco.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "fugazzeta",
            sortOrder = 8L
        ),
        ProductModel(
            id = "vegetariana",
            name = "Vegetariana Especial",
            description = "Pimientos tricolor asados, champiñones salteados, aceitunas negras, tomate cherry, rúcula y mozzarella.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "vegetariana",
            sortOrder = 9L
        ),
        ProductModel(
            id = "prosciutto_arugula",
            name = "Prosciutto & Rúcula",
            description = "Edición de temporada: jamón crudo curado, rúcula salvaje, lascas de parmesano y mozzarella fior di latte.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "prosciutto_arugula",
            sortOrder = 10L
        ),
        ProductModel(
            id = "truffle_mushroom",
            name = "Hongos & Trufa Negra",
            description = "Edición de temporada: portobellos y champiñones asados al horno de leña, tomillo y aceite de trufa negra.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "truffle_mushroom",
            sortOrder = 11L
        ),
        ProductModel(
            id = "pesto_burrata",
            name = "Pesto & Tomates Confitados",
            description = "Edición de temporada: pesto genovés artesanal de albahaca, tomates cherry confitados y nueces tostadas.",
            pricePyg = 40_000L,
            active = true,
            imageKey = "pesto_burrata",
            sortOrder = 12L
        )
    )

    val defaultInventory: List<InventoryModel> = defaultProducts.map { product ->
        InventoryModel(
            id = product.id,
            productName = product.name,
            stock = INITIAL_STOCK,
            lowStockThreshold = 5L,
            updatedBy = "system"
        )
    }
}

fun formatPyg(amount: Long): String {
    val formatter = NumberFormat.getIntegerInstance(Locale("es", "PY"))
    return "Gs. ${formatter.format(amount)}"
}

fun buildWhatsAppOrderMessage(
    orderNumber: String,
    customerName: String,
    customerPhone: String,
    items: List<OrderLineItem>,
    preparationMode: String,
    fulfillmentType: String,
    neighborhood: String,
    streetAndNumber: String,
    deliveryReference: String,
    googleMapsLink: String,
    pickupDate: String,
    pickupTime: String,
    desiredDate: String,
    additionalInstructions: String,
    totalAmountPyg: Long,
    paymentStatusLabel: String,
    paymentMethod: String = PaymentMethod.BANK_TRANSFER.rawValue,
    deliveryFeePyg: Long = 0L
): String {
    val itemsBlock = items.joinToString("\n") {
        "• ${it.quantity}x ${it.productName} (${formatPyg(it.lineTotalPyg)})"
    }
    val fulfillmentBlock = if (fulfillmentType == FulfillmentType.DELIVERY.rawValue) {
        buildString {
            appendLine("Modalidad: Con Delivery (Ciudad del Este)")
            if (deliveryFeePyg > 0L) {
                appendLine("Costo de delivery: ${formatPyg(deliveryFeePyg)}")
            }
            appendLine("Barrio: $neighborhood")
            appendLine("Dirección: $streetAndNumber")
            if (deliveryReference.isNotBlank()) appendLine("Referencia: $deliveryReference")
            if (googleMapsLink.isNotBlank()) appendLine("Ubicación Maps: $googleMapsLink")
            append("Fecha deseada: $desiredDate")
        }
    } else {
        buildString {
            appendLine("Modalidad: Retiro en local")
            append("Fecha y hora de retiro: ${pickupDate.ifBlank { desiredDate }} $pickupTime".trim())
        }
    }
    val methodLabel = PaymentMethod.fromRaw(paymentMethod).label
    val subtotalPyg = (totalAmountPyg - deliveryFeePyg).coerceAtLeast(0L)

    return buildString {
        appendLine("*ONEPIZZA CLUB - PEDIDO CONFIRMADO*")
        appendLine("Pedido N°: $orderNumber")
        appendLine("Estado de pago: $paymentStatusLabel")
        appendLine("Método de pago: $methodLabel")
        appendLine()
        appendLine("*Cliente:* $customerName")
        appendLine("*Teléfono:* $customerPhone")
        appendLine("*Preparación:* $preparationMode")
        appendLine()
        appendLine("*Detalle:*")
        appendLine(itemsBlock)
        appendLine()
        appendLine(fulfillmentBlock)
        if (additionalInstructions.isNotBlank()) {
            appendLine()
            appendLine("*Instrucciones:* $additionalInstructions")
        }
        appendLine()
        if (deliveryFeePyg > 0L) {
            appendLine("Subtotal (pizzas): ${formatPyg(subtotalPyg)}")
            appendLine("Costo de delivery: ${formatPyg(deliveryFeePyg)}")
        }
        appendLine("*Total:* ${formatPyg(totalAmountPyg)}")
        appendLine()
        appendLine("✨ *¡Muchas gracias por tu preferencia!*")
        appendLine("Seguinos en Instagram: @Pizza.Club1")
        append("🎁 *P.D.:* Dentro de cada pizza te invitamos a usar el QR de Google para contarnos tu experiencia y seguir sumando puntos: sumando la compra de 10 pizzas, una *GRATIS*.")
    }
}

fun buildAdminCustomerThankYouMessage(
    order: OrderModel,
    settings: BusinessSettingsModel
): String {
    val paymentPhrase = PaymentMethod.fromRaw(order.paymentMethod).confirmationPhraseEs()
    return buildString {
        appendLine("🍕 *OnePizza Club — ¡Pago Confirmado!*")
        appendLine("Hola ${order.customerName}, confirmamos tu pago para el pedido *${order.orderNumber}* (${formatPyg(order.totalAmountPyg)}) $paymentPhrase.")
        appendLine()
        appendLine("¡Muchas gracias por tu preferencia!")
        append("🎁 *P.D.:* Dentro de cada pizza te invitamos a usar el QR de Google para contarnos tu experiencia y seguir sumando puntos: sumando la compra de 10 pizzas, una *GRATIS*.")
    }
}

fun instagramProfileUrl(handle: String): String {
    val trimmed = handle.trim()
    if (trimmed.isBlank()) return "https://www.instagram.com/Pizza.Club1/"
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    if (trimmed.contains("instagram.com/", ignoreCase = true)) {
        val after = trimmed.substringAfter("instagram.com/", "").trim().trim('/')
        return if (after.isNotBlank()) "https://www.instagram.com/$after/" else "https://www.instagram.com/Pizza.Club1/"
    }
    val clean = trimmed.removePrefix("@").trim('/').replace(" ", "").ifBlank { "Pizza.Club1" }
    return "https://www.instagram.com/$clean/"
}

fun formatOrderCountdownLabel(
    status: OrderStatus,
    fulfillmentType: FulfillmentType,
    stageStartedAtMillis: Long,
    nowMillis: Long,
    etaMinutes: Int = 45,
    trackingNote: String? = null
): String {
    val isDelivery = fulfillmentType == FulfillmentType.DELIVERY
    val safeEtaMins = etaMinutes.coerceIn(1, 180).toLong()
    val durationMinutes = when (status) {
        OrderStatus.PAYMENT_CONFIRMED,
        OrderStatus.PREPARING,
        OrderStatus.OUT_FOR_DELIVERY -> safeEtaMins
        else -> 0L
    }

    if (durationMinutes == 0L) {
        return when (status) {
            OrderStatus.PENDING_PAYMENT -> "Estimado en vivo: $safeEtaMins min"
            OrderStatus.READY_FOR_PICKUP -> "¡Listo para retirar ahora en el local!"
            OrderStatus.COMPLETED -> "Pedido entregado · ¡Buen provecho!"
            OrderStatus.CANCELLED -> "Pedido cancelado"
            else -> ""
        }
    }

    val safeStart = stageStartedAtMillis.coerceAtMost(nowMillis)
    val targetMillis = safeStart + durationMinutes * 60_000L
    val remainingSeconds = ((targetMillis - nowMillis) / 1_000L).coerceAtLeast(0L)
    if (remainingSeconds == 0L) {
        val base = when (status) {
            OrderStatus.OUT_FOR_DELIVERY -> "🛵 Moto llegando en instantes"
            OrderStatus.PREPARING -> "Saliendo del horno en instantes"
            else -> if (isDelivery) "Entrega en instantes" else "Listo de un momento a otro"
        }
        return if (!trackingNote.isNullOrBlank()) "$base · $trackingNote" else base
    }

    val mins = remainingSeconds / 60L
    val secs = remainingSeconds % 60L
    val mmss = String.format(Locale.US, "%02d:%02d", mins, secs)
    val label = when (status) {
        OrderStatus.PAYMENT_CONFIRMED -> if (isDelivery) "Demora en vivo · Entrega en $mmss" else "Demora en vivo · Retiro en $mmss"
        OrderStatus.PREPARING -> "Demora en vivo · Horno $mmss"
        OrderStatus.OUT_FOR_DELIVERY -> "🛵 Moto en camino · Llega en $mmss"
        else -> mmss
    }
    return if (!trackingNote.isNullOrBlank()) "$label · $trackingNote" else label
}

fun unwrapBackendMessage(error: Throwable, fallback: String): String {
    val msg = error.message
    return when {
        msg?.contains("Unable to resolve host", ignoreCase = true) == true ||
            msg?.contains("Failed to connect", ignoreCase = true) == true ->
            "Sin conexión con el servidor. Verificá tu internet e intentá de nuevo."
        !msg.isNullOrBlank() -> msg
        else -> fallback
    }
}

data class GoogleReviewCouponResult(
    val couponCode: String,
    val stars: Int,
    val rewardDescription: String,
    val bonusPointsAwarded: Int
)

object GoogleReviewRewardHelper {
    private const val CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = java.security.SecureRandom()

    fun generateCouponCode(stars: Int): String {
        val suffix = buildString(4) {
            repeat(4) { append(CHARS[secureRandom.nextInt(CHARS.length)]) }
        }
        return if (stars >= 5) "PC-G5STAR-$suffix" else "PC-GREV-$suffix"
    }

    fun rewardDescriptionForStars(stars: Int): String = if (stars >= 5) {
        "+1 Punto Pizza Club (te invitamos a seguir acumulando: sumando la compra de 10 pizzas, una GRATIS)"
    } else {
        "+1 Punto Pizza Club (te invitamos a seguir acumulando: sumando la compra de 10 pizzas, una GRATIS)"
    }
}

fun buildBoxWebQrUrl(settings: BusinessSettingsModel): String {
    return settings.googleReviewUrl.trim()
        .ifBlank { DefaultCatalogDefaults.defaultSettings.googleReviewUrl }
}
