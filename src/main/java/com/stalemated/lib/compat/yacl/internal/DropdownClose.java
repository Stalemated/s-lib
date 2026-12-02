package com.stalemated.lib.compat.yacl.internal;

import java.util.Optional;

enum DropdownClose {
    PICK(true, true),
    CANCEL(false, false),
    LEAVE(false, true);

    private final boolean takesHighlighted;
    private final boolean applies;

    DropdownClose(boolean takesHighlighted, boolean applies) {
        this.takesHighlighted = takesHighlighted;
        this.applies = applies;
    }

    String fieldText(String typed, Optional<String> highlighted) {
        return takesHighlighted ? highlighted.orElse(typed) : typed;
    }

    boolean applies() {
        return applies;
    }
}
