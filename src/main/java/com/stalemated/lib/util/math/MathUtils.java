package com.stalemated.lib.util.math;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * Small math helpers for config values and animations.
 */
public final class MathUtils {

    private static final MathContext FLOAT_SIGNIFICANT_DIGITS = new MathContext(7);
    private static final MathContext DOUBLE_SIGNIFICANT_DIGITS = new MathContext(15);

    private MathUtils() {}

    /**
     * Clamps {@code value} between {@code min} and {@code max}, inclusive.
     *
     * @param value input value
     * @param min lower bound
     * @param max upper bound
     * @return clamped value
     * @throws IllegalArgumentException if {@code min > max}
     */
    public static int clamp(int value, int min, int max) {
        if (min > max) throw new IllegalArgumentException("min (" + min + ") > max (" + max + ")");

        if (value < min) return min;
        return Math.min(value, max);
    }

    /**
     * Clamps {@code value} between {@code min} and {@code max}, inclusive.
     *
     * @param value input value
     * @param min lower bound
     * @param max upper bound
     * @return clamped value
     * @throws IllegalArgumentException if {@code min > max}
     */
    public static long clamp(long value, long min, long max) {
        if (min > max) throw new IllegalArgumentException("min (" + min + ") > max (" + max + ")");

        if (value < min) return min;
        return Math.min(value, max);
    }

    /**
     * Clamps {@code value} between {@code min} and {@code max}, inclusive.
     *
     * @param value input value
     * @param min lower bound
     * @param max upper bound
     * @return clamped value, or {@code NaN} if {@code value} is {@code NaN}
     * @throws IllegalArgumentException if {@code min} or {@code max} is {@code NaN}, or {@code min > max}
     */
    public static float clamp(float value, float min, float max) {
        if (!(min <= max)) throw new IllegalArgumentException("min (" + min + ") must not be NaN or greater than max (" + max + ")");

        if (value < min) return min;
        return Math.min(value, max);
    }

    /**
     * Clamps {@code value} between {@code min} and {@code max}, inclusive.
     *
     * @param value input value
     * @param min lower bound
     * @param max upper bound
     * @return clamped value, or {@code NaN} if {@code value} is {@code NaN}
     * @throws IllegalArgumentException if {@code min} or {@code max} is {@code NaN}, or {@code min > max}
     */
    public static double clamp(double value, double min, double max) {
        if (!(min <= max)) throw new IllegalArgumentException("min (" + min + ") must not be NaN or greater than max (" + max + ")");

        if (value < min) return min;
        return Math.min(value, max);
    }

    /**
     * Rounds a finite {@code float} to 7 significant digits to eliminate slider step noise.
     *
     * @param value value to round
     * @return rounded float (non-finite values are returned unchanged)
     */
    public static float roundToSignificantDigits(float value) {
        if (!Float.isFinite(value)) return value;
        return new BigDecimal(Float.toString(value)).round(FLOAT_SIGNIFICANT_DIGITS).floatValue();
    }

    /**
     * Rounds a finite {@code double} to 15 significant digits to eliminate slider step noise.
     *
     * @param value value to round
     * @return rounded double (non-finite values are returned unchanged)
     */
    public static double roundToSignificantDigits(double value) {
        if (!Double.isFinite(value)) return value;
        return new BigDecimal(Double.toString(value)).round(DOUBLE_SIGNIFICANT_DIGITS).doubleValue();
    }

    /**
     * Linearly interpolates between {@code start} and {@code end} by {@code t}.
     *
     * @param start start value
     * @param end end value
     * @param t interpolation factor; not clamped, so values outside 0 to 1 extrapolate
     * @return interpolated value
     */
    public static double lerp(double start, double end, double t) {
        return start + (end - start) * t;
    }

