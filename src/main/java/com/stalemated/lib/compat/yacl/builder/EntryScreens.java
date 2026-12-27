package com.stalemated.lib.compat.yacl.builder;

import net.minecraft.network.chat.Component;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

public final class EntryScreens<E> {

    private final Class<E> type;
    private final Function<E, Component> name;
    private final Function<E, Component> summary;
    private final Consumer<YaclCategoryBuilder<E>> contents;

    private EntryScreens(Class<E> type, Function<E, Component> name, Function<E, Component> summary, Consumer<YaclCategoryBuilder<E>> contents) {
        this.type = Objects.requireNonNull(type, "type cannot be null");
        this.name = Objects.requireNonNull(name, "name cannot be null");
        this.summary = Objects.requireNonNull(summary, "summary cannot be null");
        this.contents = Objects.requireNonNull(contents, "contents cannot be null");
    }

    public static <E> EntryScreens<E> of(Class<E> type, Function<E, Component> name) {
        return new EntryScreens<>(type, name, entry -> Component.empty(), YaclCategoryBuilder::autoGenerate);
    }

    public EntryScreens<E> withSummary(Function<E, Component> summary) {
        return new EntryScreens<>(type, name, summary, contents);
    }

    public EntryScreens<E> withContents(Consumer<YaclCategoryBuilder<E>> contents) {
        return new EntryScreens<>(type, name, summary, contents);
    }

    Class<E> type() {
        return type;
    }

    Component nameOf(E entry) {
        return name.apply(entry);
    }

    Component summaryOf(E entry) {
        return summary.apply(entry);
    }

    void fill(YaclCategoryBuilder<E> tab) {
        contents.accept(tab);
    }
}
