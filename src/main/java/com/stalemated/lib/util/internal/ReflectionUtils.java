package com.stalemated.lib.util.internal;

import com.google.gson.internal.LinkedTreeMap;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public final class ReflectionUtils {

    private static final ClassValue<Boolean> OVERRIDES_EQUALS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("equals", Object.class).getDeclaringClass() != Object.class;
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    };

    private static final ClassValue<List<Field>> COMPARED_FIELDS = new ClassValue<>() {
        @Override
        protected List<Field> computeValue(@NotNull Class<?> type) {
            List<Field> fields = new ArrayList<>();
            for (Class<?> current = type; 
                 current != null && current != Object.class && !isSystemClass(current);
                 current = current.getSuperclass()
            ) {
                for (Field field : current.getDeclaredFields()) {
                    if (isStaticOrTransient(field) || field.isSynthetic()) continue;
                    field.setAccessible(true);
                    fields.add(field);
                }
            }
            return List.copyOf(fields);
        }
    };

    private static final Map<Class<?>, Set<Class<?>>> BOXES_ACCEPTED_BY_PRIMITIVE = Map.of(
            boolean.class, Set.of(Boolean.class),
            char.class, Set.of(Character.class),
            byte.class, Set.of(Byte.class),
            short.class, Set.of(Short.class, Byte.class),
            int.class, Set.of(Integer.class, Short.class, Byte.class, Character.class),
            long.class, Set.of(Long.class, Integer.class, Short.class, Byte.class, Character.class),
            float.class, Set.of(Float.class, Long.class, Integer.class, Short.class, Byte.class, Character.class),
            double.class, Set.of(Double.class, Float.class, Long.class, Integer.class, Short.class, Byte.class, Character.class)
    );

    private ReflectionUtils() {}

    public static boolean isAssignable(Class<?> fieldType, Object value) {
        if (!fieldType.isPrimitive()) return value == null || fieldType.isInstance(value);
        return value != null && BOXES_ACCEPTED_BY_PRIMITIVE.get(fieldType).contains(value.getClass());
    }

    public static List<Field> declaredFieldsSuperclassFirst(Class<?> type) {
        Deque<Class<?>> hierarchy = new ArrayDeque<>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            hierarchy.addFirst(current);
        }
        List<Field> fields = new ArrayList<>();
        for (Class<?> declaring : hierarchy) {
            fields.addAll(List.of(declaring.getDeclaredFields()));
        }
        return fields;
    }

    /**
     * Instantiates a class using its zero-argument constructor.
     *
     * @param clazz The class to instantiate.
     * @param <T> The type of the class.
     * @return A new instance of the class.
     * @throws RuntimeException if the class cannot be instantiated.
     */
    public static <T> T tryInstantiate(Class<T> clazz) {
        try {
            var constructor = clazz.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (Exception e) {
            throw new RuntimeException("Failed to instantiate class using zero-argument constructor: " + clazz.getName(), e);
        }
    }

    /**
     * Retrieves the value of a field from an instance without throwing checked exceptions.
     *
     * @param field The field to retrieve.
     * @param instance The instance to retrieve the field from.
     * @return The field value, or null if instance is null.
     * @throws IllegalStateException If the field cannot be read.
     */
    public static Object getFieldValue(Field field, Object instance) {
        if (instance == null) return null;

        try {
            field.setAccessible(true);
            return field.get(instance);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Cannot read " + describe(field) + " from " + instance.getClass().getName(), e);
        }
    }

    /**
     * Sets the value of a field on an instance without throwing checked exceptions.
     *
     * @param field The field to set.
     * @param instance The instance to modify.
     * @param value The value to set.
     * @throws IllegalStateException If the field cannot hold the value.
     */
    public static void setFieldValue(Field field, Object instance, Object value) {
        try {
            field.setAccessible(true);
            field.set(instance, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            String valueType = value == null ? "null" : value.getClass().getSimpleName();
            throw new IllegalStateException("Cannot set " + describe(field) + " to '" + value + "' (" + valueType + ")", e);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T shallowCopy(T source) {
        T copy = (T) tryInstantiate(source.getClass());
        for (Class<?> current = source.getClass(); current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                setFieldValue(field, copy, getFieldValue(field, source));
            }
        }
        return copy;
    }

    private static String describe(Field field) {
        return field.getDeclaringClass().getSimpleName() + "." + field.getName() + " (" + field.getType().getSimpleName() + ")";
    }

    /**
     * Checks if a field has the static or transient modifiers.
     *
     * @param field The field to check.
     * @return True if static or transient, false otherwise.
     */
    public static boolean isStaticOrTransient(Field field) {
        int modifiers = field.getModifiers();
        return Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers);
    }

    /**
     * Checks if a class has any declared no-argument constructor regardless of visibility.
     *
     * @param clazz The class to check.
     * @return True if a no-argument constructor exists, false otherwise.
     */
    public static boolean hasNoArgsConstructor(Class<?> clazz) {
        if (clazz == null || clazz.isPrimitive() || clazz.isArray() || clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers())) {
            return false;
        }
        try {
            clazz.getDeclaredConstructor();
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /**
     * Checks whether a class belongs to standard Java/JVM system packages that should
     * not be reflectively mutated or inspected across encapsulated boundaries.
     *
     * @param clazz The class to check.
     * @return True if system/JDK class, false otherwise.
     */
    public static boolean isSystemClass(Class<?> clazz) {
        if (clazz == null) return true;
        String name = clazz.getName();
        return name.startsWith("java.") || name.startsWith("javax.") ||
                name.startsWith("jdk.") || name.startsWith("sun.");
    }

    /**
     * Retrieves the raw class of a type.
     *
     * @param type The type to check.
     * @return The raw class of the type.
     */
    public static Class<?> getRawClass(Type type) {
        if (type instanceof Class<?> c) return c;
        if (type instanceof ParameterizedType pType) return (Class<?>) pType.getRawType();
        return Object.class;
    }

    /**
     * Finds a field in the class hierarchy.
     *
     * @param clazz The class to start searching from.
     * @param fieldName The name of the field to find.
     * @return The field if found, or null if not found.
     */
    public static Field findField(Class<?> clazz, String fieldName) {
        Class<?> current = clazz;

        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    /**
     * Performs a deep equality comparison supporting primitives, strings,
     * arrays, collections, maps, sets, and POJOs without explicit {@code equals} implementations.
     *
     * @param a The first object.
     * @param b The second object.
     * @return True if both objects are deeply equal, false otherwise.
     */
    public static boolean deepEquals(Object a, Object b) {
        return deepEquals(a, b, field -> false);
    }

    public static boolean deepEquals(Object a, Object b, Predicate<Field> skippedFields) {
        if (a == b) return true;
        if (keepsInsertionOrder(a) && keepsInsertionOrder(b)) {
            return sameEntriesInOrder((Map<?, ?>) a, (Map<?, ?>) b, skippedFields);
        }
        if (!holdsElements(a) && Objects.deepEquals(a, b)) return true;
        if (a == null || b == null) return false;

        if (a instanceof Pattern patternA && b instanceof Pattern patternB) {
            return patternA.pattern().equals(patternB.pattern()) && patternA.flags() == patternB.flags();
        }

        if (a.getClass().isArray() && b.getClass().isArray()) {
            if (a instanceof Object[] arrA && b instanceof Object[] arrB) {
                if (arrA.length != arrB.length) return false;
                for (int i = 0; i < arrA.length; i++) {
                    if (!deepEquals(arrA[i], arrB[i], skippedFields)) return false;
                }
                return true;
            }
            return Objects.deepEquals(a, b);
        }

        if (a.getClass().isArray() || b.getClass().isArray()) {
            return false;
        }

        if (a instanceof List<?> || b instanceof List<?>) {
            if (!(a instanceof List<?> listA && b instanceof List<?> listB)) return false;
            return sameElementsInOrder(listA, listB, skippedFields);
        }

        if (a instanceof Set<?> || b instanceof Set<?>) {
            if (!(a instanceof Set<?> setA && b instanceof Set<?> setB)) return false;
            if (setA instanceof LinkedHashSet<?> && setB instanceof LinkedHashSet<?>) return sameElementsInOrder(setA, setB, skippedFields);
            return sameElementsInAnyOrder(setA, setB, skippedFields);
        }

        if (a instanceof Map<?, ?> || b instanceof Map<?, ?>) {
            if (!(a instanceof Map<?, ?> mapA && b instanceof Map<?, ?> mapB)) return false;
            if (mapA.size() != mapB.size()) return false;

            for (Map.Entry<?, ?> entryA : mapA.entrySet()) {
                if (!mapB.containsKey(entryA.getKey())) return false;
                if (!deepEquals(entryA.getValue(), mapB.get(entryA.getKey()), skippedFields)) return false;
            }
            return true;
        }

        if (a instanceof Collection<?> || b instanceof Collection<?>) {
            if (!(a instanceof Collection<?> collA && b instanceof Collection<?> collB)) return false;
            return sameElementsInOrder(collA, collB, skippedFields);
        }

        if (a.getClass() == b.getClass() && !hasOverriddenEquals(a.getClass())) {
            return compareFields(a, b, skippedFields);
        }

        return false;
    }

    /**
     * Checks if a class has overridden the default {@link Object#equals(Object)} method.
     *
     * @param clazz The class to inspect.
     * @return True if the class has a custom equals method, false otherwise.
     */
    public static boolean hasOverriddenEquals(Class<?> clazz) {
        if (clazz == null || clazz.isPrimitive() || clazz.isArray()) return false;
        return OVERRIDES_EQUALS.get(clazz);
    }

    /**
     * Recursively compares all non-static, non-transient fields of two objects of the same class.
     *
     * @param a The first object.
     * @param b The second object.
     * @return True if all non-static, non-transient fields match deeply, false otherwise.
     */
    public static boolean compareFields(Object a, Object b) {
        return compareFields(a, b, field -> false);
    }

    private static boolean compareFields(Object a, Object b, Predicate<Field> skippedFields) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getClass() != b.getClass() || a.getClass().isArray()) return false;

        if (isSystemClass(a.getClass())) return false;

        for (Field field : COMPARED_FIELDS.get(a.getClass())) {
            if (skippedFields.test(field)) continue;
            if (!deepEquals(readField(field, a), readField(field, b), skippedFields)) return false;
        }
        return true;
    }

    private static boolean keepsInsertionOrder(Object value) {
        return value instanceof LinkedHashMap<?, ?> || value instanceof LinkedTreeMap<?, ?>;
    }

    private static boolean holdsElements(Object value) {
        return value instanceof Collection<?> || value instanceof Map<?, ?>;
    }

    private static boolean comparesByEquals(Object value) {
        return value == null || !holdsElements(value) && hasOverriddenEquals(value.getClass());
    }

    private static boolean sameElementsInOrder(Collection<?> collA, Collection<?> collB, Predicate<Field> skippedFields) {
        if (collA.size() != collB.size()) return false;
        Iterator<?> itB = collB.iterator();
        for (Object itemA : collA) {
            if (!itB.hasNext() || !deepEquals(itemA, itB.next(), skippedFields)) return false;
        }
        return !itB.hasNext();
    }

    private static boolean sameElementsInAnyOrder(Set<?> setA, Set<?> setB, Predicate<Field> skippedFields) {
        if (setA.size() != setB.size()) return false;
        if (setA.stream().allMatch(ReflectionUtils::comparesByEquals)) return setA.equals(setB);

        List<Object> remainingB = new ArrayList<>(setB);
        for (Object itemA : setA) {
            boolean found = false;
            Iterator<Object> itB = remainingB.iterator();
            while (itB.hasNext()) {
                if (deepEquals(itemA, itB.next(), skippedFields)) {
                    itB.remove();
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return remainingB.isEmpty();
    }

    private static boolean sameEntriesInOrder(Map<?, ?> mapA, Map<?, ?> mapB, Predicate<Field> skippedFields) {
        if (mapA.size() != mapB.size()) return false;
        Iterator<? extends Map.Entry<?, ?>> entriesB = mapB.entrySet().iterator();
        for (Map.Entry<?, ?> entryA : mapA.entrySet()) {
            Map.Entry<?, ?> entryB = entriesB.next();
            if (!Objects.equals(entryA.getKey(), entryB.getKey())) return false;
            if (!deepEquals(entryA.getValue(), entryB.getValue(), skippedFields)) return false;
        }
        return true;
    }

    public static Object readField(Field field, Object instance) {
        try {
            return field.get(instance);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Field " + field + " is not readable after setAccessible", e);
        }
    }

    public static Class<?> enumClassOf(Class<?> type) {
        boolean constantWithBody = type != null && !type.isEnum() && type != Enum.class && Enum.class.isAssignableFrom(type);
        return constantWithBody ? type.getSuperclass() : type;
    }

    /**
     * Resolves the actual Class of a type argument at the specified index from a {@link ParameterizedType},
     * unwrapping wildcards if present.
     *
     * @param genericType The generic type to inspect.
     * @param argumentIndex The 0-based argument index.
     * @param fallback The fallback class if resolution is not possible.
     * @return The resolved Class or fallback.
     */
    public static Class<?> resolveGenericTypeArgument(Type genericType, int argumentIndex, Class<?> fallback) {
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length > argumentIndex) {
                return rawClassOf(args[argumentIndex], fallback);
            }
        }
        return fallback;
    }

    private static Class<?> rawClassOf(Type type, Class<?> fallback) {
        if (type instanceof Class<?> clazz) return clazz;
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() instanceof Class<?> raw) return raw;
        if (type instanceof WildcardType wildcard && wildcard.getUpperBounds().length > 0) return rawClassOf(wildcard.getUpperBounds()[0], fallback);
        return fallback;
    }

    /**
     * Searches a map keyed by {@link Class} for a value whose key matches the target type.
     * Checks for exact match first (O(1)), then iterates through the map entries checking
     * {@link Class#isAssignableFrom(Class)}.
     *
     * @param map The map to search in.
     * @param targetType The class type to match.
     * @param <V> The value type.
     * @return The value matching the target type or an assignable supertype/interface, or null if not found.
     */
    public static <V> V findAssignable(Map<Class<?>, V> map, Class<?> targetType) {
        if (map == null || targetType == null) return null;
        V exact = map.get(targetType);
        if (exact != null) return exact;
        for (Map.Entry<Class<?>, V> entry : map.entrySet()) {
            if (entry.getKey().isAssignableFrom(targetType)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
