package com.stalemated.lib.compat.yacl.builder;

import dev.isxander.yacl3.api.Option;

final class FieldsLeftOnSave {

    private FieldsLeftOnSave() {}

    static boolean include(Option<?> option) {
        return !(option.pendingValue() instanceof Number);
    }
}
