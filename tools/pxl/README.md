# tools/pxl — PXL asset-pipeline dev tools

Manual, single-file, **zero-dependency Java 21** development/verification tools for the PXL
asset pipeline (PXL is the committed pixel source format; D191–D194). Run them by hand from the
repository root with the JDK (not on `PATH` here):

```
& "$env:JAVA_HOME\bin\java.exe" tools/pxl/<Tool>.java [args]
```

| Tool | Purpose | Command | Expected output |
| --- | --- | --- | --- |
| `PxlPixelLock.java` | Generates the three D194 ledger tables (`PXL-PIXEL-LOCK.tsv`, `tint-targets.tsv`, `material-family-primary-colours.tsv`) from committed inputs (D191–D194). | `PxlPixelLock.java all` | `lock: 4855 artifact(s)` |
| `VerifyPixelLock.java` | Manual consumer of the pixel lock: recomputes each `PXL-PIXEL-LOCK.tsv` row's D192 alpha-weighted hash from the committed PNG and requires the lock `out` set to equal `targets.tsv` (rejects duplicate/extra/missing rows). Read-only. | `VerifyPixelLock.java` | `pixel-lock: verified=4855 mismatch=0 missing=0 expected=4855 lockRows=4855` |
| `PngAncillaryProbe.java` | Lists PNGs carrying ancillary `iCCP`/`zTXt`/`iTXt` chunks and decodes every file with Java `ImageIO`; any undecodable file fails the run. **Run this before trusting any PNG-wide decode statistic**: a Pillow-based census once mislabelled 10 of these 12 files as "corrupt" while ImageIO decodes all 255 (issue #543). Chunk skipping is bounded, so a truncated file fails fast instead of looping. Read-only. | `PngAncillaryProbe.java [<dir>]` | `files=255 decoded_ok=255 decoded_failed=0` / `ancillary(iCCP/zTXt/iTXt) files=12` |
| `MapVerify.java` | Replays the S3a content-addressed collapse and checks the resolver's own completeness: unique triples = 11,644, artifacts = 745, unique keys and column-5 multiplicity. Read-only. | `MapVerify.java` | `alpha_equal=11644 mismatch=0 missing_artifact=0 missing_source=0 duplicate_triples=0 multiplicity_problems=0`, `triples=11644 artifacts=745` |
| `PngAncillaryProbe.java` | Decodes PNGs with ImageIO (not Pillow) and lists files carrying `iCCP`/`zTXt`/`iTXt` ancillary chunks (issue #543); fails fast on truncated or malformed input. Read-only. | `PngAncillaryProbe.java [dir]` | `files=255 decoded_ok=255 decoded_failed=0`, `ancillary(iCCP/zTXt/iTXt) files=12` |
| `pxl_import.py` | Standard-library PNG → canonical PXL importer (dev aid; D194 point 4). | `python tools/pxl/pxl_import.py <png> <pxl>` | — |

Notes:

- `PxlPixelLock` is the only tool here that writes files (the ledger tables under `docs/archive/reports/data/`); the other Java tools are read-only.
- The **automatic** consumer of the pixel lock is the neoforge test `PxlPixelLockTableTest`, which runs in `:neoforge:test`; `VerifyPixelLock` is its manual, single-file counterpart for a quick local check.
- `MapVerify` and `VerifyPixelLock` re-implement the ~40-line stateless D192 decode on purpose so each stays a self-contained `java tools/pxl/*.java` program; a third consumer should extract it into a shared file.
