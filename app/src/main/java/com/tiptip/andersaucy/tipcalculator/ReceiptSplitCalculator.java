package com.tiptip.andersaucy.tipcalculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;

/** Calculates itemized receipt shares from reviewed bill totals. */
public final class ReceiptSplitCalculator {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public static final class Split {
        public final BigDecimal[] orders;
        public final BigDecimal[] tax;
        public final BigDecimal[] tip;
        public final BigDecimal[] totals;
        public final BigDecimal tipTotal;
        public final BigDecimal grandTotal;

        private Split(BigDecimal[] orders, BigDecimal[] tax, BigDecimal[] tip,
                      BigDecimal tipTotal) {
            this.orders = orders;
            this.tax = tax;
            this.tip = tip;
            this.tipTotal = tipTotal;
            this.totals = new BigDecimal[orders.length];
            BigDecimal sum = BigDecimal.ZERO;
            for (int i = 0; i < orders.length; i++) {
                totals[i] = orders[i].add(tax[i]).add(tip[i]);
                sum = sum.add(totals[i]);
            }
            this.grandTotal = sum;
        }
    }

    private ReceiptSplitCalculator() { }

    /**
     * Uses each person's pre-tax orders as their weight. Shared tax and the tip on the
     * pre-tax subtotal follow the same proportion. Every component is reconciled to cents.
     */
    public static Split split(BigDecimal subtotal, BigDecimal tax,
                              BigDecimal tipPercent, BigDecimal[] orderWeights) {
        validate(subtotal, tax, tipPercent, orderWeights);
        BigDecimal roundedSubtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundedTax = tax.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tipTotal = roundedSubtotal.multiply(tipPercent)
                .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);

        BigDecimal[] orders = allocate(roundedSubtotal, orderWeights);
        BigDecimal[] taxShares = allocate(roundedTax, orders);
        BigDecimal[] tipShares = allocate(tipTotal, orders);
        return new Split(orders, taxShares, tipShares, tipTotal);
    }

    public static BigDecimal[] totals(BigDecimal subtotal, BigDecimal tax,
                                      BigDecimal tipPercent, BigDecimal[] orderWeights) {
        return split(subtotal, tax, tipPercent, orderWeights).totals;
    }

    /** Provides an editable equal-split starting point when item totals are not known yet. */
    public static BigDecimal[] equalOrders(BigDecimal subtotal, int people) {
        if (people < 1) throw new IllegalArgumentException("At least one person is required");
        BigDecimal[] equalWeights = new BigDecimal[people];
        Arrays.fill(equalWeights, BigDecimal.ONE);
        return allocate(subtotal.setScale(2, RoundingMode.HALF_UP), equalWeights);
    }

    private static void validate(BigDecimal subtotal, BigDecimal tax, BigDecimal tipPercent,
                                 BigDecimal[] weights) {
        if (subtotal == null || tax == null || tipPercent == null) {
            throw new IllegalArgumentException("Bill values are required");
        }
        if (weights == null || weights.length == 0) {
            throw new IllegalArgumentException("At least one person is required");
        }
        if (subtotal.signum() < 0 || tax.signum() < 0 || tipPercent.signum() < 0) {
            throw new IllegalArgumentException("Values cannot be negative");
        }
        for (BigDecimal weight : weights) {
            if (weight == null || weight.signum() < 0) {
                throw new IllegalArgumentException("Orders cannot be negative");
            }
        }
    }

    /**
     * Largest-remainder allocation: floor every exact share to cents, then distribute the
     * leftover pennies to the largest fractional remainders. This avoids biasing one diner.
     */
    private static BigDecimal[] allocate(BigDecimal amount, BigDecimal[] sourceWeights) {
        BigDecimal[] weights = sourceWeights;
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (BigDecimal weight : weights) totalWeight = totalWeight.add(weight);
        if (totalWeight.signum() == 0) {
            weights = new BigDecimal[sourceWeights.length];
            Arrays.fill(weights, BigDecimal.ONE);
            totalWeight = BigDecimal.valueOf(weights.length);
        }

        long totalCents = amount.setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2).longValueExact();
        long[] cents = new long[weights.length];
        BigDecimal[] remainders = new BigDecimal[weights.length];
        long allocated = 0;
        for (int i = 0; i < weights.length; i++) {
            BigDecimal exactCents = BigDecimal.valueOf(totalCents).multiply(weights[i])
                    .divide(totalWeight, 12, RoundingMode.DOWN);
            cents[i] = exactCents.setScale(0, RoundingMode.DOWN).longValueExact();
            remainders[i] = exactCents.subtract(BigDecimal.valueOf(cents[i]));
            allocated += cents[i];
        }

        Integer[] order = new Integer[weights.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        Arrays.sort(order, (left, right) -> {
            int byRemainder = remainders[right].compareTo(remainders[left]);
            return byRemainder != 0 ? byRemainder : Integer.compare(left, right);
        });
        for (long i = 0; i < totalCents - allocated; i++) {
            cents[order[(int) (i % order.length)]]++;
        }

        BigDecimal[] shares = new BigDecimal[weights.length];
        for (int i = 0; i < shares.length; i++) shares[i] = BigDecimal.valueOf(cents[i], 2);
        return shares;
    }
}
