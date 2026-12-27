package com.stalemated.lib.compat.yacl.builder;

import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.gui.screens.Screen;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

record EntryScreenOpener(Function<Screen, Optional<YaclScreenBuilder>> entryScreen) implements BiConsumer<YACLScreen, ButtonOption> {

    @Override
    public void accept(YACLScreen screen, ButtonOption button) {
        YaclConfigScreen listScreen = YaclConfigScreen.from(screen);
        screenFor(listScreen).ifPresent(entry -> listScreen.open(entry.generateScreen()));
    }

    Optional<YaclScreenBuilder> screenFor(Screen parent) {
        return entryScreen.apply(parent);
    }
}
