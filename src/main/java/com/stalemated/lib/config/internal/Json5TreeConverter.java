package com.stalemated.lib.config.internal;

import blue.endless.jankson.JsonArray;
import blue.endless.jankson.JsonElement;
import blue.endless.jankson.JsonNull;
import blue.endless.jankson.JsonObject;
import blue.endless.jankson.JsonPrimitive;
import com.stalemated.lib.config.OptionInfo;

import java.math.BigInteger;
import java.util.Map;

final class Json5TreeConverter {

    private final Json5KeyLayout layout;

    Json5TreeConverter(Json5KeyLayout layout) {
        this.layout = layout;
    }

    JsonObject toJankson(com.google.gson.JsonObject options, CategoryNode root) {
        return category("", options, root);
    }

    private JsonElement convert(String path, com.google.gson.JsonElement value, ConfigNode schema) {
        if (value.isJsonNull()) return JsonNull.INSTANCE;
        if (value.isJsonPrimitive()) return primitive(value.getAsJsonPrimitive());
        if (value.isJsonArray()) return elements(path, value.getAsJsonArray(), elementSchema(schema));
        if (schema instanceof CategoryNode category) return category(path, value.getAsJsonObject(), category);
        return entries(path, value.getAsJsonObject(), elementSchema(schema));
    }

    private JsonObject category(String path, com.google.gson.JsonObject fields, CategoryNode category) {
        JsonObject object = new JsonObject();
        for (ConfigNode child : category.children().values()) {
            String key = layout.jsonName(child.field());
            com.google.gson.JsonElement value = fields.get(key);
            if (value != null) {
                object.put(Json5String.escape(key), convert(Json5KeyLayout.childPath(path, key), value, child), child.comment());
            }
        }
        return object;
    }

    private JsonObject entries(String path, com.google.gson.JsonObject entries, ConfigNode valueSchema) {
        JsonObject object = new JsonObject();
        for (Map.Entry<String, com.google.gson.JsonElement> entry : entries.entrySet()) {
            String key = Json5String.escape(entry.getKey());
            if (object.containsKey(key)) {
                throw new IllegalArgumentException("Map '" + path + "' has keys that differ only by case: '" + caseTwinOf(entries, entry.getKey())
                        + "' and '" + entry.getKey() + "'; a JSON5 file cannot hold both");
            }
            object.put(key, convert(Json5KeyLayout.childPath(path, entry.getKey()), entry.getValue(), valueSchema));
        }
        return object;
    }

    private static String caseTwinOf(com.google.gson.JsonObject entries, String key) {
        return entries.keySet().stream()
                .filter(other -> !other.equals(key) && other.equalsIgnoreCase(key))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No key of the map differs only by case from '" + key + "'"));
    }

    private JsonArray elements(String path, com.google.gson.JsonArray elements, ConfigNode elementSchema) {
        JsonArray array = new JsonArray();
        for (int i = 0; i < elements.size(); i++) {
            array.add(convert(Json5KeyLayout.elementPath(path, i), elements.get(i), elementSchema));
        }
        return array;
    }

    private static ConfigNode elementSchema(ConfigNode schema) {
        return schema instanceof OptionInfo container ? container.getElementTemplate() : null;
    }

    private static JsonPrimitive primitive(com.google.gson.JsonPrimitive primitive) {
        if (primitive.isBoolean()) return JsonPrimitive.of(primitive.getAsBoolean());
        if (primitive.isString()) return new Json5String(primitive.getAsString());
        return number(primitive.getAsNumber().toString());
    }

    private static JsonPrimitive number(String literal) {
        boolean integral = literal.chars().allMatch(c -> c == '-' || Character.isDigit(c));
        if (!integral) return JsonPrimitive.of(Double.valueOf(literal));
        BigInteger value = new BigInteger(literal);
        return value.bitLength() < Long.SIZE ? JsonPrimitive.of(value.longValue()) : JsonPrimitive.of(literal);
    }
}
