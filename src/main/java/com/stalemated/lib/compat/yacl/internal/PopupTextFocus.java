package com.stalemated.lib.compat.yacl.internal;

//? if >=26.3 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;

final class PopupTextFocus {
    private final PopupFocus popupFocus = new PopupFocus();

    boolean opening() {
        return popupFocus.opening();
    }

    void open(GuiEventListener field, ContainerEventHandler screen, Runnable openPopup) {
        popupFocus.open(field, screen, openPopup);
        Minecraft.getInstance().onTextInputFocusChange(field, true);
    }
}
*///?}
