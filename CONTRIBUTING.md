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
