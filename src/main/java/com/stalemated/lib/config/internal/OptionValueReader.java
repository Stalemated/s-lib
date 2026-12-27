package com.stalemated.lib.config.internal;

import blue.endless.jankson.JsonArray;
import blue.endless.jankson.JsonElement;
import blue.endless.jankson.JsonNull;
import blue.endless.jankson.JsonObject;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.stalemated.lib.config.OptionInfo;
import com.stalemated.lib.config.OptionTree;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class OptionValueReader {

    static final String NULL_REJECTED = "cannot be null";

    private final Gson gson;
    private final NestNulls nestNulls;
    private final Json5KeyLayout layout;
    private final Map<Class<?>, Map<String, Field>> fieldsByClass = new ConcurrentHashMap<>();

    OptionValueReader(Gson gson, Json5KeyLayout layout) {
        this.gson = gson;
        this.nestNulls = new NestNulls(gson);
        this.layout = layout;
    }

    Object read(OptionInfo option, String path, JsonElement raw, LoadReport report) {
        return readValue(option, option.genericType(), path, raw, report);
    }

    private Object readValue(ConfigNode node, Type type, String path, JsonElement raw, LoadReport report) {
        if (node instanceof OptionInfo option && type instanceof ParameterizedType parameterized) {
            Type[] typeArguments = parameterized.getActualTypeArguments();
            if (option.isCollection() && raw instanceof JsonArray elements) {
                return readCollection(option.getElementTemplate(), type, typeArguments[0], path, elements, report);
            }
            if (option.isMap() && raw instanceof JsonObject entries) {
                return readMap(option.getElementTemplate(), type, typeArguments[0], typeArguments[1], path, entries, report);
            }
        }
        return parseOrSalvage(node, type, path, raw, report);
    }

    private Collection<Object> readCollection(ConfigNode template, Type collectionType, Type elementType, String path, JsonArray elements, LoadReport report) {
        Collection<Object> values = gson.fromJson("[]", collectionType);
        for (int i = 0; i < elements.size(); i++) {
            String elementPath = Json5KeyLayout.elementPath(path, i);
            try {
                values.add(readElement(template, elementType, elementPath, elements.get(i), report));
            } catch (RuntimeException e) {
                report.reject(elementPath, elements.get(i), e);
            }
        }
        return values;
    }

    private Map<Object, Object> readMap(ConfigNode template, Type mapType, Type keyType, Type valueType, String path, JsonObject entries, LoadReport report) {
        Map<Object, Object> values = gson.fromJson("{}", mapType);
        for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
            String entryPath = Json5KeyLayout.childPath(path, entry.getKey());
            try {
                Object key = gson.fromJson(gson.toJson(entry.getKey()), keyType);
                values.put(key, readElement(template, valueType, entryPath, entry.getValue(), report));
            } catch (RuntimeException e) {
                report.reject(entryPath, entry.getValue(), e);
            }
        }
        return values;
    }

    private Object readElement(ConfigNode template, Type elementType, String path, JsonElement raw, LoadReport report) {
        if (raw instanceof JsonNull && !NestNulls.isAllowedAsEntry(template)) throw new InvalidConfigValueException(NULL_REJECTED);
        if (template instanceof OptionInfo container && (container.isCollection() || container.isMap())) {
            return readValue(container, elementType, path, raw, report);
        }
        JsonElement own = withoutShadowedAliases(template, raw, report);
        Object element = parseOrSalvage(template, elementType, path, own, report);
        reportUnknownKeys(template, path, own, report);
        return element;
    }

    private JsonElement withoutShadowedAliases(ConfigNode template, JsonElement raw, LoadReport report) {
        if (template instanceof CategoryNode category && raw instanceof JsonObject fields) {
            return ownFieldsOf(category, fields, report);
        }
        if (!(template instanceof OptionInfo container) || container.getElementTemplate() == null) return raw;

        ConfigNode elementTemplate = container.getElementTemplate();
        if (raw instanceof JsonArray elements) {
            JsonArray own = new JsonArray();
            elements.forEach(element -> own.add(withoutShadowedAliases(elementTemplate, element, report)));
            return own;
        }
        if (raw instanceof JsonObject entries) {
            JsonObject own = new JsonObject();
            entries.forEach((key, value) -> own.put(key, withoutShadowedAliases(elementTemplate, value, report)));
            return own;
        }
        return raw;
    }

    private JsonObject ownFieldsOf(CategoryNode category, JsonObject fields, LoadReport report) {
        Map<String, Field> fieldsByJsonName = fieldsByClass.computeIfAbsent(category.type(), this::indexSerializedFields);
        Set<String> presentKeys = fields.keySet();
        JsonObject own = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : fields.entrySet()) {
            Field field = fieldsByJsonName.get(entry.getKey());
            if (field == null) {
                own.put(entry.getKey(), entry.getValue());
            } else if (isShadowed(entry.getKey(), field, presentKeys)) {
                report.requireMigration();
            } else {
                own.put(entry.getKey(), withoutShadowedAliases(category.getChild(field.getName()), entry.getValue(), report));
            }
        }
        return own;
    }

    private boolean isShadowed(String key, Field field, Set<String> presentKeys) {
        for (String name : layout.namesOf(field)) {
            if (name.equals(key)) return false;
            if (presentKeys.contains(name)) return true;
        }
        return false;
    }

    private Object parseOrSalvage(ConfigNode template, Type elementType, String path, JsonElement raw, LoadReport report) {
        if (!(template instanceof CategoryNode category) || !(raw instanceof JsonObject fields)) return parse(raw, elementType);
        try {
            return parseWithoutNulls(category, elementType, path, fields, report);
        } catch (RuntimeException elementFailure) {
            return salvageFields(category, elementType, path, fields, elementFailure, report);
        }
    }

    private Object parseWithoutNulls(CategoryNode template, Type elementType, String path, JsonObject fields, LoadReport report) {
        List<String> nullPaths = new ArrayList<>();
        com.google.gson.JsonElement json = JsonParser.parseString(fields.toJson(false, false));
        com.google.gson.JsonElement withoutNulls = nestNulls.removeFrom(json, template, path, nullPaths::add);
        if (nullPaths.isEmpty()) return parse(fields, elementType);

        Object element = gson.fromJson(withoutNulls.toString(), elementType);
        nullPaths.forEach(nullPath -> report.reject(nullPath, JsonNull.INSTANCE, NULL_REJECTED));
        return element;
    }

    private void reportUnknownKeys(ConfigNode template, String path, JsonElement raw, LoadReport report) {
        if (template instanceof CategoryNode category && raw instanceof JsonObject fields) {
            Map<String, Field> fieldsByJsonName = fieldsByClass.computeIfAbsent(category.type(), this::indexSerializedFields);
            for (Map.Entry<String, JsonElement> entry : fields.entrySet()) {
                String fieldPath = Json5KeyLayout.childPath(path, entry.getKey());
                Field field = fieldsByJsonName.get(entry.getKey());
                if (field == null) {
                    report.unknownKey(fieldPath, entry.getValue());
                    continue;
                }
                if (!entry.getKey().equals(layout.jsonName(field))) {
                    report.requireMigration();
                }
                reportUnknownKeys(category.getChild(field.getName()), fieldPath, entry.getValue(), report);
            }
        } else if (template instanceof OptionInfo container && container.getElementTemplate() != null) {
            if (raw instanceof JsonArray elements) {
                for (int i = 0; i < elements.size(); i++) {
                    reportUnknownKeys(container.getElementTemplate(), Json5KeyLayout.elementPath(path, i), elements.get(i), report);
                }
            } else if (raw instanceof JsonObject entries) {
                for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                    reportUnknownKeys(container.getElementTemplate(), Json5KeyLayout.childPath(path, entry.getKey()), entry.getValue(), report);
                }
            }
        }
    }

    private Object salvageFields(CategoryNode template, Type elementType, String path, JsonObject fields, RuntimeException elementFailure, LoadReport report) {
        Object element = gson.fromJson("{}", elementType);
        Map<String, Field> fieldsByJsonName = fieldsByClass.computeIfAbsent(element.getClass(), this::indexSerializedFields);

        LoadReport fieldReport = new LoadReport();
        for (Map.Entry<String, JsonElement> entry : fields.entrySet()) {
            Field field = fieldsByJsonName.get(entry.getKey());
            if (field == null) continue;

            String fieldPath = Json5KeyLayout.childPath(path, entry.getKey());
            try {
                Object value = readValue(template.getChild(field.getName()), field.getGenericType(), fieldPath, entry.getValue(), fieldReport);
                if (value == null && field.get(element) != null) throw new InvalidConfigValueException(NULL_REJECTED);
                field.set(element, value);
            } catch (RuntimeException | IllegalAccessException e) {
                fieldReport.reject(fieldPath, entry.getValue(), e);
            }
        }

        if (!fieldReport.hasRejections()) throw elementFailure;
        report.rejectAllOf(fieldReport);
        return element;
    }

    private Map<String, Field> indexSerializedFields(Class<?> elementClass) {
        Map<String, Field> fieldsByJsonName = new HashMap<>();
        for (Class<?> current = elementClass; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (OptionTree.isIgnored(field) || field.isSynthetic()) continue;
                field.setAccessible(true);
                layout.namesOf(field).forEach(name -> fieldsByJsonName.putIfAbsent(name, field));
            }
        }
        return fieldsByJsonName;
    }

    private Object parse(JsonElement raw, Type type) {
        return gson.fromJson(raw.toJson(false, false), type);
    }
}
