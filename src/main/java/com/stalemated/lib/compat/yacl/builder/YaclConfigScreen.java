package com.stalemated.lib.compat.yacl.builder;

import com.mojang.blaze3d.platform.Window;
import com.stalemated.lib.config.Subscription;
import com.stalemated.lib.mixin.internal.client.accessor.AbstractSelectionListAccessor;
import dev.isxander.yacl3.gui.OptionListWidget;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.screens.Screen;
//? if <26.1 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?}

import java.util.concurrent.atomic.AtomicBoolean;

final class YaclConfigScreen extends YACLScreen {
    private final YaclScreenBuilder owner;
    private final YaclScreenBuilder.ScreenBuild build;
    private final Screen parent;
    private YaclScreenView openingView;
    private Subscription viewChanges;
    private Subscription configChanges;
    private final AtomicBoolean configSavedElsewhere = new AtomicBoolean();
    private Tab buttonsShownFor;

    YaclConfigScreen(YaclScreenBuilder owner, YaclScreenBuilder.ScreenBuild build, Screen parent, YaclScreenView openingView) {
        super(build.lib(), parent);
        this.owner = owner;
        this.build = build;
        this.parent = parent;
        this.openingView = openingView;
    }

    static YaclConfigScreen from(YACLScreen screen) {
        if (screen instanceof YaclConfigScreen configScreen) {
            return configScreen;
        }
        throw new IllegalStateException("Adding, opening or removing nested entries needs the screen from YaclScreenBuilder.generateScreen(), got " + screen.getClass().getName());
    }

    @Override
    protected void init() {
        super.init();
        if (openingView != null) {
            if (openingView.tab() > 0) {
                tabNavigationBar.selectTab(openingView.tab(), false);
            }
            openingView.restore(this);
            openingView = null;
        }
        followServerView();
    }

    @Override
    public void tick() {
        if (isShown()) followWindowSize();
        showPendingStateOnCurrentTab();
        super.tick();
        if (viewChanges == null && isShown()) {
            followServerView();
        }
        if (isShown() && configSavedElsewhere.getAndSet(false) && owner.sessionsBehindManagers()) {
            rebuild(owner::catchUpSessions);
        }
    }

    //? if <26.1 {
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        owner.renderOverlays(graphics, mouseX, mouseY, partialTick);
    }
    //?} elif <26.4 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        owner.renderOverlays(graphics, mouseX, mouseY, partialTick);
    }
    *///?} else {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        owner.renderOverlays(graphics, graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    }
    *///?}

    @SuppressWarnings("ConstantConditions")
    private void followWindowSize() {
        Window window = minecraft.getWindow();
        int windowWidth = window.getGuiScaledWidth();
        int windowHeight = window.getGuiScaledHeight();
        if (width == windowWidth && height == windowHeight) return;
        //? if >=1.21.11 {
        /*resize(windowWidth, windowHeight);
        *///?} else {
        resize(minecraft, windowWidth, windowHeight);
        //?}
    }

    private void showPendingStateOnCurrentTab() {
        Tab current = tabManager.getCurrentTab();
        if (current == buttonsShownFor) return;
        buttonsShownFor = current;
        if (current instanceof CategoryTab categoryTab) {
            categoryTab.updateButtons();
        }
    }

    private void followServerView() {
        if (viewChanges == null) {
            viewChanges = owner.onViewChange(this::onServerViewChange);
        }
        if (configChanges == null) {
            configChanges = owner.onConfigChange(() -> configSavedElsewhere.set(true));
        }
        if (owner.sessionsBehindManagers() || owner.overridePermissionsChangedSince(build)) {
            rebuild(owner::catchUpSessions);
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (viewChanges != null) {
            viewChanges.unsubscribe();
            viewChanges = null;
        }
        if (configChanges != null) {
            configChanges.unsubscribe();
            configChanges = null;
        }
    }

    private void onServerViewChange() {
        if (isShown()) {
            rebuild(owner::catchUpSessions);
        }
    }

    @Override
    public boolean pendingChanges() {
        return super.pendingChanges() || owner.sessionsHaveChanges();
    }

    @Override
    public void cancelOrReset() {
        if (pendingChanges()) {
            super.cancelOrReset();
            return;
        }
        YaclScreenView view = YaclScreenView.of(this);
        YaclScreenBuilder.ScreenBuild reset = owner.resetToDefaults(build);
        if (reset != build) show(reset, view);
    }

    @Override
    public void undo() {
        YaclScreenView view = YaclScreenView.of(this);
        super.undo();
        if (owner.sessionsHaveChanges()) {
            show(owner.rebuild(build, owner::discardSessionChanges), view);
            return;
        }
        view.restore(this);
    }

    @Override
    public void finishOrSave() {
        unfocusOptions();
        boolean saving = pendingChanges();
        super.finishOrSave();
        if (saving && isShown()) {
            rebuild(owner::catchUpSessions);
        }
    }

    @Override
    protected void repositionElements() {
        unfocusOptions();
        super.repositionElements();
    }

    private void unfocusOptions() {
        for (Tab tab : tabNavigationBar.getTabs()) {
            if (tab instanceof CategoryTab categoryTab) unfocusOptionsOf(YaclScreenView.optionListOf(categoryTab));
        }
    }

    private static void unfocusOptionsOf(OptionListWidget list) {
        for (Object entry : ((AbstractSelectionListAccessor) list).s_lib$children()) {
            if (entry instanceof OptionListWidget.OptionEntry optionEntry && WidgetsToUnfocus.include(optionEntry.widget)) optionEntry.widget.unfocus();
        }
    }

    @SuppressWarnings("ConstantConditions")
    private boolean isShown() {
        //? if <26.2 {
        return minecraft.screen == this;
        //?} else {
        /*return minecraft.gui.screen() == this;
        *///?}
    }

    void rebuild(Runnable change) {
        YaclScreenView view = YaclScreenView.of(this);
        show(owner.rebuild(build, change), view);
    }

    private void show(YaclScreenBuilder.ScreenBuild rebuilt, YaclScreenView view) {
        switchTo(new YaclConfigScreen(owner, rebuilt, parent, view));
    }

    void open(Screen next) {
        openingView = YaclScreenView.of(this);
        switchTo(next);
    }

    void returnToParent() {
        switchTo(parent);
    }

    @SuppressWarnings("ConstantConditions")
    void switchTo(Screen next) {
        //? if <26.2 {
        minecraft.setScreen(next);
        //?} else {
        /*minecraft.gui.setScreen(next);
        *///?}
    }
}
