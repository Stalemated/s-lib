package com.stalemated.lib.config.internal;

import blue.endless.jankson.JsonElement;
import blue.endless.jankson.JsonObject;
import com.google.gson.FieldNamingStrategy;
import com.google.gson.annotations.SerializedName;
import com.stalemated.lib.config.OptionInfo;
import com.stalemated.lib.config.OptionTree;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Json5KeyLayout {

    private final FieldNamingStrategy namingStrategy;
    private final Map<OptionInfo, List<Key>> optionPaths = new HashMap<>();
    private final Key root;

    Json5KeyLayout(OptionTree optionTree, FieldNamingStrategy namingStrategy) {
        this.namingStrategy = namingStrategy;
        this.root = new Key(null, List.of(), "", "Config '" + optionTree.getRootClass().getSimpleName() + "'");

        for (OptionInfo option : optionTree.all()) {
            List<Key> path = new ArrayList<>();
            Key parent = root;
            for (Field category : option.getFieldPath()) {
                parent = parent.child(category, namesOf(category));
                path.add(parent);
            }
            Key own = parent.child(option.field(), namesOf(option.field()));
            path.add(own);
            optionPaths.put(option, List.copyOf(path));
            requireDistinctKeysInEntries(option, own);
        }
    }

    private void requireDistinctKeysInEntries(OptionInfo container, Key owner) {
        ConfigNode template = container.getElementTemplate();
        if (template instanceof OptionInfo nested) {
            requireDistinctKeysInEntries(nested, owner);
        } else if (template instanceof CategoryNode entry) {
            requireDistinctKeys(entry, owner.entry());
        }
    }

    private void requireDistinctKeys(CategoryNode category, Key owner) {
        for (ConfigNode child : category.children().values()) {
            Key key = owner.child(child.field(), namesOf(child.field()));
            if (child instanceof CategoryNode nested) {
                requireDistinctKeys(nested, key);
            } else if (child instanceof OptionInfo container) {
                requireDistinctKeysInEntries(container, key);
            }
        }
    }

    static String childPath(String parentPath, String key) {
        return parentPath.isEmpty() ? key : parentPath + "." + key;
    }

    static String elementPath(String parentPath, int index) {
        return parentPath + "[" + index + "]";
    }

    String jsonName(Field field) {
        return namesOf(field).get(0);
    }

    List<String> namesOf(Field field) {
        return namesOf(field, namingStrategy);
    }

    static List<String> namesOf(Field field, FieldNamingStrategy namingStrategy) {
        SerializedName serializedName = field.getAnnotation(SerializedName.class);
        if (serializedName == null) return List.of(namingStrategy.translateName(field));

        List<String> names = new ArrayList<>();
        names.add(serializedName.value());
        names.addAll(List.of(serializedName.alternate()));
        return List.copyOf(names);
    }

    String pathOf(OptionInfo option) {
        return String.join(".", optionPaths.get(option).stream().map(Key::name).toList());
    }

    void put(com.google.gson.JsonObject tree, OptionInfo option, com.google.gson.JsonElement value) {
        List<Key> path = optionPaths.get(option);
        com.google.gson.JsonObject parent = tree;
        for (Key category : path.subList(0, path.size() - 1)) {
            if (!parent.has(category.name())) {
                parent.add(category.name(), new com.google.gson.JsonObject());
            }
            parent = parent.getAsJsonObject(category.name());
        }
        parent.add(path.get(path.size() - 1).name(), value);
    }

    JsonElement find(JsonObject json, OptionInfo option, LoadReport report) {
        JsonElement current = json;
        for (Key key : optionPaths.get(option)) {
            if (!(current instanceof JsonObject object)) return null;
            String present = key.presentIn(object.keySet());
            if (present == null) return null;
            if (!present.equals(key.name())) {
                report.requireMigration();
            }
            current = object.get(present);
        }
        return current;
    }

    void reportUnexpectedKeys(JsonObject json, LoadReport report) {
        reportUnexpectedKeys("", json, root, report);
    }

    private void reportUnexpectedKeys(String prefix, JsonObject object, Key parent, LoadReport report) {
        Set<String> present = object.keySet();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String path = childPath(prefix, entry.getKey());
            Key key = parent.childNamed(entry.getKey());

            if (key == null || !entry.getKey().equals(key.presentIn(present))) {
                report.unknownKey(path, entry.getValue());
            } else if (key.isCategory()) {
                if (entry.getValue() instanceof JsonObject category) {
                    reportUnexpectedKeys(path, category, key, report);
                } else {
                    report.reject(path, entry.getValue(), "expected an object with the options of this category");
                }
            }
        }
    }

    private static final class Key {
        private final Field field;
        private final List<String> names;
        private final String path;
        private final String description;
        private final Map<String, Key> children = new HashMap<>();

        private Key(Field field, List<String> names, String path, String description) {
            this.field = field;
            this.names = names;
            this.path = path;
            this.description = description;
        }

        private Key entry() {
            return new Key(field, names, path, "An entry of '" + path + "'");
        }

        private String name() {
            return names.get(0);
        }

        private boolean isCategory() {
            return !children.isEmpty();
        }

        private Key child(Field childField, List<String> childNames) {
            Key existing = children.get(childNames.get(0));
            if (existing != null && existing.field.equals(childField)) return existing;

            childNames.forEach(name -> requireFree(name, childField));
            String childPath = childPath(path, childNames.get(0));
            Key created = new Key(childField, childNames, childPath, "Category '" + childPath + "'");
            childNames.forEach(name -> children.put(name, created));
            return created;
        }

        private void requireFree(String name, Field childField) {
            Key taken = children.get(name);
            if (taken != null) {
                throw new IllegalArgumentException(description + " has the key '" + name + "' on two fields, '" + taken.field.getName() + "' and '" + childField.getName() + "'; a JSON5 file cannot hold both");
            }
            CaseTwins.of(children.keySet(), name).ifPresent(twin -> {
                throw new IllegalArgumentException(description + " has keys that differ only by case: '" + twin + "' and '" + name + "'; a JSON5 file cannot hold both");
            });
        }

        private Key childNamed(String name) {
            Key exact = children.get(name);
            if (exact != null) return exact;
            for (Map.Entry<String, Key> child : children.entrySet()) {
                if (child.getKey().equalsIgnoreCase(name)) return child.getValue();
            }
            return null;
        }

        private String presentIn(Set<String> keys) {
            for (String name : names) {
                if (keys.contains(name)) return name;
            }
            for (String key : keys) {
                for (String name : names) {
                    if (key.equalsIgnoreCase(name)) return key;
                }
            }
            return null;
        }
    }
}
