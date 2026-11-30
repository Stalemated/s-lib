package com.stalemated.lib.compat.yacl.internal;

import com.stalemated.lib.compat.yacl.registry.ControllerFactory;
import net.minecraft.network.chat.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public record TypeLens<M, G>(
        Function<M, G> toGui,
        Function<G, M> fromGui,
        G fallback,
        ControllerFactory<G> controller,
        Function<M, Optional<Component>> lockReason
) {

    public TypeLens {
        Objects.requireNonNull(toGui, "toGui cannot be null");
        Objects.requireNonNull(fromGui, "fromGui cannot be null");
        Objects.requireNonNull(controller, "controller cannot be null");
        Objects.requireNonNull(lockReason, "lockReason cannot be null");
    }

    public TypeLens(Function<M, G> toGui, Function<G, M> fromGui, G fallback, ControllerFactory<G> controller) {
        this(toGui, fromGui, fallback, controller, model -> Optional.empty());
    }

    public static <V> TypeLens<V, V> identity(V fallback, ControllerFactory<V> controller) {
        return new TypeLens<>(Function.identity(), Function.identity(), fallback, controller);
    }

    public G guiOf(M model, G whenAbsent) {
        G gui = model != null ? toGui.apply(model) : null;
        return gui != null ? gui : whenAbsent;
    }

    public Optional<Component> lockReasonOf(M model) {
        return model != null ? lockReason.apply(model) : Optional.empty();
    }
}
