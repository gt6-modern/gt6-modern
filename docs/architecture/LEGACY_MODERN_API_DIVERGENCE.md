# Legacy ↔ Modern API divergence (RF / energy, fluids)

This note records where a 1.7.10 GT6 API *shape* differs from the 1.21.1
NeoForge shape for the two boundaries that most often get mis-ported: external
energy (RF/Forge Energy) and fluids. It exists so that a migration never treats
a legacy platform shape as legacy **behavior**.

Behavioral policy is unchanged and lives elsewhere: `docs/architecture/ENERGY_MODEL.md`
(semantic energy model), `docs/reference/DECISIONS.md` D025/D073/D075 (native packet
capability, no Forge Energy collapse), T127C/D072 (fluids), D007/D009
(OreDictionary → `c:` tags). This document only records the API divergence.

Pinned legacy source: `GregTech6/gregtech6` @ `3703e40308c8c030763fd6297dea8b210d2a77b1`.

## 1. External energy: interface identity became capability lookup

| Dimension | GT6-L (1.7.10 Forge) | GT6-M (1.21.1 NeoForge) |
|---|---|---|
| Cross-mod exposure | Implementation of an optional interface. `gregapi/tileentity/energy/ITileEntityEnergyFluxHandler.java:30-33` declares `@Optional.Interface(iface="cofh.api.energy.IEnergyHandler", modid=ModIDs.COFH_API_ENERGY)` and the interface itself `extends ITileEntityEnergy, IEnergyHandler` | Capability registration only. `BlockCapability`/`ItemCapability` is queried per `Direction`; a missing capability is `null`. `@Optional.Interface` does not exist, and interface `instanceof` probing is gone |
| Discovery mechanism | `instanceof` against a hard-coded class list, gated by boolean config flags. `gregapi/tileentity/energy/EnergyCompat.java` probes `cofh.api.energy.IEnergyReceiver`/`IEnergyHandler` (L52/L56/L212/L213/L257/L258), funky locomotion `TilePusher`/`TileBooster` (L43/L109), Galacticraft `IEnergyHandlerGC` (L76/L113/L179) and honours `RF_ENERGY`, `RF_ENERGY_NEW`, `EMIT_EU_AS_RF` | `level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side)` / `...ITEM` on the stack. No class-name list, no global emit switch. Optionality is expressed by the capability being absent, not by a config flag |
| Unit identity | `TD.Energy.REDSTONE_FLUX` is a first-class energy family (`gregapi/data/TD.java:154`), `ALL_RF = {MJ, RF, KU}` (`TD.java:195`), `CS.RF_PER_EU = 4` (`gregapi/data/CS.java:208`), "10 RF = 1 MJ" | One FE amount. There is no RF or MJ family. `4 RF = 1 EU` is not an API constant; any such ratio is a compat-layer convention chosen by this project |
| Transfer semantics | `receiveEnergy(side, int, boolean)` / `extractEnergy`, `int`, caller pushes directly | `IEnergyStorage`: `long`, `canExtract()`/`canReceive()` plus a `simulate` flag on each operation. NeoForge has **no** automatic energy net; whoever moves energy writes the loop, simulate-first |
| Semantic capacity | RF carried only the amount; the GT half of the contract was the separate `ITileEntityEnergy` interface | A single unsigned `long` cannot express `family + side + signed size + count`. This is why `Gt6EnergyHandler` is documented as "native sided GT packet boundary … never Forge Energy" (`docs/reference/DECISIONS.md` D073) |
| Persistence | raw `writeToNBT` with legacy constant keys | versioned schema on the modern side (`PacketEnergySnapshot`, `EnergyMachineState`) |

Modern native boundary for comparison — `neoforge/src/main/java/org/gt6modern/neoforge/energy/Gt6EnergyCapabilities.java`
exposes exactly two custom capabilities, `gt6modern:native_packet_energy`
(`Gt6EnergyHandler`) and `gt6modern:kinetic_push` (`KineticEnergyHandler`).
Nothing in `core`, `neoforge/src/main`, `qa` or `tools` references
`IEnergyStorage`, `Capabilities.EnergyStorage` or `net.neoforged.neoforge.energy`.

The seven native families in `CompleteEnergyCatalog` are EU, RU, KU, HU, CU, LU
and Ignis milliVis. RF/MJ are **not** members, and must not be added: family
membership is a gameplay invariant, not an adapter registration slot.

