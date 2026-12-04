# tools/pxl — PXL asset-pipeline dev tools

Manual, single-file, **zero-dependency Java 21** development tools, run by hand from the
repository root with the JDK (not on `PATH` here):

```
& "$env:JAVA_HOME\bin\java.exe" tools/pxl/<Tool>.java [args]
```

## Available on `main`

| Tool | Purpose | Command | Expected output |
| --- | --- | --- | --- |
| `PxlPixelLock.java` | Generates the three D194 ledger tables (`PXL-PIXEL-LOCK.tsv`, `tint-targets.tsv`, `material-family-primary-colours.tsv`) from committed inputs (D191–D194). | `PxlPixelLock.java all` | `lock: 4855 artifact(s)` |
| `pxl_import.py` | Standard-library PNG → canonical PXL importer (dev aid; D194 point 4). | `python tools/pxl/pxl_import.py <png> <pxl>` | — |

Notes:

- `PxlPixelLock` is the only tool here that writes files (the ledger tables under `docs/reports/data/`); everything else is read-only.
- The D194 pixel lock has **no committed automatic consumer or test on `main`** yet; until one
  lands, a stale `PXL-PIXEL-LOCK.tsv` is only detected by re-running `PxlPixelLock` by hand.

## Proposed in open PRs (not available on `main` yet)

These are under review and must not be treated as existing capabilities until their PRs merge:

- `MapVerify.java` — replays the S3a `material_family_map.tsv` alpha-weighted equivalence.
- `VerifyPixelLock.java` — recomputes each lock row's D192 hash and fails on drift.
- `PngAncillaryProbe.java` — ImageIO PNG decode plus `iCCP`/`zTXt`/`iTXt` chunk scan (issue #543).
- `PxlPixelLockTableTest` — automatic `:neoforge:test` consumer of the pixel lock.

Commands and expected outputs for these are intentionally omitted: they do not exist on this
branch, so documenting them would be a broken reference.
