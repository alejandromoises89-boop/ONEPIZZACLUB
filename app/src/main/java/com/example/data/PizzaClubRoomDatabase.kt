package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val pricePyg: Long,
    val active: Boolean,
    val imageKey: String,
    val sortOrder: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "inventory")
data class InventoryEntity(
    @PrimaryKey val id: String,
    val productName: String,
    val stock: Long,
    val lowStockThreshold: Long,
    val updatedBy: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val orderNumber: String,
    val customerName: String,
    val customerPhone: String,
    val desiredDate: String,
    val additionalInstructions: String?,
    val preparationMode: String,
    val fulfillmentType: String,
    val neighborhood: String?,
    val streetAndNumber: String?,
    val deliveryReference: String?,
    val googleMapsLink: String?,
    val pickupDate: String?,
    val pickupTime: String?,
    val itemsJson: String,
    val subtotalPyg: Long,
    val deliveryFeePyg: Long = 0L,
    val totalAmountPyg: Long,
    val status: String,
    val whatsappUnlocked: Boolean,
    val paymentMethod: String,
    val paymentBank: String,
    val paymentAlias: String,
    val transferReceiptImage: String? = null,
    val paymentConfirmedAtMillis: Long?,
    val confirmedByAdminId: String?,
    val confirmedByAdminEmail: String?,
    val cancellationReason: String?,
    val driverName: String? = null,
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val customerLat: Double? = null,
    val customerLng: Double? = null,
    val etaMinutes: Int = 45,
    val deliveryProgress: Int = 0,
    val trackingNote: String? = null,
    val driverUpdatedAtMillis: Long? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "payment_audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val orderNumber: String,
    val adminId: String,
    val adminEmail: String,
    val action: String,
    val previousStatus: String,
    val newStatus: String,
    val amountPyg: Long,
    val note: String?,
    val createdAtMillis: Long
)

@Entity(tableName = "business_settings")
data class BusinessSettingsEntity(
    @PrimaryKey val id: String,
    val brandName: String,
    val instagramHandle: String,
    val whatsappNumber: String,
    val bankName: String,
    val paymentAlias: String,
    val deliveryCity: String,
    val deliveryFeePyg: Long = 10_000L,
    val currency: String,
    val acceptingOrders: Boolean,
    val treasureCode: String,
    val treasureReward: String,
    val googleReviewUrl: String,
    val pwaInstallUrl: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "delivery_messages")
data class DeliveryMessageEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val orderNumber: String,
    val senderRole: String,
    val senderName: String,
    val message: String,
    val createdAtMillis: Long
)

