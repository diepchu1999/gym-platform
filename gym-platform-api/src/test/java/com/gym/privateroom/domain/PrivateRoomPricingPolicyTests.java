package com.gym.privateroom.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PrivateRoomPricingPolicyTests {
    @Test
    void vipQuotaCoversTheWholeBooking() {
        PrivateRoomPricingQuote quote = PrivateRoomPricingPolicy.quote(
                120,
                120,
                new BigDecimal("300000"),
                "VND"
        );

        assertEquals(120, quote.quotaMinutes());
        assertEquals(0, quote.paidMinutes());
        assertEquals(new BigDecimal("0"), quote.paidAmount());
    }

    @Test
    void vipPaysOnlyForMinutesBeyondRemainingQuota() {
        PrivateRoomPricingQuote quote = PrivateRoomPricingPolicy.quote(
                120,
                60,
                new BigDecimal("300000"),
                "VND"
        );

        assertEquals(60, quote.quotaMinutes());
        assertEquals(60, quote.paidMinutes());
        assertEquals(new BigDecimal("300000"), quote.paidAmount());
    }

    @Test
    void nonVipPaysForEveryMinute() {
        PrivateRoomPricingQuote quote = PrivateRoomPricingPolicy.quote(
                90,
                0,
                new BigDecimal("300000"),
                "VND"
        );

        assertEquals(0, quote.quotaMinutes());
        assertEquals(90, quote.paidMinutes());
        assertEquals(new BigDecimal("450000"), quote.paidAmount());
    }

    @Test
    void roundsMoneyOnceAtTheCurrencyMinorUnit() {
        PrivateRoomPricingQuote quote = PrivateRoomPricingPolicy.quote(
                1,
                0,
                new BigDecimal("100000"),
                "VND"
        );

        assertEquals(new BigDecimal("1667"), quote.paidAmount());
    }
}
