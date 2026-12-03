# tools/pxl — PXL asset-pipeline dev tools

Manual, single-file, **zero-dependency Java 21** development tools. None is wired into Gradle
`check`; run them by hand from the repository root with the JDK (not on `PATH` here):

```
& "$env:JAVA_HOME\bin\java.exe" tools/pxl/<Tool>.java [args]
```

| Tool | Purpose | Command | Expected output |
| --- | --- | --- | --- |
| `PxlPixelLock.java` | Generates the three D194 ledger tables (`PXL-PIXEL-LOCK.tsv`, `tint-targets.tsv`, `material-family-primary-colours.tsv`) from committed inputs (D191–D194). | `PxlPixelLock.java all` | `lock: 4855 artifact(s)` |
| `VerifyPixelLock.java` | Consumer: recomputes each `PXL-PIXEL-LOCK.tsv` row's D192 alpha-weighted pixel hash from the committed PNG and fails on drift (closes the "no consumer / silent staleness" gap from AGENTS.md). Read-only. | `VerifyPixelLock.java` | `pixel-lock: verified=4855 mismatch=0 missing=0` |
| `MapVerify.java` | Replays the S3a content-addressed collapse: every `material_family_map.tsv` row's artifact is alpha-weighted-equal (D192) to the pinned legacy original. Read-only. | `MapVerify.java` | `alpha_equal=11644 mismatch=0 missing_artifact=0 missing_source=0` |
| `PngAncillaryProbe.java` | Decodes PNGs with ImageIO (not Pillow) and lists files carrying `iCCP`/`zTXt`/`iTXt` ancillary chunks (issue #543). Read-only. | `PngAncillaryProbe.java [dir]` | `files=255 decoded_ok=255 decoded_failed=0`, `ancillary ... files=12` |
| `pxl_import.py` | Standard-library PNG → canonical PXL importer (dev aid; D194 point 4). | `python tools/pxl/pxl_import.py <png> <pxl>` | — |

Notes:

- `PxlPixelLock` writes the ledger tables; the other Java tools are read-only and change no file.
- The **automatic** consumer of the pixel lock is the neoforge test
  `PxlPixelLockTableTest` (runs in `:neoforge:test`); `VerifyPixelLock` is its manual,
  single-file counterpart for a quick local check.
- `MapVerify`/`VerifyPixelLock` re-implement the ~40-line stateless D192 decode on purpose so
  each stays a self-contained `java tools/pxl/*.java` program; a third consumer should
  extract it into a shared file.
