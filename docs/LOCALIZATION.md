# Localization / Internationalization Architecture

## Project rule

Localization is a foundation feature, not a post-release translation pass.

GT6 Modern must be designed from the beginning so that:
- every player-visible string can be translated;
- the client uses Minecraft's normal language selector;
- additional languages can be supplied by normal resource packs;
- gameplay logic is language-neutral;
- legacy/community GT6 translations can be migrated without rewriting gameplay code;
- translation keys remain stable across routine refactors.

Simplified Chinese (`zh_cn`) is a first-class validation language, but the architecture must not special-case Chinese.

## Modern resource format

Use Minecraft's standard layout:

```text
assets/<modid>/lang/en_us.json
assets/<modid>/lang/zh_cn.json
assets/<modid>/lang/ja_jp.json
assets/<modid>/lang/de_de.json
...
```

Do not keep a hard-coded locale whitelist in gameplay code. A translation-only resource pack must be able to add a locale without Java changes.

## Canonical fallback/catalog

`en_us` is the canonical fallback/catalog. Every base-mod translation key must exist there.

`zh_cn` is a first-class project locale and should be complete for public Alpha whenever license/provenance permits. Other languages may be partial and may be supplied by external resource packs.

Translated text must never be used as gameplay identity.

## Stable translation keys

Use stable semantic keys, for example:

```text
material.gt6modern.iron
form.gt6modern.dust
item.gt6modern.iron_dust
machine.gt6modern.crusher
machine.gt6modern.crusher.tooltip
gui.gt6modern.machine.progress
tooltip.gt6modern.temperature
message.gt6modern.output_blocked
energy.gt6modern.heat.name
cover.gt6modern.<cover_id>
worldgen.gt6modern.<vein_id>
```

Never use translated text, enum ordinals, numeric registry indexes or Java class names as persistent IDs.

## No hard-coded player-facing text

Normal player-facing production text must use translation keys.

Prefer whole parameterized sentences/components rather than concatenating translated fragments, because word order and grammar differ by language.

Conceptual example:

```java
Component.translatable(
    "tooltip.gt6modern.temperature",
    formattedTemperature
)
```

## Client-side resolution

The server sends semantic state, stable IDs, or translatable Components where appropriate. The client resolves the final text in its selected language.

Two players on the same server must be able to use different languages simultaneously.

Do not persist or cache final resolved translated strings.

## Core module language neutrality

`core` contains semantic values such as:

```text
ProcessingStatus.OUTPUT_BLOCKED
MaterialId("gt6modern:iron")
EnergyTypeId("gt6modern:heat")
```

`core` must not import Minecraft `Component` and must not contain localized UI strings. The NeoForge presentation layer maps semantic values to translation keys.

## Material/form names

Do not assume a valid translated item name is always:

```text
translated material + translated form
```

Support:
1. a generic parameterized material/form naming template;
2. explicit per-item overrides for established terminology or language-specific grammar.

## Legacy GT6 localization migration

Old `GregTech.lang` files are migration input, not the runtime localization architecture.

```text
legacy GregTech.lang
        ↓
parser
        ↓
legacy key/value catalog
        ↓
reviewed legacy→modern key mapping
        ↓
assets/<modid>/lang/<locale>.json
        +
migration report
```

The report must classify imported, remapped, duplicate, obsolete, ambiguous, missing-modern-key and untranslated-modern-key entries. No legacy entry may be silently discarded.

## Community Simplified Chinese pack

Before bundling migrated Chinese translations:
- identify the exact upstream repository/file/version;
- pin its revision;
- record attribution;
- record its license;
- verify redistribution terms.

Historical GT6 community Simplified Chinese localization used CC BY-NC-SA 4.0. Treat translation assets as a separate licensing boundary from LGPL code unless a current upstream license or explicit permission says otherwise.

If bundling is undesirable because of licensing terms, support the translation as an external resource pack/import target rather than copying it into the base mod.

## Suggested repository layout

```text
neoforge/src/main/resources/
  assets/gt6modern/lang/
    en_us.json
    zh_cn.json

localization/
  mappings/
    legacy_gt6_keys.json
  reports/

tools/
  localization/
    legacy-lang-importer/
```

## Validation

CI should eventually check:
- complete `en_us` catalog;
- valid locale JSON;
- duplicate keys;
- unresolved key references;
- placeholder/argument compatibility;
- deterministic generated keys;
- no unapproved hard-coded player-facing text;
- `zh_cn` completeness/staleness;
- no silently dropped legacy-import entries.

## Runtime language switching

Use Minecraft's normal language/resource system. Changing client language must not require restarting the server, changing server config, regenerating recipes, or changing machine state.

If a GT6 Modern screen caches final translated strings across language/resource reloads, that is a bug.

## Release policy

### Alpha
- complete `en_us`;
- strongly preferred complete `zh_cn`;
- legacy Chinese migration report;
- client language switching verified;
- no known hard-coded core UI strings.

### Beta
- translator contribution guide;
- automated completeness report;
- at least one additional non-English locale tested when available.

### 1.0
- stable translation-key compatibility policy;
- documented migration tooling;
- bundled-language licenses/provenance documented;
- fallback behavior tested.
