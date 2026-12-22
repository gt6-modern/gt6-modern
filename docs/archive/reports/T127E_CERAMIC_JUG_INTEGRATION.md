# T127E Ceramic Jug integration report

Date: 2026-08-27
Task: `T127E-CERAMIC-JUG-32740`

## Scope

This slice replaces the generic catalog shell for legacy ID 32740 with a dedicated Ceramic Jug block, block entity and portable item-fluid handler. It owns the exact 2,000 mB state, inherited proof policy, physical NeoForge capability, top-only tap target, strict persistence and lossless item/place/drop transfer.

## Preserved behavior

- Capacity is exactly 2,000 mB and the Ceramic material temperature ceiling is 2,000 K.
- The jug is liquidproof only. It rejects gas, plasma, acid, magic, power-conducting and over-temperature fluids before mutation.
- The placed collision envelope is 3..13 on X/Z and 0..14 on Y. Every physical side and unsided access expose the ordinary single-tank capability; the explicit tap-fill contract remains top-only.
- The empty item stacks to 16. A filled item synchronizes `SimpleFluidContent` with `MAX_STACK_SIZE=1`; stacks larger than one reject fluid operations and malformed filled stacks cannot be placed.
- Item contents are copied into the placed block only on sneak placement and are copied back into clone/pick and drops.

## Deliberate modern boundaries

- Item and placed persistence retain the complete NeoForge fluid stack, including data components. Pure core represents that platform-specific component set with a deterministic identity token for mixing checks.
- Core tests lock rain filling, source pickup, crop watering and top-face 250 mB drinking policy. Their world-side effects, recipes and final multipart jug visuals remain later integration or presentation work.
- Ordinary automation uses NeoForge fluid capability while tap attachment logic uses the explicit `FluidTapFillableHost`; the two access routes intentionally keep their different face rules.

## Verification

- Focused core and NeoForge unit suites pass for definition/state, tank, block entity, registration, portable-component behavior and the registered fluid-policy matrix.
- Registered `CeramicJugGameTests` prove a real catalog item can retain component-bearing fluid, rejects malformed and non-sneak placement, places while sneaking, exposes the expected block capabilities and preserves the full fluid identity through the real drop item capability.
- Unit coverage proves concurrent item handlers reload their shared component before every operation and malformed machine-bound NBT cannot replace valid in-memory contents.
- The recursive GameTest lane passes 37/37 tests.

## Remaining scope

Rain, drinking, crop and source-fluid world effects, recipes and final art are not claimed by this slice. They may build on the locked core policy and portable component without changing the exact 32740 identity or conservation contract.
