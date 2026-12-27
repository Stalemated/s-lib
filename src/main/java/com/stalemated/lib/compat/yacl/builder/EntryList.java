package com.stalemated.lib.compat.yacl.builder;

import com.google.common.collect.ImmutableList;
import com.stalemated.lib.compat.yacl.internal.TranslationKeys;
import com.stalemated.lib.compat.yacl.internal.YaclContext;
import com.stalemated.lib.compat.yacl.internal.YaclOptionMetadata;
import com.stalemated.lib.config.ConfigManager;
import com.stalemated.lib.config.InMemoryConfigManager;
import com.stalemated.lib.config.OptionInfo;
import com.stalemated.lib.config.internal.ListElementLink;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

import static com.stalemated.lib.SLib.LOGGER;

final class EntryList<T, E> {
    private static final String NEW_ENTRY = "new";
    private static final String UNNAMED = "s_lib.config_screen.unnamed_entry";
    private static final String OPEN_DESC = "s_lib.config_screen.open_entry.desc";
    private static final String DELETE = "s_lib.config_screen.delete_entry";

    private final YaclContext<T> context;
    private final OptionInfo list;
    private final String entryKey;
    private final String entryPrefix;
    private final EntryScreens<E> screens;

    EntryList(YaclContext<T> context, OptionInfo list, String entryKey, EntryScreens<E> screens) {
        requireEntriesOf(list, screens.type());
        if (entryKey == null || entryKey.isBlank()) {
            throw new IllegalArgumentException("entryKey of '" + list.getKey() + "' must not be blank, got '" + entryKey + "'");
        }
        this.context = context;
        this.list = list;
        this.entryKey = entryKey;
        this.entryPrefix = context.translationPrefix() + "." + TranslationKeys.normalize(entryKey);
        this.screens = screens;
        if (entriesOf(owner().get()) == null) {
            throw new IllegalArgumentException("nestedListScreens needs a List at '" + list.getKey() + "', got null");
        }
        newEntry();
    }

    private static void requireEntriesOf(OptionInfo list, Class<?> type) {
        if (!List.class.isAssignableFrom(list.type())) {
            throw new IllegalArgumentException("nestedListScreens needs a List at '" + list.getKey() + "', got " + list.type().getSimpleName());
        }
        Class<?> elementType = list.getCollectionElementType();
        if (elementType != type) {
            throw new IllegalArgumentException("The elements of '" + list.getKey() + "' are " + elementType.getSimpleName() + ", got EntryScreens of " + type.getSimpleName());
        }
    }

    List<ButtonOption> buttons() {
        List<ButtonOption> buttons = new ArrayList<>();
        buttons.add(createButton());
        for (ListElementLink<T, E> entry : ListElementLink.toEach(owner(), this::entriesOf)) {
            buttons.add(openButton(entry));
        }
        return buttons;
    }

    private ButtonOption createButton() {
        Component name = context.namingStrategy().optionName(entryPrefix, NEW_ENTRY);
        Component description = context.namingStrategy().optionDescription(entryPrefix, NEW_ENTRY);
        return button(name, description, Component.empty(), new EntryScreenOpener(this::newEntryScreen, () -> textsOf(newEntry())));
    }

    private ButtonOption openButton(ListElementLink<T, E> entry) {
        return button(nameOf(entry.element()), Component.translatable(OPEN_DESC), screens.summaryOf(entry.element()),
                new EntryScreenOpener(parent -> savedEntryScreen(parent, entry), () -> textsOf(entry.element())));
    }

    private ButtonOption deleteButton(ListElementLink<T, E> entry) {
        return button(Component.translatable(DELETE), Component.translatable(DELETE + ".desc"), Component.empty(),
                new EntryDeletion(entry, () -> nameOf(entry.element())));
    }

    private ButtonOption button(Component name, Component description, Component text, BiConsumer<YACLScreen, ButtonOption> action) {
        YaclOptionMetadata meta = context.metadata(name, description, list, list.getKey());
        return ButtonOption.createBuilder()
                .name(meta.name())
                .description(meta.description())
                .available(meta.available())
                .text(text)
                .action(action)
                .build();
    }

    private List<Component> textsOf(E entry) {
        return List.of(nameOf(entry), screens.summaryOf(entry));
    }

    private Component nameOf(E entry) {
        Component name = screens.nameOf(entry);
        return name.getString().isBlank() ? Component.translatable(UNNAMED).withStyle(name.getStyle()) : name;
    }

    private Optional<YaclScreenBuilder> newEntryScreen(Screen parent) {
        return Optional.of(entryScreen(parent, ListElementLink.toNew(owner(), this::entriesOf), newEntry()));
    }

    private Optional<YaclScreenBuilder> savedEntryScreen(Screen parent, ListElementLink<T, E> entry) {
        Optional<E> saved = entry.find();
        if (saved.isEmpty()) {
            LOGGER.warn("Did not open the entry '{}' of '{}': it is no longer in the list of '{}'", nameOf(entry.element()).getString(), list.getKey(), owner().getName());
        }
        return saved.map(element -> entryScreen(parent, entry, element));
    }

    private YaclScreenBuilder entryScreen(Screen parent, ListElementLink<T, E> entry, E initial) {
        Component title = context.namingStrategy().categoryName(context.translationPrefix(), entryKey);
        Component tooltip = context.namingStrategy().categoryDescription(context.translationPrefix(), entryKey);
        return YaclScreenBuilder.create(parent, title, entryPrefix)
                .namingStrategy(context.namingStrategy())
                .controllerRegistry(context.controllerRegistry())
                .availabilityRule((field, manager) -> context.availabilityRule().unavailableReason(list, owner()))
                .followPermissionsOf(owner())
                .category(InMemoryConfigManager.ofListElement(entry, initial, this::newEntry), entryKey, tab -> {
                    screens.fill(tab.name(title).description(tooltip));
                    if (entry.isInList()) tab.group(new YaclSectionHeaderGroup(ImmutableList.of(deleteButton(entry))));
                });
    }

    private E newEntry() {
        return screens.type().cast(context.newEntry("nestedListScreens", list, screens.type()));
    }

    private ConfigManager<T> owner() {
        return context.session().getManager();
    }

    @SuppressWarnings("unchecked")
    private List<E> entriesOf(T config) {
        return (List<E>) list.getValue(config);
    }
}
