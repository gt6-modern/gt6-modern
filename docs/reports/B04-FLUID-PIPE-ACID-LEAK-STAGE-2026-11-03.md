# B04 fluid-pipe acid leakage — implementation in progress

Scope: #575 merged as `29bd5eb6b042aeadefea9a03154ee891b67b78f9`.
Dedicated branch: `agent/dot/b04-acid-leak-20261103`. Parent provided the B00
aggregate-output window; CLAIMS and DECISIONS remain separately coordinated.

Candidate admits acid to catalog pipes, samples once, runs gas/plasma then
16 mB acid, chemical damage/poison and 1/100 corrosion before overtemperature;
corrosion recovers every channel before air replacement, preserving rollback.
Chemical protection uses actual biochem/universal equipment and exact Skeleton.
Chemical death message uses a non-armor-bypassing custom damage type.

Baseline core red log `/workspace/b04-acid-evidence/red.log` records expected
acid admission assertion failures. Focused core and NeoForge tests passed after
implementation (`/workspace/b04-acid-evidence/focused.log`); the native holder
was added after that compilation and is not yet verified. Full build, datagen,
three aggregate outputs, native acceptance and independent review remain pending.
No full GameTest or B04 completion claim; #569 remains independently unresolved.
