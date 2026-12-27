package com.stalemated.lib.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.stalemated.lib.config.internal.NestNulls;
import com.stalemated.lib.config.internal.OptionChange;
import com.stalemated.lib.config.network.SyncMode;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.stalemated.lib.SLib.LOGGER;

/**
 * Encapsulates network serialization and deserialization of config data.
 * <p>
 * Guarantees that:
 * <ul>
 *   <li>Only options matching the target {@link SyncMode} are transmitted and applied.</li>
 *   <li>Local-only options ({@link SyncMode#NONE}) and transient fields are never leaked.</li>
 *   <li>Incoming values are strictly clamped against numeric boundary constraints before being applied.</li>
 *   <li>Client-bound payloads carry up to 256 KB; server-bound payloads must stay under the vanilla 32 KB limit.</li>
 * </ul>
 */
final class ConfigNetworkPayload {

    public static final int MAX_PAYLOAD_BYTES = 262144;

    private static final int VANILLA_SERVER_BOUND_LIMIT_BYTES = 32767;
    private static final int CHANNEL_WRAPPER_BYTES = 512;
    public static final int MAX_SERVER_BOUND_BYTES = VANILLA_SERVER_BOUND_LIMIT_BYTES - CHANNEL_WRAPPER_BYTES;

    private static final String CAN_CHANGE_OVERRIDES = "canChangeOverrides";
    private static final String OPTIONS = "options";

    private ConfigNetworkPayload() {}

    public record ServerConfigMessage(JsonObject options, boolean canChangeOverrides) {}

    public static String serverConfig(String options, boolean canChangeOverrides) {
        return "{\"" + CAN_CHANGE_OVERRIDES + "\":" + canChangeOverrides + ",\"" + OPTIONS + "\":" + options + "}";
    }

    public static Optional<ServerConfigMessage> readServerConfig(FriendlyByteBuf buf) {
        return readObject(buf, MAX_PAYLOAD_BYTES).flatMap(ConfigNetworkPayload::serverConfigOf);
    }

    private static Optional<ServerConfigMessage> serverConfigOf(JsonObject message) {
        if (!(message.get(OPTIONS) instanceof JsonObject options)
                || !(message.get(CAN_CHANGE_OVERRIDES) instanceof JsonPrimitive canChange)
                || !canChange.isBoolean()) {
            LOGGER.warn("Ignored a server config message without '{}' as an object and '{}' as a boolean, got keys {}",
                    OPTIONS, CAN_CHANGE_OVERRIDES, message.keySet());
            return Optional.empty();
        }
        return Optional.of(new ServerConfigMessage(options, canChange.getAsBoolean()));
    }

    /**
     * Reads a UTF-8 JSON object from {@code buf}, rejecting payloads longer than {@code maxLength}
     * or malformed JSON with a warning.
     * <p>
     * Pass {@link #MAX_PAYLOAD_BYTES} for server-to-client messages and
     * {@link #MAX_SERVER_BOUND_BYTES} for client-to-server messages.
     *
     * @param buf the incoming buffer
     * @param maxLength maximum allowed character length
     * @return the parsed JSON object, or empty if oversized or invalid
     */
    public static Optional<JsonObject> readObject(FriendlyByteBuf buf, int maxLength) {
        try {
            return Optional.of(JsonParser.parseString(buf.readUtf(maxLength)).getAsJsonObject());
        } catch (RuntimeException e) {
            LOGGER.warn("Ignored a config packet that is not a JSON object of at most {} bytes: {}", maxLength, e.toString());
            return Optional.empty();
        }
    }

