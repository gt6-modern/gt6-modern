# Compatibility baseline

Compatibility is a release gate, not a late polish task. GT6 Modern compiles
and tests against the oldest explicitly supported NeoForge baseline; newer
NeoForge releases may be used for secondary forward-compatibility checks but
must not silently raise the packaged minimum.

Under the 2026-12-30 delivery numbering (D219), external-mod compatibility is
the mandatory package B14 (formerly the optional B12). "Mandatory" means the
fixed selected compatibility set belongs to the release denominator, not that
every external mod becomes in scope or a hard dependency. Individual
integrations remain runtime-soft: target mods present and absent must both be
validated, and the selected set is fixed at claim time (additions require a
plan change).

## Optimized FPS baseline

The first pinned external baseline is
[Optimized fps](https://modrinth.com/modpack/optimized-fps) for Minecraft
1.21.1:

| Field | Pinned value |
|---|---|
| Modrinth project | `aOOJ2mte` |
| Modrinth version | `8xoAevJv` / `3.1.23` |
| Minecraft | `1.21.1` |
| NeoForge | `21.1.230` |
| Pack SHA-256 | `6d1f0739915f62bdb9f4d2128da25f9fbac5127bcbd2f50658fea3fecc601877` |
| Direct pack JARs | 24 |

The machine-readable pin is
`qa/compatibility/optimized-fps-1.21.1-3.1.23.json`. Every file referenced by
the mrpack is downloaded from its recorded URL and verified against the
recorded size plus SHA-512/SHA-1 before launch.

Run the gate from the Linux graphical QA container:

```bash
bash qa/run-optimized-fps-compatibility.sh
```

The gate requires all of the following:

1. GT6 Modern builds against NeoForge 21.1.230 and packages a
   `[21.1.230,)` dependency range.
2. The pinned pack files and overrides materialize without hash drift.
3. NeoForge's real mod list contains GT6 Modern and the representative
   ModernFix, Lithium, Sodium, Iris, FerriteCore and ImmediatelyFast stack.
4. A real Xvfb/Mesa graphical client joins the isolated server.
5. Direction rendering, wrong-side Steam Bucket feedback, rear steam input,
   authoritative engine NBT and the Crusher menu all pass.
6. Phase 8 Bronze fluid and Brass item pipes render their real reciprocal
   connection state, including a stopped Engine's physical rear port and a
   vanilla chest endpoint.

## Log classification

A pass does not mean that the third-party pack emits zero warnings. The pinned
pack currently logs optional-mixin target misses, ModernFix's wrong-thread
diagnostic for Sodium Dynamic Lights, resource-pack invalid-path messages and
software-OpenGL/audio diagnostics. These messages also occur without a GT6
Modern stack frame and did not prevent the pinned client from loading or
completing the interaction suite.

Compatibility failures are attributed to GT6 Modern only when evidence points
to its metadata, namespace, resources, mixins, event handlers, capabilities or
network protocol. Total `WARN`/`ERROR` line count is retained as diagnostic
context but is not itself a release criterion.

The Phase 8 run completed the five-screenshot suite and every RCON assertion.
The dedicated server and graphical client both loaded GT6 Modern on the pinned
baseline without a GT6 Modern exception or transformer frame. The graphical
client is closed through its real window after evidence capture so termination
noise is not confused with a loading failure.
