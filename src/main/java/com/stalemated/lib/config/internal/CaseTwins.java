package com.stalemated.lib.config.internal;

import java.util.Collection;
import java.util.Optional;

public final class CaseTwins {

    private CaseTwins() {}

    public static Optional<String> of(Collection<String> names, String name) {
        return names.stream().filter(other -> !other.equals(name) && other.equalsIgnoreCase(name)).findFirst();
    }
}
