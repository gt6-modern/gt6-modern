# GT6 Modern Domain Model

## Scope

The Phase 1 domain model is pure Java 21. It records stable semantic identity,
material properties, material-form validity and exact quantities without
Minecraft or NeoForge types.

## Material invariants

- Material identity is a validated namespaced `MaterialId`.
- Observable registry order is lexicographic ID order.
- Duplicate IDs are rejected rather than silently overwritten.
- An element has element statistics and no alloy components.
- An alloy has a nonempty, positive, duplicate-free integer composition and no
  element statistics.
- Melting and boiling points are integral Kelvin values; boiling must exceed
  melting.
- Solid color channels are integers in the inclusive range 0–255.
- Semantic tags are stable IDs, not localized display text or creation-order
  indexes.

Only properties required by the starter processing slice are represented.
Additional legacy fields are added later only when an inspected behavior needs
them.

## T012 starter catalog

| Modern ID | Legacy symbol/ID | Kind | Modeled phase points | Composition |
|---|---:|---|---|---|
| `gt6modern:iron` | `Fe` / 260 | element | 1811 K / 3134 K | — |
| `gt6modern:copper` | `Cu` / 290 | element | 1357 K / 2835 K | — |
| `gt6modern:tin` | `Sn` / 500 | element | 505 K / 2875 K | — |
| `gt6modern:bronze` | `Bronze` / 8610 | alloy | 1357 K / 2835 K | 3 Copper : 1 Tin |

The legacy numeric IDs are documentation/migration evidence only. Modern
identity is the namespaced string. Iron, Copper and Tin carry ore, dust and
ingot-form capabilities. Bronze carries dust and ingot capabilities but not an
ore capability, matching its `clloymachine` construction path.

## T013 starter material forms

The starter form catalog contains `ore`, `crushed`, `dust`, `small_dust`,
`tiny_dust`, `ingot` and `nugget`. A `MaterialForm` declares stable semantic
material tags required by that form. Constructing a `MaterialFormVariant`
validates the combination immediately.

- `ore` and `crushed` require the legacy-equivalent `ORES` capability.
- the three dust forms require the `DUSTS` capability.
- `ingot` and `nugget` require the `INGOTS` capability.
- Iron, Copper and Tin accept every starter form.
- Bronze accepts processed dust/ingot families but rejects ore/crushed because
  its legacy `clloymachine` path did not add `ORES`.

Forms remain domain values. No Minecraft Item or registry object exists in
Phase 1.

## T030 first recipe model

The first processor is GT6's `Crusher` recipe map. Its starter recipe value is
pure Java and contains one material/form input, one or more deterministic
material/form outputs, a positive tick duration, and a positive KU/t
requirement. The initial schema deliberately omits fluids, heat, pressure and
chance outputs because the selected Iron/Copper/Tin standard-ore recipes do not
need them.

Recipe and recipe-map identities are stable namespaced values. Lists are copied
on construction, and invalid/empty values fail before a recipe can enter an
index. Minecraft tags and `ItemStack` adaptation remain in `neoforge`.

## T031 matching and indexing

`RecipeIndex` keys candidates by recipe-map ID, material ID and form ID. A
lookup therefore visits only the bucket relevant to the supplied semantic
input, then checks item count and available KU/t. Minecraft common-tag inputs
match by resolving to the same stable material/form IDs at the platform edge.

Candidates within one bucket are sorted by stable recipe ID. If multiple valid
definitions overlap, the lowest ID wins independently of registration or data
reload order; duplicate recipe IDs are rejected.

## T034 starter Crusher set

The first complete recipe set contains exactly Copper Ore, Iron Ore and Tin Ore
inputs. Each consumes one ore at 16 KU/t. Copper and Tin yield two crushed ores
in 128 ticks; Iron takes 384 ticks and yields two dusts because pinned GT6
disables Iron's crushed forms and its handler falls back to dust. Exact
provenance and calculations are recorded in `STARTER_RECIPES.md`.

## T040 processing lifecycle

`ProcessingStateMachine` owns only the semantic lifecycle of one active recipe:
idle, processing and output-blocked. Its immutable snapshot contains the stable
recipe ID, buffered deterministic outputs, progress and duration. Input
availability is checked before the transition out of idle; an active or restored
snapshot cannot start again. Completion emits the buffered outputs exactly once,
while a full destination retains the same full-progress snapshot until a later
work tick can commit the output.

The state machine receives `workAvailable` as a boundary input. It does not yet
model a KU buffer or source; the first powered progression remains Phase 5.

## T014 exact quantity semantics

`MaterialAmount` uses the pinned GT6 material unit `U = 648648000`. This value
is deliberately divisible by the common exact form ratios. Arithmetic rejects
negative values, underflow, overflow and fractions that cannot be represented
exactly; it never rounds and never uses floating point.

| Starter form | Exact material per item |
|---|---:|
| `ore` | unspecified, matching legacy `mAmount = -1` |
| `crushed` | `9/8 U` |
| `dust` | `1 U` |
| `small_dust` | `1/4 U` |
| `tiny_dust` | `1/9 U` |
| `ingot` | `1 U` |
| `nugget` | `1/9 U` |

`MaterialStack` combines one stable material ID with an exact amount.
`MaterialFormStack` combines a validated material/form variant with a positive
item count and can convert only when the target item count is integral. For
example one dust becomes nine tiny dusts, nine nuggets become one ingot, and
eight crushed pieces contain nine full material units. The unspecified ore
amount cannot be used for exact conversion.

## Legacy correspondence

Legacy `OreDictMaterial` combined identity, tags, rendering, integration state,
recipes and many mutable targets. The modern `Material` deliberately keeps only
language-neutral domain semantics. Minecraft registration, item representation,
rendering and localization remain platform concerns.
