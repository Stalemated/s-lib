package com.stalemated.lib.compat.yacl.internal;

import java.util.Locale;
import java.util.regex.Pattern;

public final class TranslationKeys {

    public static final String NO_PERMISSION = "s_lib.config_screen.no_permission";
    public static final String SERVER_WITHOUT_MOD = "s_lib.config_screen.server_without_mod";
    public static final String PATTERN_NOT_EDITABLE = "s_lib.config_screen.pattern_not_editable";

    private static final Pattern ACRONYM_END = Pattern.compile("([A-Z]+)([A-Z][a-z])");
    private static final Pattern CAMEL_HUMP = Pattern.compile("([a-z0-9])([A-Z])");
    private static final Pattern SEPARATORS = Pattern.compile("[^a-z0-9_.]+");

    private TranslationKeys() {}

    public static String normalize(String path) {
        String words = CAMEL_HUMP.matcher(ACRONYM_END.matcher(path).replaceAll("$1_$2")).replaceAll("$1_$2");
        return SEPARATORS.matcher(words.toLowerCase(Locale.ROOT)).replaceAll("_");
    }
}
