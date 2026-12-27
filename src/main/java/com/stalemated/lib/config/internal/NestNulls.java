package com.stalemated.lib.config.internal;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.stalemated.lib.config.OptionInfo;
import com.stalemated.lib.util.internal.ReflectionUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class NestNulls {

    private final Gson gson;

    public NestNulls(Gson gson) {
        this.gson = gson;
    }

    public JsonElement removeFrom(JsonElement json, ConfigNode node, String path, Consumer<String> onRemoved) {
        if (node instanceof CategoryNode category && json instanceof JsonObject fields) {
            return fieldsWithoutNulls(fields, category, path, onRemoved);
        }
        ConfigNode template = node instanceof OptionInfo container ? container.getElementTemplate() : null;
        if (template == null) return json;
        if (json instanceof JsonArray elements) return elementsWithoutNulls(elements, template, path, onRemoved);
        if (json instanceof JsonObject entries) return entriesWithoutNulls(entries, template, path, onRemoved);
        return json;
    }

    static boolean isAllowedAsEntry(ConfigNode template) {
        return !(template instanceof CategoryNode);
    }

    private JsonObject fieldsWithoutNulls(JsonObject fields, CategoryNode category, String path, Consumer<String> onRemoved) {
        Map<String, ConfigNode> childrenByName = childrenByJsonName(category);
        JsonObject kept = new JsonObject();
        for (Map.Entry<String, JsonElement> field : fields.entrySet()) {
            ConfigNode child = childrenByName.get(field.getKey());
            String fieldPath = Json5KeyLayout.childPath(path, field.getKey());
            if (field.getValue().isJsonNull() && child != null && hasDefault(child, category)) {
                onRemoved.accept(fieldPath);
            } else {
                kept.add(field.getKey(), removeFrom(field.getValue(), child, fieldPath, onRemoved));
            }
        }
        return kept;
    }

    private JsonArray elementsWithoutNulls(JsonArray elements, ConfigNode template, String path, Consumer<String> onRemoved) {
        JsonArray kept = new JsonArray();
        for (int i = 0; i < elements.size(); i++) {
            String elementPath = Json5KeyLayout.elementPath(path, i);
            if (elements.get(i).isJsonNull() && !isAllowedAsEntry(template)) {
                onRemoved.accept(elementPath);
            } else {
                kept.add(removeFrom(elements.get(i), template, elementPath, onRemoved));
            }
        }
        return kept;
    }

    private JsonObject entriesWithoutNulls(JsonObject entries, ConfigNode template, String path, Consumer<String> onRemoved) {
        JsonObject kept = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
            String entryPath = Json5KeyLayout.childPath(path, entry.getKey());
            if (entry.getValue().isJsonNull() && !isAllowedAsEntry(template)) {
                onRemoved.accept(entryPath);
            } else {
                kept.add(entry.getKey(), removeFrom(entry.getValue(), template, entryPath, onRemoved));
            }
        }
        return kept;
    }

    private Map<String, ConfigNode> childrenByJsonName(CategoryNode category) {
        Map<String, ConfigNode> children = new HashMap<>();
        for (ConfigNode child : category.children().values()) {
            Json5KeyLayout.namesOf(child.field(), gson.fieldNamingStrategy()).forEach(name -> children.put(name, child));
        }
        return children;
    }

    private boolean hasDefault(ConfigNode field, CategoryNode category) {
        Object defaults = gson.fromJson("{}", category.genericType());
        return ReflectionUtils.getFieldValue(field.field(), defaults) != null;
    }
}
