## Summary

<!-- Review the full diff and attachments against AGENTS.md before requesting review.
     If you use AI, have it check and fix its own changes first. Recheck revisions.
     Explain placement changes. For new top-level directories, give the rationale and maintainer approval. For moves or renames, report how you checked references to the old paths.
     Credit human authors, omit AI signatures and redact private data.
     Link the issue or discussion if applicable. Report remaining gaps below. -->

<!-- What does this change and why? Link the package row from docs/coordination/CLAIMS.md. -->

## Scope / package

- Package row: <!-- e.g. B04; or "docs-only" / "governance" -->
- Related issues / reports: <!-- Link current authorized reports in docs/evidence/reports/ or cite frozen history in docs/archive/. -->
- Architecture note (required for code): legacy invariants found, what belongs in `core`, what belongs in `neoforge`, intentional differences.

## Verification evidence

- [ ] `./gradlew test` (or the narrower task actually run: )
- [ ] `./gradlew build` (or state why it was not run)
- [ ] `python tools/docs/check_markdown_links.py` (docs changes)
- [ ] `python -m unittest discover -s tools/github -p "test_*.py"` (governance changes)

Verification cost (non-doc PRs): `new @Test: N` · `new assertions: M` · `full test/build time: T`

Generated-file impact (`origin/main...HEAD`): expected: N · to-confirm: M · reason: 

## Documentation and governance

- [ ] Affected docs updated (`docs/reference/DECISIONS.md`, `PARITY_MATRIX.md`, `LEGACY_MAPPING.md`, architecture/guides)
- [ ] Governance snapshot / settings updated together, if rules or merge options changed
- [ ] No production runtime dependency added

## Checklist

- [ ] I read `AGENTS.md` and the active plan, and claimed the scope in `docs/coordination/CLAIMS.md` (code changes).
- [ ] An independent reviewer has been requested; I do not count my own review.
- [ ] Legacy reference: pinned commit `3703e40308c8c030763fd6297dea8b210d2a77b1` remains untouched read-only input.
