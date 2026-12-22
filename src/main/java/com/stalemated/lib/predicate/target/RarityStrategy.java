package com.stalemated.lib.predicate.target;

import com.stalemated.lib.predicate.target.internal.RarityNames;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

final class RarityStrategy implements TargetMatcher {
    private final Rarity rarity;

    RarityStrategy(String name) {
        this.rarity = RarityNames.find(name).orElseThrow(() -> new IllegalArgumentException(
                "unknown rarity '" + name + "', expected one of " + String.join(", ", RarityNames.all())));
    }

    @Override
    public boolean matches(ItemStack stack) {
        return stack.getRarity() == rarity;
    }
}