### Migration consequences

- Do not port `EnergyCompat` as a class tree. It is `REWRITE_PLATFORM` /
  `PHASE_13_COMPAT`; the modern equivalent is an isolated `compat.<modid>`
  adapter that maps a capability amount to `EnergyPacket` with an explicitly
  recorded ratio.
- The legacy global switches (`EMIT_EU_AS_RF`, `RF_ENERGY`, `RF_ENERGY_NEW`)
  have no modern analogue and must not be recreated as config that changes
  energy semantics. Optionality is "capability present / absent".
- `flux_compat` catalogue machines (11001–11161) existing as blocks does **not**
  mean an RF path exists. They expose the native packet capability only;
  receive→convert is not wired (T127F), see `ENERGY_MODEL.md`.

## 2. Fluids: mutable FluidStack + global registry became components + transactions

| Dimension | GT6-L | GT6-M |
|---|---|---|
| Identity | `FluidRegistry` with string names and integer ids (`gregapi/data/FL.java:600`, `FL.java:648`); GT-side aliases `FL` / `MT.x.liquid` | `DeferredRegister` + `ResourceLocation` identity; `FluidType` separated from `Fluid`/`FlowingFluid`, client render properties via the fluid-type client extension |
| Data carrier | Mutable `FluidStack`; tanks serialize with `mFluid.writeToNBT` under a caller-chosen key (`gregapi/fluid/FluidTankGT.java:59` read, `:70`/`:74` write) | Immutable `FluidStack` + `DataComponentPatch`. A component-bearing stack cannot be encoded by the pure-core tank snapshot; that case fails closed (T127E-PORCELAIN-CUP / D115) |
| Interaction | GT `FluidTankGT implements IFluidTank` (`FluidTankGT.java:37`) plus Forge `IFluidHandler`; 373 legacy files import `net.minecraftforge.fluids.*` and mutate state in call order | Capability `Capabilities.FluidHandler.BLOCK/ITEM/ENTITY` with `FluidAction.SIMULATE/EXECUTE`. Already fixed in this repo as `neoforge/fluid/VersionedFluidTank` (`implements IFluidHandler`) + `TransactionalFluidTransfer` (simulate, then execute, rollback on rejection) |
| Amount / units | litres as the GT6 unit, with per-machine physical constants | `1 NeoForge mB = 1 GT6 litre` (already decided); `int` amount ceiling |
| Container equivalence | `FluidContainerRegistry` + `FluidContainerData` (43 call sites, e.g. `gregtech/GT6_Main.java:69-70`, `gregapi/data/FL.java:40`) and `IFluidContainerItem` | item `Capabilities.FluidHandler.ITEM` over data components (T127C/D072); `FluidContainerRegistry` is gone |
| Item equivalence | OreDictionary prefix concatenation | generated `c:` conventional tags, input-equivalence only (D007/D009) |

### Migration consequences

- Keep physical ratios and litre semantics in `core`; keep `FluidStack`,
  components, capabilities and `FluidAction` in `neoforge`. A core type must
  never see a `FluidStack`.
- Never persist a legacy `"Fluid"` NBT subtree as-is. Persist the semantic
  state (fluid identity, amount, and explicitly the component set if it is part
  of the contract) under a versioned schema.
- Every transfer is transactional: simulate first, then execute, and roll back
  to the source on partial rejection. Legacy call-order mutation is not a
  behavior to preserve.

## 3. Checklist for any migration touching these boundaries

1. Classify first: RF/external energy → `REWRITE_PLATFORM` /
   `PHASE_13_COMPAT`; fluids → `TRANSLATE_MODEL` (semantics in `core`,
   representation replaced).
2. Physical constants (`RF_PER_EU`, `STEAM_PER_EU`, `EU_PER_WATER`) are
   behavior and belong in `core` with tests; the legacy host types that carried
   them do not.
3. No flattening of `EnergyPacket` into a FE `long`: that erases KU sign, EU
   voltage/amperage and the HU size-irrelevant rule at once (D025, D073).
4. Prove both environments: with and without the optional mod, the game must
   start and pass (B14 acceptance boundary; formerly B12).
5. Do not promise 1.7.10 NBT compatibility for either boundary; the legacy
   layouts are migration inputs only.
