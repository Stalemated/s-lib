package com.stalemated.lib.compat.yacl.builder;

import com.stalemated.lib.compat.yacl.internal.OpensEntryScreen;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

record EntryScreenOpener(Function<Screen, Optional<YaclScreenBuilder>> entryScreen, Supplier<List<Component>> entryTexts) implements BiConsumer<YACLScreen, ButtonOption>, OpensEntryScreen {

    @Override
    public void accept(YACLScreen screen, ButtonOption button) {
        YaclConfigScreen listScreen = YaclConfigScreen.from(screen);
        screenFor(listScreen).ifPresent(entry -> listScreen.open(entry.generateScreen()));
    }

    @Override
    public Optional<YaclScreenBuilder> screenFor(Screen parent) {
        return entryScreen.apply(parent);
    }

    @Override
    public List<Component> textsInList() {
        return entryTexts.get();
    }
}
