package com.stalemated.lib.util.internal;

import java.util.Map;
import java.util.function.Function;

import static com.stalemated.lib.SLib.LOGGER;
import static java.util.Map.entry;

/**
 * Utility for coercing string representations into primitive values, boxed types, and enums.
 */
public final class TypeCoercionUtils {

    private static final Map<Class<?>, Function<String, Object>> PARSERS = Map.ofEntries(
            entry(boolean.class, TypeCoercionUtils::parseBoolean),
            entry(Boolean.class, TypeCoercionUtils::parseBoolean),
            entry(byte.class, Byte::valueOf),
            entry(Byte.class, Byte::valueOf),
            entry(short.class, Short::valueOf),
            entry(Short.class, Short::valueOf),
            entry(int.class, Integer::valueOf),
            entry(Integer.class, Integer::valueOf),
            entry(long.class, Long::valueOf),
            entry(Long.class, Long::valueOf),
            entry(float.class, Float::valueOf),
            entry(Float.class, Float::valueOf),
            entry(double.class, Double::valueOf),
            entry(Double.class, Double::valueOf),
            entry(char.class, TypeCoercionUtils::parseChar),
            entry(Character.class, TypeCoercionUtils::parseChar)
    );

    private TypeCoercionUtils() {}

    public static boolean canCoerce(Class<?> targetType) {
        return isText(targetType) || parserFor(targetType) != null;
    }

    /**
     * Coerces a string value into an instance of the specified target type.
     * Supports primitives, boxed types, enums, and strings.
     *
     * @param valStr The string representation to coerce.
     * @param targetType The target class type.
     * @return The coerced object, {@code null} (after logging a warning) if the value is not valid for the type,
     * or the original string if targetType is null, String or Object.
     * @throws IllegalArgumentException If the type cannot be parsed from text.
     */
    public static Object coerce(String valStr, Class<?> targetType) {
        if (isText(targetType)) {
            return valStr;
        }

        Function<String, Object> parser = parserFor(targetType);
        if (parser == null) {
            throw new IllegalArgumentException("Cannot convert text to " + targetType.getName());
        }

        String trimmed = valStr != null ? valStr.trim() : "";
        try {
            return parser.apply(trimmed);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Ignoring '{}': not a valid {}", trimmed, targetType.getSimpleName());
            return null;
        }
    }

    private static boolean isText(Class<?> targetType) {
        return targetType == null || targetType == String.class || targetType == Object.class;
    }

    private static Function<String, Object> parserFor(Class<?> targetType) {
        Class<?> enumType = ReflectionUtils.enumClassOf(targetType);
        return enumType.isEnum()
                ? value -> parseEnum(enumType, value)
                : PARSERS.get(targetType);
    }

    private static Object parseBoolean(String value) {
        if (value.equalsIgnoreCase("true")) return true;
        if (value.equalsIgnoreCase("false")) return false;
        throw new IllegalArgumentException(value);
    }

    private static Object parseChar(String value) {
        if (value.isEmpty()) throw new IllegalArgumentException("empty");
        return value.charAt(0);
    }

    private static Object parseEnum(Class<?> enumType, String value) {
        for (Object constant : enumType.getEnumConstants()) {
            if (((Enum<?>) constant).name().equalsIgnoreCase(value)) {
                return constant;
            }
        }
        throw new IllegalArgumentException(value);
    }
}
