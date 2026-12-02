package com.stalemated.lib.compat.yacl.internal;

import com.stalemated.lib.config.OptionInfo;
import com.stalemated.lib.config.internal.ConfigSession;

import java.util.ArrayList;
import java.util.List;

public final class EntryContainers {

    private final List<Runnable> resets = new ArrayList<>();

    void add(ConfigSession<?> session, OptionInfo container) {
        resets.add(() -> session.set(container, container.defaultCopy()));
    }

    public boolean isEmpty() {
        return resets.isEmpty();
    }

    public void resetAll() {
        resets.forEach(Runnable::run);
    }
}
