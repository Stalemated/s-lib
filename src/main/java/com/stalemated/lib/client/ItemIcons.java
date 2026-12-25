package com.stalemated.lib.client;

//? if <1.21.4 {
import net.minecraft.client.Minecraft;
//?}
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/**
 * Checks for drawing item icons. Client only.
 */
public final class ItemIcons {

    private ItemIcons() {}

    /**
     * Returns whether {@code stack} can be drawn now. Before Minecraft 1.21.4 it is {@code false}
     * for items drawn by AzureLib or GeckoLib while no world is loaded, because drawing them
     * crashes the game.
     *
     * @param stack the item stack to draw
     * @return {@code true} if {@code stack} can be drawn safely now
     * @throws NullPointerException if {@code stack} is {@code null}
     */
    public static boolean canDraw(ItemStack stack) {
        Objects.requireNonNull(stack, "stack cannot be null");
        //? if <1.21.4 {
        if (!GeoItems.isGeo(stack.getItem().getClass())) return true;
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null || !minecraft.getItemRenderer().getModel(stack, null, null, 0).isCustomRenderer();
        //?} else {
        /*return true;
        *///?}
    }
}