    /**
     * Serializes every option of one sync mode into a flat JSON object.
     * <p>
     * To save network bandwidth and reduce parsing complexity, this method does NOT
     * produce a fully nested JSON object (e.g., {@code {"combat": {"attackSpeed": 1.6}}}).
     * Instead, it creates a flat JSON object where keys are the dot-separated paths generated
     * by the {@link OptionTree} (e.g., {@code {"combat.attackSpeed": 1.6}}).
     *
     * @param tree The option schema tree.
     * @param configInstance The source config POJO.
     * @param targetMode The sync mode filter.
     * @return Compact flat JSON representation of the filtered options.
     */
    public static String snapshot(OptionTree tree, Object configInstance, SyncMode targetMode) {
        JsonObject payload = new JsonObject();
        for (OptionInfo option : tree.getSyncedOptions()) {
            if (option.getSyncMode() == targetMode) {
                put(payload, option, option.getValue(configInstance), tree.gson());
            }
        }
        return payload.toString();
    }

    public static String changes(OptionTree tree, List<OptionChange> changes) {
        JsonObject payload = new JsonObject();
        for (OptionChange change : changes) {
            put(payload, change.option(), change.clampedValue(), tree.gson());
        }
        return payload.toString();
    }

    public static FriendlyByteBuf encode(byte[] utf8Json) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(utf8Json.length + 5));
        buf.writeVarInt(utf8Json.length);
        buf.writeBytes(utf8Json);
        return buf;
    }

    public static List<OptionChange> changesIn(JsonObject options, OptionTree tree, SyncMode acceptedMode, Object current) {
        List<OptionChange> changes = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : options.entrySet()) {
            changeOf(entry.getKey(), entry.getValue(), tree, acceptedMode, current).ifPresent(changes::add);
        }
        return changes;
    }

    /**
     * Applies options from a flat JSON object whose keys are dot-separated option paths to
     * {@code target}.
     * <p>
     * Only options whose resolved {@link SyncMode} equals {@code acceptedMode} are updated;
     * unknown keys are skipped, and disallowed sync modes, invalid nulls, and unparseable values
     * are skipped with a warning, and accepted values are clamped against their option constraints.
     *
     * @param options flat JSON object mapping option keys to values
     * @param tree the config schema tree
     * @param acceptedMode only options matching this sync mode may be applied
     * @param target the config instance to mutate
     * @return {@code true} if at least one option value changed
     */
    public static boolean apply(JsonObject options, OptionTree tree, SyncMode acceptedMode, Object target) {
        List<OptionChange> changes = changesIn(options, tree, acceptedMode, target);
        changes.forEach(change -> change.option().setValue(target, change.clampedValue()));
        return !changes.isEmpty();
    }

    private static Optional<OptionChange> changeOf(String key, JsonElement value, OptionTree tree, SyncMode acceptedMode, Object current) {
        OptionInfo option = tree.get(key);

        if (option == null) {
            LOGGER.debug("Skipping unknown config key received over network: {}", key);
            return Optional.empty();
        }

        if (option.getSyncMode() != acceptedMode) {
            LOGGER.warn("Rejected remote change to '{}': it is a {} option and this payload only carries {} options", key, option.getSyncMode(), acceptedMode);
            return Optional.empty();
        }

        if (value.isJsonNull() && option.defaultCopy() != null) {
            LOGGER.warn("Rejected remote null for '{}': only an option whose default is null accepts null", key);
            return Optional.empty();
        }

        try {
            JsonElement withoutNulls = new NestNulls(tree.gson()).removeFrom(value, option, key,
                    path -> LOGGER.warn("Ignored a remote null at '{}': a field keeps its default and an entry is removed", path));
            Object clamped = option.clampValue(tree.gson().fromJson(withoutNulls.toString(), option.genericType()));
            if (tree.sameValue(option.getValue(current), clamped)) return Optional.empty();
            return Optional.of(new OptionChange(option, clamped));
        } catch (RuntimeException e) {
            LOGGER.warn("Rejected remote value {} for '{}': {}", value, key, e.getMessage());
            return Optional.empty();
        }
    }

    private static void put(JsonObject payload, OptionInfo option, Object value, Gson gson) {
        payload.add(option.getKey(), gson.toJsonTree(value, option.genericType()));
    }
}