@Entity(tableName = "finance_entries")
data class FinanceEntryEntity(
    @PrimaryKey val id: String,
    val type: String,
    val category: String,
    val description: String,
    val amountPyg: Long,
    val entryDateMillis: Long,
    val createdBy: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Dao
interface PizzaClubDao {
    @Query("SELECT * FROM products ORDER BY sortOrder ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products")
    suspend fun getProductsCount(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(items: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(item: ProductEntity)

    @Query("SELECT * FROM inventory")
    fun observeInventory(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory WHERE id = :id LIMIT 1")
    suspend fun getInventoryById(id: String): InventoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventory(items: List<InventoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItem(item: InventoryEntity)

    @Query("SELECT * FROM business_settings WHERE id = 'default' LIMIT 1")
    fun observeSettings(): Flow<BusinessSettingsEntity?>

    @Query("SELECT * FROM business_settings WHERE id = 'default' LIMIT 1")
    suspend fun getSettingsOnce(): BusinessSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: BusinessSettingsEntity)

    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    fun observeOrderById(orderId: String): Flow<OrderEntity?>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(orders: List<OrderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Query("SELECT * FROM delivery_messages WHERE orderId = :orderId ORDER BY createdAtMillis ASC")
    fun observeMessagesForOrder(orderId: String): Flow<List<DeliveryMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<DeliveryMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: DeliveryMessageEntity)

    @Query("SELECT * FROM payment_audit_logs ORDER BY createdAtMillis DESC LIMIT 60")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuditLogs(logs: List<AuditLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM finance_entries ORDER BY entryDateMillis DESC")
    fun observeFinanceEntries(): Flow<List<FinanceEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinanceEntries(entries: List<FinanceEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinanceEntry(entry: FinanceEntryEntity)

    @Query("DELETE FROM finance_entries WHERE id = :id")
    suspend fun deleteFinanceEntryById(id: String)

    @Transaction
    suspend fun reserveStockLocally(
        items: List<OrderLineItem>,
        updatedBy: String,
        nowMillis: Long
    ): List<InventoryEntity> {
        val groupedQty = linkedMapOf<String, Pair<String, Long>>()
        for (line in items) {
            if (line.productId.isBlank() || line.quantity <= 0L) continue
            val current = groupedQty[line.productId]
            val nextQty = (current?.second ?: 0L) + line.quantity
            groupedQty[line.productId] = (current?.first ?: line.productName) to nextQty
        }
        val pendingUpdates = mutableListOf<InventoryEntity>()
        for ((productId, nameAndQty) in groupedQty) {
            val (productName, qty) = nameAndQty
            val inv = getInventoryById(productId) ?: InventoryEntity(
                id = productId,
                productName = productName,
                stock = DefaultCatalogDefaults.INITIAL_STOCK,
                lowStockThreshold = 5L,
                updatedBy = updatedBy,
                updatedAtMillis = nowMillis
            )
            val nextStock = inv.stock - qty
            if (nextStock < 0L) {
                throw IllegalStateException("Stock insuficiente para $productName (disponible: ${inv.stock}, requerido: $qty).")
            }
            pendingUpdates.add(inv.copy(stock = nextStock, updatedBy = updatedBy, updatedAtMillis = nowMillis))
        }
        for (invUpdate in pendingUpdates) {
            upsertInventoryItem(invUpdate)
        }
        return pendingUpdates
    }

    @Transaction
    suspend fun restoreStockLocally(
        items: List<OrderLineItem>,
        updatedBy: String,
        nowMillis: Long
    ): List<InventoryEntity> {
        val groupedQty = linkedMapOf<String, Pair<String, Long>>()
        for (line in items) {
            if (line.productId.isBlank() || line.quantity <= 0L) continue
            val current = groupedQty[line.productId]
            val nextQty = (current?.second ?: 0L) + line.quantity
            groupedQty[line.productId] = (current?.first ?: line.productName) to nextQty
        }
        val pendingUpdates = mutableListOf<InventoryEntity>()
        for ((productId, nameAndQty) in groupedQty) {
            val (productName, qty) = nameAndQty
            val inv = getInventoryById(productId) ?: InventoryEntity(
                id = productId,
                productName = productName,
                stock = 0L,
                lowStockThreshold = 5L,
                updatedBy = updatedBy,
                updatedAtMillis = nowMillis
            )
            pendingUpdates.add(
                inv.copy(
                    stock = inv.stock + qty,
                    updatedBy = updatedBy,
                    updatedAtMillis = nowMillis
                )
            )
        }
        for (invUpdate in pendingUpdates) {
            upsertInventoryItem(invUpdate)
        }
        return pendingUpdates
    }

    @Transaction
    suspend fun confirmOrderPaymentLocally(
        orderId: String,
        adminId: String,
        adminEmail: String,
        note: String,
        nowMillis: Long
    ) {
        val order = getOrderById(orderId) ?: throw IllegalStateException("El pedido no existe.")
        if (order.status != OrderStatus.PENDING_PAYMENT.rawValue) {
            throw IllegalStateException("El pedido ya se encuentra en estado: ${order.status}")
        }
        upsertOrder(
            order.copy(
                status = OrderStatus.PAYMENT_CONFIRMED.rawValue,
                whatsappUnlocked = true,
                paymentConfirmedAtMillis = nowMillis,
                confirmedByAdminId = adminId,
                confirmedByAdminEmail = adminEmail,
                updatedAtMillis = nowMillis
            )
        )
        insertAuditLog(
            AuditLogEntity(
                id = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}",
                orderId = orderId,
                orderNumber = order.orderNumber,
                adminId = adminId,
                adminEmail = adminEmail,
                action = "CONFIRM_PAYMENT",
                previousStatus = OrderStatus.PENDING_PAYMENT.rawValue,
                newStatus = OrderStatus.PAYMENT_CONFIRMED.rawValue,
                amountPyg = order.totalAmountPyg,
                note = note.take(300),
                createdAtMillis = nowMillis
            )
        )
    }
}

@Database(
    entities = [
        ProductEntity::class,
        InventoryEntity::class,
        OrderEntity::class,
        AuditLogEntity::class,
        BusinessSettingsEntity::class,
        DeliveryMessageEntity::class,
        FinanceEntryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class PizzaClubDatabase : RoomDatabase() {
    abstract fun pizzaClubDao(): PizzaClubDao

    companion object {
        @Volatile
        private var INSTANCE: PizzaClubDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN transferReceiptImage TEXT")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN deliveryFeePyg INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE orders ADD COLUMN driverName TEXT")
                db.execSQL("ALTER TABLE orders ADD COLUMN driverLat REAL")
                db.execSQL("ALTER TABLE orders ADD COLUMN driverLng REAL")
                db.execSQL("ALTER TABLE orders ADD COLUMN customerLat REAL")
                db.execSQL("ALTER TABLE orders ADD COLUMN customerLng REAL")
                db.execSQL("ALTER TABLE orders ADD COLUMN etaMinutes INTEGER NOT NULL DEFAULT 45")
                db.execSQL("ALTER TABLE orders ADD COLUMN deliveryProgress INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE orders ADD COLUMN trackingNote TEXT")
                db.execSQL("ALTER TABLE orders ADD COLUMN driverUpdatedAtMillis INTEGER")
                db.execSQL("ALTER TABLE business_settings ADD COLUMN deliveryFeePyg INTEGER NOT NULL DEFAULT 10000")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS delivery_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        orderId TEXT NOT NULL,
                        orderNumber TEXT NOT NULL,
                        senderRole TEXT NOT NULL,
                        senderName TEXT NOT NULL,
                        message TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS finance_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        type TEXT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL,
                        amountPyg INTEGER NOT NULL,
                        entryDateMillis INTEGER NOT NULL,
                        createdBy TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE products SET pricePyg = 40000 WHERE pricePyg = 50000")
            }
        }

        fun getInstance(context: Context): PizzaClubDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PizzaClubDatabase::class.java,
                    "pizza_club_local.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

fun encodeOrderItemsJson(items: List<OrderLineItem>): String {
    val arr = JSONArray()
    for (item in items) {
        arr.put(
            JSONObject().apply {
                put("productId", item.productId)
                put("productName", item.productName)
                put("unitPricePyg", item.unitPricePyg)
                put("quantity", item.quantity)
                put("lineTotalPyg", item.lineTotalPyg)
            }
        )
    }
    return arr.toString()
}

fun decodeOrderItemsJson(raw: String): List<OrderLineItem> {
    return try {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    OrderLineItem(
                        productId = obj.optString("productId"),
                        productName = obj.optString("productName"),
                        unitPricePyg = obj.optLong("unitPricePyg"),
                        quantity = obj.optLong("quantity"),
                        lineTotalPyg = obj.optLong("lineTotalPyg")
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun ProductEntity.toModel() = ProductModel(
    id = id,
    name = name,
    description = description,
    pricePyg = pricePyg,
    active = active,
    imageKey = imageKey,
    sortOrder = sortOrder,
    createdAt = EpochTimestamp(createdAtMillis),
    updatedAt = EpochTimestamp(updatedAtMillis)
)

fun InventoryEntity.toModel() = InventoryModel(
    id = id,
    productName = productName,
    stock = stock,
    lowStockThreshold = lowStockThreshold,
    updatedBy = updatedBy,
    updatedAt = EpochTimestamp(updatedAtMillis)
)

fun OrderEntity.toModel() = OrderModel(
    id = id,
    orderNumber = orderNumber,
    customerName = customerName,
    customerPhone = customerPhone,
    desiredDate = desiredDate,
    additionalInstructions = additionalInstructions,
    preparationMode = preparationMode,
    fulfillmentType = fulfillmentType,
    neighborhood = neighborhood,
    streetAndNumber = streetAndNumber,
    deliveryReference = deliveryReference,
    googleMapsLink = googleMapsLink,
    pickupDate = pickupDate,
    pickupTime = pickupTime,
    items = decodeOrderItemsJson(itemsJson),
    subtotalPyg = subtotalPyg,
    deliveryFeePyg = deliveryFeePyg,
    totalAmountPyg = totalAmountPyg,
    status = status,
    whatsappUnlocked = whatsappUnlocked,
    paymentMethod = paymentMethod,
    paymentBank = paymentBank,
    paymentAlias = paymentAlias,
    transferReceiptImage = transferReceiptImage,
    paymentConfirmedAt = paymentConfirmedAtMillis?.let { EpochTimestamp(it) },
    confirmedByAdminId = confirmedByAdminId,
    confirmedByAdminEmail = confirmedByAdminEmail,
    cancellationReason = cancellationReason,
    driverName = driverName,
    driverLat = driverLat,
    driverLng = driverLng,
    customerLat = customerLat,
    customerLng = customerLng,
    etaMinutes = etaMinutes,
    deliveryProgress = deliveryProgress,
    trackingNote = trackingNote,
    driverUpdatedAtMillis = driverUpdatedAtMillis,
    createdAt = EpochTimestamp(createdAtMillis),
    updatedAt = EpochTimestamp(updatedAtMillis)
)

fun OrderEntity.toTrackerModel() = OrderStatusTrackerModel(
    id = id,
    orderNumber = orderNumber,
    status = status,
    whatsappUnlocked = whatsappUnlocked,
    totalAmountPyg = totalAmountPyg,
    fulfillmentType = fulfillmentType,
    driverName = driverName,
    driverLat = driverLat,
    driverLng = driverLng,
    customerLat = customerLat,
    customerLng = customerLng,
    etaMinutes = etaMinutes,
    deliveryProgress = deliveryProgress,
    trackingNote = trackingNote,
    driverUpdatedAtMillis = driverUpdatedAtMillis,
    createdAt = EpochTimestamp(createdAtMillis),
    updatedAt = EpochTimestamp(updatedAtMillis)
)

fun DeliveryMessageEntity.toModel() = DeliveryMessageModel(
    id = id,
    orderId = orderId,
    orderNumber = orderNumber,
    senderRole = senderRole,
    senderName = senderName,
    message = message,
    createdAtMillis = createdAtMillis
)

fun AuditLogEntity.toModel() = PaymentAuditLogModel(
    id = id,
    orderId = orderId,
    orderNumber = orderNumber,
    adminId = adminId,
    adminEmail = adminEmail,
    action = action,
    previousStatus = previousStatus,
    newStatus = newStatus,
    amountPyg = amountPyg,
    note = note,
    createdAt = EpochTimestamp(createdAtMillis)
)

fun BusinessSettingsEntity.toModel() = BusinessSettingsModel(
    id = id,
    brandName = brandName,
    instagramHandle = instagramHandle,
    whatsappNumber = whatsappNumber,
    bankName = bankName,
    paymentAlias = paymentAlias,
    deliveryCity = deliveryCity,
    deliveryFeePyg = deliveryFeePyg,
    currency = currency,
    acceptingOrders = acceptingOrders,
    treasureCode = treasureCode,
    treasureReward = treasureReward,
    googleReviewUrl = googleReviewUrl,
    pwaInstallUrl = pwaInstallUrl,
    updatedAt = EpochTimestamp(updatedAtMillis)
)

fun FinanceEntryEntity.toModel() = FinanceEntryModel(
    id = id,
    type = FinanceEntryType.fromRaw(type),
    category = category,
    description = description,
    amountPyg = amountPyg,
    entryDateMillis = entryDateMillis,
    createdBy = createdBy,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)
