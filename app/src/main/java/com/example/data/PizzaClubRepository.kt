package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.isActive
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

class PizzaClubRepository(
    context: Context
) {
    private val appContext = context.applicationContext
    private val db = PizzaClubDatabase.getInstance(appContext)
    private val dao = db.pizzaClubDao()
    val cloudClient = SupabaseRestClient(appContext)
    val systemLogStore = SystemLogStore.getInstance(appContext)

    fun isCloudConnected(): Boolean = cloudClient.isConfigured()

    fun observeSystemLogs() = systemLogStore.logs

    fun clearSystemLogs() = systemLogStore.clear()

    private suspend fun ensureLocalSeeded() {
        val now = System.currentTimeMillis()
        val existingProducts = dao.getProductsCount()
        val existingIds = existingProducts.map { it.id }.toSet()
        val missingProducts = DefaultCatalogDefaults.defaultProducts
            .filter { it.id !in existingIds }
            .map {
                ProductEntity(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    pricePyg = it.pricePyg,
                    active = it.active,
                    imageKey = it.imageKey,
                    sortOrder = it.sortOrder,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            }
        if (missingProducts.isNotEmpty()) {
            dao.upsertProducts(missingProducts)
            val missingInv = DefaultCatalogDefaults.defaultInventory
                .filter { it.id !in existingIds }
                .map {
                    InventoryEntity(
                        id = it.id,
                        productName = it.productName,
                        stock = it.stock,
                        lowStockThreshold = it.lowStockThreshold,
                        updatedBy = "system",
                        updatedAtMillis = now
                    )
                }
            if (missingInv.isNotEmpty()) {
                dao.upsertInventory(missingInv)
            }
        }
        if (dao.getSettingsOnce() == null) {
            val s = DefaultCatalogDefaults.defaultSettings
            dao.upsertSettings(
                BusinessSettingsEntity(
                    id = s.id,
                    brandName = s.brandName,
                    instagramHandle = s.instagramHandle,
                    whatsappNumber = s.whatsappNumber,
                    bankName = s.bankName,
                    paymentAlias = s.paymentAlias,
                    deliveryCity = s.deliveryCity,
                    deliveryFeePyg = s.deliveryFeePyg,
                    currency = s.currency,
                    acceptingOrders = s.acceptingOrders,
                    treasureCode = s.treasureCode,
                    treasureReward = s.treasureReward,
                    googleReviewUrl = s.googleReviewUrl,
                    pwaInstallUrl = s.pwaInstallUrl,
                    updatedAtMillis = now
                )
            )
        }
    }

    private fun periodicSyncTick(
        intervalMs: Long = 5_000L,
        source: String,
        action: suspend () -> Unit
    ): Flow<Unit> = flow {
        ensureLocalSeeded()
        var lastErrorSignature: String? = null
        while (currentCoroutineContext().isActive) {
            if (cloudClient.isConfigured()) {
                try {
                    action()
                    lastErrorSignature = null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("PizzaClubRepo", "Cloud sync poll note ($source): ${e.message}")
                    val signature = "$source:${e.javaClass.simpleName}:${e.message?.take(80)}"
                    if (signature != lastErrorSignature) {
                        lastErrorSignature = signature
                        systemLogStore.logError(
                            source = source,
                            message = "Error durante $source en Supabase",
                            throwable = e
                        )
                    }
                }
            }
            emit(Unit)
            delay(intervalMs)
        }
    }

    // --- Public Customer Streams ---

    fun observeProducts(): Flow<List<ProductModel>> {
        val localFlow = dao.observeProducts().map { list ->
            if (list.isEmpty()) DefaultCatalogDefaults.defaultProducts else list.map { it.toModel() }
        }
        val syncFlow = periodicSyncTick(12_000L, source = "Carga de Productos") {
            val prefs = appContext.getSharedPreferences("pizza_club_migrations", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("migrated_products_40k_v1", false)) {
                runCatching {
                    if (cloudClient.migrateLegacy50kProductsTo40k()) {
                        prefs.edit().putBoolean("migrated_products_40k_v1", true).apply()
                    }
                }
            }
            val remote = cloudClient.fetchProducts()
            if (remote.isNotEmpty()) {
                dao.upsertProducts(remote)
            } else {
                systemLogStore.logWarn(
                    source = "Carga de Productos",
                    message = "La tabla products en Supabase devolvió 0 registros; usando catálogo local."
                )
            }
        }
        return merge(localFlow, flow {
            syncFlow.collect { }
        })
    }

    fun observeInventory(): Flow<List<InventoryModel>> {
        val localFlow = dao.observeInventory().map { list ->
            if (list.isEmpty()) DefaultCatalogDefaults.defaultInventory else list.map { it.toModel() }
        }
        val syncFlow = periodicSyncTick(5_000L, source = "Sincronización Stock") {
            val remote = cloudClient.fetchInventory()
            if (remote.isNotEmpty()) dao.upsertInventory(remote)
        }
        return merge(localFlow, flow {
            syncFlow.collect { }
        })
    }

    suspend fun refreshInventoryOnce(): Boolean {
        if (!cloudClient.isConfigured()) return false
        return runCatching {
            val remote = cloudClient.fetchInventory()
            if (remote.isNotEmpty()) {
                dao.upsertInventory(remote)
            }
            true
        }.getOrDefault(false)
    }

    fun observeBusinessSettings(): Flow<BusinessSettingsModel> {
        val localFlow = dao.observeSettings().map { entity ->
            entity?.toModel() ?: DefaultCatalogDefaults.defaultSettings
        }
        val syncFlow = periodicSyncTick(5_000L, source = "Sincronización Ajustes") {
            val remote = cloudClient.fetchBusinessSettings()
            if (remote != null) dao.upsertSettings(remote)
        }
        return merge(localFlow, flow {
            syncFlow.collect { }
        })
    }

    fun observeOrderStatusTracker(orderId: String): Flow<OrderStatusTrackerModel?> {
        if (orderId.length < 10) return flow { emit(null) }
        val localFlow = dao.observeOrderById(orderId).map { it?.toTrackerModel() }
        val syncFlow = periodicSyncTick(4_000L, source = "Seguimiento Pedido") {
            val remote = cloudClient.fetchOrderStatusOnce(orderId)
            if (remote != null) {
                val existing = dao.getOrderById(orderId)
                if (existing != null) {
                    dao.upsertOrder(
                        existing.copy(
                            status = remote.status,
                            whatsappUnlocked = remote.whatsappUnlocked,
                            driverName = remote.driverName ?: existing.driverName,
                            driverLat = remote.driverLat ?: existing.driverLat,
                            driverLng = remote.driverLng ?: existing.driverLng,
                            customerLat = remote.customerLat ?: existing.customerLat,
                            customerLng = remote.customerLng ?: existing.customerLng,
                            etaMinutes = remote.etaMinutes,
                            deliveryProgress = remote.deliveryProgress,
                            trackingNote = remote.trackingNote ?: existing.trackingNote,
                            driverUpdatedAtMillis = remote.driverUpdatedAtMillis ?: existing.driverUpdatedAtMillis,
                            updatedAtMillis = remote.updatedAt?.millis ?: System.currentTimeMillis()
                        )
                    )
                }
            }
        }
        return merge(localFlow, flow {
            syncFlow.collect { }
        })
    }

    suspend fun fetchOrderStatusOnce(orderId: String): OrderStatusTrackerModel? {
        if (orderId.length < 10) return null
        return try {
            if (cloudClient.isConfigured()) {
                val remote = cloudClient.fetchOrderStatusOnce(orderId)
                if (remote != null) {
                    val existing = dao.getOrderById(orderId)
                    if (existing != null) {
                        dao.upsertOrder(
                            existing.copy(
                                status = remote.status,
                                whatsappUnlocked = remote.whatsappUnlocked,
                                driverName = remote.driverName ?: existing.driverName,
                                driverLat = remote.driverLat ?: existing.driverLat,
                                driverLng = remote.driverLng ?: existing.driverLng,
                                customerLat = remote.customerLat ?: existing.customerLat,
                                customerLng = remote.customerLng ?: existing.customerLng,
                                etaMinutes = remote.etaMinutes,
                                deliveryProgress = remote.deliveryProgress,
                                trackingNote = remote.trackingNote ?: existing.trackingNote,
                                driverUpdatedAtMillis = remote.driverUpdatedAtMillis ?: existing.driverUpdatedAtMillis,
                                updatedAtMillis = remote.updatedAt?.millis ?: System.currentTimeMillis()
                            )
                        )
                    }
                    return remote
                }
            }
            dao.getOrderById(orderId)?.toTrackerModel()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("PizzaClubRepo", "Error fetching status $orderId: ${e.message}")
            systemLogStore.logError(
                source = "Seguimiento Pedido",
                message = "No se pudo consultar el estado de $orderId en Supabase",
                throwable = e
            )
            dao.getOrderById(orderId)?.toTrackerModel()
        }
    }

    fun observeDeliveryMessages(orderId: String): Flow<List<DeliveryMessageModel>> {
        if (orderId.length < 10) return flow { emit(emptyList()) }
        val localFlow = dao.observeMessagesForOrder(orderId).map { list -> list.map { it.toModel() } }
        val syncFlow = periodicSyncTick(3_000L, source = "Chat Delivery") {
            val remote = cloudClient.fetchDeliveryMessages(orderId)
            if (remote.isNotEmpty()) {
                dao.upsertMessages(remote)
            }
        }
        return merge(localFlow, flow {
            syncFlow.collect { }
        })
    }

    suspend fun sendDeliveryMessage(
        orderId: String,
        orderNumber: String,
        senderRole: String,
        senderName: String,
        message: String
    ): Result<Unit> {
        return try {
            val cleanMsg = message.trim().take(400)
            require(cleanMsg.isNotBlank()) { "Escribí un mensaje antes de enviar." }
            val now = System.currentTimeMillis()
            val entity = DeliveryMessageEntity(
                id = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}",
                orderId = orderId,
                orderNumber = orderNumber,
                senderRole = senderRole,
                senderName = senderName.trim().ifBlank { if (senderRole == "DRIVER") "Repartidor" else "Cliente" }.take(80),
                message = cleanMsg,
                createdAtMillis = now
            )
            dao.insertMessage(entity)
            if (cloudClient.isConfigured()) {
                cloudClient.insertDeliveryMessage(entity)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError("Chat Delivery", "Error enviando mensaje en $orderNumber", e)
            Result.failure(e)
        }
    }

    suspend fun updateDeliveryTracking(
        order: OrderModel,
        driverName: String?,
        driverLat: Double?,
        driverLng: Double?,
        etaMinutes: Int?,
        deliveryProgress: Int?,
        trackingNote: String?,
        advanceToOutForDelivery: Boolean = false
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val existing = dao.getOrderById(order.id)
            val resolvedDriver = driverName?.trim()?.takeIf { it.isNotBlank() } ?: existing?.driverName ?: "Moto OnePizza"
            val resolvedEta = (etaMinutes ?: existing?.etaMinutes ?: 45).coerceIn(1, 180)
            val resolvedProgress = (deliveryProgress ?: existing?.deliveryProgress ?: 0).coerceIn(0, 100)
            val resolvedNote = trackingNote?.trim()?.take(180) ?: existing?.trackingNote
            val targetStatus = if (
                advanceToOutForDelivery &&
                (order.status == OrderStatus.PAYMENT_CONFIRMED.rawValue || order.status == OrderStatus.PREPARING.rawValue)
            ) {
                OrderStatus.OUT_FOR_DELIVERY.rawValue
            } else {
                order.status
            }

            if (existing != null) {
                dao.upsertOrder(
                    existing.copy(
                        status = targetStatus,
                        whatsappUnlocked = existing.whatsappUnlocked || targetStatus != OrderStatus.PENDING_PAYMENT.rawValue,
                        driverName = resolvedDriver,
                        driverLat = driverLat ?: existing.driverLat,
                        driverLng = driverLng ?: existing.driverLng,
                        etaMinutes = resolvedEta,
                        deliveryProgress = resolvedProgress,
                        trackingNote = resolvedNote,
                        driverUpdatedAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }

            if (cloudClient.isConfigured()) {
                if (targetStatus != order.status) {
                    cloudClient.patchOrderAndStatus(
                        orderId = order.id,
                        orderPatch = JSONObject().apply {
                            put("status", targetStatus)
                            put("whatsapp_unlocked", true)
                            put("updated_at_ms", now)
                        },
                        statusPatch = JSONObject().apply {
                            put("status", targetStatus)
                            put("whatsapp_unlocked", true)
                            put("updated_at_ms", now)
                        }
                    )
                }
                cloudClient.patchOrderTrackingTelemetry(
                    orderId = order.id,
                    driverName = resolvedDriver,
                    driverLat = driverLat,
                    driverLng = driverLng,
                    etaMinutes = resolvedEta,
                    deliveryProgress = resolvedProgress,
                    trackingNote = resolvedNote,
                    driverUpdatedAtMillis = now
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError("Tracking Moto", "Error actualizando GPS/estado en ${order.orderNumber}", e)
            Result.failure(e)
        }
    }

    // --- Customer Pre-Order Submission (No Login Required) ---

    suspend fun submitPreOrder(
        customerName: String,
        customerPhone: String,
        desiredDate: String,
        additionalInstructions: String,
        preparationMode: PreparationMode,
        fulfillmentType: FulfillmentType,
        neighborhood: String,
        streetAndNumber: String,
        deliveryReference: String,
        googleMapsLink: String,
        pickupDate: String,
        pickupTime: String,
        paymentMethod: PaymentMethod = PaymentMethod.BANK_TRANSFER,
        paymentBank: String = "",
        payerName: String = "",
        payerDocument: String = "",
        paymentReference: String = "",
        transferReceiptImage: String? = null,
        appliedLoyaltyCoupon: String? = null,
        freeGiftProductId: String? = null,
        freeGiftPizzaName: String? = null,
        items: List<OrderLineItem>,
        settings: BusinessSettingsModel
    ): Result<LocalSavedOrder> {
        val cleanName = customerName.trim()
        val cleanPhone = customerPhone.trim()
        val cleanDate = desiredDate.trim()
        val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(24)}"

        return try {
            require(cleanName.length in 2..100) { "Ingresá tu nombre completo (mínimo 2 caracteres)." }
            require(cleanPhone.length in 6..30) { "Ingresá un teléfono de contacto válido." }
            require(cleanDate.isNotBlank() && cleanDate.length <= 40) { "Indicá la fecha deseada." }
            require(items.isNotEmpty() && items.size <= 20) { "Seleccioná al menos una pizza." }
            if (fulfillmentType == FulfillmentType.DELIVERY) {
                require(neighborhood.trim().isNotBlank()) { "Ingresá el barrio para el delivery." }
                require(streetAndNumber.trim().isNotBlank()) { "Ingresá la calle y número de casa." }
            } else {
                require(pickupDate.trim().isNotBlank()) { "Indicá la fecha de retiro." }
                require(pickupTime.trim().isNotBlank()) { "Indicá el horario aproximado de retiro." }
            }

            val paidCount = items.filter { it.unitPricePyg > 0L }.sumOf { it.quantity }
            val subtotal = items.sumOf { it.lineTotalPyg }
            require(subtotal > 0L && paidCount >= 1L) { "El total del pedido debe ser mayor a cero." }
            val deliveryFee = DefaultCatalogDefaults.deliveryFeeFor(fulfillmentType, settings)
            val totalAmount = subtotal + deliveryFee

            val cleanCoupon = appliedLoyaltyCoupon?.trim()?.takeIf { it.isNotBlank() }
            val finalItems = if (cleanCoupon != null) {
                val giftName = freeGiftPizzaName?.trim()?.ifBlank { "Mozzarella" } ?: "Mozzarella"
                val giftId = freeGiftProductId?.trim()?.ifBlank { "mozzarella" } ?: "mozzarella"
                items + OrderLineItem(
                    productId = giftId,
                    productName = "$giftName (GRATIS 10+1 · $cleanCoupon)",
                    unitPricePyg = 0L,
                    quantity = 1L,
                    lineTotalPyg = 0L
                )
            } else {
                items
            }

            val dateCode = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
            val randomSuffix = Random.nextInt(1000, 9999)
            val orderNumber = "PC-$dateCode-$randomSuffix"
            val nowMillis = System.currentTimeMillis()
            val resolvedBank = paymentBank.trim().ifBlank { settings.bankName }.take(80)
            val cleanPayerName = payerName.trim().ifBlank { cleanName }.take(100)
            val cleanPayerDoc = payerDocument.trim().take(40)
            val cleanPaymentRef = paymentReference.trim().take(120)
            val cleanReceiptImage = transferReceiptImage?.trim()?.takeIf { it.isNotBlank() }
            val paymentAuditBits = buildList {
                if (cleanPayerName != cleanName) add("Titular: $cleanPayerName")
                if (cleanPayerDoc.isNotBlank()) add("CI/RUC: $cleanPayerDoc")
                if (cleanPaymentRef.isNotBlank()) add("Ref: $cleanPaymentRef")
            }
            val loyaltyNote = if (cleanCoupon != null) {
                val giftName = freeGiftPizzaName?.trim()?.ifBlank { "Mozzarella" } ?: "Mozzarella"
                "[PREMIO 10+1 · Cupón $cleanCoupon · +1 $giftName GRATIS]"
            } else {
                null
            }
            val mergedNotes = listOfNotNull(
                additionalInstructions.trim().ifBlank { null },
                loyaltyNote,
                if (paymentAuditBits.isNotEmpty()) "[Pago ${paymentMethod.label} · ${paymentAuditBits.joinToString(" · ")}]" else null
            ).joinToString(" | ").take(400).ifBlank { null }

            val orderEntity = OrderEntity(
                id = orderId,
                orderNumber = orderNumber,
                customerName = cleanName,
                customerPhone = cleanPhone,
                desiredDate = cleanDate,
                additionalInstructions = mergedNotes,
                preparationMode = preparationMode.label,
                fulfillmentType = fulfillmentType.rawValue,
                neighborhood = neighborhood.trim().take(100).ifBlank { null },
                streetAndNumber = streetAndNumber.trim().take(150).ifBlank { null },
                deliveryReference = deliveryReference.trim().take(200).ifBlank { null },
                googleMapsLink = googleMapsLink.trim().take(300).ifBlank { null },
                pickupDate = pickupDate.trim().take(40).ifBlank { null },
                pickupTime = pickupTime.trim().take(20).ifBlank { null },
                itemsJson = encodeOrderItemsJson(finalItems),
                subtotalPyg = subtotal,
                deliveryFeePyg = deliveryFee,
                totalAmountPyg = totalAmount,
                status = OrderStatus.PENDING_PAYMENT.rawValue,
                whatsappUnlocked = false,
                paymentMethod = paymentMethod.rawValue,
                paymentBank = resolvedBank,
                paymentAlias = settings.paymentAlias,
                transferReceiptImage = cleanReceiptImage,
                paymentConfirmedAtMillis = null,
                confirmedByAdminId = null,
                confirmedByAdminEmail = null,
                cancellationReason = null,
                createdAtMillis = nowMillis,
                updatedAtMillis = nowMillis
            )

            ensureLocalSeeded()
            if (cloudClient.isConfigured()) {
                runCatching {
                    val remoteInv = cloudClient.fetchInventory()
                    if (remoteInv.isNotEmpty()) {
                        dao.upsertInventory(remoteInv)
                    }
                }
            }
            val updatedInventory = dao.reserveStockLocally(finalItems, "customer_order", nowMillis)
            dao.upsertOrder(orderEntity)
            if (cloudClient.isConfigured()) {
                cloudClient.insertPreOrder(orderEntity)
                for (inv in updatedInventory) {
                    runCatching {
                        cloudClient.upsertInventoryItem(inv)
                    }.onFailure { stockErr ->
                        systemLogStore.logWarn(
                            source = "Stock Supabase",
                            message = "No se pudo actualizar stock de ${inv.productName} tras pedido $orderNumber: ${stockErr.message}"
                        )
                    }
                }
                runCatching {
                    cloudClient.insertPaymentRecord(
                        order = orderEntity,
                        payerName = cleanPayerName,
                        payerDocument = cleanPayerDoc,
                        paymentReference = cleanPaymentRef,
                        notes = additionalInstructions.trim().ifBlank { null }
                    )
                }.onFailure { payErr ->
                    systemLogStore.logWarn(
                        source = "Pagos Supabase",
                        message = "No se pudo insertar en tabla payments para $orderNumber (ejecutá supabase_schema.sql actualizado): ${payErr.message}"
                    )
                }
            }

            Result.success(
                LocalSavedOrder(
                    orderId = orderId,
                    orderNumber = orderNumber,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    desiredDate = cleanDate,
                    additionalInstructions = mergedNotes.orEmpty(),
                    preparationMode = preparationMode.label,
                    fulfillmentType = fulfillmentType.rawValue,
                    neighborhood = neighborhood.trim(),
                    streetAndNumber = streetAndNumber.trim(),
                    deliveryReference = deliveryReference.trim(),
                    googleMapsLink = googleMapsLink.trim(),
                    pickupDate = pickupDate.trim(),
                    pickupTime = pickupTime.trim(),
                    items = finalItems,
                    totalAmountPyg = totalAmount,
                    paymentMethod = paymentMethod.rawValue,
                    paymentBank = resolvedBank,
                    paymentAlias = settings.paymentAlias,
                    whatsappNumber = settings.whatsappNumber,
                    status = OrderStatus.PENDING_PAYMENT.rawValue,
                    whatsappUnlocked = false,
                    createdAtMillis = nowMillis,
                    transferReceiptImage = cleanReceiptImage,
                    subtotalPyg = subtotal,
                    deliveryFeePyg = deliveryFee
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError(
                source = "Envío de Preorden",
                message = "Error al guardar o sincronizar el pedido $orderId",
                throwable = e
            )
            Result.failure(e)
        }
    }

    // --- Admin Streams ---

    fun observeAllOrders(): Flow<List<OrderModel>> {
        val localFlow = dao.observeOrders().map { list -> list.map { it.toModel() } }
        val syncFlow = periodicSyncTick(5_000L, source = "Sincronización Pedidos") {
            val remote = cloudClient.fetchAllOrders()
            if (remote.isNotEmpty()) dao.upsertOrders(remote)
        }
        return merge(localFlow, flow {
            syncFlow.collect { }
        })
    }

    fun observeAuditLogs(): Flow<List<PaymentAuditLogModel>> {
        val localFlow = dao.observeAuditLogs().map { list -> list.map { it.toModel() } }
        val syncFlow = periodicSyncTick(8_000L, source = "Sincronización Auditoría") {
            val remote = cloudClient.fetchAuditLogs()
            if (remote.isNotEmpty()) dao.upsertAuditLogs(remote)
        }
        return merge(localFlow, flow {
            syncFlow.collect { }
        })
    }

    // --- Admin Operations ---

    suspend fun runSupabaseDiagnostics(): Result<String> {
        if (!cloudClient.isConfigured()) {
            val msg = "Base online no configurada: completá URL y Anon Key de Supabase en Ajustes."
            systemLogStore.logWarn("Diagnóstico Supabase", msg)
            return Result.success(msg)
        }
        val failures = mutableListOf<String>()
        var productCount = 0
        var orderCount = 0
        runCatching { cloudClient.fetchProducts() }
            .onSuccess { productCount = it.size }
            .onFailure {
                failures.add("products")
                systemLogStore.logError("Diagnóstico Productos", "Fallo al leer tabla products en Supabase", it)
            }
        runCatching { cloudClient.fetchInventory() }
            .onFailure {
                failures.add("inventory")
                systemLogStore.logError("Diagnóstico Stock", "Fallo al leer tabla inventory en Supabase", it)
            }
        runCatching { cloudClient.fetchAllOrders() }
            .onSuccess { orderCount = it.size }
            .onFailure {
                failures.add("orders")
                systemLogStore.logError("Diagnóstico Pedidos", "Fallo al leer tabla orders en Supabase", it)
            }
        runCatching { cloudClient.fetchBusinessSettings() }
            .onFailure {
                failures.add("business_settings")
                systemLogStore.logError("Diagnóstico Ajustes", "Fallo al leer tabla business_settings en Supabase", it)
            }
        runCatching { cloudClient.checkPaymentsTable() }
            .onFailure {
                failures.add("payments")
                systemLogStore.logWarn("Diagnóstico Pagos", "Falta tabla payments en Supabase (ejecutá supabase_schema.sql): ${it.message}")
            }

        return if (failures.isEmpty()) {
            val okMsg = "Conexión OK ($productCount productos, $orderCount pedidos sincronizados)."
            systemLogStore.logInfo("Diagnóstico Supabase", okMsg)
            Result.success(okMsg)
        } else {
            val errMsg = "Fallaron las tablas: ${failures.joinToString(", ")}. Revisá el detalle abajo."
            Result.failure(IllegalStateException(errMsg))
        }
    }

    suspend fun seedInitialCatalogIfNeeded(): Result<Unit> {
        return try {
            ensureLocalSeeded()
            if (cloudClient.isConfigured()) {
                val now = System.currentTimeMillis()
                val remoteProducts = cloudClient.fetchProducts()
                val remoteIds = remoteProducts.map { it.id }.toSet()
                val missingRemoteProducts = DefaultCatalogDefaults.defaultProducts
                    .filter { it.id !in remoteIds }
                    .map {
                        ProductEntity(
                            id = it.id,
                            name = it.name,
                            description = it.description,
                            pricePyg = it.pricePyg,
                            active = it.active,
                            imageKey = it.imageKey,
                            sortOrder = it.sortOrder,
                            createdAtMillis = now,
                            updatedAtMillis = now
                        )
                    }
                if (missingRemoteProducts.isNotEmpty()) {
                    runCatching {
                        cloudClient.insertProductsIgnoreDuplicates(missingRemoteProducts)
                    }
                }
                val mergedRemoteProducts = if (missingRemoteProducts.isNotEmpty()) {
                    runCatching { cloudClient.fetchProducts() }.getOrDefault(remoteProducts)
                } else {
                    remoteProducts
                }
                if (mergedRemoteProducts.isNotEmpty()) {
                    dao.upsertProducts(mergedRemoteProducts)
                }

                val remoteInv = cloudClient.fetchInventory()
                val remoteInvIds = remoteInv.map { it.id }.toSet()
                val missingRemoteInv = DefaultCatalogDefaults.defaultInventory
                    .filter { it.id !in remoteInvIds }
                    .map {
                        InventoryEntity(
                            id = it.id,
                            productName = it.productName,
                            stock = it.stock,
                            lowStockThreshold = it.lowStockThreshold,
                            updatedBy = "system",
                            updatedAtMillis = now
                        )
                    }
                if (missingRemoteInv.isNotEmpty()) {
                    runCatching {
                        cloudClient.insertInventoryIgnoreDuplicates(missingRemoteInv)
                    }
                }
                val mergedRemoteInv = if (missingRemoteInv.isNotEmpty()) {
                    runCatching { cloudClient.fetchInventory() }.getOrDefault(remoteInv)
                } else {
                    remoteInv
                }
                if (mergedRemoteInv.isNotEmpty()) {
                    dao.upsertInventory(mergedRemoteInv)
                }
                cloudClient.fetchBusinessSettings()?.let { dao.upsertSettings(it) }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError(
                source = "Carga Inicial Catálogo",
                message = "Error al cargar catálogo/inventario desde Supabase",
                throwable = e
            )
            Result.failure(e)
        }
    }

    suspend fun confirmOrderPayment(orderId: String, note: String = "Depósito Itaú verificado manualmente"): Result<Unit> {
        return try {
            require(orderId.isNotBlank()) { "ID de pedido inválido." }
            val now = System.currentTimeMillis()
            val adminId = "admin_local"
            val adminEmail = DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL

            dao.confirmOrderPaymentLocally(orderId, adminId, adminEmail, note, now)
            val updatedOrder = dao.getOrderById(orderId)

            if (cloudClient.isConfigured() && updatedOrder != null) {
                cloudClient.patchOrderAndStatus(
                    orderId = orderId,
                    orderPatch = JSONObject().apply {
                        put("status", OrderStatus.PAYMENT_CONFIRMED.rawValue)
                        put("whatsapp_unlocked", true)
                        put("payment_confirmed_at_ms", now)
                        put("confirmed_by_admin_id", adminId)
                        put("confirmed_by_admin_email", adminEmail)
                        put("updated_at_ms", now)
                    },
                    statusPatch = JSONObject().apply {
                        put("status", OrderStatus.PAYMENT_CONFIRMED.rawValue)
                        put("whatsapp_unlocked", true)
                        put("updated_at_ms", now)
                    }
                )
                runCatching {
                    cloudClient.patchPaymentStatus(
                        orderId = orderId,
                        status = OrderStatus.PAYMENT_CONFIRMED.rawValue,
                        verifiedByAdminId = adminId,
                        verifiedByAdminEmail = adminEmail,
                        verifiedAtMillis = now,
                        note = note.take(300)
                    )
                }
                cloudClient.insertAuditLog(
                    AuditLogEntity(
                        id = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}",
                        orderId = orderId,
                        orderNumber = updatedOrder.orderNumber,
                        adminId = adminId,
                        adminEmail = adminEmail,
                        action = "CONFIRM_PAYMENT",
                        previousStatus = OrderStatus.PENDING_PAYMENT.rawValue,
                        newStatus = OrderStatus.PAYMENT_CONFIRMED.rawValue,
                        amountPyg = updatedOrder.totalAmountPyg,
                        note = note.take(300),
                        createdAtMillis = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError("Admin Confirmar Pago", "Error al sincronizar confirmación de $orderId", e)
            Result.failure(e)
        }
    }

    suspend fun advanceOrderStatus(order: OrderModel, nextStatus: OrderStatus): Result<Unit> {
        return try {
            require(nextStatus != OrderStatus.PENDING_PAYMENT && nextStatus != OrderStatus.CANCELLED)
            val now = System.currentTimeMillis()
            val existing = dao.getOrderById(order.id)
            if (existing != null) {
                dao.upsertOrder(
                    existing.copy(
                        status = nextStatus.rawValue,
                        whatsappUnlocked = true,
                        updatedAtMillis = now
                    )
                )
            }
            val log = AuditLogEntity(
                id = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}",
                orderId = order.id,
                orderNumber = order.orderNumber,
                adminId = "admin_local",
                adminEmail = DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL,
                action = "STATUS_CHANGE",
                previousStatus = order.status,
                newStatus = nextStatus.rawValue,
                amountPyg = order.totalAmountPyg,
                note = "Estado cambiado a ${nextStatus.labelEs}",
                createdAtMillis = now
            )
            dao.insertAuditLog(log)

            if (cloudClient.isConfigured()) {
                cloudClient.patchOrderAndStatus(
                    orderId = order.id,
                    orderPatch = JSONObject().apply {
                        put("status", nextStatus.rawValue)
                        put("updated_at_ms", now)
                    },
                    statusPatch = JSONObject().apply {
                        put("status", nextStatus.rawValue)
                        put("whatsapp_unlocked", true)
                        put("updated_at_ms", now)
                    }
                )
                cloudClient.insertAuditLog(log)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatusAndWhatsapp(
        order: OrderModel,
        targetStatus: OrderStatus,
        whatsappUnlocked: Boolean
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val adminId = "admin_local"
            val adminEmail = DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL
            val existing = dao.getOrderById(order.id)
            if (existing != null) {
                dao.upsertOrder(
                    existing.copy(
                        status = targetStatus.rawValue,
                        whatsappUnlocked = whatsappUnlocked,
                        paymentConfirmedAtMillis = existing.paymentConfirmedAtMillis
                            ?: if (targetStatus != OrderStatus.PENDING_PAYMENT && targetStatus != OrderStatus.CANCELLED) now else null,
                        updatedAtMillis = now
                    )
                )
            }
            val log = AuditLogEntity(
                id = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}",
                orderId = order.id,
                orderNumber = order.orderNumber,
                adminId = adminId,
                adminEmail = adminEmail,
                action = "MANUAL_UPDATE",
                previousStatus = order.status,
                newStatus = targetStatus.rawValue,
                amountPyg = order.totalAmountPyg,
                note = "Manual: ${targetStatus.labelEs} · WhatsApp ${if (whatsappUnlocked) "desbloqueado" else "bloqueado"}",
                createdAtMillis = now
            )
            dao.insertAuditLog(log)

            if (cloudClient.isConfigured()) {
                cloudClient.patchOrderAndStatus(
                    orderId = order.id,
                    orderPatch = JSONObject().apply {
                        put("status", targetStatus.rawValue)
                        put("whatsapp_unlocked", whatsappUnlocked)
                        put("updated_at_ms", now)
                    },
                    statusPatch = JSONObject().apply {
                        put("status", targetStatus.rawValue)
                        put("whatsapp_unlocked", whatsappUnlocked)
                        put("updated_at_ms", now)
                    }
                )
                runCatching {
                    cloudClient.patchPaymentStatus(
                        orderId = order.id,
                        status = targetStatus.rawValue,
                        verifiedByAdminId = adminId,
                        verifiedByAdminEmail = adminEmail,
                        verifiedAtMillis = now,
                        note = "Actualizado manualmente por Admin (${targetStatus.labelEs})"
                    )
                }
                cloudClient.insertAuditLog(log)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError("Admin Actualización Manual", "Error actualizando ${order.orderNumber} en Supabase", e)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(order: OrderModel, reason: String): Result<Unit> {
        return try {
            val cleanReason = reason.trim().ifBlank { "Cancelado por el administrador" }.take(200)
            val now = System.currentTimeMillis()
            val existing = dao.getOrderById(order.id)
            val restoredInventory = if (existing != null && existing.status != OrderStatus.CANCELLED.rawValue) {
                dao.restoreStockLocally(decodeOrderItemsJson(existing.itemsJson), "admin_cancel", now)
            } else {
                emptyList()
            }
            if (existing != null) {
                dao.upsertOrder(
                    existing.copy(
                        status = OrderStatus.CANCELLED.rawValue,
                        whatsappUnlocked = false,
                        cancellationReason = cleanReason,
                        updatedAtMillis = now
                    )
                )
            }
            val log = AuditLogEntity(
                id = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}",
                orderId = order.id,
                orderNumber = order.orderNumber,
                adminId = "admin_local",
                adminEmail = DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL,
                action = "CANCEL_ORDER",
                previousStatus = order.status,
                newStatus = OrderStatus.CANCELLED.rawValue,
                amountPyg = order.totalAmountPyg,
                note = cleanReason,
                createdAtMillis = now
            )
            dao.insertAuditLog(log)

            if (cloudClient.isConfigured()) {
                for (inv in restoredInventory) {
                    runCatching { cloudClient.upsertInventoryItem(inv) }
                }
                cloudClient.patchOrderAndStatus(
                    orderId = order.id,
                    orderPatch = JSONObject().apply {
                        put("status", OrderStatus.CANCELLED.rawValue)
                        put("whatsapp_unlocked", false)
                        put("cancellation_reason", cleanReason)
                        put("updated_at_ms", now)
                    },
                    statusPatch = JSONObject().apply {
                        put("status", OrderStatus.CANCELLED.rawValue)
                        put("whatsapp_unlocked", false)
                        put("updated_at_ms", now)
                    }
                )
                runCatching {
                    cloudClient.patchPaymentStatus(
                        orderId = order.id,
                        status = OrderStatus.CANCELLED.rawValue,
                        verifiedByAdminId = "admin_local",
                        verifiedByAdminEmail = DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL,
                        verifiedAtMillis = now,
                        note = cleanReason
                    )
                }
                cloudClient.insertAuditLog(log)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adjustInventoryStock(productId: String, productName: String, newStock: Long, lowThreshold: Long): Result<Unit> {
        return try {
            require(newStock >= 0L) { "El stock no puede ser negativo." }
            require(lowThreshold >= 0L) { "La alerta mínima no puede ser negativa." }
            val now = System.currentTimeMillis()
            val inv = InventoryEntity(
                id = productId,
                productName = productName,
                stock = newStock,
                lowStockThreshold = lowThreshold,
                updatedBy = "admin_local",
                updatedAtMillis = now
            )
            dao.upsertInventoryItem(inv)
            val log = AuditLogEntity(
                id = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}",
                orderId = productId,
                orderNumber = "STOCK-$productId".take(32),
                adminId = "admin_local",
                adminEmail = DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL,
                action = "STOCK_ADJUSTMENT",
                previousStatus = productName,
                newStatus = "STOCK_$newStock",
                amountPyg = 0L,
                note = "Stock ajustado a $newStock unidades ($productName)",
                createdAtMillis = now
            )
            dao.insertAuditLog(log)

            if (cloudClient.isConfigured()) {
                cloudClient.upsertInventoryItem(inv)
                cloudClient.insertAuditLog(log)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
        productId: String,
        name: String,
        description: String,
        pricePyg: Long,
        active: Boolean,
        imageKey: String,
        sortOrder: Long,
        isNew: Boolean
    ): Result<Unit> {
        return try {
            require(productId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "ID de producto inválido." }
            require(name.trim().length in 1..80) { "Nombre de pizza inválido." }
            require(pricePyg in 1..10_000_000) { "Precio debe ser mayor a 0 Gs." }
            val now = System.currentTimeMillis()
            val existingCreated = if (isNew) {
                now
            } else {
                dao.getProductsCount().firstOrNull { it.id == productId }?.createdAtMillis ?: now
            }

            val product = ProductEntity(
                id = productId,
                name = name.trim(),
                description = description.trim().take(300),
                pricePyg = pricePyg,
                active = active,
                imageKey = imageKey,
                sortOrder = sortOrder,
                createdAtMillis = existingCreated,
                updatedAtMillis = now
            )
            dao.upsertProduct(product)
            if (cloudClient.isConfigured()) {
                cloudClient.upsertProduct(product)
            }
            if (isNew) {
                val inv = InventoryEntity(
                    id = productId,
                    productName = name.trim(),
                    stock = DefaultCatalogDefaults.INITIAL_STOCK,
                    lowStockThreshold = 5L,
                    updatedBy = "admin_local",
                    updatedAtMillis = now
                )
                dao.upsertInventoryItem(inv)
                if (cloudClient.isConfigured()) {
                    cloudClient.upsertInventoryItem(inv)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBusinessSettings(settings: BusinessSettingsModel): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val entity = BusinessSettingsEntity(
                id = "default",
                brandName = settings.brandName.trim().take(80),
                instagramHandle = settings.instagramHandle.trim().take(60),
                whatsappNumber = settings.whatsappNumber.trim().take(20),
                bankName = settings.bankName.trim().take(80),
                paymentAlias = settings.paymentAlias.trim().take(120),
                deliveryCity = settings.deliveryCity.trim().take(80),
                deliveryFeePyg = settings.deliveryFeePyg.coerceAtLeast(0L),
                currency = "PYG",
                acceptingOrders = settings.acceptingOrders,
                treasureCode = settings.treasureCode.trim().uppercase().take(40).ifBlank { "PIZZACLUB-ORO" },
                treasureReward = settings.treasureReward.trim().take(160).ifBlank { "Dip Artesanal + 10% OFF en tu próxima pizza" },
                googleReviewUrl = settings.googleReviewUrl.trim().take(300)
                    .ifBlank { DefaultCatalogDefaults.defaultSettings.googleReviewUrl },
                pwaInstallUrl = settings.pwaInstallUrl.trim().take(300)
                    .ifBlank { DefaultCatalogDefaults.defaultSettings.pwaInstallUrl },
                updatedAtMillis = now
            )
            dao.upsertSettings(entity)
            if (cloudClient.isConfigured()) {
                cloudClient.upsertBusinessSettings(entity)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError("Admin Ajustes", "Error al guardar configuración comercial en Supabase", e)
            Result.failure(e)
        }
    }

    fun observeFinanceEntries(): Flow<List<FinanceEntryModel>> {
        val localFlow = dao.observeFinanceEntries().map { list -> list.map { it.toModel() } }
        val syncFlow = periodicSyncTick(8_000L, source = "Sincronización Finanzas") {
            val remote = cloudClient.fetchFinanceEntries()
            if (remote.isNotEmpty()) {
                dao.upsertFinanceEntries(remote)
            }
        }
        return merge(localFlow, flow {
            syncFlow.collect { }
        })
    }

    suspend fun addFinanceEntry(
        type: FinanceEntryType,
        category: String,
        description: String,
        amountPyg: Long,
        entryDateMillis: Long = System.currentTimeMillis()
    ): Result<Unit> {
        return try {
            val cleanCategory = category.trim().ifBlank {
                if (type == FinanceEntryType.INCOME) "Otro ingreso" else "Otro gasto"
            }.take(80)
            val cleanDesc = description.trim().take(240)
            require(cleanDesc.isNotBlank()) { "Ingresá una descripción o concepto." }
            require(amountPyg > 0L) { "El monto debe ser mayor a 0 Gs." }

            val now = System.currentTimeMillis()
            val entity = FinanceEntryEntity(
                id = "fin_${UUID.randomUUID().toString().replace("-", "").take(20)}",
                type = type.rawValue,
                category = cleanCategory,
                description = cleanDesc,
                amountPyg = amountPyg,
                entryDateMillis = entryDateMillis,
                createdBy = DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            dao.upsertFinanceEntry(entity)
            if (cloudClient.isConfigured()) {
                runCatching { cloudClient.upsertFinanceEntry(entity) }
                    .onFailure { err ->
                        systemLogStore.logWarn("Finanzas Supabase", err.message ?: "Guardado local; pendiente sync SQL.")
                    }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError("Admin Finanzas", "Error al registrar movimiento financiero", e)
            Result.failure(e)
        }
    }

    suspend fun deleteFinanceEntry(id: String): Result<Unit> {
        return try {
            require(id.isNotBlank()) { "Movimiento inválido." }
            dao.deleteFinanceEntryById(id)
            if (cloudClient.isConfigured()) {
                runCatching { cloudClient.deleteFinanceEntry(id) }
                    .onFailure { err ->
                        systemLogStore.logWarn("Finanzas Supabase", err.message ?: "Eliminado local.")
                    }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            systemLogStore.logError("Admin Finanzas", "Error al eliminar movimiento $id", e)
            Result.failure(e)
        }
    }
}
