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

## T005 baseline

The baseline follows the official NeoForge 1.21.1 localization model:

- language resources live at `assets/<modid>/lang/<locale>.json`;
- `Component.translatable()` carries a stable key and optional arguments;
- final text is resolved lazily by each client;
- missing non-English entries fall back to `en_us`;
- translation keys are presentation keys, never gameplay identity.

References:

- `https://docs.neoforged.net/docs/1.21.1/resources/client/i18n/`
- `https://docs.neoforged.net/docs/1.21.1/concepts/sides/`

The bootstrap catalogs contain a localized Mods-screen description using the
NeoForge metadata key `fml.menu.mods.info.description.gt6modern`. Switching the
normal client language changes that description without any server setting or
gameplay-state change.

## T024 generated catalogs

The base `en_us` and `zh_cn` catalogs are generated from the deterministic
starter registration plan. Bootstrap messages remain explicit catalog entries;
the repetitive material/form names are derived from reviewed material and form
terminology. Datagen also emits
`assets/gt6modern/lang/coverage/zh_cn.json`, which records canonical and
translated key counts plus sorted missing/extra key lists.

T044 adds the parameterized `gui.gt6modern.machine.progress` label to both
generated base catalogs. The server synchronizes numeric semantic values only;
each client resolves the label in its selected language.

T051/T053 add localized Bronze Steam Engine, Steam, Steam Bucket and stored-KU
labels to both complete catalogs. Numeric KU remains semantic server data; the
client resolves the parameterized presentation key.

T060 adds matching `en_us` and `zh_cn` fluid-type and bucket names for
distilled water plus molten Copper, Tin and Bronze. Stable IDs and recipes never
depend on those display names.

T082 adds `block.gt6modern.bronze_fluid_pipe` as “Bronze Fluid Pipe” and
“青铜流体管道”. Its transport family and material identity remain language-neutral.

T084 adds `block.gt6modern.brass_item_pipe` as “Brass Item Pipe” and
“黄铜物品管道”. Route costs and the reserved Brass material ID never depend on
either localized display name.

T092 adds the Redstone Emitter Cover item plus localized attach, remove,
occupied-side, signal-strength and weak/strong-output feedback. The server
sends translation keys and the numeric signal argument; cover identity,
persistence and redstone behavior never depend on either locale's text.

T093 adds Item/Fluid Filter Cover names and localized attach, remove, invalid
host, configuration, clear and whitelist/blacklist feedback. Item/fluid
registry IDs remain semantic state; display-name arguments are resolved from
the current platform stack while every surrounding sentence is translated.

T094 adds Cover Controller and Shutter Cover names plus localized attach,
remove, input-on/input-off and normal/inverted feedback. Persisted modes remain
stable lowercase semantic values; redstone state and gameplay behavior never
depend on the translated sentences.

T103 adds Gold's seven starter form names plus normal/deepslate Copper, Iron,
Gold and Tin block names. Datagen now keeps 90 canonical `en_us` and 90 complete
`zh_cn` entries in parity; worldgen identities and processing never depend on
those display names.

T124–T126 extend the same catalog through an approved Phase 12 batch. Twenty
reviewed metals add 100 material/form item keys. Generation preserves an
existing human `zh_cn` value instead of overwriting it, reports missing/stale
keys and collisions, and emits community-key reconciliation without bundling
the separately licensed translation values. After batch 001, `en_us` and
`zh_cn` each contain 190 UTF-8 keys with identical coverage and placeholder
signatures; `en_ud` remains a deliberately partial resource-only structural
test. The contributor procedure is in `docs/topics/TRANSLATING.md`.

T072 adds localized stopped/resumed action feedback for the Bronze Steam
Engine. The server sends stable translation keys after accepting a validated
request; each receiving client resolves its own language.

The Phase 7 player-validation follow-up adds localized feedback when a Steam
Bucket is used on a non-rear face or when the rear tank cannot currently accept
steam. Held-item interaction is consumed and never falls through to the
empty-hand start/stop payload.

Generated catalogs are committed under `neoforge/src/generated/resources` and
are validated and packaged like normal resources. A second datagen run must not
change their content. Translation-only resource packs can still override them
through Minecraft's standard resource system.

