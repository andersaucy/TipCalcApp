package com.tiptip.andersaucy.tipcalculator;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;

public class BillCalculatorTest {
    @Test public void billTotalAddsPretaxTipAndTax() {
        assertEquals(new BigDecimal("130.00"), BillCalculator.billTotal(
                new BigDecimal("100"), new BigDecimal("10"), new BigDecimal("20")));
    }

    @Test public void billTotalRoundsTipToCents() {
        assertEquals(new BigDecimal("11.82"), BillCalculator.billTotal(
                new BigDecimal("9.99"), BigDecimal.ZERO, new BigDecimal("18.3")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNegativeAmounts() {
        BillCalculator.billTotal(new BigDecimal("-1"), BigDecimal.ZERO, new BigDecimal("18"));
    }
}
