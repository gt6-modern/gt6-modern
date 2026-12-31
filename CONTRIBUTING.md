# Contributing to GT6 Modern

[简体中文](CONTRIBUTING.zh-CN.md)

Thank you for improving GT6 Modern. By participating, you agree to the [Code of Conduct](CODE_OF_CONDUCT.md).

## Read first

1. [`AGENTS.md`](AGENTS.md) — mission, architecture boundary, testing and reporting rules.
2. [`docs/plans/PROJECT-DELIVERY-2026-10-03.md`](docs/plans/PROJECT-DELIVERY-2026-10-03.md) — the active delivery packages.
3. [`docs/coordination/CLAIMS.md`](docs/coordination/CLAIMS.md) — claim an existing package row before implementing; scope is recorded in [`docs/coordination/windows/`](docs/coordination/windows/).
4. [`docs/reference/DECISIONS.md`](docs/reference/DECISIONS.md) and [`docs/reference/PARITY_MATRIX.md`](docs/reference/PARITY_MATRIX.md) — recorded decisions and parity status.

## Ground rules

1. `core` is pure Java 21 and must not import `net.minecraft.*`, `net.neoforged.*`, client/render classes or mod APIs. `neoforge` owns platform integration.
2. The pinned legacy GT6 source in `legacy-reference/` is a read-only behavioral specification; never copy or compile it.
3. Claim work in the current claim board first. Do not start a new task, branch or scope without an existing Bxx/MP01 row.
4. Code changes go through a dedicated branch and a pull request with at least one independent review; self-review does not count.
5. Preserve determinism: no serialization from hash iteration order; datagen and generators must be deterministic.
6. Add or update tests with the change. Every non-doc PR states its verification cost (`new @Test`, `new assertions`, `full test/build time`).
7. Update the relevant docs when behavior, decisions or parity change.
8. Add no production runtime dependency; a new release/build tool dependency needs an explicit decision record.

## Before submitting

Review the final diff, including new files, commit messages and attachments. If you use AI, have it run the [self-review](AGENTS.md#self-review-before-handoff) first. Check the result yourself and repeat affected checks after revisions. Record relevant evidence and gaps in the PR.

- **Repository.** Leave out local settings, backups, debugging output and unused patches. Keep required generated assets, their PXL sources, manifests and provenance together.
- **Documentation.** Update the existing guide. Avoid duplicate instructions, personal work logs and unconfirmed claims. Keep required decisions, claim windows, parity records and acceptance evidence in their designated locations.
- **Safeguards.** Check for real failure modes, preserve useful diagnostics and avoid redundant checks or hidden failures. Preserve server authority, payload validation and recovery paths. Explain any new or stricter security restriction, its rationale, affected workflows and compatibility impact. Obtain explicit maintainer approval before implementing it.
- **Scope.** Solve the current problem with the smallest adequate change. Reuse existing logic within the core and NeoForge boundaries. Separate unrelated refactoring. Avoid speculative abstractions, options and dependencies.
- **Commits.** Keep one purpose per commit. Name the component and change. Credit the actual authors, preserving human co-authors, sign-offs, licenses and sources. AI tools and models may change without changing authorship. Omit tool prefixes, AI credits and generation notices.
- **Comments.** Explain non-obvious constraints and trade-offs. Remove boilerplate and stale explanations. Keep legacy references and explanations of intentional behavior differences.
- **Redaction.** Check patches, posts, replies, logs, screenshots and files for credentials, personal data, private paths and addresses. Preserve relevant versions, reproduction steps and sanitized evidence.
- **Directory layout.** Before adding or moving a file, find a similar file and reuse its directory and naming pattern. Keep only project entry points, licenses and repository-wide configuration at the root.
  - Keep domain logic in `core/`, platform integration in `neoforge/` and tests in the owning module’s `src/test/`. Keep PXL sources in `neoforge/src/main/pxl/` and generated resources in their configured output paths. Use lowercase `snake_case` for resource paths. Leave `legacy-reference/` read-only.
  - Follow [the docs map](docs/README.md). Add a `README.md` to every new directory under `docs/`. Keep authorized evidence in `docs/evidence/` and leave `docs/archive/` frozen.
  - Within the approved scope, add a subdirectory only for a distinct purpose. Avoid redundant nesting, parallel trees such as `scripts_v2/` and directories named after a contributor, AI tool or task. Keep temporary reports and local build output out of Git.
  - Before creating a top-level directory, including a hidden one, explain what it will contain and why no existing location fits. Wait for explicit maintainer approval. Describe the change in the PR.
  - After a move or rename, update and verify affected imports, Gradle tasks, resource IDs, manifests and documentation. Search for stale references to the old path.

For questions and design discussions, use a regular issue. Search existing threads, use the [issue forms](https://github.com/gt6-modern/gt6-modern/issues/new/choose) for actionable reports and link related work. See [support](SUPPORT.md) for details.

## Local verification

Use Java 21 and the checked-in Gradle wrapper:

```console
./gradlew test
./gradlew build
```

The full isolated acceptance environment, when available on the Linux build host:

```console
bash qa/run-acceptance.sh
```

The GitHub Actions baseline and the exact merge gates are documented in [`docs/guides/CI.md`](docs/guides/CI.md). Report the commands actually run and any skipped checks truthfully in the pull request.

## Pull requests

Use the [pull request template](.github/PULL_REQUEST_TEMPLATE.md). Explain the scope, link the package row and evidence, list the verification performed, and note documentation and generated-file impact. Governance and merge rules are in [`GOVERNANCE.md`](GOVERNANCE.md).
