package com.example.data

import android.content.Context
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class CloudDbConfig(
    val url: String,
    val anonKey: String
) {
    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("YOUR_", ignoreCase = true) &&
            anonKey.length > 20 &&
            !anonKey.contains("YOUR_", ignoreCase = true)
}

class SupabaseRestClient(private val context: Context) {
    companion object {
        private val REST_SUFFIX_REGEX = Regex("/rest/v1$", RegexOption.IGNORE_CASE)

        fun normalizeSupabaseUrl(raw: String): String {
            return raw.trim()
                .trimEnd('/')
                .replace(REST_SUFFIX_REGEX, "")
                .trimEnd('/')
        }

        fun buildRestHeaders(anonKey: String): Map<String, String> = buildMap {
            val cleanKey = anonKey.trim()
            put("apikey", cleanKey)
            put("Content-Type", "application/json")
            if (cleanKey.startsWith("eyJ")) {
                put("Authorization", "Bearer $cleanKey")
            }
        }

        fun buildPaymentPayload(
            order: OrderEntity,
            payerName: String = order.customerName,
            payerDocument: String = "",
            paymentReference: String = "",
            notes: String? = order.additionalInstructions
        ): JSONObject {
            val cleanPayer = payerName.trim().ifBlank { order.customerName }.take(100)
            val cleanDoc = payerDocument.trim().take(40)
            val cleanRef = paymentReference.trim().take(120)
            val paymentId = "pay_${order.id.removePrefix("ord_")}"
            return JSONObject().apply {
                put("id", paymentId)
                put("order_id", order.id)
                put("order_number", order.orderNumber)
                put("customer_name", order.customerName)
                put("customer_phone", order.customerPhone)
                put("payment_method", order.paymentMethod)
                put("payment_bank", order.paymentBank)
                put("payment_alias", order.paymentAlias)
                put("payer_name", cleanPayer)
                put("payer_document", if (cleanDoc.isBlank()) JSONObject.NULL else cleanDoc)
                put("payment_reference", if (cleanRef.isBlank()) JSONObject.NULL else cleanRef)
                put("currency", "PYG")
                put("subtotal_pyg", order.subtotalPyg)
                put("total_amount_pyg", order.totalAmountPyg)
                put("status", order.status)
                put("notes", if (notes.isNullOrBlank()) JSONObject.NULL else notes.take(400))
                put(
                    "metadata",
                    JSONObject().apply {
                        put("fulfillment_type", order.fulfillmentType)
                        put("preparation_mode", order.preparationMode)
                        put("delivery_fee_pyg", order.deliveryFeePyg)
                        put("source", "android")
                    }
                )
                put("created_at_ms", order.createdAtMillis)
                put("updated_at_ms", order.updatedAtMillis)
                if (!order.transferReceiptImage.isNullOrBlank()) {
                    put("receipt_image_data", order.transferReceiptImage)
                }
            }
        }
    }

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences("pizza_club_cloud_prefs", Context.MODE_PRIVATE)
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun currentConfig(): CloudDbConfig {
        val savedUrl = normalizeSupabaseUrl(prefs.getString("supabase_url", "").orEmpty())
        val savedKey = prefs.getString("supabase_anon_key", "")?.trim().orEmpty()
        if (savedUrl.startsWith("https://") && savedKey.length > 20) {
            return CloudDbConfig(savedUrl, savedKey)
        }
        val envUrl = normalizeSupabaseUrl(BuildConfig.SUPABASE_URL)
        val envKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        return CloudDbConfig(envUrl, envKey)
    }

    fun saveRuntimeConfig(url: String, anonKey: String) {
        prefs.edit()
            .putString("supabase_url", normalizeSupabaseUrl(url))
            .putString("supabase_anon_key", anonKey.trim())
            .apply()
    }

    fun clearRuntimeConfig() {
        prefs.edit().remove("supabase_url").remove("supabase_anon_key").apply()
    }

    fun isConfigured(): Boolean = currentConfig().isConfigured

