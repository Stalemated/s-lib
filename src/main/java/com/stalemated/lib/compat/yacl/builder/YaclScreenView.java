package com.stalemated.lib.compat.yacl.builder;

import com.stalemated.lib.mixin.internal.client.accessor.AbstractSelectionListAccessor;
import com.stalemated.lib.mixin.internal.client.yacl.CategoryTabAccessor;
//? if yacl: <3.8.0 {
import com.stalemated.lib.mixin.internal.client.yacl.ElementListWidgetExtInvoker;
//?}
import com.stalemated.lib.mixin.internal.client.yacl.GroupSeparatorEntryAccessor;
import dev.isxander.yacl3.api.ListOption;
import dev.isxander.yacl3.gui.OptionListWidget;
import dev.isxander.yacl3.gui.SearchFieldWidget;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.gui.components.tabs.Tab;
//? if yacl: <3.8.0 {
import net.minecraft.client.gui.navigation.ScreenRectangle;
//?}

import java.util.List;
//? if yacl: >=3.9.0 {
/*import java.util.stream.Stream;
*///?}

//? if yacl: <3.9.0 {
record YaclScreenView(int tab, double scroll, List<String> searchesByTab, List<GroupExpansion> groupsByTab) {
    static final YaclScreenView FIRST_TAB = new YaclScreenView(0, 0, List.of(), List.of());
//?} else {
/*record YaclScreenView(int tab, double scroll, String search, List<GroupExpansion> groupsByTab) {
    static final YaclScreenView FIRST_TAB = new YaclScreenView(0, 0, "", List.of());
*///?}

    static YaclScreenView of(YACLScreen screen) {
        List<Tab> tabs = screen.tabNavigationBar.getTabs();
        Tab current = screen.tabManager.getCurrentTab();
        int tab = Math.max(tabs.indexOf(current), 0);
        double scroll = current instanceof YACLScreen.CategoryTab categoryTab ? scrollOf(optionListOf(categoryTab)) : 0;
        List<GroupExpansion> groupsByTab = tabs.stream().map(YaclScreenView::expansionOf).toList();
        //? if yacl: <3.9.0 {
        return new YaclScreenView(tab, scroll, tabs.stream().map(YaclScreenView::searchOf).toList(), groupsByTab);
        //?} else {
        /*return new YaclScreenView(tab, scroll, searchShownOn(current, tabs), groupsByTab);
        *///?}
    }

    void restore(YACLScreen screen) {
        List<Tab> tabs = screen.tabNavigationBar.getTabs();
        //? if yacl: >=3.9.0 {
        /*if (!search.isEmpty()) screen.updateGlobalSearch(search);
        *///?}
        for (int index = 0; index < Math.min(groupsByTab.size(), tabs.size()); index++) {
            if (tabs.get(index) instanceof YACLScreen.CategoryTab categoryTab) {
                //? if yacl: <3.9.0 {
                restoreSearch(categoryTab, searchesByTab.get(index));
                //?}
                restoreGroups(optionListOf(categoryTab), groupsByTab.get(index));
            }
        }
        if (tab < tabs.size() && tabs.get(tab) instanceof YACLScreen.CategoryTab categoryTab) {
            restoreScroll(screen, optionListOf(categoryTab));
        }
    }

    private static String searchOf(Tab tab) {
        return tab instanceof YACLScreen.CategoryTab categoryTab ? searchFieldOf(categoryTab).getValue() : "";
    }

    //? if yacl: <3.9.0 {
    private static void restoreSearch(YACLScreen.CategoryTab tab, String search) {
        if (search.isEmpty()) return;
        searchFieldOf(tab).setValue(search);
    }
    //?} else {
    /*private static String searchShownOn(Tab current, List<Tab> tabs) {
        return Stream.concat(Stream.of(current), tabs.stream())
                .filter(YACLScreen.CategoryTab.class::isInstance)
                .map(YaclScreenView::searchOf)
                .findFirst()
                .orElse("");
    }
    *///?}

    private void restoreScroll(YACLScreen screen, OptionListWidget list) {
        //? if yacl: <3.8.0 {
        list.updateDimensions(new ScreenRectangle(screen.tabArea.position(), screen.tabArea.width() / 3 * 2, screen.tabArea.height()));
        list.setScrollAmount(scroll);
        ((ElementListWidgetExtInvoker) list).s_lib$resetSmoothScrolling();
        //?} else {
        /*list.setScrollAmount(scroll);
        *///?}
    }

    private static GroupExpansion expansionOf(Tab tab) {
        if (!(tab instanceof YACLScreen.CategoryTab categoryTab)) {
            return GroupExpansion.NONE;
        }
        List<OptionListWidget.GroupSeparatorEntry> separators = separatorsOf(optionListOf(categoryTab));
        return GroupExpansion.of(namesOf(separators), separators.stream().map(YaclScreenView::isExpandedByUser).toList());
    }

    private static boolean isExpandedByUser(OptionListWidget.GroupSeparatorEntry separator) {
        if (isUnavailableList(separator)) {
            return !((GroupSeparatorEntryAccessor) separator).s_lib$group().collapsed();
        }
        return separator.isExpanded();
    }

    private static boolean isUnavailableList(OptionListWidget.GroupSeparatorEntry separator) {
        return ((GroupSeparatorEntryAccessor) separator).s_lib$group() instanceof ListOption<?> list && !list.available();
    }

    private static void restoreGroups(OptionListWidget list, GroupExpansion saved) {
        List<OptionListWidget.GroupSeparatorEntry> separators = separatorsOf(list);
        List<String> names = namesOf(separators);
        for (int index = 0; index < separators.size(); index++) {
            OptionListWidget.GroupSeparatorEntry separator = separators.get(index);
            if (isUnavailableList(separator)) continue;
            saved.expandedAt(names, index).ifPresent(separator::setExpanded);
        }
    }

    private static List<OptionListWidget.GroupSeparatorEntry> separatorsOf(OptionListWidget list) {
        return ((AbstractSelectionListAccessor) list).s_lib$children().stream()
                .filter(OptionListWidget.GroupSeparatorEntry.class::isInstance)
                .map(OptionListWidget.GroupSeparatorEntry.class::cast)
                .toList();
    }

    private static List<String> namesOf(List<OptionListWidget.GroupSeparatorEntry> separators) {
        return separators.stream()
                .map(separator -> ((GroupSeparatorEntryAccessor) separator).s_lib$group().name().getString())
                .toList();
    }

    private static OptionListWidget optionListOf(YACLScreen.CategoryTab tab) {
        //? if yacl: <3.8.0 {
        return ((CategoryTabAccessor) tab).s_lib$optionList().getList();
        //?} else {
        /*return ((CategoryTabAccessor) tab).s_lib$optionList().getType();
        *///?}
    }

    private static SearchFieldWidget searchFieldOf(YACLScreen.CategoryTab tab) {
        return ((CategoryTabAccessor) tab).s_lib$searchField();
    }

    private static double scrollOf(OptionListWidget list) {
        //? if <1.21.4 {
        return list.getScrollAmount();
        //?} else {
        /*return list.scrollAmount();
        *///?}
    }
}
