package com.tiptip.andersaucy.tipcalculator;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertArrayEquals;

public class ReceiptSplitCalculatorTest {
    @Test public void splitsManualFieldsEquallyWithoutOcrItems() {
        assertArrayEquals(new BigDecimal[]{new BigDecimal("40.00"), new BigDecimal("40.00"),
                        new BigDecimal("40.00"), new BigDecimal("40.00")},
                ReceiptSplitCalculator.totals(new BigDecimal("120"), new BigDecimal("16"),
                        new BigDecimal("20"), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO,
                                BigDecimal.ZERO, BigDecimal.ZERO}));
    }

    @Test public void usesItemAssignmentsAsWeightsButKeepsReviewedSubtotal() {
        assertArrayEquals(new BigDecimal[]{new BigDecimal("32.50"), new BigDecimal("97.50")},
                ReceiptSplitCalculator.totals(new BigDecimal("100"), new BigDecimal("10"),
                        new BigDecimal("20"), new BigDecimal[]{BigDecimal.ONE, new BigDecimal("3")}));
    }

    @Test public void preservesPenniesAcrossPeople() {
        assertArrayEquals(new BigDecimal[]{new BigDecimal("3.34"), new BigDecimal("3.33"),
                        new BigDecimal("3.33")},
                ReceiptSplitCalculator.totals(new BigDecimal("10"), BigDecimal.ZERO,
                        BigDecimal.ZERO, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO}));
    }

    @Test public void largestRemainderDoesNotAlwaysChargeTheLastPerson() {
        assertArrayEquals(new BigDecimal[]{new BigDecimal("0.01"), new BigDecimal("0.01"),
                        new BigDecimal("0.00")},
                ReceiptSplitCalculator.equalOrders(new BigDecimal("0.02"), 3));
    }

    @Test public void exposesOrdersTaxTipAndTotalForEveryPerson() {
        ReceiptSplitCalculator.Split split = ReceiptSplitCalculator.split(
                new BigDecimal("100"), new BigDecimal("10"), new BigDecimal("20"),
                new BigDecimal[]{new BigDecimal("25"), new BigDecimal("75")});

        assertArrayEquals(new BigDecimal[]{new BigDecimal("25.00"), new BigDecimal("75.00")},
                split.orders);
        assertArrayEquals(new BigDecimal[]{new BigDecimal("2.50"), new BigDecimal("7.50")},
                split.tax);
        assertArrayEquals(new BigDecimal[]{new BigDecimal("5.00"), new BigDecimal("15.00")},
                split.tip);
        assertArrayEquals(new BigDecimal[]{new BigDecimal("32.50"), new BigDecimal("97.50")},
                split.totals);
        org.junit.Assert.assertEquals(new BigDecimal("130.00"), split.grandTotal);
    }
}
