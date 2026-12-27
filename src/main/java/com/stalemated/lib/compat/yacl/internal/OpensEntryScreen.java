package com.stalemated.lib.compat.yacl.internal;

import com.stalemated.lib.compat.yacl.builder.YaclScreenBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;

public interface OpensEntryScreen {

    Optional<YaclScreenBuilder> screenFor(Screen parent);

    List<Component> textsInList();
}
