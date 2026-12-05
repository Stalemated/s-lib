package com.stalemated.lib.compat.yacl.internal;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.regex.Pattern;

public final class NumberText {

    private static final Pattern NO_BREAK_SPACES = Pattern.compile("[\\u00a0\\u202f]");

    private NumberText() {}

    public static String exact(NumberFormat format, double value) {
        if (!Double.isFinite(value)) return format.format(value);
        return exact(format, new BigDecimal(Double.toString(value)));
    }

    public static String exact(NumberFormat format, float value) {
        if (!Float.isFinite(value)) return format.format(value);
        return exact(format, new BigDecimal(Float.toString(value)));
    }

    public static String plainSpaces(String text) {
        return NO_BREAK_SPACES.matcher(text).replaceAll(" ");
    }

    private static String exact(NumberFormat format, BigDecimal value) {
        NumberFormat allDecimals = (NumberFormat) format.clone();
        allDecimals.setMaximumFractionDigits(Integer.MAX_VALUE);
        return allDecimals.format(value);
    }
}
