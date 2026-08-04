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
        assertArrayEquals(new BigDecimal[]{new BigDecimal("3.33"), new BigDecimal("3.33"),
                        new BigDecimal("3.34")},
                ReceiptSplitCalculator.totals(new BigDecimal("10"), BigDecimal.ZERO,
                        BigDecimal.ZERO, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO}));
    }
}
