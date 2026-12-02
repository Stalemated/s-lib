package com.stalemated.lib.compat.yacl.internal;

import com.mojang.blaze3d.platform.InputConstants;

enum FieldClick {
    USE,
    IGNORE,
    LEAVE;

    static FieldClick of(boolean onField, int button) {
        if (!onField) return LEAVE;
        return button == InputConstants.MOUSE_BUTTON_LEFT ? USE : IGNORE;
    }
}
