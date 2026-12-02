package com.stalemated.lib.predicate.target;

import com.stalemated.lib.util.ResourceIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class TagStrategy implements TargetMatcher {
    private final TagKey<Item> tagKey;
    TagStrategy(String tagId) {
        if (tagId.isBlank()) {
            throw new IllegalArgumentException("tag id cannot be empty after '#', got '#" + tagId + "'");
        }
        ResourceLocation id = ResourceIds.parse(tagId);
        if (id.getPath().isEmpty()) {
            throw new IllegalArgumentException("tag id needs a path after ':', got '#" + tagId + "'");
        }
        this.tagKey = TagKey.create(Registries.ITEM, id);
    }

    @Override
    public boolean matches(ItemStack stack) { return stack.is(tagKey); }
}
