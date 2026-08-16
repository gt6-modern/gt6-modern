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

## Legacy correspondence

Legacy `OreDictMaterial` combined identity, tags, rendering, integration state,
recipes and many mutable targets. The modern `Material` deliberately keeps only
language-neutral domain semantics. Minecraft registration, item representation,
rendering and localization remain platform concerns.