    /**
     * Evaluates a sine ease-in curve ({@code 1 - cos(t * pi / 2)}).
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeInSine(double t) {
        return 1.0 - Math.cos(clampProgress(t) * Math.PI / 2.0);
    }

    /**
     * Evaluates a sine ease-out curve ({@code sin(t * pi / 2)}).
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeOutSine(double t) {
        return Math.sin(clampProgress(t) * Math.PI / 2.0);
    }

    /**
     * Evaluates a sine ease-in-out curve ({@code -(cos(pi * t) - 1) / 2}). Returns {@code -0.0}
     * when {@code t <= 0}.
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeInOutSine(double t) {
        return -(Math.cos(Math.PI * clampProgress(t)) - 1.0) / 2.0;
    }

    /**
     * Evaluates a quadratic ease-in curve ({@code t * t}).
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeInQuad(double t) {
        double progress = clampProgress(t);
        return progress * progress;
    }

    /**
     * Evaluates a quadratic ease-out curve ({@code 1 - (1 - t)^2}).
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeOutQuad(double t) {
        double remaining = 1.0 - clampProgress(t);
        return 1.0 - remaining * remaining;
    }

    /**
     * Evaluates a quadratic ease-in-out curve ({@code 2 * t^2} for {@code t < 0.5}, otherwise
     * {@code 1 - (-2 * t + 2)^2 / 2}).
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeInOutQuad(double t) {
        double progress = clampProgress(t);
        return progress < 0.5 ? 2.0 * progress * progress : 1.0 - Math.pow(-2.0 * progress + 2.0, 2.0) / 2.0;
    }

    /**
     * Evaluates a cubic ease-in curve ({@code t^3}).
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeInCubic(double t) {
        double progress = clampProgress(t);
        return progress * progress * progress;
    }

    /**
     * Evaluates a cubic ease-out curve ({@code 1 - (1 - t)^3}).
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeOutCubic(double t) {
        return 1.0 - Math.pow(1.0 - clampProgress(t), 3.0);
    }

    /**
     * Evaluates a cubic ease-in-out curve ({@code 4 * t^3} for {@code t < 0.5}, otherwise
     * {@code 1 - (-2 * t + 2)^3 / 2}).
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeInOutCubic(double t) {
        double progress = clampProgress(t);
        return progress < 0.5 ? 4.0 * progress * progress * progress : 1.0 - Math.pow(-2.0 * progress + 2.0, 3.0) / 2.0;
    }

    /**
     * Evaluates an exponential ease-in curve ({@code 2^(10 * t - 10)}), returning exact
     * {@code 0.0} when {@code t <= 0}.
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeInExpo(double t) {
        double progress = clampProgress(t);
        return progress == 0.0 ? 0.0 : Math.pow(2.0, 10.0 * progress - 10.0);
    }

    /**
     * Evaluates an exponential ease-out curve ({@code 1 - 2^(-10 * t)}), returning exact
     * {@code 1.0} when {@code t >= 1}.
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeOutExpo(double t) {
        double progress = clampProgress(t);
        return progress == 1.0 ? 1.0 : 1.0 - Math.pow(2.0, -10.0 * progress);
    }

    /**
     * Evaluates an exponential ease-in-out curve: exact {@code 0.0} for {@code t <= 0} and exact
     * {@code 1.0} for {@code t >= 1}; otherwise {@code 2^(20 * t - 10) / 2} for {@code t < 0.5}
     * and {@code (2 - 2^(-20 * t + 10)) / 2} for {@code t >= 0.5}.
     *
     * @param t progress, clamped to 0 to 1
     * @return eased progress, from 0 to 1
     */
    public static double easeInOutExpo(double t) {
        double progress = clampProgress(t);
        if (progress == 0.0) return 0.0;
        if (progress == 1.0) return 1.0;
        return progress < 0.5 ? Math.pow(2.0, 20.0 * progress - 10.0) / 2.0 : (2.0 - Math.pow(2.0, -20.0 * progress + 10.0)) / 2.0;
    }

    private static double clampProgress(double t) {
        return clamp(t, 0.0, 1.0);
    }

    /**
     * Returns whether {@code value.doubleValue()} is finite (neither {@code NaN} nor infinite).
     *
     * @param value the number to test
     * @return {@code true} if finite
     */
    public static boolean isFinite(Number value) {
        return Double.isFinite(value.doubleValue());
    }
}
