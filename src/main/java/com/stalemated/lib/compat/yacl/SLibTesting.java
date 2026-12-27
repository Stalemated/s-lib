package com.stalemated.lib.compat.yacl;

import com.google.gson.JsonParser;
import com.stalemated.lib.compat.yacl.builder.YaclScreenBuilder;
import com.stalemated.lib.compat.yacl.internal.OpensEntryScreen;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.LabelOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.gui.controllers.ActionController;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Helpers for JUnit tests of S-Lib YACL screens. They build a screen without opening it.
 * Client only.
 */
public final class SLibTesting {

    private static final String SLIB_LANG = "/assets/s_lib/lang/en_us.json";

    private SLibTesting() {}

    /**
     * Builds {@code screen} and checks that every translation key it needs is in
     * {@code langFile} or in the S-Lib lang file. Any exception from building the screen fails
     * the test too.
     * <p>
     * It checks, whenever a key has no fallback, the names and tooltips of tabs, the names and
     * descriptions of groups and options, the text of labels, and the text of {@code ButtonOption}
     * controls. YACL's default button text ({@code yacl.control.action.execute}) and keys that
     * carry a fallback (like enum value names and default empty descriptions) are not checked.
     * It also builds the entry screens of {@code nestedListScreens} (one for a new element and
     * one for each saved entry, recursively for nested entry screens) and checks each entry's
     * name and summary.
     *
     * @param screen the builder to test, with registered or in-memory managers
     * @param langFile path of the mod's {@code en_us.json}, which must be a JSON object
     * @throws IOException if {@code langFile} or the S-Lib lang file can't be read
     * @throws AssertionError if keys are missing; the message lists them
     * @throws NullPointerException if {@code screen} or {@code langFile} is {@code null}
     * @throws IllegalStateException if the S-Lib {@code en_us.json} is not on the classpath
     */
    public static void assertScreenBuilds(YaclScreenBuilder screen, Path langFile) throws IOException {
        Objects.requireNonNull(screen, "screen cannot be null");
        Objects.requireNonNull(langFile, "langFile cannot be null");

        Set<String> required = requiredKeys(screen);
        Set<String> missing = new TreeSet<>(required);
        missing.removeAll(keysIn(Files.readString(langFile, StandardCharsets.UTF_8)));
        missing.removeAll(sLibKeys());
        if (!missing.isEmpty()) {
            throw new AssertionError("Missing " + missing.size() + " translations in " + langFile.getFileName() + ": " + missing);
        }
    }

    private static Set<String> sLibKeys() throws IOException {
        try (InputStream lang = SLibTesting.class.getResourceAsStream(SLIB_LANG)) {
            if (lang == null) {
                throw new IllegalStateException("S-Lib's " + SLIB_LANG + " is not on the classpath");
            }
            return keysIn(new String(lang.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static Set<String> keysIn(String langJson) {
        return JsonParser.parseString(langJson).getAsJsonObject().keySet();
    }

    private static Set<String> requiredKeys(YaclScreenBuilder screen) {
        Set<String> keys = new HashSet<>();
        for (ConfigCategory category : screen.buildLib().categories()) {
            collectKeys(category.name(), keys);
            collectKeys(category.tooltip(), keys);
            for (OptionGroup group : category.groups()) {
                if (!group.isRoot()) {
                    collectKeys(group.name(), keys);
                    collectKeys(group.description().text(), keys);
                }
                for (Option<?> option : group.options()) {
                    collectKeys(option.name(), keys);
                    collectKeys(option.description().text(), keys);
                    if (option instanceof LabelOption label) {
                        collectKeys(label.label(), keys);
                    }
                    if (option instanceof ButtonOption button) {
                        collectButtonText(button, keys);
                        if (button.action() instanceof OpensEntryScreen entry) collectEntryKeys(entry, keys);
                    }
                }
            }
        }
        return keys;
    }

    private static void collectEntryKeys(OpensEntryScreen entry, Set<String> keys) {
        entry.textsInList().forEach(text -> collectKeys(text, keys));
        entry.screenFor(null).ifPresent(entryScreen -> keys.addAll(requiredKeys(entryScreen)));
    }

    private static void collectButtonText(ButtonOption button, Set<String> keys) {
        Component text = button.controller().formatValue();
        if (!ActionController.DEFAULT_TEXT.equals(text)) collectKeys(text, keys);
    }

    private static void collectKeys(Component component, Set<String> keys) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            if (translatable.getFallback() == null) {
                keys.add(translatable.getKey());
            }
            for (Object argument : translatable.getArgs()) {
                if (argument instanceof Component nested) {
                    collectKeys(nested, keys);
                }
            }
        }
        for (Component sibling : component.getSiblings()) {
            collectKeys(sibling, keys);
        }
    }
}
