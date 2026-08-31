# T127G stone-layer Andesite remainder (L254-L267)

Date: 2026-08-31
Legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`
Source: `src/main/java/gregtech/loaders/b/Loader_Worldgen.java` L254-L267

## Scope and result

The pinned segment has eight `StoneLayer.LAYERS.add` calls, not four total:
L254-L257 carry the semantic Rhyolite material and L259/L260/L261/L264 carry
the semantic Andesite material. The four Andesite registrations are the
batch-local ownership boundary.

One clean-install frequency share was missing and is now active as
`andesite_pfaa_0`: legacy L260 uses PFAA `strongStone:0` and
`strongCobble:0` when that optional mod is present, but `StoneLayer.java`
L85-L93 falls back to `BlocksGT.Andesite` metas 0/1/2 when it is absent.
The modern entry preserves that separate clean-install share without
inventing a PFAA compatibility block.

## Machine-checkable catalog

`AndesiteStoneLayerRemainderCatalog` records every add at
L254/L255/L256/L257/L259/L260/L261/L264, including semantic identity,
external stone/cobble hosts and their vanilla `mossy_cobblestone:0` state,
the distinct shared clean-install Andesite 0/1/2 fallback, modern id,
host-adapter status, terminal blocker and the pinned legacy commit.
`AndesiteStoneLayerRemainderCatalogTest` locks both host-presence states, the
exact eight-add split and the migrated ids in `OverworldStoneLayers`.

| Legacy lines | Semantic identity | Clean-install result | Optional host result |
| --- | --- | --- | --- |
| 254-257 | Rhyolite | Deferred: runtime material absent | MIN/UB/PFAA/EB adapters deferred |
| 259 | Andesite | Already represented by `andesite` | MIN adapter deferred |
| 260 | Andesite | Migrated now as `andesite_pfaa_0` | PFAA adapter deferred |
| 261 | Andesite | Already represented by `andesite_igneous_3` | UB adapter deferred |
| 264 | Andesite | Already represented by `andesite_primary` | GT fallback available |

## Inline sites

- L262 Bromargyrite, `U8`, Y 0..32 remains deferred because Bromargyrite is
  cataloged but not runtime-registered. Adding the L260 share does not attach
  it to either adjacent layer.
- L265 Gold, `U12`, Y 0..32 is already active on `andesite_primary`.
- L266 Gold, `U8`, Y 33..64, `BIOMES_MESA` is already active on
  `andesite_primary`.

## Aggregate conservation

The global grouped add split changes from `29 + 94 = 123` to
`30 + 93 = 123`. No inline or directed site migrated in this slice, so their
global splits remain `71 + 85 = 156` and `9 + 31 = 40`. The generated T127G
deferred-adjudication ledger carries the new add remainder while preserving
the other two grouped locks.

## Deferred compatibility boundary

This slice does not register Rhyolite, Bromargyrite or external-mod blocks.
Those require their material or compatibility batches. It also does not
invent modern cobble/mossy variants for optional hosts. Absolute 123-entry
order parity remains deferred until all stone-layer families are migrated;
the current list continues to use the documented slice-concatenation order,
while preserving L259 before L260 before L261 within the Andesite family.
