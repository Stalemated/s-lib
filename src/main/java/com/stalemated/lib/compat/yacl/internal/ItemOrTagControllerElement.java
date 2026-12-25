package com.stalemated.lib.compat.yacl.internal;

import com.mojang.blaze3d.platform.InputConstants;
import dev.isxander.yacl3.api.utils.Dimension;
import dev.isxander.yacl3.gui.YACLScreen;
import dev.isxander.yacl3.gui.controllers.dropdown.AbstractDropdownControllerElement;
import net.minecraft.ChatFormatting;
//? if yacl: <3.9.0 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.jspecify.annotations.NonNull;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.stalemated.lib.client.ItemIcons;
import com.stalemated.lib.predicate.target.TargetKind;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;

class ItemOrTagControllerElement extends AbstractDropdownControllerElement<String, String> {
    private static final Map<TargetKind, ChatFormatting> COLORS_BY_KIND = new EnumMap<>(Map.of(
            TargetKind.ALL, ChatFormatting.AQUA,
            TargetKind.NEGATED, ChatFormatting.RED,
            TargetKind.REGEX, ChatFormatting.GREEN,
            TargetKind.RARITY, ChatFormatting.LIGHT_PURPLE,
            TargetKind.NAMESPACE, ChatFormatting.YELLOW,
            TargetKind.TAG, ChatFormatting.GOLD
    ));
    private static final Map<Integer, DropdownClose> CLOSES_BY_KEY = Map.of(
            InputConstants.KEY_RETURN, DropdownClose.PICK,
            InputConstants.KEY_NUMPADENTER, DropdownClose.PICK,
            InputConstants.KEY_ESCAPE, DropdownClose.CANCEL
    );

    private final ItemOrTagController itemOrTagController;
    private final Map<String, ItemStack> iconsByTarget = new HashMap<>();
    private ItemStack currentItemIcon = ItemStack.EMPTY;
    private int valueTextX;
    private boolean measuringValueArea;
    private int valueAreaLength;
    private int valueAreaUnwrapLength;
    private boolean removingOwnDropdown;

    public ItemOrTagControllerElement(ItemOrTagController control, YACLScreen screen, Dimension<Integer> dim) {
        super(control, screen, dim);
        this.itemOrTagController = control;
    }

    private static boolean isSpecialTarget(String value) {
        return TargetKind.of(value) != TargetKind.ITEM;
    }

    private static ItemStack iconFor(String target) {
        if (isSpecialTarget(target)) return ItemStack.EMPTY;
        ItemStack icon = ItemRegistryHelper.getIcon(ItemRegistryHelper.getItem(target));
        return ItemIcons.canDraw(icon) ? icon : ItemStack.EMPTY;
    }

    private ItemStack cachedIconFor(String target) {
        return iconsByTarget.computeIfAbsent(target, ItemOrTagControllerElement::iconFor);
    }

    private Component formatTargetText(String value) {
        ChatFormatting color = COLORS_BY_KIND.get(TargetKind.of(value));
        return color != null ? Component.literal(value).withStyle(color) : Component.literal(value);
    }

    //? if yacl: <3.9.0 {
    @Override
    protected void drawValueText(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.inValueArea(() -> {
            this.valueTextX = this.getDimension().xLimit() - this.textRenderer.width(this.getValueText()) + this.renderOffset - this.getXPadding();
            super.drawValueText(graphics, mouseX, mouseY, delta);
        });

        if (!this.currentItemIcon.isEmpty()) {
            graphics.renderFakeItem(this.currentItemIcon, this.getDimension().xLimit() - this.getXPadding() - this.getDecorationPadding() + 2, this.getDimension().y() + 2);
        }
    }
    //?} elif <26.4 {
    /*@Override
    protected void extractValueText(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.inValueArea(() -> {
            this.valueTextX = this.getDimension().xLimit() - this.textRenderer.width(this.getValueText()) + this.renderOffset - this.getXPadding();
            super.extractValueText(graphics, mouseX, mouseY, delta);
        });

        if (!this.currentItemIcon.isEmpty()) {
            graphics.fakeItem(this.currentItemIcon, this.getDimension().xLimit() - this.getXPadding() - this.getDecorationPadding() + 2, this.getDimension().y() + 2);
        }
    }
    *///?} else {
    /*@Override
    protected void extractValueText(GuiGraphicsExtractor graphics) {
        this.inValueArea(() -> {
            this.valueTextX = this.getDimension().xLimit() - this.textRenderer.width(this.getValueText()) + this.renderOffset - this.getXPadding();
            super.extractValueText(graphics);
        });

        if (!this.currentItemIcon.isEmpty()) {
            graphics.fakeItem(this.currentItemIcon, this.getDimension().xLimit() - this.getXPadding() - this.getDecorationPadding() + 2, this.getDimension().y() + 2);
        }
    }
    *///?}

