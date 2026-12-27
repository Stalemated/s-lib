# S-Lib

**S-Lib** is a lightweight utility and config library for Minecraft modding.

---

> **Example mod:** Check out the [S-Lib Test Mod](https://github.com/Stalemated/s-lib_test_mod) repository for complete config usage examples and GUI generation using [YACL](https://github.com/isXander/YetAnotherConfigLib).

---

## Quick Start

Build the config in a static field and register it from your mod initializer, so it loads at a known point:

```java
public static final SyncedConfigManager<MyConfig> CONFIG = SLibConfig.synced(MOD_ID, MyConfig.class).build();

public static void init() {
    CONFIG.register();
}
```

`SLibConfig.local(MOD_ID, MyConfig.class)` does the same for a config that never touches the network. Inside the initializer, `register()` on the builder builds and registers in one call.

Create its screen with the YACL builder:

```java
public final class MyConfigScreen {
    public static Screen create(Screen parent) {
        return builder(parent, CONFIG).generateScreen();
    }

    static YaclScreenBuilder builder(Screen parent, ConfigManager<MyConfig> config) {
        return YaclScreenBuilder.create(parent, Component.literal("My Mod"), MOD_ID)
                .category(config, "general", YaclCategoryBuilder::autoGenerate);
    }
}
```

Then add the config button from your client init:

```java
SLibConfigScreens.register(MOD_ID, () -> MyConfigScreen::create);
```

---

## Features

### Annotation-Driven Configs

- Register synced or local configs in a single line of code using `SLibConfig.synced(modId, Config.class)` or `SLibConfig.local(modId, Config.class)`.
- Network `@Sync` Options:
    - `OVERRIDE_CLIENT`: server authoritative config, syncs to the client. Config broadcasts on login and updates in real time. Supports configurable permission checks (e.g., OP-only).
      - The config is sent again when `/op` or `/deop` changes a player's operator status and, on Minecraft 26.2 and later, when the host changes who may use commands in World Options or in the LAN options. Call `sendConfigToPlayer(player)` to resend it yourself, for example after a permission plugin changes what a player may edit.
    - `INFORM_SERVER`: local config, informs server of changes. The server reads each player's values with `informedConfigOf(player)`.
    - `NONE`: local config, no network sync
- Newly added fields are automatically populated with defaults, obsolete keys are removed, and values are clamped to the ranges set with `@RangeInt`, `@RangeLong`, `@RangeFloat` and `@RangeDouble`. Each range annotation also takes a `step` used by YACL sliders, and on a `@Nest` list or map it clamps the contents.
- Insert comments using the `@Comment` annotation on top of fields, directly in your config class.
  - Backups are automatically created if file corruption or invalid syntax is detected, preserving the broken config if you accidentally make a mistake.
- `null` is only accepted for a field whose default is `null`. Any other field goes back to its default, also inside the entries of a `@Nest` list or map, and a `null` entry of a `@Nest` list or map of POJOs is removed.
- Use the `@Nest` annotation to allow usage of nested classes for more complex config structures.
- Use the `@Ignore` annotation to ignore a field entirely.
- Rename a key without losing saved values: `@SerializedName(value = "new_name", alternate = {"old_name"})` reads the old key and writes the new one. If both keys are in the file, the new one wins, also inside the entries of a `@Nest` list or map.
- Use `onChange(listener)` to react to changes on the builder or on the manager. The manager returns a `Subscription` you can `unsubscribe()`.
- Built-in type adapters compatible with serialization for AWT's `Color`, Minecraft's `TextColor`, `ResourceLocation` (`Identifier` from 1.21.11 on), `Pattern`, and `UUID` classes. A `Color` also reads a whole ARGB number that fits in 32 bits, but not a decimal.

#### Known Limitations

- Text needs to be quoted when you edit a config file by hand.
  - A plain word like `mode: FAST` still loads, but Jankson (the JSON5 reader) splits an unquoted value at a `:` without warning, so `allowed: [minecraft:mending]` loads as `"minecraft"` and `":mending"`. Write `allowed: ["minecraft:mending"]` instead.
  - Ids, UUIDs, text colors, and regexes always need quotes: `color: 000080` is rejected and the option keeps its default.
  - Files saved by S-Lib or by the config screen already quote everything.
  - S-Lib saves `BigInteger` and `BigDecimal` values in quotes.
  - Case in keys is ignored:
    - An option written as `SPEED` loads into `speed`, and the file is saved again with `speed`.
    - Inside an entry of a `@Nest` list or map that doesn't work: `SPEED` is an unknown key there and the field keeps its default.
    - A map can't hold two keys that only differ in case, like `"A"` and `"a"`.
    - A handwritten file loads only one of them, and saving such a map fails with both keys in the message.

### Config Screens (YACL)

- `YaclScreenBuilder` builds a whole screen from your config classes. `autoGenerate()` adds every option, and `group`, `nested`, `nestedList`, `nestedListScreens`, `nestedMap`, `listOption` and `mapPairsOption` lay them out by hand. Edits stay in a draft until the player saves, and then each config is saved once.
- `nestedList` and `nestedMap` sections have an Add Entry button, and every entry has a Remove Entry button. A map section also has a New Entry Key field for the key of the new entry.
- `nestedListScreens` shows a `@Nest` list of POJOs as one button per entry, and each button opens the entry in its own screen:

  ```java
  .category(CONFIG, "rules", tab -> tab.nestedListScreens("itemRules", "item_rule",
          EntryScreens.of(ItemRule.class, rule -> Component.literal(rule.name))
                  .withSummary(rule -> Component.literal(String.join(", ", rule.targets)))
                  .withContents(entry -> entry.group("look", group -> group.include("name", "color")).listOption("targets"))))
  ```

  - `of` takes the button name, and `withSummary` the text on the right of the button. Without `withContents` the entry screen uses `autoGenerate()`.
  - The first button creates an entry, which joins the end of the list on its first Save. A saved entry has a Delete Entry button that asks first and then deletes it right away.
  - The second argument names the lang keys: `<prefix>.item_rule.option.new` for the create button, `<prefix>.category.item_rule` for the tab of the entry screen, and `<prefix>.item_rule.option.*` and `<prefix>.item_rule.group.*` for its contents.
  - Option keys inside `withContents` are relative to the entry, and so are the toggles of `@EnabledIf`.
  - The entry screen uses the naming strategy, controllers, and permissions of the screen that opens it, and it can have a `nestedListScreens` of its own.
  - Don't show the same list with `nestedList` and `nestedListScreens` in one screen. `nestedList` edits wait for the Save of that screen, while entry screens save on their own, so the last save wins.
- An open screen reloads when the server changes its values or the player's permission, or when another player saves them on a LAN world. It also reloads after Save, Undo, Add Entry, and Remove Entry.
- ID fields (`ResourceLocation`/`Identifier` without `@ItemDropdown`) only accept text that is a valid id, so a space or a capital letter never goes in. An empty id is removed when the config is saved.
- `Pattern` options are edited as text, with their flags written inline, like `(?i)minecraft:.*`. `LITERAL` and `CANON_EQ` can't be written that way, so a `Pattern` that uses them shows grayed out, with a note to edit it in the config file. 
  - Known limitation: inside a list, as a map value, or in a field of a `@Nest` entry, such a `Pattern` stops the screen from building, and the error names the pattern and the flag.
- Translation keys are snake_case: `<prefix>.category.*`, `<prefix>.group.*`, `<prefix>.option.*` and `<prefix>.description.*`. A description uses the same key plus `.desc` and shows nothing when the key is missing.
- Use `@Title` to add a section header above a field (`<prefix>.group.<key>`).
- Use `@ItemDropdown` on `String` or `ResourceLocation`/`Identifier` fields (or collections of them) to get the item dropdown controller. `@ItemDropdown(allowTags = false)` suggests items only, without `#` tags.
- Use `@SharedDescription` to point several options at one `<prefix>.description.<key>` tooltip.
- An enum constant is named by `<prefix>.option.<option>.value.<constant>`. Put `@SharedEnumNames("<key>")` on the enum to name its constants once for every option with `<key>.<constant>`; an option's own key still wins. S-Lib's `Easing` enum ships its names in English and Spanish.
- Use `@EnabledIf` to enable an option only while another option holds a value:

  ```java
  public boolean particles = true;

  @EnabledIf("particles")
  public int particleCount = 20;

  public Mode mode = Mode.FADE;

  @EnabledIf(value = "mode", equals = {"FADE", "SCROLL"})
  public int fadeTicks = 10;
  ```

  - The toggle is a boolean or enum option, named by its full key (`category.field` inside a `@Nest`).
  - The option follows the value shown on the screen before it is saved.
  - It works on options, lists and `mapPairsOption`, also in the entry screens of `nestedListScreens`, but not on the entries of `nestedList`, `nestedMap` or `nestedMapLists`.
  - `listElement` takes its own toggle and values: `.listElement("colors", 1, "secondaryColor", white, "style", "STATIC_GRADIENT", "SLIDE_GRADIENT")`.
  - A misspelled key, a value the toggle cannot hold, or a cycle fails when the screen is built.
- Sliders show as many decimals as their `step`. `@Format("%.0f%%")` replaces the slider text. It needs a range annotation on the same field, and anywhere else the config fails when it is created.
- `SLibConfigScreens.register(modId, () -> MyConfigScreen::create)` adds the config button to Mod Menu on Fabric and to the mod list on Forge and NeoForge. Without YACL it does nothing.
  - The factory is a supplier, and S-Lib only calls it when YACL is installed, so your screen class never loads without YACL.
  - On Mod Menu 15.0.2 and older (Minecraft 1.20.1 to 1.21.8), a `modmenu` entrypoint of your own hides this screen, so remove it.
- Edit or create one element of a list in its own screen:

  ```java
  ConfigManager<Entry> edited = CONFIG.editListElement(cfg -> cfg.entries, entry, Entry::new);
  ConfigManager<Entry> created = CONFIG.addListElement(cfg -> cfg.entries, Entry::new);
  ```

  The returned manager works with `category(...)` and `livePreview(...)`, and saving it writes the element into `CONFIG`. Take `entry` from `CONFIG.get()` after the last save, because an element that is no longer in the list is rejected. Code that must react to the save goes in `CONFIG.onChange(...)`.
  - If the list changes while the element is open, the save looks for it. A moved element is saved in its new place, and if another player edited the same element, the last save wins.
  - If the element was removed, the save throws an `IllegalStateException`. A config screen logs it and keeps the edits pending.
- `livePreview(manager, preview, onUpdate)` keeps `preview` up to date with the unsaved edits, and `onRender((graphics, mouseX, mouseY, partialTick) -> ...)` draws on top of the screen every frame, after YACL, until the screen closes:

  ```java
  Entry preview = edited.cloneConfig(edited.get());
  YaclScreenBuilder.create(parent, title, MOD_ID)
          .livePreview(edited, preview, Entry::invalidateCaches)
          .onRender((graphics, mouseX, mouseY, partialTick) -> drawPreview(preview, graphics, mouseX, mouseY))
  ```

  From 26.1 on, `graphics` is a `GuiGraphicsExtractor` instead of a `GuiGraphics`.
- `nestedMapLists(mapKey, NestListBinding.of(getter, setter))` shows one list per map entry. `withKeys(keys, newEntry)` adds keys that are not in the map yet (every registry entry, for example), `withEntryNames(key -> name)` names each list, and `withDescription(component)` sets their tooltip.
- `SLibTesting.assertScreenBuilds(builder, langFile)` builds a screen in a JUnit test, along with the entry screens of `nestedListScreens`, and fails with the list of keys missing from your lang file:

  ```java
  @Test
  void theConfigScreenBuilds() throws IOException {
      SLibTesting.assertScreenBuilds(
              MyConfigScreen.builder(null, new InMemoryConfigManager<>(new MyConfig(), MyConfig::new, null)),
              Path.of("src/main/resources/assets/mymod/lang/en_us.json"));
  }
  ```

  The test needs Minecraft, YACL, and S-Lib on its classpath. With Loom (Groovy DSL):

  ```groovy
  dependencies {
      testImplementation files(sourceSets.main.compileClasspath)
      testImplementation "org.junit.jupiter:junit-jupiter:6.1.3"
      testRuntimeOnly "org.junit.platform:junit-platform-launcher"
  }

  test {
      useJUnitPlatform()
  }
  ```

### Custom YACL Controllers
Custom controllers for [YACL](https://github.com/isXander/YetAnotherConfigLib):
- **Advanced Color Controller:** Supports hex codes (`#AARRGGBB` and `#RRGGBB`), Minecraft color names, and legacy formatting codes (`&a`, `&3`).
- **Item or Tag Controller:** Autocomplete dropdown for matching exact items, tags (`#c:swords`), namespaces (`minecraft:*`), rarities (`rarity:epic`), and regex patterns.
- **Simple Dropdowns:** Dropdown selectors for Enums and Strings.

### Conditional Mixins
Apply a compat mixin only when the mods it needs are loaded. Point your mixin config at S-Lib's plugin:

```json
{
  "package": "com.example.mymod.mixin",
  "plugin": "com.stalemated.lib.mixin.ConditionalMixinPlugin",
  "mixins": ["compat.OtherModScreenMixin"]
}
```

Then mark each compat mixin with the mods it needs:

```java
@RequiresMod("othermod")
@Mixin(targets = "com.othermod.client.OtherModScreen")
public abstract class OtherModScreenMixin {
}
```

With several ids the mixin needs all of them. A mixin without `@RequiresMod` always applies.

### Always-On Client Packs
Serve files the player keeps outside the mod, such as textures or fonts in your config folder, as a client resource pack that is always on. The player cannot turn it off or move it, it needs no `pack.mcmeta`, and every resource reload (F3+T included) lists the files again:

```java
SLibResourcePacks.registerClientPack(ResourceIds.of(MOD_ID, "resources"), Component.literal("My Mod"), files -> {
    Path backgrounds = configDir.resolve("backgrounds");
    if (Files.isDirectory(backgrounds)) {
        try (Stream<Path> textures = Files.list(backgrounds)) {
            textures.forEach(png -> files.file(ResourceIds.of(MOD_ID, "textures/gui/backgrounds/" + png.getFileName()), png));
        }
    }
    files.bytes(ResourceIds.of(MOD_ID, "font/pixel.json"), fontJson.getBytes(StandardCharsets.UTF_8));
});
```

`files.assetsFolder(root)` serves a folder laid out like a resource pack (`root/assets/<namespace>/...`). Register the pack from your client initializer.

### General Utilities
- **Target Matcher Engine:** Item matching via exact IDs, tags (`#c:swords`), namespaces (`minecraft:*`), every item (`*`), regex (`regex:.*_sword`), rarity as the tooltip shows it (`rarity:epic`), and negation (`!minecraft:stick`).
- **Platform Helpers:** Abstractions for loader-specific methods, both as a general utility (`PlatformHelper`) and for network-related features (`NetworkHelper`).
- **Math and Color Utils:** Easing functions (lerp, ease-out, clamp), text gradient generators, color utilities, and more.
- **Item Icons:** `ItemIcons.canDraw(stack)` tells if an item can be drawn now. Some AzureLib and GeckoLib items crash the game when they are drawn from the main menu.
- **Resource Ids:** `ResourceIds.of(namespace, path)` and `ResourceIds.parse(id)` create identifiers on every supported Minecraft version.

---

## Building from Source

Building needs JDK 25.

#### 1. Clone the repository
```bash
git clone https://github.com/Stalemated/s-lib.git
cd s-lib
```

#### 2. Publish to Maven Local
Windows:
```bash
gradlew.bat publishToMavenLocal
```

Linux & macOS:
```bash
./gradlew publishToMavenLocal
```

Once published, other local projects will be able to resolve `com.stalemated.lib:s-lib-<loader>:<version>+<minecraft>` (for example `com.stalemated.lib:s-lib-fabric:4.0.0+1.21.1`) as a dependency during their build process.

In an Architectury or multi-loader project, compile the common module against the Fabric artifact:

```groovy
modCompileOnly("com.stalemated.lib:s-lib-fabric:<version>+<minecraft>")
```

---

## Platform Support

| Minecraft        | Fabric | Forge | NeoForge |
|------------------|--------|-------|----------|
| 1.20 - 1.20.1    | Yes    | Yes   |          |
| 1.20.2 - 1.20.4  | Yes    |       | 1.20.4   |
| 1.20.5 - 1.20.6  | Yes    |       | Yes      |
| 1.21 - 1.21.1    | Yes    |       | Yes      |
| 1.21.2 - 1.21.3  | Yes    |       | Yes      |
| 1.21.4           | Yes    |       | Yes      |
| 1.21.5           | Yes    |       | Yes      |
| 1.21.6 - 1.21.8  | Yes    |       | Yes      |
| 1.21.9 - 1.21.10 | Yes    |       | Yes      |
| 1.21.11          | Yes    |       | Yes      |
| 26.1 - 26.1.2    | Yes    |       | Yes      |
| 26.2             | Yes    |       | Yes      |
| 26.3             | Yes    |       | Yes      |
| 26.4 - 26.4.1    | Yes    |       | Yes      |

---

## Dependencies

#### Fabric only
- [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)

#### Optional
- [YACL](https://github.com/isXander/YetAnotherConfigLib): required only for the generated config screens. Minecraft 1.21 to 1.21.11 needs YACL 3.8.0 or newer, Minecraft 26.1 to 26.3 need YACL 3.9.4 or newer, and Minecraft 26.4 and newer need YACL 3.9.12 or newer.
- [Mod Menu](https://github.com/TerraformersMC/ModMenu) (Fabric): shows the config button.
