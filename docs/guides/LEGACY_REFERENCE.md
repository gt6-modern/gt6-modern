# Legacy GT6 reference

The legacy source is a read-only behavioral specification for GT6 Modern. It
is not a compilation target and must not be mechanically ported into the
modern source tree.

## Pinned source

| Field | Value |
|---|---|
| Repository | `https://github.com/GregTech6/gregtech6.git` |
| Path | `legacy-reference/` |
| Commit | `3703e40308c8c030763fd6297dea8b210d2a77b1` |
| Upstream branch at pin time | `master` |
| Commit subject | `Fixed #159` |

The commit hash, rather than the branch name, is authoritative. Upstream
branch movement must not silently change the project reference.

## Initialize after cloning

If the modern repository was cloned without submodules, run from its root:

```bash
git submodule update --init --recursive
```

Alternatively, initialize it as part of a new clone:

```bash
git clone --recurse-submodules <gt6-modern-repository-url>
```

The submodule is configured as shallow because the pinned commit is the only
revision required for normal behavioral comparison. Fetch additional legacy
history only when a later task explicitly requires it.

## Verify the exact reference

Linux/macOS shell:

```bash
expected=3703e40308c8c030763fd6297dea8b210d2a77b1
actual=$(git -C legacy-reference rev-parse HEAD)
test "$actual" = "$expected"
git submodule status legacy-reference
```

PowerShell:

```powershell
$expected = "3703e40308c8c030763fd6297dea8b210d2a77b1"
$actual = git -C legacy-reference rev-parse HEAD
if ($actual -ne $expected) { throw "Legacy reference mismatch: $actual" }
git submodule status legacy-reference
```

A matching initialized submodule is shown with a leading space before the
commit. A leading `-` means it is not initialized; a leading `+` means its
working tree is at a different commit.

## Read-only rules

- Do not edit or commit inside `legacy-reference/`.
- Do not run the legacy Gradle wrapper as part of the modern build.
- Do not add `legacy-reference/` to a Gradle source set or project include.
- Inspect only the exact files and symbols required by the active porting task.
- Record inspected symbols and migration classifications in
  `docs/reference/LEGACY_MAPPING.md` when a task ports behavior.
- Keep imported code and asset provenance traceable; T002 establishes the
  project-wide licensing/provenance baseline.

## Build isolation

The root `settings.gradle` includes only `core` and `neoforge`.
`legacy-reference/` is therefore outside every modern source set. Run modern
validation only from the GT6 Modern repository root:

```bash
./gradlew test
./gradlew build
```
