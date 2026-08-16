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

## Legacy correspondence

Legacy `OreDictMaterial` combined identity, tags, rendering, integration state,
recipes and many mutable targets. The modern `Material` deliberately keeps only
language-neutral domain semantics. Minecraft registration, item representation,
rendering and localization remain platform concerns.
