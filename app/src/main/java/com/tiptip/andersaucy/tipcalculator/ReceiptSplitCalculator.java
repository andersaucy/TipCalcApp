package com.tiptip.andersaucy.tipcalculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calculates receipt shares from the user-reviewed subtotal, tax, and tip. */
public final class ReceiptSplitCalculator {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private ReceiptSplitCalculator() { }

    public static BigDecimal[] totals(BigDecimal subtotal, BigDecimal tax,
                                      BigDecimal tipPercent, BigDecimal[] weights) {
        if (weights == null || weights.length == 0) {
            throw new IllegalArgumentException("At least one person is required");
        }
        if (subtotal.signum() < 0 || tax.signum() < 0 || tipPercent.signum() < 0) {
            throw new IllegalArgumentException("Values cannot be negative");
        }

        BigDecimal weightTotal = BigDecimal.ZERO;
        for (BigDecimal weight : weights) {
            if (weight == null || weight.signum() < 0) {
                throw new IllegalArgumentException("Weights cannot be negative");
            }
            weightTotal = weightTotal.add(weight);
        }
        BigDecimal[] effectiveWeights = weights;
        if (weightTotal.signum() == 0) {
            effectiveWeights = new BigDecimal[weights.length];
            for (int i = 0; i < weights.length; i++) effectiveWeights[i] = BigDecimal.ONE;
        }

        BigDecimal[] baseShares = allocate(subtotal.setScale(2, RoundingMode.HALF_UP), effectiveWeights);
        BigDecimal[] taxShares = allocate(tax.setScale(2, RoundingMode.HALF_UP), baseShares);
        BigDecimal tipTotal = subtotal.multiply(tipPercent)
                .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal[] tipShares = allocate(tipTotal, baseShares);

        BigDecimal[] totals = new BigDecimal[weights.length];
        for (int i = 0; i < totals.length; i++) {
            totals[i] = baseShares[i].add(taxShares[i]).add(tipShares[i]);
        }
        return totals;
    }

    private static BigDecimal[] allocate(BigDecimal amount, BigDecimal[] weights) {
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (BigDecimal weight : weights) totalWeight = totalWeight.add(weight);
        if (totalWeight.signum() == 0) {
            BigDecimal[] equalWeights = new BigDecimal[weights.length];
            for (int i = 0; i < weights.length; i++) equalWeights[i] = BigDecimal.ONE;
            return allocate(amount, equalWeights);
        }

        BigDecimal[] shares = new BigDecimal[weights.length];
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < weights.length - 1; i++) {
            shares[i] = amount.multiply(weights[i])
                    .divide(totalWeight, 2, RoundingMode.DOWN);
            allocated = allocated.add(shares[i]);
        }
        shares[weights.length - 1] = amount.subtract(allocated);
        return shares;
    }
}
