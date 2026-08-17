# T128 semantic resolutions

Only reviewed JSON batches belong here. Each entry resolves one exact T120
`sourceEntryKey` to an evidence-backed terminal state. The generator rejects
unknown keys, duplicate resolutions, unsupported states and missing evidence.

`PARTIALLY_MIGRATED` is an allowed in-progress state but is not terminal and
still fails the T129 gate. It is used when a proven slice exists but the source
entry's complete legacy semantics are not yet covered.

`verifySemanticCoverage` verifies the current in-progress ledger.
`verifyPhase12Coverage` is the T129 gate and intentionally fails until the
summary contains zero `UNREVIEWED` entries.
