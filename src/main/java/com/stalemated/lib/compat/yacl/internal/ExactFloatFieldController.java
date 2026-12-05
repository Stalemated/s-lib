package com.stalemated.lib.compat.yacl.internal;

import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.gui.controllers.string.number.FloatFieldController;
import net.minecraft.network.chat.Component;

public final class ExactFloatFieldController extends FloatFieldController {

    public ExactFloatFieldController(Option<Float> option) {
        super(option, -Float.MAX_VALUE, Float.MAX_VALUE, value -> Component.literal(NumberText.plainSpaces(NumberText.exact(NUMBER_FORMAT, value))));
    }

    @Override
    public String getString() {
        return NumberText.exact(NUMBER_FORMAT, option().pendingValue());
    }
}
