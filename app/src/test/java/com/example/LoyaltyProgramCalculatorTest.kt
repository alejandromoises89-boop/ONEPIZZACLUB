package com.example

import com.example.data.GoogleReviewRewardHelper
import com.example.data.LoyaltyProgramCalculator
import com.example.data.LoyaltyProgramState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoyaltyProgramCalculatorTest {

    @Test
    fun generatesUniqueCouponAutomaticallyAtTenPoints() {
        val belowGoal = LoyaltyProgramCalculator.reconcile(
            totalEarned = 9,
            redeemedPoints = 0,
            existingActiveCoupon = null,
            redeemedCoupons = emptyList()
        )
        assertNull(belowGoal.activeCouponCode)
        assertEquals(9, belowGoal.balance)

        val atGoal = LoyaltyProgramCalculator.reconcile(
            totalEarned = 10,
            redeemedPoints = 0,
            existingActiveCoupon = null,
            redeemedCoupons = emptyList(),
            couponGenerator = { "PC-VIP-ABCD-1234" }
        )
        assertEquals(10, atGoal.balance)
        assertEquals("PC-VIP-ABCD-1234", atGoal.activeCouponCode)
    }

    @Test
    fun keepsExistingCouponAndRedeemsTenPointsCleanly() {
        val initial = LoyaltyProgramState(
            balance = 12,
            totalEarned = 12,
            redeemedPoints = 0,
            activeCouponCode = "PC-VIP-9988-7766",
            redeemedCoupons = emptyList()
        )
        val (afterRedeem, redeemed) = LoyaltyProgramCalculator.redeem(
            current = initial,
            nowMillis = 123456L
        )
        assertNotNull(redeemed)
        assertEquals("PC-VIP-9988-7766", redeemed?.code)
        assertEquals(2, afterRedeem.balance)
        assertEquals(10, afterRedeem.redeemedPoints)
        assertNull(afterRedeem.activeCouponCode)
        assertEquals(1, afterRedeem.redeemedCoupons.size)
    }

    @Test
    fun generatedCouponCodesAreUniqueAndFormatted() {
        val codes = (1..20).map { LoyaltyProgramCalculator.generateUniqueCouponCode() }.toSet()
        assertEquals(20, codes.size)
        assertTrue(codes.all { it.startsWith("PC-VIP-") && it.length == 16 })
    }

    @Test
    fun enforcesTenPlusOneMinimumPaidPizzaCondition() {
        assertFalse(LoyaltyProgramCalculator.hasMinimumPaidPizzaForFreeReward(0))
        assertTrue(LoyaltyProgramCalculator.hasMinimumPaidPizzaForFreeReward(1))
        assertFalse(LoyaltyProgramCalculator.canRedeemFreePizzaWithOrder(balance = 10, paidPizzasCount = 0))
        assertFalse(LoyaltyProgramCalculator.canRedeemFreePizzaWithOrder(balance = 9, paidPizzasCount = 2))
        assertTrue(LoyaltyProgramCalculator.canRedeemFreePizzaWithOrder(balance = 10, paidPizzasCount = 1))
    }

    @Test
    fun googleReviewHelperGeneratesTieredCoupons() {
        val fiveStar = GoogleReviewRewardHelper.generateCouponCode(5)
        val fourStar = GoogleReviewRewardHelper.generateCouponCode(4)
        assertTrue(fiveStar.startsWith("PC-G5STAR-") && fiveStar.length == 14)
        assertTrue(fourStar.startsWith("PC-GREV-") && fourStar.length == 12)
        assertTrue(GoogleReviewRewardHelper.rewardDescriptionForStars(5).contains("sumando la compra de 10 pizzas, una GRATIS"))
        assertTrue(GoogleReviewRewardHelper.rewardDescriptionForStars(4).contains("+1"))
    }
}
