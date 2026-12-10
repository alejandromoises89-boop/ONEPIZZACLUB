package com.example

import com.example.data.BusinessSettingsModel
import com.example.data.CloudDbConfig
import com.example.data.FulfillmentType
import com.example.data.OrderModel
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.SupabaseRestClient
import com.example.data.buildAdminCustomerThankYouMessage
import com.example.data.buildBoxWebQrUrl
import com.example.data.formatOrderCountdownLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseRestClientTest {

    @Test
    fun normalizeSupabaseUrlStripsRestV1AndTrailingSlashes() {
        assertEquals(
            "https://hfuaojmtvyybqsesbeom.supabase.co",
            SupabaseRestClient.normalizeSupabaseUrl("https://hfuaojmtvyybqsesbeom.supabase.co/rest/v1/")
        )
        assertEquals(
            "https://hfuaojmtvyybqsesbeom.supabase.co",
            SupabaseRestClient.normalizeSupabaseUrl("  https://hfuaojmtvyybqsesbeom.supabase.co/REST/V1  ")
        )
        assertEquals(
            "https://hfuaojmtvyybqsesbeom.supabase.co",
            SupabaseRestClient.normalizeSupabaseUrl("https://hfuaojmtvyybqsesbeom.supabase.co/")
        )
    }

    @Test
    fun buildRestHeadersOmitsAuthorizationForPublishableKey() {
        val pubHeaders = SupabaseRestClient.buildRestHeaders("sb_publishable_0eD-keTEh1f-q5UOBLn3rg_DIrQRKSg")
        assertEquals("sb_publishable_0eD-keTEh1f-q5UOBLn3rg_DIrQRKSg", pubHeaders["apikey"])
        assertEquals("application/json", pubHeaders["Content-Type"])
        assertNull(pubHeaders["Authorization"])
    }

    @Test
    fun buildRestHeadersIncludesBearerForLegacyJwtAnonKey() {
        val jwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiJ9.signature"
        val headers = SupabaseRestClient.buildRestHeaders(jwt)
        assertEquals(jwt, headers["apikey"])
        assertEquals("Bearer $jwt", headers["Authorization"])
    }

    @Test
    fun cloudDbConfigAcceptsSuppliedCredentials() {
        val cfg = CloudDbConfig(
            url = SupabaseRestClient.normalizeSupabaseUrl("https://hfuaojmtvyybqsesbeom.supabase.co/rest/v1/"),
            anonKey = "sb_publishable_0eD-keTEh1f-q5UOBLn3rg_DIrQRKSg"
        )
        assertTrue(cfg.isConfigured)

        val placeholderCfg = CloudDbConfig(
            url = "https://YOUR_PROJECT_REF.supabase.co",
            anonKey = "YOUR_SUPABASE_ANON_KEY"
        )
        assertFalse(placeholderCfg.isConfigured)
    }

    @Test
    fun paymentMethodParsesRawValuesWithSafeFallback() {
        assertEquals(PaymentMethod.BANK_TRANSFER, PaymentMethod.fromRaw("BANK_TRANSFER"))
        assertEquals(PaymentMethod.QR_TRANSFER, PaymentMethod.fromRaw("QR_TRANSFER"))
        assertEquals(PaymentMethod.CASH, PaymentMethod.fromRaw("CASH"))
        assertEquals(PaymentMethod.CARD_POS, PaymentMethod.fromRaw("CARD_POS"))
        assertEquals(PaymentMethod.BANK_TRANSFER, PaymentMethod.fromRaw("UNKNOWN"))
    }

    @Test
    fun orderModelRetainsTransferReceiptImageAndStatusEnum() {
        val sampleUri = "data:image/jpeg;base64,/9j/4AAQSkZJRg=="
        val order = OrderModel(
            id = "ord_123",
            orderNumber = "PC-261205-1001",
            customerName = "Ana",
            customerPhone = "0981123456",
            status = OrderStatus.PAYMENT_CONFIRMED.rawValue,
            whatsappUnlocked = true,
            transferReceiptImage = sampleUri
        )
        assertEquals(sampleUri, order.transferReceiptImage)
        assertEquals(OrderStatus.PAYMENT_CONFIRMED, order.statusEnum())
        assertTrue(order.whatsappUnlocked)
    }

    @Test
    fun boxWebQrUrlReturnsDirectGoogleReviewUrl() {
        val reviewUrl = "https://g.page/r/CfPizzaClubCDE/review"
        val url = buildBoxWebQrUrl(
            BusinessSettingsModel(
                pwaInstallUrl = "https://gen-lang-client-0684931110.web.app/",
                googleReviewUrl = reviewUrl
            )
        )
        assertEquals(reviewUrl, url)
    }

    @Test
    fun adminThankYouMessageIncludesOnePizzaClubDynamicPaymentMethodAndGoogle10Plus1Pd() {
        val cashOrder = OrderModel(
            orderNumber = "PC-261208-7827",
            customerName = "Isaias González",
            totalAmountPyg = 50_000L,
            paymentMethod = PaymentMethod.CASH.rawValue
        )
        val cashMsg = buildAdminCustomerThankYouMessage(cashOrder, BusinessSettingsModel())
        assertTrue(cashMsg.contains("OnePizza Club — ¡Pago Confirmado!"))
        assertTrue(cashMsg.contains("Isaias González"))
        assertTrue(cashMsg.contains("PC-261208-7827"))
        assertTrue(cashMsg.contains("en Efectivo contra entrega"))
        assertTrue(cashMsg.contains("Google"))
        assertTrue(cashMsg.contains("sumando la compra de 10 pizzas, una *GRATIS*"))

        val transferOrder = cashOrder.copy(paymentMethod = PaymentMethod.BANK_TRANSFER.rawValue)
        val transferMsg = buildAdminCustomerThankYouMessage(transferOrder, BusinessSettingsModel())
        assertTrue(transferMsg.contains("por Transferencia Bancaria"))
    }

    @Test
    fun liveCountdownUses45MinutesEta() {
        val nowMs = 1_700_000_000_000L
        val pendingText = formatOrderCountdownLabel(
            status = OrderStatus.PENDING_PAYMENT,
            fulfillmentType = FulfillmentType.DELIVERY,
            stageStartedAtMillis = nowMs,
            nowMillis = nowMs
        )
        assertTrue(pendingText.contains("45 min"))

        val confirmedText = formatOrderCountdownLabel(
            status = OrderStatus.PAYMENT_CONFIRMED,
            fulfillmentType = FulfillmentType.DELIVERY,
            stageStartedAtMillis = nowMs,
            nowMillis = nowMs
        )
        assertTrue(confirmedText.contains("45:00"))
    }

    @Test
    fun instagramProfileUrlHandlesFullUrlsPathsAndHandles() {
        assertEquals(
            "https://www.instagram.com/Pizza.Club1/",
            com.example.data.instagramProfileUrl("@Pizza.Club1")
        )
        assertEquals(
            "https://www.instagram.com/onepizzaclub.cde/",
            com.example.data.instagramProfileUrl("  https://www.instagram.com/onepizzaclub.cde/ ")
        )
        assertEquals(
            "https://www.instagram.com/onepizzaclub.cde/",
            com.example.data.instagramProfileUrl("instagram.com/onepizzaclub.cde")
        )
        assertEquals(
            "https://www.instagram.com/onepizzaclub.cde/",
            com.example.data.instagramProfileUrl("  onepizzaclub.cde  ")
        )
    }

    @Test
    fun whatsappOrderMessageShowsSeparateDeliveryFeeBreakdown() {
        val msg = com.example.data.buildWhatsAppOrderMessage(
            orderNumber = "PC-261208-9001",
            customerName = "Lucas",
            customerPhone = "0981112233",
            items = listOf(
                com.example.data.OrderLineItem(
                    productId = "pepperoni",
                    productName = "Pepperoni",
                    unitPricePyg = 50_000L,
                    quantity = 2L,
                    lineTotalPyg = 100_000L
                )
            ),
            preparationMode = "Lista para comer",
            fulfillmentType = FulfillmentType.DELIVERY.rawValue,
            neighborhood = "Área 1",
            streetAndNumber = "Av. Paraná 120",
            deliveryReference = "Portón negro",
            googleMapsLink = "",
            pickupDate = "",
            pickupTime = "",
            desiredDate = "Hoy",
            additionalInstructions = "",
            totalAmountPyg = 110_000L,
            paymentStatusLabel = "Confirmado",
            paymentMethod = PaymentMethod.BANK_TRANSFER.rawValue,
            deliveryFeePyg = 10_000L
        )
        assertTrue(msg.contains("Modalidad: Con Delivery (Ciudad del Este)"))
        assertTrue(msg.contains("Subtotal (pizzas): Gs. 100.000"))
        assertTrue(msg.contains("Costo de delivery: Gs. 10.000"))
        assertTrue(msg.contains("*Total:* Gs. 110.000"))
    }

    @Test
    fun liveCountdownUsesDynamicEtaMinutesAndTrackingNote() {
        val nowMs = 1_700_000_000_000L
        val outForDeliveryText = formatOrderCountdownLabel(
            status = OrderStatus.OUT_FOR_DELIVERY,
            fulfillmentType = FulfillmentType.DELIVERY,
            stageStartedAtMillis = nowMs,
            nowMillis = nowMs,
            etaMinutes = 25,
            trackingNote = "En Av. Paraná"
        )
        assertTrue(outForDeliveryText.contains("25:00"))
        assertTrue(outForDeliveryText.contains("En Av. Paraná"))
        assertTrue(outForDeliveryText.contains("Moto en camino"))
    }
}
