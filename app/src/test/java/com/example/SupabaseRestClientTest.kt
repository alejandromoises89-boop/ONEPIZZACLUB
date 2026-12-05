package com.example

import com.example.data.BusinessSettingsModel
import com.example.data.CloudDbConfig
import com.example.data.OrderModel
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.SupabaseRestClient
import com.example.data.buildBoxWebQrUrl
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
    fun boxWebQrUrlIncludesTreasureCodeAndCajaSource() {
        val url = buildBoxWebQrUrl(
            BusinessSettingsModel(
                pwaInstallUrl = "https://gen-lang-client-0684931110.web.app/",
                treasureCode = "pizzaclub-oro"
            )
        )
        assertEquals("https://gen-lang-client-0684931110.web.app/?qr=PIZZACLUB-ORO&source=caja#premio", url)
    }
}
