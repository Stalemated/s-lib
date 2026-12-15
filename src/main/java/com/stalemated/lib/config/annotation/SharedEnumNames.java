package com.stalemated.lib.config.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Lets all config options of an {@code enum} type share one set of YACL constant names under
 * {@code <value>.<constant in snake_case>}.
 * <p>
 * When the active language defines the per-option key
 * {@code <prefix>.option.<optionKey>.value.<constant>}, that key still wins. If neither key
 * exists, {@code value.toString()} is shown as fallback. Neither key is required by
 * {@code SLibTesting.assertScreenBuilds}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface SharedEnumNames {
    /**
     * Shared translation key prefix, without a trailing dot. It is normalized to snake_case
     * together with the enum constant name.
     *
     * @return the shared enum name prefix
     */
    String value();
}
