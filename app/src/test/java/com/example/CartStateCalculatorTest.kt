package com.example

import com.example.data.DefaultCatalogDefaults
import com.example.data.InventoryModel
import com.example.viewmodel.CartStateCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class CartStateCalculatorTest {

    @Test
    fun multiFlavorSelection_calculatesSubtotalAndTotalCountCorrectly() {
        val products = DefaultCatalogDefaults.defaultProducts
        val invMap = DefaultCatalogDefaults.defaultInventory.associateBy { it.id }

        var cart = emptyMap<String, Int>()
        cart = CartStateCalculator.increment(cart, "pepperoni", 20L)
        cart = CartStateCalculator.increment(cart, "pepperoni", 20L)
        cart = CartStateCalculator.increment(cart, "four_cheeses", 20L)

        val items = CartStateCalculator.buildCatalogItems(products, invMap, cart)
        assertEquals(3, CartStateCalculator.computeTotalCount(items))
        assertEquals(150_000L, CartStateCalculator.computeSubtotalPyg(items))

        cart = CartStateCalculator.decrement(cart, "pepperoni")
        val updatedItems = CartStateCalculator.buildCatalogItems(products, invMap, cart)
        assertEquals(2, CartStateCalculator.computeTotalCount(updatedItems))
        assertEquals(100_000L, CartStateCalculator.computeSubtotalPyg(updatedItems))
    }

    @Test
    fun increment_preventsExceedingAvailableStock_andZeroStockIsRejected() {
        var cart = emptyMap<String, Int>()
        // Try to add 3 units when only 2 are in stock
        cart = CartStateCalculator.increment(cart, "mozzarella", 2L)
        cart = CartStateCalculator.increment(cart, "mozzarella", 2L)
        cart = CartStateCalculator.increment(cart, "mozzarella", 2L)
        assertEquals(2, cart["mozzarella"])

        // Out-of-stock item cannot be added
        cart = CartStateCalculator.increment(cart, "chicken_catupiry", 0L)
        assertEquals(null, cart["chicken_catupiry"])
    }

    @Test
    fun buildCatalogItems_clampsQuantityIfStockDropsBelowCart() {
        val products = DefaultCatalogDefaults.defaultProducts
        val invMap = mapOf(
            "pepperoni" to InventoryModel(id = "pepperoni", productName = "Pepperoni", stock = 1L)
        )
        val cart = mapOf("pepperoni" to 5)

        val items = CartStateCalculator.buildCatalogItems(products, invMap, cart)
        val pepperoni = items.first { it.product.id == "pepperoni" }
        assertEquals(1, pepperoni.cartQuantity)
        assertEquals(50_000L, CartStateCalculator.computeSubtotalPyg(items))
    }

    @Test
    fun fulfillmentPricing_charges50kDeliveryAnd40kPickup() {
        val products = DefaultCatalogDefaults.defaultProducts
        val invMap = DefaultCatalogDefaults.defaultInventory.associateBy { it.id }
        val cart = mapOf("pepperoni" to 2, "mozzarella" to 1)
        val items = CartStateCalculator.buildCatalogItems(products, invMap, cart)

        assertEquals(
            150_000L,
            CartStateCalculator.computeSubtotalPyg(items, com.example.data.FulfillmentType.DELIVERY)
        )
        assertEquals(
            120_000L,
            CartStateCalculator.computeSubtotalPyg(items, com.example.data.FulfillmentType.PICKUP)
        )
    }

    @Test
    fun deliveryFeeIsChargedSeparatelyForDeliveryAndZeroForPickup() {
        val customSettings = com.example.data.BusinessSettingsModel(deliveryFeePyg = 12_000L)
        assertEquals(
            10_000L,
            DefaultCatalogDefaults.deliveryFeeFor(com.example.data.FulfillmentType.DELIVERY)
        )
        assertEquals(
            12_000L,
            DefaultCatalogDefaults.deliveryFeeFor(com.example.data.FulfillmentType.DELIVERY, customSettings)
        )
        assertEquals(
            0L,
            DefaultCatalogDefaults.deliveryFeeFor(com.example.data.FulfillmentType.PICKUP, customSettings)
        )
    }

    @Test
    fun defaultCatalog_containsAllTwelveFlavorsIncludingSeasonalPresets() {
        val products = DefaultCatalogDefaults.defaultProducts
        val inventory = DefaultCatalogDefaults.defaultInventory
        val presets = DefaultCatalogDefaults.presetPizzaPhotos

        assertEquals(12, products.size)
        assertEquals(12, inventory.size)
        assertEquals(12, presets.size)

        val ids = products.map { it.id }.toSet()
        assertEquals(
            setOf(
                "pepperoni",
                "mozzarella",
                "four_cheeses",
                "chicken_catupiry",
                "ham_cheese",
                "calabresa",
                "napolitana",
                "fugazzeta",
                "vegetariana",
                "prosciutto_arugula",
                "truffle_mushroom",
                "pesto_burrata"
            ),
            ids
        )
        assertEquals(true, DefaultCatalogDefaults.isSeasonalFlavor("prosciutto_arugula"))
        assertEquals(true, DefaultCatalogDefaults.isSeasonalFlavor("truffle_mushroom"))
        assertEquals(true, DefaultCatalogDefaults.isSeasonalFlavor("pesto_burrata"))
        assertEquals(false, DefaultCatalogDefaults.isSeasonalFlavor("pepperoni"))
    }

    @Test
    fun buildCatalogItems_hidesInactiveFlavorsFromStorefrontAndSubtotal() {
        val products = DefaultCatalogDefaults.defaultProducts.map {
            if (it.id == "calabresa") it.copy(active = false) else it
        }
        val invMap = DefaultCatalogDefaults.defaultInventory.associateBy { it.id }
        val cart = mapOf("calabresa" to 2, "ham_cheese" to 1, "truffle_mushroom" to 1)

        val items = CartStateCalculator.buildCatalogItems(products, invMap, cart)
        assertEquals(11, items.size)
        assertEquals(false, items.any { it.product.id == "calabresa" })
        assertEquals(2, CartStateCalculator.computeTotalCount(items))
        assertEquals(100_000L, CartStateCalculator.computeSubtotalPyg(items))
    }
}
