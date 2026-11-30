package com.busbooking.util;

import java.math.BigDecimal;

/**
 * 50-seat sleeper (2 + 1). Seats 1-25 = lower deck (L1-L25), seats 26-50 = upper deck (U1-U25).
 * Each deck has 3 seats per row. On the lower deck the first seat of a row is a single berth.
 */
public final class SeatLayout {
    public static final int TOTAL = 50;
    public static final int LOWER = 25;

    private SeatLayout() {}

    public static boolean isLower(int n) { return n <= LOWER; }
    public static String deck(int n) { return isLower(n) ? "LOWER" : "UPPER"; }
    public static String label(int n) { return isLower(n) ? "L" + n : "U" + (n - LOWER); }
    private static int index(int n) { return isLower(n) ? n - 1 : n - LOWER - 1; }
    public static int row(int n) { return index(n) / 3; }
    public static int col(int n) { return index(n) % 3; }

    /** Upper = base fare, lower double = base + 100, lower single = base + 200. */
    public static BigDecimal fare(BigDecimal base, int n) {
        if (!isLower(n)) return base;
        return base.add(BigDecimal.valueOf(col(n) == 0 ? 200 : 100));
    }
}
