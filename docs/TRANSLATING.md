# Translating GT6 Modern

`en_us` is the canonical catalog. Simplified Chinese (`zh_cn`) is kept complete
in the base mod; other locales may be partial and may ship as resource packs.
Translation text never defines a material, recipe or registry identity.

## Contributing a base-catalog change

1. Change the reviewed human value or the explicit translation source, not a
   generated JSON file in isolation.
2. Save UTF-8 without changing the stable translation key.
3. Preserve every indexed placeholder such as `%1$s` and `%2$s`; a locale may
   reorder placeholders but may not add or remove them.
4. Run datagen and both migration verifiers:

   ```bash
   ./gradlew :neoforge:runData
   ./gradlew :migration-tools:verifyLegacyInventory
   ./gradlew :migration-tools:verifyReviewedContent
   ./gradlew clean test build
   ```

5. Review `migration/generated/localization-qa.json` and
   `bulk-translation-diff.json`. Missing, stale, collision or placeholder issue
   arrays must be empty for the base `en_us`/`zh_cn` catalogs.

Do not paste community values into the LGPL base catalog unless their license
and distribution decision are documented. The current community reconciliation
stores reviewed key mappings only; it does not bundle CC-BY-NC-SA text.

## Translation-only resource pack

Create this normal Minecraft resource layout:

```text
my-gt6-language-pack/
  pack.mcmeta
  assets/gt6modern/lang/<locale>.json
```

The JSON may contain only the keys translated by the pack. Minecraft falls back
to `en_us` for missing entries. Zip the directory contents so `pack.mcmeta` is
at the archive root, place it in the client's `resourcepacks` directory and
enable it from the normal Resource Packs screen. No Java code or server mod is
required.

## Review checklist

- terminology matches existing material, form, energy and machine vocabulary;
- item names are natural whole phrases, not forced word-by-word concatenation;
- capitalization and punctuation are consistent within the locale;
- placeholders and formatting codes match the canonical value;
- generated missing/stale reports are empty for a complete locale;
- the language can be selected in a real client without missing-key text.
