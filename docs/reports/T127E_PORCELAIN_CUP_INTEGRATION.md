# T127E Porcelain Cup integration report

Date: 2026-08-27
Task: `T127E-PORCELAIN-CUP-32739`

## Scope

This slice replaces the generic catalog shell for legacy ID 32739 with a dedicated Porcelain Cup block, block entity and portable item-fluid handler. It owns the exact 250 mB state, fluid proof policy, physical NeoForge capability, top-only tap target, strict persistence and lossless item/place/drop transfer.

## Preserved behavior

- Capacity is exactly 250 mB and the material temperature ceiling is 1800 K.
- The cup is liquidproof and magicproof, but not acidproof, gasproof, plasmaproof or powerproof. Unknown and component-bearing placed fluids fail closed before mutation.
- The placed collision envelope is 5..11 on X/Z and 0..11 on Y. Every physical side and unsided access expose the ordinary single-tank capability; the explicit tap-fill contract remains top-only.
- The empty item stacks to 16. A filled item synchronizes `SimpleFluidContent` with `MAX_STACK_SIZE=1`; stacks larger than one reject fluid operations and malformed filled stacks cannot be placed.
- Item contents are copied into the placed block only on sneak placement and are copied back into clone/pick and drops.

## Deliberate modern boundaries

- The pure-core placed snapshot stores fluid ID and amount, not arbitrary platform components. Component-bearing stacks are rejected rather than silently stripped. The portable item handler applies the same admission policy.
- Core tests lock rain-fill and drink eligibility/amount policy. Actual rain ticks, drinking/crop world effects and final multipart cup visuals remain later integration/presentation work.
- Ordinary automation uses NeoForge fluid capability while tap attachment logic uses the explicit `FluidTapFillableHost`; the two access routes intentionally keep their different face rules.

## Verification

- Focused core and NeoForge unit suites pass for definition/state, tank, block entity, registration and portable-component behavior.
- Registered `PorcelainCupGameTests` prove a real catalog item can be filled, rejects malformed and non-sneak placement, places while sneaking, exposes the expected 250 mB block capability and preserves the fluid through the real drop item capability. Unit coverage also proves concurrent handlers reload the shared item component and cannot overwrite a newer state.
- The recursive GameTest lane passes 36/36 tests.

## Remaining scope

Rain and consumption world effects, crop/source interactions, recipes and final art are not claimed by this slice. They may build on the locked policy and portable component without changing the exact 32739 identity or conservation contract.
