package com.stalemated.lib.util.math;

import com.stalemated.lib.config.annotation.SharedEnumNames;

import java.util.function.DoubleUnaryOperator;

@SharedEnumNames("s_lib.easing")
public enum Easing {
    LINEAR(t -> t),
    EASE_IN_SINE(MathUtils::easeInSine),
    EASE_OUT_SINE(MathUtils::easeOutSine),
    EASE_IN_OUT_SINE(MathUtils::easeInOutSine),
    EASE_IN_QUAD(MathUtils::easeInQuad),
    EASE_OUT_QUAD(MathUtils::easeOutQuad),
    EASE_IN_OUT_QUAD(MathUtils::easeInOutQuad),
    EASE_IN_CUBIC(MathUtils::easeInCubic),
    EASE_OUT_CUBIC(MathUtils::easeOutCubic),
    EASE_IN_OUT_CUBIC(MathUtils::easeInOutCubic),
    EASE_IN_EXPO(MathUtils::easeInExpo),
    EASE_OUT_EXPO(MathUtils::easeOutExpo),
    EASE_IN_OUT_EXPO(MathUtils::easeInOutExpo);

    private final DoubleUnaryOperator curve;

    Easing(DoubleUnaryOperator curve) {
        this.curve = curve;
    }

    public double apply(double t) {
        return curve.applyAsDouble(t);
    }
}
