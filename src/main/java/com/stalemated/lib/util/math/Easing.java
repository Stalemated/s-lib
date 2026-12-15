package com.stalemated.lib.util.math;

import com.stalemated.lib.config.annotation.SharedEnumNames;

import java.util.function.DoubleUnaryOperator;

/**
 * Built-in easing curves backed by {@link MathUtils}, ready to store in config files and
 * pick from a dropdown in YACL screens.
 * <p>
 * Config files serialize the constant {@link #name()}, so an unknown name fails as an invalid
 * value and falls back to the option's default. Because this enum carries
 * {@code @SharedEnumNames("s_lib.easing")}, S-Lib provides English and Spanish names on config
 * screens automatically whenever the mod does not define a per-option
 * {@code <prefix>.option.<option>.value.<constant>} key.
 * <p>
 * Safe to use in plain JUnit tests; does not reference Minecraft classes.
 */
@SharedEnumNames("s_lib.easing")
public enum Easing {
    /** Linear curve, returning {@code t} clamped to 0 to 1. */
    LINEAR(t -> MathUtils.clamp(t, 0.0, 1.0)),
    /** Sine ease-in curve via {@link MathUtils#easeInSine(double)}. */
    EASE_IN_SINE(MathUtils::easeInSine),
    /** Sine ease-out curve via {@link MathUtils#easeOutSine(double)}. */
    EASE_OUT_SINE(MathUtils::easeOutSine),
    /** Sine ease-in-out curve via {@link MathUtils#easeInOutSine(double)}. */
    EASE_IN_OUT_SINE(MathUtils::easeInOutSine),
    /** Quadratic ease-in curve via {@link MathUtils#easeInQuad(double)}. */
    EASE_IN_QUAD(MathUtils::easeInQuad),
    /** Quadratic ease-out curve via {@link MathUtils#easeOutQuad(double)}. */
    EASE_OUT_QUAD(MathUtils::easeOutQuad),
    /** Quadratic ease-in-out curve via {@link MathUtils#easeInOutQuad(double)}. */
    EASE_IN_OUT_QUAD(MathUtils::easeInOutQuad),
    /** Cubic ease-in curve via {@link MathUtils#easeInCubic(double)}. */
    EASE_IN_CUBIC(MathUtils::easeInCubic),
    /** Cubic ease-out curve via {@link MathUtils#easeOutCubic(double)}. */
    EASE_OUT_CUBIC(MathUtils::easeOutCubic),
    /** Cubic ease-in-out curve via {@link MathUtils#easeInOutCubic(double)}. */
    EASE_IN_OUT_CUBIC(MathUtils::easeInOutCubic),
    /** Exponential ease-in curve via {@link MathUtils#easeInExpo(double)}. */
    EASE_IN_EXPO(MathUtils::easeInExpo),
    /** Exponential ease-out curve via {@link MathUtils#easeOutExpo(double)}. */
    EASE_OUT_EXPO(MathUtils::easeOutExpo),
    /** Exponential ease-in-out curve via {@link MathUtils#easeInOutExpo(double)}. */
    EASE_IN_OUT_EXPO(MathUtils::easeInOutExpo);

    private final DoubleUnaryOperator curve;

    Easing(DoubleUnaryOperator curve) {
        this.curve = curve;
    }

    /**
     * Evaluates this easing curve at {@code t}.
     *
     * @param t progress; clamped to 0 to 1, so callers do not need to clamp it first
     * @return eased progress in 0 to 1 (monotonic as {@code t} grows, 0 for {@code t <= 0} and 1
     *         for {@code t >= 1} within {@code double} precision: {@link #EASE_IN_SINE} gives
     *         {@code 0.9999999999999999} for {@code t >= 1} and {@link #EASE_IN_OUT_SINE} gives
     *         {@code -0.0} for {@code t <= 0})
     */
    public double apply(double t) {
        return curve.applyAsDouble(t);
    }
}
