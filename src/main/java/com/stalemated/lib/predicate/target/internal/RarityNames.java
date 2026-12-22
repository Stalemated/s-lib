package com.stalemated.lib.predicate.target.internal;

import net.minecraft.world.item.Rarity;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class RarityNames {

    private RarityNames() {}

    public static List<String> all() {
        return Arrays.stream(Rarity.values()).map(RarityNames::nameOf).toList();
    }

    public static Optional<Rarity> find(String name) {
        String wanted = name.toLowerCase(Locale.ROOT);
        return Arrays.stream(Rarity.values()).filter(rarity -> nameOf(rarity).equals(wanted)).findFirst();
    }

    private static String nameOf(Rarity rarity) {
        return rarity.name().toLowerCase(Locale.ROOT);
    }
}
