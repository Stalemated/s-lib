package com.stalemated.lib.config;

import java.util.ArrayDeque;
import java.util.Deque;

final class UndoableWrites {

    private final Deque<Runnable> undos = new ArrayDeque<>();

    void set(OptionInfo option, Object target, Object value) {
        Object previous = option.getValue(target);
        option.setValue(target, value);
        undos.push(() -> option.setValue(target, previous));
    }

    void runOrUndo(Runnable change) {
        try {
            change.run();
        } catch (RuntimeException e) {
            undos.forEach(Runnable::run);
            throw e;
        }
    }
}
