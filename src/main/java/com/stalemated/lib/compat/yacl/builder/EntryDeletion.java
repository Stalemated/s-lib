package com.stalemated.lib.compat.yacl.builder;

import com.stalemated.lib.config.internal.InvalidConfigValueException;
import com.stalemated.lib.config.internal.ListElementLink;
import com.stalemated.lib.config.internal.ListElementLostException;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;

import java.io.UncheckedIOException;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import static com.stalemated.lib.SLib.LOGGER;

record EntryDeletion(ListElementLink<?, ?> entry, Supplier<Component> entryName) implements BiConsumer<YACLScreen, ButtonOption> {
    private static final String QUESTION = "s_lib.config_screen.delete_entry.question";
    private static final String WARNING = "s_lib.config_screen.delete_entry.warning";

    @Override
    public void accept(YACLScreen screen, ButtonOption button) {
        YaclConfigScreen entryScreen = YaclConfigScreen.from(screen);
        entryScreen.open(new ConfirmScreen(
                confirmed -> answer(confirmed, entryScreen),
                Component.translatable(QUESTION, entryName.get()),
                Component.translatable(WARNING)));
    }

    private void answer(boolean confirmed, YaclConfigScreen entryScreen) {
        if (!confirmed) {
            entryScreen.switchTo(entryScreen);
            return;
        }
        delete();
        entryScreen.returnToParent();
    }

    void delete() {
        String name = entryName.get().getString();
        try {
            if (entry.remove()) return;
            LOGGER.warn("Did not delete the entry '{}' of '{}': the list changed and its place no longer holds that entry", name, entry.owner().getName());
        } catch (UncheckedIOException | InvalidConfigValueException | ListElementLostException e) {
            LOGGER.error("Did not delete the entry '{}' of '{}' because the change could not be saved: {}", name, entry.owner().getName(), e.getMessage());
        }
    }
}
