package com.stalemated.lib.mixin.internal.client.yacl;

import com.stalemated.lib.mixin.RequiresMod;
import dev.isxander.yacl3.gui.controllers.string.StringControllerElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@RequiresMod("yet_another_config_lib_v3")
@Mixin(StringControllerElement.class)
public interface StringControllerElementAccessor {

    @Accessor("inputFieldFocused")
    boolean s_lib$inputFieldFocused();
}