P12-H05 slice S1 adds per-variant machine display names. Catalog rows that carry
a literal legacy name (450 rows) resolve `machine.gt6modern.variant.<catalog id
path>` keys in both `en_us` (canonical legacy name) and `zh_cn` (reviewed
`ZH_CN_MACHINE_VARIANT_NAMES` table, reusing the reviewed material terminology).
Keys are derived from the modern catalog id, never from localized text; the
reviewed zh table fails datagen closed when a static catalog name lacks a review
entry.

P12-H05 slice S2 extends per-variant naming to the material-parameterized
catalog rows. Of the 904 legacy concatenation rows in `Loader_MultiTileEntities`,
883 replay to concrete names (2 more resolve through the dedicated solid-bronze
and bronze-boiler bootstrap keys): the datagen replays
the legacy expression verbatim for `en_us` (legacy `getLocal()` material names
including the pinned `setLocal` divergences such as "Red Granite"/"Tungsten
Alloy", plus `CS.VN` voltage codes), and rebuilds `zh_cn` from the reviewed
`ZH_CN_MACHINE_NAME_PIECES` fragments spliced around the reviewed material
terms. Both directions are fail-closed: an unresolved material, unknown voltage
index, or missing zh piece aborts datagen. The remaining 19 rows (15 metal-set
rows where 61 legacy material registrations collapse into one catalog row, and
4 collapsed tier loops `VN[i]`/`+i+`) keep the family-template placeholder
until a per-material block split is modeled; the T127E generator now resolves
`MT.DATA.<Tier>_T[<n>]` tier-member materials into the catalog's material id
column.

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

Key grammar is lowercase and semantic:

```text
<domain>.gt6modern.<stable_path>
```

Registry-backed content follows Minecraft conventions such as
`item.gt6modern.<id>` and `block.gt6modern.<id>`. Project presentation domains
include `material`, `form`, `machine`, `gui`, `tooltip`, `message`, `energy`,
`cover` and `worldgen`. `<stable_path>` uses lowercase snake case segments.
Keys must not contain a locale, Java class name, display text, ordinal or
transient registry index. Moving Java code does not justify renaming a key.

NeoForge/Minecraft-reserved keys, such as the Mods-screen description key,
follow their platform-defined grammar.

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

Use indexed `%1$s`, `%2$s`, ... placeholders whenever a translation may reorder
arguments. Every locale must contain the same placeholder signature as the
canonical English value.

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

The pinned legacy implementation dynamically injected English defaults through
`gregapi.lang.LanguageHandler` and optionally loaded a client-side
`GregTech.lang` file from `gregapi.GT_API`. GT6 Modern intentionally replaces
that runtime/config mechanism with static resource catalogs and normal client
resource reloads. Legacy keys remain migration inputs and must receive an
explicit reviewed mapping rather than being copied blindly.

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

### T025 importer

The Java 21 tool under `tools/localization` parses GT6's Forge Configuration
string properties (`S:key=value`) both inside a complete `GregTech.lang` file
and in the community repository's split `.lang` files. It ignores only known
comments, category braces and the Boolean enable switch; unknown syntax fails
instead of being silently discarded.

Legacy `LanguageHandler.add` registered both `key` and `key.name`, while
`translate` tried the requested spelling and then the alternate spelling.
Accordingly, the importer removes one trailing `.name` before applying the
reviewed mapping. It never derives gameplay identity or modern keys from a
translated value.

The pinned starter mapping selects TeamNED's GT6 v6.14.21
`lang/oredict/zh_cn.lang` at commit
`f2cd5fbe52edb14f8e0bc9abc0d8cf21c95a80f8`. The input is verified by
SHA-256 before conversion. The source is CC BY-NC-SA 4.0, so migrated output is
an opt-in external resource-pack artifact and is not bundled into the LGPL base
mod. The bundled `zh_cn` catalog remains project-original.

Each migration report contains source/distribution metadata, exact imports and
remaps, duplicates, ambiguities, explicit obsolete keys, modern keys still
missing, legacy keys without a modern target and one classification row per
parsed input property. Values appear in reports only as SHA-256; translation
text is written only to the requested external catalog.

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

The `:neoforge:validateLocales` task is part of `:neoforge:check` and the normal
root `build`. It discovers locale JSON files rather than using a gameplay
locale whitelist and verifies:

- UTF-8 JSON objects with nonblank string keys and values;
- an `en_us` canonical catalog;
- complete bootstrap parity for `zh_cn`;
- no unknown repository locale keys;
- placeholder compatibility with `en_us`;
- resource-only loading of a third test locale.

The NeoForge-enabled JUnit suite also resolves the same Minecraft
`Component.translatable()` instance first through `en_us` and then through
`zh_cn`. This verifies that the bootstrap text follows the selected client
language rather than being captured as a server or construction-time string.
The T005 dedicated-server smoke test reaches the normal `Done` state with the
mod loaded, confirming that the base localization path does not require a
selected client locale.

Partial future locales may omit keys and use Minecraft's `en_us` fallback, but
any keys they do provide must exist in the canonical catalog.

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

Manual T005 client check:

1. Start the client and open the Mods screen.
2. Select GT6 Modern and observe the English description.
3. Change the normal Minecraft language to Simplified Chinese.
4. Return to the Mods screen and observe the Chinese description.
5. Change back without restarting or altering a server.

## Translation-only resource packs

An existing Minecraft locale can override or extend GT6 Modern using only:

```text
<resource-pack>/
  pack.mcmeta
  assets/gt6modern/lang/<locale>.json
```

No Java addon, server installation or gameplay-code change is required. A
completely new locale also needs the normal Minecraft resource-pack language
metadata so that it appears in the client selector. Packs may be partial;
missing keys fall back to the base `en_us` catalog.

Translation packs must preserve keys and placeholder signatures. They must not
use translated values as IDs or assume that every player connected to a server
uses the same locale.

## T127B generated catalog

The complete form/item/block registry adds translation keys structurally:
1,373 material display identities, 326 parameterized form names, 1,397
standalone items and 101 blocks. `en_us` and `zh_cn` both contain all 3,714
current keys and use identical placeholder signatures. Common Chinese
material/form terms are reviewed directly; uncommon chemistry and legacy
proper names retain the canonical English name until T127H terminology review
rather than using an unreviewed machine translation. IDs and persisted
component values remain language-neutral.

## T127C generated fluid catalog

The complete fluid registry adds one fluid-type key and one bucket key for each
of 681 GT6-owned identities. Together with the existing item/block catalog,
`en_us` and `zh_cn` now contain 5,066 keys each with identical placeholder
signatures. Canonical legacy English names remain the fallback. Common starter
terms retain reviewed Chinese; the remaining technical fluid names use an
explicit `GT6流体：<canonical name>` placeholder until T127H terminology review.
Registry IDs, aliases, tags, temperatures and container conversions never use
translated values.

## T127D generated transport and attachment names

The 1,096 transport BlockItems do not add 1,096 hard-coded display strings.
Their item class combines stable catalog material/variant arguments with one
of eight complete parameterized family keys under `transport.gt6modern.*`.
Four generic attachment install/remove/mode messages likewise use complete
sentences rather than concatenated fragments. `en_us` and `zh_cn` now contain
5,078 keys each with identical placeholder signatures and zero missing/extra
keys. Stable transport, attachment, material and legacy numeric identities
remain language-neutral. Final terminology and non-placeholder visual naming
review remains T127H.

## T127G task 4 vein-family catalog and deepslate completion

The 24-entry W-A2/W-A3 vein batch (D089) makes every registered host-aware ore
family visible by name in both base locales: `en_us` and `zh_cn` each contain
5,739 keys (was 5,203). Two structural changes land together: (1) the deepslate
ore block gap (Task 1 onward, Task 3 Minor-3) is closed by deriving a
`deepslate <material> ore` block name for every ore family from the same
reviewed terminology instead of hand-written bootstrap entries, and (2) English
material names now resolve through the T120 catalog `oreDictionaryName` rather
than per-family switches. The 78 newly visible materials carry curated
standard Chinese mineral/metal terminology; final terminology polish stays
with the T127H review (T127B uncommon-name policy). `validateLocales` and the
generated zh_cn coverage report stay green with zero missing/extra keys.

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
