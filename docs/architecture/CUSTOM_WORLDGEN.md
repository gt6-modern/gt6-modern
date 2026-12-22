# Custom Overworld ore generation

Place `data/gt6modern/worldgen/custom_slots.tsv` in an enabled server data pack.
The highest-priority pack supplying that resource wins. The file is UTF-8,
tab-separated, and starts with `schemaVersion` followed by a tab and `1`.
Lines beginning with `#` and blank lines are ignored. If no pack supplies the
resource, the custom catalog is empty; built-in generation remains active.

Use the server's normal `/reload` operation after editing the pack. Validation
finishes before the new immutable custom catalog is published. Invalid input
rejects the reload and leaves the previous working ore configuration in use.
Removing the resource and reloading clears custom entries. Already generated
chunks keep their existing blocks; changes apply to subsequent generation.

## Small ores

Fields, in order:

```text
small  id  enabled  minimumYInclusive  maximumYExclusive  amount  material  dimensions  dimensionTags  biomes  biomeTags  excludedBiomes  excludedBiomeTags
```

The following example contains actual tab separators:

```text
schemaVersion	1
small	gt6modern:custom_copper	true	20	40	4	gt6modern:copper	minecraft:overworld	-	-	-	-	-
```

Small ores retain the legacy per-definition count rule and x/y/z draw order.
Built-in entries run first; custom rows then run in stable ID order. A custom
ID must not duplicate any built-in large- or small-ore ID.

## Large veins

```text
large  id  enabled  minimumBaseYInclusive  maximumLayerYExclusive  weight  density  size  minimumDistanceFromSpawn  indicatorRocks  top  bottom  between  spread  dimensions  dimensionTags  biomes  biomeTags  excludedBiomes  excludedBiomeTags
```

```text
schemaVersion	1
large	gt6modern:custom_copper	true	20	40	40	4	16	0	true	gt6modern:copper	gt6modern:copper	-	-	minecraft:overworld	-	-	-	-	-
```

Large rows join the built-in weighted catalog and retain stable-ID selection
order. The minimum is a base height: the bottom layer may reach one block
below it. The upper height is exclusive for all layers. A band must span at
least six levels. At least one material role is required. `-` represents an
absent optional role; a selected absent indicator role uses the ordinary rock
payload.

## Supported runtime scope

This runtime accepts the standard Overworld dimension only: `dimensions` must
be `minecraft:overworld`, and all five remaining scope fields must be `-`.
Custom small-ore bands must stay within `[-64, 320)`; large veins must also
keep their lowest possible layer within that interval. The existing strict
schema additionally limits file size to 1 MiB and each family to 256 rows.

Every referenced material must have actual registered stone, deepslate,
gravel and sand carriers for the requested ore family. Material registration
alone is insufficient. Enabled indicator payloads must also have a supported
`rock_gt` material form. Unsupported entries are rejected rather than accepted
as inert definitions. The parser's bedrock family is not executable by this
package and is rejected by its runtime carrier declaration.

The original four surface-rock variants and the existing material-backed
indicator block retain their identities and persistence formats. Mining
retains the project's recorded self-drop policy for these ore carriers.
