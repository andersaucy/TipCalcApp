package com.tiptip.andersaucy.tipcalculator;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;

public class BillCalculatorTest {
    @Test
    public void sharedChargeIncludesTaxAndTipThenSplitsEvenly() {
        assertEquals(new BigDecimal("7.50"), BillCalculator.sharedChargePerPerson(
                new BigDecimal("100"), new BigDecimal("10"), new BigDecimal("20"), 4));
    }

    @Test
    public void sharedChargeRoundsToCents() {
        assertEquals(new BigDecimal("1.67"), BillCalculator.sharedChargePerPerson(
                BigDecimal.ZERO, new BigDecimal("5"), new BigDecimal("18"), 3));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsZeroPeople() {
        BillCalculator.sharedChargePerPerson(BigDecimal.TEN, BigDecimal.ONE,
                new BigDecimal("18"), 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNegativeAmounts() {
        BillCalculator.sharedChargePerPerson(new BigDecimal("-1"), BigDecimal.ZERO,
                new BigDecimal("18"), 1);
    }

    @Test
    public void addsDinersItemsToSharedCharge() {
        assertEquals(new BigDecimal("31.25"), BillCalculator.dinerTotal(
                new BigDecimal("24.75"), new BigDecimal("6.50")));
    }
}
