package com.stalemated.lib.config.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Uses the S-Lib item dropdown, with search, for a {@code String} or {@code ResourceLocation}
 * field, or a collection of them, in YACL screens.
 * <p>
 * In a {@code String} field the suggestions are only hints: any text is accepted. Pressing
 * Enter or left-clicking a suggestion picks it; pressing Escape closes the list and keeps the
 * typed text without applying it. Typed text is applied on focus loss, when clicking Save, or
 * when YACL closes the list on an outside click, window resize, or scrolling out of view. Only
 * left-click opens the list and picks suggestions; right and middle clicks on the field or
 * list do nothing.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ItemDropdown {
    /**
     * Whether the suggestions include item tags ({@code #namespace:tag}), the wildcards {@code *}
     * and {@code namespace:*}, and rarities ({@code rarity:<name>}). With {@code false}, only
     * items are suggested.
     * <p>
     * Ignored for {@code ResourceLocation} fields, because an id cannot contain {@code '#'} or
     * {@code '*'}.
     *
     * @return {@code true} to suggest tags, wildcards and rarities along with item ids
     */
    boolean allowTags() default true;
}