    private suspend fun execute(request: Request): String = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${bodyStr.take(240)}")
            }
            bodyStr
        }
    }

    private fun baseRequest(cfg: CloudDbConfig, pathWithQuery: String): Request.Builder {
        val normalizedBase = normalizeSupabaseUrl(cfg.url)
        val builder = Request.Builder()
            .url("$normalizedBase/rest/v1/$pathWithQuery")
        buildRestHeaders(cfg.anonKey).forEach { (k, v) ->
            builder.header(k, v)
        }
        return builder
    }

    suspend fun fetchProducts(): List<ProductEntity> {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return emptyList()
        val body = execute(baseRequest(cfg, "products?select=*&order=sort_order.asc").get().build())
        val arr = JSONArray(body)
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    ProductEntity(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        description = o.optString("description"),
                        pricePyg = o.optLong("price_pyg", 40_000L),
                        active = o.optBoolean("active", true),
                        imageKey = o.optString("image_key", "pepperoni"),
                        sortOrder = o.optLong("sort_order", i.toLong()),
                        createdAtMillis = o.optLong("created_at_ms", now),
                        updatedAtMillis = o.optLong("updated_at_ms", now)
                    )
                )
            }
        }
    }

    suspend fun fetchInventory(): List<InventoryEntity> {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return emptyList()
        val body = execute(baseRequest(cfg, "inventory?select=*").get().build())
        val arr = JSONArray(body)
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    InventoryEntity(
                        id = o.optString("id"),
                        productName = o.optString("product_name"),
                        stock = o.optLong("stock", 20L),
                        lowStockThreshold = o.optLong("low_stock_threshold", 5L),
                        updatedBy = o.optString("updated_by", "system"),
                        updatedAtMillis = o.optLong("updated_at_ms", now)
                    )
                )
            }
        }
    }

    suspend fun fetchBusinessSettings(): BusinessSettingsEntity? {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return null
        val body = execute(baseRequest(cfg, "business_settings?id=eq.default&select=*&limit=1").get().build())
        val arr = JSONArray(body)
        if (arr.length() == 0) return null
        val o = arr.getJSONObject(0)
        val rawBrand = o.optString("brand_name", "").trim()
        val resolvedBrand = if (rawBrand.isBlank() || rawBrand.equals("Pizza Club", ignoreCase = true)) {
            "OnePizza Club"
        } else {
            rawBrand
        }
        return BusinessSettingsEntity(
            id = o.optString("id", "default"),
            brandName = resolvedBrand,
            instagramHandle = o.optString("instagram_handle", "@Pizza.Club1"),
            whatsappNumber = o.optString("whatsapp_number", "59593551936"),
            bankName = o.optString("bank_name", "Itaú Paraguay"),
            paymentAlias = o.optString("payment_alias", DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL),
            deliveryCity = o.optString("delivery_city", "Ciudad del Este"),
            deliveryFeePyg = o.optLong("delivery_fee_pyg", DefaultCatalogDefaults.DEFAULT_DELIVERY_FEE_PYG).coerceAtLeast(0L),
            currency = o.optString("currency", "PYG"),
            acceptingOrders = o.optBoolean("accepting_orders", true),
            treasureCode = o.optString("treasure_code", "PIZZACLUB-ORO"),
            treasureReward = o.optString("treasure_reward", DefaultCatalogDefaults.defaultSettings.treasureReward),
            googleReviewUrl = o.optString("google_review_url", DefaultCatalogDefaults.defaultSettings.googleReviewUrl),
            pwaInstallUrl = o.optString("pwa_install_url", DefaultCatalogDefaults.defaultSettings.pwaInstallUrl),
            updatedAtMillis = o.optLong("updated_at_ms", System.currentTimeMillis())
        )
    }

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key).takeIf { !it.isNaN() }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun parseOrderStatusTrackerJson(o: JSONObject): OrderStatusTrackerModel {
        val now = System.currentTimeMillis()
        return OrderStatusTrackerModel(
            id = o.optString("id"),
            orderNumber = o.optString("order_number"),
            status = o.optString("status", OrderStatus.PENDING_PAYMENT.rawValue),
            whatsappUnlocked = o.optBoolean("whatsapp_unlocked", false),
            totalAmountPyg = o.optLong("total_amount_pyg", 0L),
            fulfillmentType = o.optString("fulfillment_type", FulfillmentType.DELIVERY.rawValue),
            driverName = o.optString("driver_name").ifBlank { null },
            driverLat = o.optNullableDouble("driver_lat"),
            driverLng = o.optNullableDouble("driver_lng"),
            customerLat = o.optNullableDouble("customer_lat"),
            customerLng = o.optNullableDouble("customer_lng"),
            etaMinutes = o.optInt("eta_minutes", 45).coerceIn(1, 180),
            deliveryProgress = o.optInt("delivery_progress", 0).coerceIn(0, 100),
            trackingNote = o.optString("tracking_note").ifBlank { null },
            driverUpdatedAtMillis = o.optNullableLong("driver_updated_at_ms"),
            createdAt = EpochTimestamp(o.optLong("created_at_ms", now)),
            updatedAt = EpochTimestamp(o.optLong("updated_at_ms", now))
        )
    }

    suspend fun fetchOrderStatusOnce(orderId: String): OrderStatusTrackerModel? {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return null
        val enc = URLEncoder.encode(orderId, "UTF-8")
        val body = execute(baseRequest(cfg, "order_status?id=eq.$enc&select=*&limit=1").get().build())
        var arr = JSONArray(body)
        if (arr.length() == 0) {
            val fallbackBody = execute(
                baseRequest(cfg, "orders?id=eq.$enc&select=id,order_number,status,whatsapp_unlocked,total_amount_pyg,fulfillment_type,created_at_ms,updated_at_ms&limit=1")
                    .get()
                    .build()
            )
            arr = JSONArray(fallbackBody)
            if (arr.length() == 0) return null
        }
        return parseOrderStatusTrackerJson(arr.getJSONObject(0))
    }

    suspend fun fetchAllOrderStatuses(): Map<String, OrderStatusTrackerModel> {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return emptyMap()
        val body = execute(baseRequest(cfg, "order_status?select=*&limit=120").get().build())
        val arr = JSONArray(body)
        return buildMap {
            for (i in 0 until arr.length()) {
                val tracker = parseOrderStatusTrackerJson(arr.getJSONObject(i))
                if (tracker.id.isNotBlank()) {
                    put(tracker.id, tracker)
                }
            }
        }
    }

    suspend fun fetchAllOrders(): List<OrderEntity> {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return emptyList()
        val body = execute(baseRequest(cfg, "orders?select=*&order=created_at_ms.desc&limit=100").get().build())
        val trackerMap = runCatching { fetchAllOrderStatuses() }.getOrDefault(emptyMap())
        val arr = JSONArray(body)
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val itemsRaw = o.opt("items")
                val itemsJsonStr = when (itemsRaw) {
                    is JSONArray -> itemsRaw.toString()
                    is String -> itemsRaw
                    else -> "[]"
                }
                val orderId = o.optString("id")
                val tracker = trackerMap[orderId]
                add(
                    OrderEntity(
                        id = orderId,
                        orderNumber = o.optString("order_number"),
                        customerName = o.optString("customer_name"),
                        customerPhone = o.optString("customer_phone"),
                        desiredDate = o.optString("desired_date"),
                        additionalInstructions = o.optString("additional_instructions").ifBlank { null },
                        preparationMode = o.optString("preparation_mode", PreparationMode.READY_TO_EAT.label),
                        fulfillmentType = o.optString("fulfillment_type", FulfillmentType.DELIVERY.rawValue),
                        neighborhood = o.optString("neighborhood").ifBlank { null },
                        streetAndNumber = o.optString("street_and_number").ifBlank { null },
                        deliveryReference = o.optString("delivery_reference").ifBlank { null },
                        googleMapsLink = o.optString("google_maps_link").ifBlank { null },
                        pickupDate = o.optString("pickup_date").ifBlank { null },
                        pickupTime = o.optString("pickup_time").ifBlank { null },
                        itemsJson = itemsJsonStr,
                        subtotalPyg = o.optLong("subtotal_pyg", 0L),
                        deliveryFeePyg = o.optLong("delivery_fee_pyg", 0L),
                        totalAmountPyg = o.optLong("total_amount_pyg", 0L),
                        status = o.optString("status", OrderStatus.PENDING_PAYMENT.rawValue),
                        whatsappUnlocked = o.optBoolean("whatsapp_unlocked", false),
                        paymentMethod = o.optString("payment_method", "BANK_TRANSFER"),
                        paymentBank = o.optString("payment_bank", "Itaú Paraguay"),
                        paymentAlias = o.optString("payment_alias", DefaultCatalogDefaults.BOOTSTRAP_ADMIN_EMAIL),
                        transferReceiptImage = o.optString("transfer_receipt_image").ifBlank { null },
                        paymentConfirmedAtMillis = if (o.isNull("payment_confirmed_at_ms")) null else o.optLong("payment_confirmed_at_ms"),
                        confirmedByAdminId = o.optString("confirmed_by_admin_id").ifBlank { null },
                        confirmedByAdminEmail = o.optString("confirmed_by_admin_email").ifBlank { null },
                        cancellationReason = o.optString("cancellation_reason").ifBlank { null },
                        driverName = tracker?.driverName,
                        driverLat = tracker?.driverLat,
                        driverLng = tracker?.driverLng,
                        customerLat = tracker?.customerLat,
                        customerLng = tracker?.customerLng,
                        etaMinutes = tracker?.etaMinutes ?: 45,
                        deliveryProgress = tracker?.deliveryProgress ?: 0,
                        trackingNote = tracker?.trackingNote,
                        driverUpdatedAtMillis = tracker?.driverUpdatedAtMillis,
                        createdAtMillis = o.optLong("created_at_ms", now),
                        updatedAtMillis = o.optLong("updated_at_ms", now)
                    )
                )
            }
        }
    }

    suspend fun fetchAuditLogs(): List<AuditLogEntity> {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return emptyList()
        val body = execute(baseRequest(cfg, "payment_audit_logs?select=*&order=created_at_ms.desc&limit=60").get().build())
        val arr = JSONArray(body)
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    AuditLogEntity(
                        id = o.optString("id"),
                        orderId = o.optString("order_id"),
                        orderNumber = o.optString("order_number"),
                        adminId = o.optString("admin_id"),
                        adminEmail = o.optString("admin_email"),
                        action = o.optString("action"),
                        previousStatus = o.optString("previous_status"),
                        newStatus = o.optString("new_status"),
                        amountPyg = o.optLong("amount_pyg", 0L),
                        note = o.optString("note").ifBlank { null },
                        createdAtMillis = o.optLong("created_at_ms", now)
                    )
                )
            }
        }
    }

    suspend fun insertPreOrder(order: OrderEntity) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val orderObj = JSONObject().apply {
            put("id", order.id)
            put("order_number", order.orderNumber)
            put("customer_name", order.customerName)
            put("customer_phone", order.customerPhone)
            put("desired_date", order.desiredDate)
            put("additional_instructions", order.additionalInstructions)
            put("preparation_mode", order.preparationMode)
            put("fulfillment_type", order.fulfillmentType)
            put("neighborhood", order.neighborhood)
            put("street_and_number", order.streetAndNumber)
            put("delivery_reference", order.deliveryReference)
            put("google_maps_link", order.googleMapsLink)
            put("pickup_date", order.pickupDate)
            put("pickup_time", order.pickupTime)
            put("items", JSONArray(order.itemsJson))
            put("subtotal_pyg", order.subtotalPyg)
            put("delivery_fee_pyg", order.deliveryFeePyg)
            put("total_amount_pyg", order.totalAmountPyg)
            put("status", order.status)
            put("whatsapp_unlocked", order.whatsappUnlocked)
            put("payment_method", order.paymentMethod)
            put("payment_bank", order.paymentBank)
            put("payment_alias", order.paymentAlias)
            if (!order.transferReceiptImage.isNullOrBlank()) {
                put("transfer_receipt_image", order.transferReceiptImage)
            }
            put("created_at_ms", order.createdAtMillis)
            put("updated_at_ms", order.updatedAtMillis)
        }
        try {
            execute(
                baseRequest(cfg, "orders")
                    .header("Prefer", "return=minimal")
                    .post(orderObj.toString().toRequestBody(jsonMediaType))
                    .build()
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("PGRST204") || msg.contains("transfer_receipt_image") || msg.contains("delivery_fee_pyg")) {
                orderObj.remove("transfer_receipt_image")
                orderObj.remove("delivery_fee_pyg")
                execute(
                    baseRequest(cfg, "orders")
                        .header("Prefer", "return=minimal")
                        .post(orderObj.toString().toRequestBody(jsonMediaType))
                        .build()
                )
            } else {
                throw e
            }
        }
        val statusObj = JSONObject().apply {
            put("id", order.id)
            put("order_number", order.orderNumber)
            put("status", order.status)
            put("whatsapp_unlocked", order.whatsappUnlocked)
            put("total_amount_pyg", order.totalAmountPyg)
            put("fulfillment_type", order.fulfillmentType)
            put("eta_minutes", order.etaMinutes)
            put("delivery_progress", order.deliveryProgress)
            put("created_at_ms", order.createdAtMillis)
            put("updated_at_ms", order.updatedAtMillis)
        }
        try {
            execute(
                baseRequest(cfg, "order_status")
                    .header("Prefer", "return=minimal")
                    .post(statusObj.toString().toRequestBody(jsonMediaType))
                    .build()
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("PGRST204") || msg.contains("eta_minutes") || msg.contains("delivery_progress")) {
                statusObj.remove("eta_minutes")
                statusObj.remove("delivery_progress")
                execute(
                    baseRequest(cfg, "order_status")
                        .header("Prefer", "return=minimal")
                        .post(statusObj.toString().toRequestBody(jsonMediaType))
                        .build()
                )
            } else {
                throw e
            }
        }
    }

    suspend fun patchOrderAndStatus(
        orderId: String,
        orderPatch: JSONObject,
        statusPatch: JSONObject
    ) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val enc = URLEncoder.encode(orderId, "UTF-8")
        execute(
            baseRequest(cfg, "orders?id=eq.$enc")
                .header("Prefer", "return=minimal")
                .patch(orderPatch.toString().toRequestBody(jsonMediaType))
                .build()
        )
        execute(
            baseRequest(cfg, "order_status?id=eq.$enc")
                .header("Prefer", "return=minimal")
                .patch(statusPatch.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun insertPaymentRecord(
        order: OrderEntity,
        payerName: String = order.customerName,
        payerDocument: String = "",
        paymentReference: String = "",
        notes: String? = order.additionalInstructions
    ) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val paymentObj = buildPaymentPayload(
            order = order,
            payerName = payerName,
            payerDocument = payerDocument,
            paymentReference = paymentReference,
            notes = notes
        )
        try {
            execute(
                baseRequest(cfg, "payments")
                    .header("Prefer", "return=minimal")
                    .post(paymentObj.toString().toRequestBody(jsonMediaType))
                    .build()
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (paymentObj.has("receipt_image_data") && (msg.contains("PGRST204") || msg.contains("receipt_image_data"))) {
                paymentObj.remove("receipt_image_data")
                execute(
                    baseRequest(cfg, "payments")
                        .header("Prefer", "return=minimal")
                        .post(paymentObj.toString().toRequestBody(jsonMediaType))
                        .build()
                )
            } else {
                throw e
            }
        }
    }

    suspend fun patchPaymentStatus(
        orderId: String,
        status: String,
        verifiedByAdminId: String,
        verifiedByAdminEmail: String,
        verifiedAtMillis: Long,
        note: String? = null
    ) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val enc = URLEncoder.encode(orderId, "UTF-8")
        val patch = JSONObject().apply {
            put("status", status)
            put("verified_by_admin_id", verifiedByAdminId)
            put("verified_by_admin_email", verifiedByAdminEmail)
            put("verified_at_ms", verifiedAtMillis)
            put("updated_at_ms", verifiedAtMillis)
            if (!note.isNullOrBlank()) {
                put("notes", note.take(300))
            }
        }
        execute(
            baseRequest(cfg, "payments?order_id=eq.$enc")
                .header("Prefer", "return=minimal")
                .patch(patch.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun checkPaymentsTable(): Int {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return 0
        val body = execute(baseRequest(cfg, "payments?select=id&limit=10").get().build())
        return JSONArray(body).length()
    }

    suspend fun upsertInventoryItem(item: InventoryEntity) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val obj = JSONObject().apply {
            put("id", item.id)
            put("product_name", item.productName)
            put("stock", item.stock)
            put("low_stock_threshold", item.lowStockThreshold)
            put("updated_by", item.updatedBy)
            put("updated_at_ms", item.updatedAtMillis)
        }
        execute(
            baseRequest(cfg, "inventory?on_conflict=id")
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(obj.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun upsertProduct(product: ProductEntity) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val obj = JSONObject().apply {
            put("id", product.id)
            put("name", product.name)
            put("description", product.description)
            put("price_pyg", product.pricePyg)
            put("active", product.active)
            put("image_key", product.imageKey)
            put("sort_order", product.sortOrder)
            put("created_at_ms", product.createdAtMillis)
            put("updated_at_ms", product.updatedAtMillis)
        }
        execute(
            baseRequest(cfg, "products?on_conflict=id")
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(obj.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun migrateLegacy50kProductsTo40k(): Boolean {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return false
        val patch = JSONObject().apply {
            put("price_pyg", 40_000L)
            put("updated_at_ms", System.currentTimeMillis())
        }
        execute(
            baseRequest(cfg, "products?price_pyg=eq.50000")
                .header("Prefer", "return=minimal")
                .patch(patch.toString().toRequestBody(jsonMediaType))
                .build()
        )
        return true
    }

    suspend fun insertProductsIgnoreDuplicates(products: List<ProductEntity>) {
        val cfg = currentConfig()
        if (!cfg.isConfigured || products.isEmpty()) return
        val arr = JSONArray().apply {
            products.forEach { product ->
                put(
                    JSONObject().apply {
                        put("id", product.id)
                        put("name", product.name)
                        put("description", product.description)
                        put("price_pyg", product.pricePyg)
                        put("active", product.active)
                        put("image_key", product.imageKey)
                        put("sort_order", product.sortOrder)
                        put("created_at_ms", product.createdAtMillis)
                        put("updated_at_ms", product.updatedAtMillis)
                    }
                )
            }
        }
        execute(
            baseRequest(cfg, "products?on_conflict=id")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .post(arr.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun insertInventoryIgnoreDuplicates(items: List<InventoryEntity>) {
        val cfg = currentConfig()
        if (!cfg.isConfigured || items.isEmpty()) return
        val arr = JSONArray().apply {
            items.forEach { item ->
                put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("product_name", item.productName)
                        put("stock", item.stock)
                        put("low_stock_threshold", item.lowStockThreshold)
                        put("updated_by", item.updatedBy)
                        put("updated_at_ms", item.updatedAtMillis)
                    }
                )
            }
        }
        execute(
            baseRequest(cfg, "inventory?on_conflict=id")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .post(arr.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun upsertBusinessSettings(settings: BusinessSettingsEntity) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val obj = JSONObject().apply {
            put("id", settings.id)
            put("brand_name", settings.brandName)
            put("instagram_handle", settings.instagramHandle)
            put("whatsapp_number", settings.whatsappNumber)
            put("bank_name", settings.bankName)
            put("payment_alias", settings.paymentAlias)
            put("delivery_city", settings.deliveryCity)
            put("delivery_fee_pyg", settings.deliveryFeePyg)
            put("currency", settings.currency)
            put("accepting_orders", settings.acceptingOrders)
            put("treasure_code", settings.treasureCode)
            put("treasure_reward", settings.treasureReward)
            put("google_review_url", settings.googleReviewUrl)
            put("pwa_install_url", settings.pwaInstallUrl)
            put("updated_at_ms", settings.updatedAtMillis)
        }
        try {
            execute(
                baseRequest(cfg, "business_settings?on_conflict=id")
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(obj.toString().toRequestBody(jsonMediaType))
                    .build()
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("PGRST204") || msg.contains("delivery_fee_pyg")) {
                obj.remove("delivery_fee_pyg")
                execute(
                    baseRequest(cfg, "business_settings?on_conflict=id")
                        .header("Prefer", "resolution=merge-duplicates,return=minimal")
                        .post(obj.toString().toRequestBody(jsonMediaType))
                        .build()
                )
            } else {
                throw e
            }
        }
    }

    suspend fun patchOrderTrackingTelemetry(
        orderId: String,
        driverName: String?,
        driverLat: Double?,
        driverLng: Double?,
        etaMinutes: Int?,
        deliveryProgress: Int?,
        trackingNote: String?,
        driverUpdatedAtMillis: Long
    ) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val enc = URLEncoder.encode(orderId, "UTF-8")
        val patch = JSONObject().apply {
            if (!driverName.isNullOrBlank()) put("driver_name", driverName.take(80))
            if (driverLat != null) put("driver_lat", driverLat)
            if (driverLng != null) put("driver_lng", driverLng)
            if (etaMinutes != null) put("eta_minutes", etaMinutes.coerceIn(1, 180))
            if (deliveryProgress != null) put("delivery_progress", deliveryProgress.coerceIn(0, 100))
            if (trackingNote != null) put("tracking_note", trackingNote.take(180))
            put("driver_updated_at_ms", driverUpdatedAtMillis)
            put("updated_at_ms", driverUpdatedAtMillis)
        }
        execute(
            baseRequest(cfg, "order_status?id=eq.$enc")
                .header("Prefer", "return=minimal")
                .patch(patch.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun fetchDeliveryMessages(orderId: String): List<DeliveryMessageEntity> {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return emptyList()
        val enc = URLEncoder.encode(orderId, "UTF-8")
        val body = try {
            execute(
                baseRequest(cfg, "delivery_messages?order_id=eq.$enc&select=*&order=created_at_ms.asc&limit=100")
                    .get()
                    .build()
            )
        } catch (e: Exception) {
            if (e.message.orEmpty().contains("PGRST205")) return emptyList()
            throw e
        }
        val arr = JSONArray(body)
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    DeliveryMessageEntity(
                        id = o.optString("id"),
                        orderId = o.optString("order_id"),
                        orderNumber = o.optString("order_number"),
                        senderRole = o.optString("sender_role", "CUSTOMER"),
                        senderName = o.optString("sender_name"),
                        message = o.optString("message"),
                        createdAtMillis = o.optLong("created_at_ms", now)
                    )
                )
            }
        }
    }

    suspend fun insertDeliveryMessage(message: DeliveryMessageEntity) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val obj = JSONObject().apply {
            put("id", message.id)
            put("order_id", message.orderId)
            put("order_number", message.orderNumber)
            put("sender_role", message.senderRole)
            put("sender_name", message.senderName)
            put("message", message.message)
            put("created_at_ms", message.createdAtMillis)
        }
        execute(
            baseRequest(cfg, "delivery_messages")
                .header("Prefer", "return=minimal")
                .post(obj.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun insertAuditLog(log: AuditLogEntity) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val obj = JSONObject().apply {
            put("id", log.id)
            put("order_id", log.orderId)
            put("order_number", log.orderNumber)
            put("admin_id", log.adminId)
            put("admin_email", log.adminEmail)
            put("action", log.action)
            put("previous_status", log.previousStatus)
            put("new_status", log.newStatus)
            put("amount_pyg", log.amountPyg)
            put("note", log.note)
            put("created_at_ms", log.createdAtMillis)
        }
        execute(
            baseRequest(cfg, "payment_audit_logs")
                .header("Prefer", "return=minimal")
                .post(obj.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun fetchFinanceEntries(): List<FinanceEntryEntity> {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return emptyList()
        val body = try {
            execute(
                baseRequest(cfg, "finance_entries?select=*&order=entry_date_ms.desc&limit=300")
                    .get()
                    .build()
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("PGRST205") || msg.contains("404") || msg.contains("finance_entries")) {
                return emptyList()
            }
            throw e
        }
        val arr = JSONArray(body)
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    FinanceEntryEntity(
                        id = o.optString("id"),
                        type = o.optString("type", FinanceEntryType.EXPENSE.rawValue),
                        category = o.optString("category"),
                        description = o.optString("description"),
                        amountPyg = o.optLong("amount_pyg", 0L),
                        entryDateMillis = o.optLong("entry_date_ms", now),
                        createdBy = o.optString("created_by", "admin"),
                        createdAtMillis = o.optLong("created_at_ms", now),
                        updatedAtMillis = o.optLong("updated_at_ms", now)
                    )
                )
            }
        }
    }

    suspend fun upsertFinanceEntry(entry: FinanceEntryEntity) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val obj = JSONObject().apply {
            put("id", entry.id)
            put("type", entry.type)
            put("category", entry.category)
            put("description", entry.description)
            put("amount_pyg", entry.amountPyg)
            put("entry_date_ms", entry.entryDateMillis)
            put("created_by", entry.createdBy)
            put("created_at_ms", entry.createdAtMillis)
            put("updated_at_ms", entry.updatedAtMillis)
        }
        try {
            execute(
                baseRequest(cfg, "finance_entries?on_conflict=id")
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(obj.toString().toRequestBody(jsonMediaType))
                    .build()
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("PGRST205") || msg.contains("404")) {
                throw IllegalStateException("Falta crear la tabla finance_entries en Supabase (ejecutá supabase_schema.sql actualizado).")
            }
            throw e
        }
    }

    suspend fun deleteFinanceEntry(id: String) {
        val cfg = currentConfig()
        if (!cfg.isConfigured) return
        val enc = URLEncoder.encode(id, "UTF-8")
        try {
            execute(
                baseRequest(cfg, "finance_entries?id=eq.$enc")
                    .header("Prefer", "return=minimal")
                    .delete()
                    .build()
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (!msg.contains("PGRST205") && !msg.contains("404")) {
                throw e
            }
        }
    }
}
