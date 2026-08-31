# T127G Diorite stone-layer remainder (L384-L403)

## Scope and pinned evidence

This batch owns only the Diorite paragraph in pinned
`gregtech/loaders/b/Loader_Worldgen.java` L384-L403. The paragraph contains
five `StoneLayer.LAYERS.add` calls, thirteen inline `StoneLayerOres` sites and
zero `bothsides`/`topbottom` directed sites.

The constructor evidence is `gregapi/worldgen/StoneLayer.java` L65-L93:
when an optional host returned by `ST.block` is invalid, the registered
`BlocksGT.Diorite` argument becomes the stone/cobble/mossy fallback. Therefore
both optional-host rows are clean-install-live frequency shares; they are not
conditional registrations.

## Adjudication and implementation

| Source | Legacy meaning | Current ruling |
| --- | --- | --- |
| L384 | PFAA `veryStrongStone`/`veryStrongCobble`, GT Diorite fallback | represented before this batch as `diorite` |
| L385 | Mineralogy `diorite`, GT Diorite fallback | migrated now as the distinct `diorite_mineralogy` frequency share |
| L386 | GT Diorite bare entry | represented before this batch as `diorite_primary` |
| L387-L394 | GT Diorite plus seven sapphire/ruby sites | represented before this batch as `diorite_sapphire` |
| L396-L401 | GT Diorite plus five nickel/gem sites | represented before this batch as `diorite_nickel` |
| L402 | Alexandrite site, present only when HBM is absent | `DEFERRED_MATERIAL`; `alexandrite` is not in the current runtime registry |

The source totals therefore conserve exactly:

- layer adds: `5 = 4 represented before + 1 migrated now`;
- inline sites: `13 = 12 represented before + 1 deferred material`;
- directed sites: `0 = 0 represented + 0 deferred`.

`DioriteStoneLayerRemainderCatalog` records every source item in line order,
including the two clean-install fallback hosts and the inverted HBM gate. The
production list places `diorite_mineralogy` after the L384 fallback share and
before the L386 primary share. The existing sapphire and nickel entries are
not duplicated or modified.

## Intentional differences and remaining work

The modern clean-install slice always uses the GT Diorite host. It does not
bind the optional PFAA or Mineralogy block variants when those mods are
installed; cross-mod host adaptation remains compatibility work. Alexandrite
must not be substituted or silently omitted from the catalog: registering its
reviewed material is the explicit unlock for the deferred L402 site.

No materials, ore sites, resources, generation rates, interface mappings or
other stone-layer paragraphs change in this batch. The existing generated
ledger remains 219 objects with the same ruling summary; only
`sl-group-site-remainder` changes from `123 - 29 = 94` to
`123 - 30 = 93`.

## Validation

The batch-local test locks the 5/13/0 conservation vector, the 4+1 and 12+1
disposition splits, exact source order, two optional-host fallbacks, one
Mineralogy share, exact existing sapphire/nickel tables, the inverted-HBM gate
and fail-closed absence of Alexandrite. Full validation commands and results
are recorded in the PR description.
