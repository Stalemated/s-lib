package com.stalemated.lib.compat.yacl.builder;

import net.minecraft.network.chat.Component;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Describes the button name, optional summary, and screen contents of each element in
 * {@link YaclCategoryBuilder#nestedListScreens(String, String, EntryScreens)}.
 * <p>
 * Immutable: each {@code with...} method returns a copy. Client only; its functions run when
 * the screens are built.
 *
 * @param <E> the list element type
 */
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

    /**
     * Creates a description with no summary and the contents from
     * {@link YaclCategoryBuilder#autoGenerate()}.
     *
     * @param type the element class, which must match the list's element type
     * @param name returns the button label for each element and for the delete prompt; a blank
     *             name is shown as {@code "Unnamed"} with the same style. Also receives a freshly
     *             created element when {@code SLibTesting} runs
     * @param <E> the list element type
     * @return a new {@link EntryScreens}
     * @throws NullPointerException if {@code type} or {@code name} is {@code null}
     */
    public static <E> EntryScreens<E> of(Class<E> type, Function<E, Component> name) {
        return new EntryScreens<>(type, name, entry -> Component.empty(), YaclCategoryBuilder::autoGenerate);
    }

    /**
     * Returns a copy with the summary text shown on the right side of each element button.
     *
     * @param summary returns the summary component for each element. Also receives a freshly
     *                created element when {@code SLibTesting} runs
     * @return a new {@link EntryScreens} copy
     * @throws NullPointerException if {@code summary} is {@code null}
     */
    public EntryScreens<E> withSummary(Function<E, Component> summary) {
        return new EntryScreens<>(type, name, summary, contents);
    }

    /**
     * Returns a copy with custom screen contents for each element instead of
     * {@link YaclCategoryBuilder#autoGenerate()}.
     *
     * @param contents fills the element tab; option keys are relative to the element, and it may
     *                 use {@link YaclCategoryBuilder#nestedListScreens(String, String, EntryScreens)}.
     *                 Errors thrown here surface when the entry screen is opened
     * @return a new {@link EntryScreens} copy
     * @throws NullPointerException if {@code contents} is {@code null}
     */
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
