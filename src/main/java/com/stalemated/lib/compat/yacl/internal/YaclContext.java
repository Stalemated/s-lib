package com.stalemated.lib.compat.yacl.internal;

import com.stalemated.lib.compat.yacl.registry.OptionAvailabilityRule;
import com.stalemated.lib.compat.yacl.registry.YaclControllerRegistry;
import com.stalemated.lib.compat.yacl.registry.YaclNamingStrategy;
import com.stalemated.lib.config.annotation.SharedDescription;
import com.stalemated.lib.config.OptionInfo;
import com.stalemated.lib.config.internal.CategoryNode;
import com.stalemated.lib.config.internal.ConfigNode;
import com.stalemated.lib.config.internal.ConfigSession;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Immutable context object grouping the shared state required across YACL screen, category, and option builders.
 * Eliminates parameter clumps across factories and builders.
 *
 * @param <T> The config model type.
 * @param session The active configuration session holding the draft buffer.
 * @param synchronizer The screen-scoped registry that keeps widgets of the same option in sync.
 * @param entryContainers Entry container options (nested lists and maps) restored to defaults by the screen Reset button.
 * @param translationPrefix The prefix of every translation key on the screen.
 * @param namingStrategy The strategy for resolving localized text and keys.
 * @param controllerRegistry The registry for controller builders and type lenses.
 * @param availabilityRule The strategy for evaluating option interactability.
 */
public record YaclContext<T>(
        ConfigSession<T> session,
        YaclBindingSynchronizer synchronizer,
        EntryContainers entryContainers,
        String translationPrefix,
        YaclNamingStrategy namingStrategy,
        YaclControllerRegistry controllerRegistry,
        OptionAvailabilityRule availabilityRule
) {
    public YaclContext {
        Objects.requireNonNull(session, "session cannot be null");
        Objects.requireNonNull(synchronizer, "synchronizer cannot be null");
        Objects.requireNonNull(entryContainers, "entryContainers cannot be null");
        Objects.requireNonNull(translationPrefix, "translationPrefix cannot be null");
        Objects.requireNonNull(namingStrategy, "namingStrategy cannot be null");
        Objects.requireNonNull(controllerRegistry, "controllerRegistry cannot be null");
        Objects.requireNonNull(availabilityRule, "availabilityRule cannot be null");
        requireDistinctOptionNames(session, translationPrefix, namingStrategy);
    }

    private static void requireDistinctOptionNames(ConfigSession<?> session, String translationPrefix, YaclNamingStrategy namingStrategy) {
        Map<Component, String> optionByName = new HashMap<>();
        for (OptionInfo option : session.getOptionTree().all()) {
            Component name = namingStrategy.optionName(translationPrefix, option.getKey());
            String sharedWith = optionByName.putIfAbsent(name, option.getKey());
            if (sharedWith != null) {
                throw new IllegalStateException("Options '" + sharedWith + "' and '" + option.getKey() + "' share the name '" + name.getString() + "'");
            }
        }
    }

    public YaclContext(
            ConfigSession<T> session,
            String translationPrefix,
            YaclNamingStrategy namingStrategy,
            YaclControllerRegistry controllerRegistry,
            OptionAvailabilityRule availabilityRule
    ) {
        this(session, new YaclBindingSynchronizer(session), new EntryContainers(), translationPrefix, namingStrategy, controllerRegistry, availabilityRule);
    }

    public void addEntryContainer(OptionInfo container) {
        if (availabilityRule.unavailableReason(container, session.getManager()).isEmpty()) entryContainers.add(session, container);
    }

    /**
     * Resolves the presentation metadata for a given configuration option.
     *
     * @param info The option metadata.
     * @return The resolved {@link YaclOptionMetadata}.
     */
    public YaclOptionMetadata resolveMetadata(OptionInfo info) {
        return metadata(namingStrategy.optionName(translationPrefix, info.getKey()), optionDescription(info.getKey(), info.field()), info, info.getKey());
    }

    public YaclOptionMetadata metadata(Component name, Component description, OptionInfo storedOption, String optionKey) {
        Function<Enum<?>, Component> enumFormatter = value -> namingStrategy.enumValueName(translationPrefix, optionKey, value);
        return availabilityRule.unavailableReason(storedOption, session.getManager())
                .map(reason -> YaclOptionMetadata.locked(name, description, reason, enumFormatter))
                .orElseGet(() -> YaclOptionMetadata.editable(name, description, enumFormatter));
    }

    public Component optionDescription(String optionKey, Field field) {
        SharedDescription shared = field.getAnnotation(SharedDescription.class);
        return shared != null
                ? namingStrategy.sharedDescription(translationPrefix, shared.value())
                : namingStrategy.optionDescription(translationPrefix, optionKey);
    }

    public Object newEntry(String neededBy, OptionInfo container, Class<?> entryType) {
        Object entry = controllerRegistry.resolveInitialValue(entryType);
        if (entry == null) {
            throw new UnsupportedOperationException(neededBy + " needs a no-args constructor or an initial supplier for "
                    + entryType.getName() + " on config option: " + container.getKey());
        }
        return entry;
    }

    public OptionAssembler assembler() {
        return new OptionAssembler(session, synchronizer, controllerRegistry);
    }

    public static String nestPath(String prefix) {
        return prefix.endsWith(".") ? prefix.substring(0, prefix.length() - 1) : prefix;
    }

    public Optional<CategoryNode> nestedCategory(String path) {
        if (path.isEmpty()) return Optional.empty();
        ConfigNode current = session.getOptionTree().getSchemaRoot();
        for (String part : path.split("\\.")) {
            if (!(current instanceof CategoryNode category)) return Optional.empty();
            current = category.getChild(part);
        }
        return current instanceof CategoryNode category ? Optional.of(category) : Optional.empty();
    }
}
