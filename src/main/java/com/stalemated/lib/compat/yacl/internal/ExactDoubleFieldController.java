package com.stalemated.lib.compat.yacl.internal;

import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.gui.controllers.string.number.DoubleFieldController;
import net.minecraft.network.chat.Component;

public final class ExactDoubleFieldController extends DoubleFieldController {

    public ExactDoubleFieldController(Option<Double> option) {
        super(option, -Double.MAX_VALUE, Double.MAX_VALUE, value -> Component.literal(NumberText.plainSpaces(NumberText.exact(NUMBER_FORMAT, value))));
    }

    @Override
    public String getString() {
        return NumberText.exact(NUMBER_FORMAT, option().pendingValue());
    }
}