    //? if yacl: <3.8.0 {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return click(mouseX, mouseY, button, () -> super.mouseClicked(mouseX, mouseY, button));
    }
    //?} elif yacl: <3.9.0 {
    /*@Override
    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        return click(mouseX, mouseY, button, () -> super.onMouseClicked(mouseX, mouseY, button));
    }
    *///?} else {
    /*@Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
        return click(event.x(), event.y(), event.button(), () -> super.mouseClicked(event, doubleClick));
    }
    *///?}

    private boolean click(double mouseX, double mouseY, int button, BooleanSupplier yaclClick) {
        if (!this.itemOrTagController.option().available()) return false;
        return switch (FieldClick.of(this.isMouseOver(mouseX, mouseY), button)) {
            case USE -> {
                this.clickInValueArea(mouseX, mouseY, yaclClick::getAsBoolean);
                yield true;
            }
            case IGNORE -> false;
            case LEAVE -> yaclClick.getAsBoolean();
        };
    }

    private void clickInValueArea(double mouseX, double mouseY, Runnable click) {
        boolean movesCaret = this.isDropdownVisible();
        this.inValueArea(() -> {
            click.run();
            if (movesCaret && this.inputFieldBounds.isPointInside((int) mouseX, (int) mouseY)) {
                this.caretPos = TextCaret.indexAt(this.inputField, this.textRenderer::width, (int) mouseX - this.valueTextX);
                this.selectionLength = 0;
            }
        });
    }

    private void inValueArea(Runnable action) {
        if (this.measuringValueArea) {
            action.run();
            return;
        }
        Dimension<Integer> fullDimension = this.getDimension();
        this.valueAreaLength = this.getUnshiftedLength() - this.getDecorationPadding();
        this.valueAreaUnwrapLength = this.getMaxUnwrapLength() - this.getDecorationPadding();
        this.measuringValueArea = true;
        this.setDimension(fullDimension.withWidth(fullDimension.width() - this.getDecorationPadding()));
        try {
            action.run();
        } finally {
            this.measuringValueArea = false;
            this.setDimension(fullDimension);
        }
    }

    @Override
    public int getUnshiftedLength() {
        if (this.measuringValueArea) return this.valueAreaLength;
        return super.getUnshiftedLength();
    }

    @Override
    public int getMaxUnwrapLength() {
        if (this.measuringValueArea) return this.valueAreaUnwrapLength;
        return super.getMaxUnwrapLength();
    }

    @Override
    protected int getHoveredControlWidth() {
        return Math.min(this.textRenderer.width(this.getValueText()) + this.getDecorationPadding(), super.getUnshiftedLength());
    }

    @Override
    protected void checkRenderOffset() {
        this.inValueArea(super::checkRenderOffset);
    }

    @Override
    public void unfocus() {
        close(DropdownClose.LEAVE);
    }

    @Override
    public void removeDropdownWidget() {
        if (this.removingOwnDropdown || !this.isDropdownVisible()) {
            super.removeDropdownWidget();
            return;
        }
        close(DropdownClose.LEAVE);
    }

    private void close(DropdownClose reason) {
        String text = reason.fieldText(this.inputField, highlightedSuggestion());
        if (!text.equals(this.inputField)) {
            this.inputField = text;
            this.caretPos = text.length();
        }
        if (this.isDropdownVisible()) removeOwnDropdown();
        if (reason.applies()) super.unfocus();
    }

    private void removeOwnDropdown() {
        this.removingOwnDropdown = true;
        try {
            super.removeDropdownWidget();
        } finally {
            this.removingOwnDropdown = false;
        }
    }

    private Optional<String> highlightedSuggestion() {
        if (!this.isDropdownVisible() || this.dropdownWidget() == null || this.matchingValues == null) return Optional.empty();
        int index = this.dropdownWidget().selectedIndex();
        if (index < 0 || index >= this.matchingValues.size()) return Optional.empty();
        return Optional.of(this.matchingValues.get(index));
    }

    //? if >=26.3 {
    /*private final PopupTextFocus popupTextFocus = new PopupTextFocus();

    @Override
    public void setFocused(boolean focused) {
        if (popupTextFocus.opening()) return;
        super.setFocused(focused);
    }
    *///?}

    //? if yacl: <3.8.0 {
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return key(keyCode, () -> super.keyPressed(keyCode, scanCode, modifiers));
    }
    //?} elif yacl: <3.9.0 {
    /*@Override
    public boolean onKeyPressed(int keyCode, int scanCode, int modifiers) {
        return key(keyCode, () -> super.onKeyPressed(keyCode, scanCode, modifiers));
    }
    *///?} else {
    /*@Override
    public boolean keyPressed(@NonNull KeyEvent event) {
        return key(event.key(), () -> super.keyPressed(event));
    }
    *///?}

    private boolean key(int keyCode, BooleanSupplier yaclKey) {
        if (!this.itemOrTagController.option().available()) return false;
        DropdownClose reason = CLOSES_BY_KEY.get(keyCode);
        if (reason == null || !this.isDropdownVisible()) return yaclKey.getAsBoolean();
        close(reason);
        return true;
    }

    @Override
    public List<String> computeMatchingValues() {
        if (this.iconsByTarget.size() > ItemTargetIndex.MAX_MATCHES) {
            this.iconsByTarget.clear();
        }
        this.currentItemIcon = cachedIconFor(this.inputField);
        if (!this.inputFieldFocused) return List.of();
        return this.itemOrTagController.targets().matching(this.inputField);
    }

    @Override
    public void createDropdownWidget() {
        this.matchingValues = computeMatchingValues();
        //? if >=26.3 {
        /*popupTextFocus.open(this, screen, this::showDropdown);
        *///?} else {
        showDropdown();
        //?}
    }

    private void showDropdown() {
        this.dropdownVisible = true;
        this.dropdownWidget = new TextFieldDropdownWidget<>(this.itemOrTagController, this.screen, this.getDimension(), this, () -> close(DropdownClose.PICK));
        this.screen.addPopupControllerWidget(this.dropdownWidget);
    }

    //? if yacl: <3.9.0 {
    @Override
    protected void renderDropdownEntry(GuiGraphics graphics, Dimension<Integer> entryDimension, String value) {
        int leftEdge = entryDimension.x() + this.getDecorationPadding();
        
        Component text = formatTargetText(value);

        int maxTextWidth = entryDimension.width() - this.getDecorationPadding() - 24;
        
        if (this.textRenderer.width(text) > maxTextWidth) {
            String shortenedString = this.textRenderer.plainSubstrByWidth(text.getString(), maxTextWidth - this.textRenderer.width("...")) + "...";
            text = formatTargetText(shortenedString);
        }

        graphics.drawString(this.textRenderer, text, leftEdge + 4, this.getTextY(entryDimension), -1, true);

        ItemStack stack = cachedIconFor(value);
        if (!stack.isEmpty()) {
            graphics.renderFakeItem(stack, entryDimension.xLimit() - 20, entryDimension.y() + 1);
        }
    }
    //?} else {
    /*@Override
    protected void extractDropdownEntry(GuiGraphicsExtractor graphics, Dimension<Integer> entryDimension, String value) {
        int leftEdge = entryDimension.x() + this.getDecorationPadding();
        
        Component text = formatTargetText(value);

        int maxTextWidth = entryDimension.width() - this.getDecorationPadding() - 24;
        
        if (this.textRenderer.width(text) > maxTextWidth) {
            String shortenedString = this.textRenderer.plainSubstrByWidth(text.getString(), maxTextWidth - this.textRenderer.width("...")) + "...";
            text = formatTargetText(shortenedString);
        }

        graphics.text(this.textRenderer, text, leftEdge + 4, this.getTextY(entryDimension), -1, true);

        ItemStack stack = cachedIconFor(value);
        if (!stack.isEmpty()) {
            graphics.fakeItem(stack, entryDimension.xLimit() - 20, entryDimension.y() + 1);
        }
    }
    *///?}

    @Override
    public String getString(String value) {
        return value;
    }

    @Override
    protected Component getValueText() {
        if (!this.inputField.isEmpty() && !this.inputFieldFocused) {
            if (isSpecialTarget(this.inputField)) {
                return formatTargetText(this.inputField);
            }
            
            Item item = ItemRegistryHelper.getItem(this.inputField);
            if (item != Items.AIR) {
                return ItemRegistryHelper.getItemName(item);
            }
            
            return Component.literal(this.inputField);
        }
        return super.getValueText();
    }

    @Override
    protected int getDecorationPadding() { return 18; }
}
