package com.stalemated.lib.compat.yacl.internal;

import dev.isxander.yacl3.api.utils.Dimension;
import dev.isxander.yacl3.gui.YACLScreen;
import dev.isxander.yacl3.gui.controllers.dropdown.AbstractDropdownController;
import dev.isxander.yacl3.gui.controllers.dropdown.AbstractDropdownControllerElement;
import dev.isxander.yacl3.gui.controllers.dropdown.DropdownWidget;
//? if yacl: >=3.9.0 {
/*import net.minecraft.client.input.MouseButtonEvent;
import org.jspecify.annotations.NonNull;
*///?}

import java.util.function.BooleanSupplier;

final class TextFieldDropdownWidget<T> extends DropdownWidget<T> {
    private final AbstractDropdownControllerElement<T, ?> field;
    private final Runnable pick;

    TextFieldDropdownWidget(AbstractDropdownController<T> control, YACLScreen screen, Dimension<Integer> dim, AbstractDropdownControllerElement<T, ?> field, Runnable pick) {
        super(control, screen, dim, field);
        this.field = field;
        this.pick = pick;
    }

    void highlight(int index) {
        if (index < 0 || index >= dropdownLength()) return;
        this.selectedIndex = index;
        this.firstVisibleIndex = Math.max(0, Math.min(index - MAX_SHOWN_NUMBER_OF_ITEMS / 2, dropdownLength() - MAX_SHOWN_NUMBER_OF_ITEMS));
    }

    private boolean isOverList(double mouseX, double mouseY) {
        return this.dropdownDim.isPointInside((int) mouseX, (int) mouseY);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return isOverList(mouseX, mouseY) || this.field.isMouseOver(mouseX, mouseY);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (isOverList(mouseX, mouseY)) {
            super.mouseMoved(mouseX, mouseY);
        }
    }

    private boolean click(double mouseX, double mouseY, int button, BooleanSupplier fieldClick) {
        boolean overList = isOverList(mouseX, mouseY);
        if (!overList && this.field.isMouseOver(mouseX, mouseY)) return fieldClick.getAsBoolean();
        return switch (FieldClick.of(overList, button)) {
            case USE -> {
                this.pick.run();
                yield true;
            }
            case IGNORE -> true;
            case LEAVE -> {
                this.field.unfocus();
                yield false;
            }
        };
    }

    //? if yacl: <3.8.0 {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return click(mouseX, mouseY, button, () -> this.field.mouseClicked(mouseX, mouseY, button));
    }
    //?} elif yacl: <3.9.0 {
    /*@Override
    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        return click(mouseX, mouseY, button, () -> this.field.onMouseClicked(mouseX, mouseY, button));
    }
    *///?} else {
    /*@Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
        return click(event.x(), event.y(), event.button(), () -> this.field.mouseClicked(event, doubleClick));
    }
    *///?}
}
