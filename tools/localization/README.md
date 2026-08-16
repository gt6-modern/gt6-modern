# Legacy GT6 localization importer

This Java 21 development tool parses the `S:key=value` string properties used
by GT6's Forge `GregTech.lang` configuration, removes the legacy optional
`.name` alias, applies the reviewed mapping in
`localization/mappings/legacy_gt6_keys.json`, and emits:

- a partial modern `zh_cn.json` suitable for a translation-only resource pack;
- a deterministic JSON audit report that classifies every parsed input entry.

The pinned TeamNED input is CC BY-NC-SA 4.0. It is deliberately not included in
the base mod. Check out or download the exact pinned file separately, verify its
SHA-256 through the tool, then run from the repository root:

```bash
./gradlew :localization-tools:run --args="\
  --input /path/to/zh_cn.lang \
  --mapping localization/mappings/legacy_gt6_keys.json \
  --catalog neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json \
  --output /path/to/resource-pack/assets/gt6modern/lang/zh_cn.json \
  --report /path/to/migration-report.json"
```

The report includes exact imports/remaps, duplicates, ambiguities, obsolete
keys, missing modern translations, legacy keys with no modern target, and one
classification record per input property. Translation values are represented
by SHA-256 in the report; only the requested output catalog contains them.
