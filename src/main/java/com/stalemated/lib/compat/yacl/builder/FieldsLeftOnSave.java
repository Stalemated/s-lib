package com.stalemated.lib.compat.yacl.builder;

import com.stalemated.lib.mixin.internal.client.yacl.StringControllerElementAccessor;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;

import java.util.Optional;

final class FieldsLeftOnSave {

    private FieldsLeftOnSave() {}

    static boolean include(GuiEventListener widget) {
        return textFieldOf(widget).map(StringControllerElementAccessor::s_lib$inputFieldFocused).orElse(true);
    }

    private static Optional<StringControllerElementAccessor> textFieldOf(GuiEventListener widget) {
        if (widget instanceof StringControllerElementAccessor textField) return Optional.of(textField);
        if (!(widget instanceof ContainerEventHandler container)) return Optional.empty();
        return container.children().stream().map(FieldsLeftOnSave::textFieldOf).flatMap(Optional::stream).findFirst();
    }
}
