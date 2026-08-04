package com.tiptip.andersaucy.tipcalculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Pure bill math kept separate from Android UI code so it can be tested. */
public final class BillCalculator {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private BillCalculator() { }

    public static BigDecimal sharedChargePerPerson(BigDecimal subtotal,
                                                    BigDecimal tax,
                                                    BigDecimal tipPercent,
                                                    int people) {
        requireNonNegative(subtotal, "Subtotal");
        requireNonNegative(tax, "Tax");
        requireNonNegative(tipPercent, "Tip percentage");
        if (people < 1) {
            throw new IllegalArgumentException("Number of people must be at least 1");
        }

        BigDecimal tip = subtotal.multiply(tipPercent).divide(ONE_HUNDRED);
        return tip.add(tax)
                .divide(BigDecimal.valueOf(people), 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal dinerTotal(BigDecimal itemTotal, BigDecimal sharedCharge) {
        requireNonNegative(itemTotal, "Item total");
        requireNonNegative(sharedCharge, "Shared charge");
        return itemTotal.add(sharedCharge).setScale(2, RoundingMode.HALF_UP);
    }

    private static void requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(label + " cannot be negative");
        }
    }
}
