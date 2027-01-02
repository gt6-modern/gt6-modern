// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.EnergyConverterLogic;
import org.gt6modern.core.machine.ElectricHeaterActivity;
import org.gt6modern.core.machine.ElectricEngineLogic;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/**
 * P12-E06 S4: world endpoint for the packet-to-packet energy converters
 * ({@code TileEntityBase10EnergyConverter}, pinned 3703e403). Every non-front
 * side accepts packets of the input family through legacy {@code doInject}
 * ({@code TE_Behavior_Energy_Stats}: no minimum gate, per-tick window up to
 * {@code inRec * 2}, storage ceiling {@code inRec * 2}; an over-window packet
 * reports consumed and trips the overload counter — 100 tolerated strikes that
 * dump the capacitor, then the machine breaks). Every tick one conversion pass
 * ({@link EnergyConverterLogic}, the {@code TE_Behavior_Energy_Converter}
 * port) runs: the converted offer is pushed to the front neighbour at
 * {@code tOutput * mFactor} per {@code mMultiplier} packets, storage is
 * deducted conservatively ({@code units(emitted*tOutput, outRec*mult, inRec, T)})
 * unless waste-energy mode drains the input maximum instead.
 *
 * <p>Covered here: Electric Heater (EU→HU), Electric Engine (EU→KU), Electric
 * Motor (EU→RU), Electric Dynamo (RU→EU), Thermoelectric Cooler (EU→CU),
 * Electric Transformer (EU→EU V[i+1]→V[i]), Long Distance Transformer (EU→EU),
 * Rotation Engine (RU→KU V[i]→V[i]/2) and Transformer Gearbox (RU→RU V[i]→V[i-1]).
 * The electric electromagnet uses the existing supplemental MU receiver identity:
 * four non-axis input sides, positive front and negative opposite output, with
 * one source waste drain per conversion pass. Electric engines use their own
 * rear-only paid single-pulse piston cycle instead of the generic conversion.
 * Rotation Engines use the source lateral RU/axial KU bipolar conversion,
 * with opposite output signs changing every sixteen local natural ticks.</p>
 */
public final class EnergyConverterBlockEntity extends CoveredEnergyBlockEntity {
    private static final String DATA = "gt6modern_energy_converter";
    private static final int SCHEMA_VERSION = 1;
    private static final EnergyTypeId MAGNETIC = EnergyTypeId.gt6Modern("mu");
    private static final Logger LOGGER = LoggerFactory.getLogger("gt6modern.energy_converter");

    private final ConverterParams params;
    private final EnergyConverterLogic logic;
    private final EnergyConverterLogic reverseTransformerLogic;
    private final boolean electricHeater;
    private final boolean bipolarMagnet;
    private final boolean electricEngine;
    private final boolean rotationEngine;
    private final boolean thermoelectricCooler;
    private final boolean electricDynamo;
    private final boolean electricLaserAbsorber;
    private final boolean electricCo2Laser;
    private final boolean quantumEnergizer;
    private final boolean electricMotor;
    private final boolean electricTransformer;
    private final boolean transformerGearbox;
    private final boolean longDistanceEndpoint;
    private LongDistanceEndpointLegacyEscrow longDistanceLegacyEscrow;
    private boolean signedNegativeInput;
    private boolean motorReversed;
    private boolean transformerReversed;
    private boolean gearboxReversed;
    private ElectricEngineLogic.State engineState = ElectricEngineLogic.initial();
    private boolean engineEmitting;
    private long engineTimer;
    // Legacy Base02AdjacentTEBuffer local timer: transient, starts at zero on creation/load.
    private long rotationTimer;
    private long heaterActivityHistory;
    private long storage;
    private int mode;
    private boolean stopped;
    private int overloadStrikes;
    private long totalEmittedUnits;

    @Override
    public void setMachineOn(boolean on) {
        if (stopped != !on) {
            stopped = !on;
            setChanged();
        }
    }

    public EnergyConverterBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.ENERGY_CONVERTER.get(), pos, blockState);
        MachineCatalogEntry entry = ((EnergyConverterBlock) blockState.getBlock()).entry();
        params = paramsFor(entry);
        electricHeater = ElectricHeaterActivity.supports(entry.legacyId(), entry.legacyClass());
        bipolarMagnet = isElectricElectromagnet(entry);
        electricEngine = isElectricEngine(entry);
        rotationEngine = isRotationEngine(entry);
        thermoelectricCooler = isThermoelectricCooler(entry);
        electricDynamo = isElectricDynamo(entry);
        electricLaserAbsorber = isElectricLaserAbsorber(entry);
        electricCo2Laser = isElectricCo2Laser(entry);
        quantumEnergizer = isQuantumEnergizer(entry);
        electricMotor = isElectricMotor(entry);
        electricTransformer = isElectricTransformer(entry);
        transformerGearbox = isTransformerGearbox(entry);
        longDistanceEndpoint = isLongDistanceEndpoint(entry);
        longDistanceLegacyEscrow = longDistanceEndpoint ? LongDistanceEndpointLegacyEscrow.empty(machineId()) : null;
        if (params == null) {
            throw new IllegalArgumentException("not a packet-to-packet converter: " + entry.legacyClass()
                + " " + entry.legacyId());
        }
        logic = new EnergyConverterLogic(params.inRec(), params.outRec(), params.outRec() / 2,
            params.outRec() * 2, params.multiplier(), params.limitConsumption(), params.wasteEnergy());
        reverseTransformerLogic = electricTransformer || transformerGearbox
            ? new EnergyConverterLogic(params.inRec(), params.inRec(), params.inRec() * 3 / 4,
                params.inRec() * 2, 1, electricTransformer, transformerGearbox) : null;
    }

    /** Whether this catalog identity routes to the dedicated packet-to-packet converter BE. */
    public static boolean isPacketConverter(MachineCatalogEntry entry) {
        return paramsFor(entry) != null;
    }

    /** Legacy NBT pair (NBT_ENERGY_ACCEPTED / NBT_ENERGY_EMITTED) per converter family. */
    private record ConverterParams(EnergyTypeId inType, EnergyTypeId outType, long inRec, long outRec,
                                   long multiplier, boolean wasteEnergy, boolean limitConsumption) {
    }

    private static ConverterParams params(MachineCatalogEntry entry, EnergyTypeId inType,
                                          EnergyTypeId outType, boolean wasteEnergy) {
        return new ConverterParams(inType, outType, entry.input(), Long.parseLong(entry.output()), 1,
            wasteEnergy, false);
    }

    private static boolean isElectricElectromagnet(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityMagnetElectric")
            && entry.legacyId() >= 10031 && entry.legacyId() <= 10035;
    }

    private static boolean isElectricEngine(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityEngineElectric")
            && entry.legacyId() >= 10011 && entry.legacyId() <= 10015;
    }

    private static boolean isRotationEngine(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityEngineRotation")
            && rotationEngineTier(entry.legacyId()) >= 0;
    }

    private static boolean isElectricDynamo(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityDynamoElectric")
            && entry.legacyId() >= 10111 && entry.legacyId() <= 10115;
    }

    private static boolean isElectricMotor(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityMotorElectric")
            && entry.legacyId() >= 10021 && entry.legacyId() <= 10025;
    }

    private static boolean isLongDistanceEndpoint(MachineCatalogEntry entry) {
        return entry.legacyId() >= 10064 && entry.legacyId() <= 10068
            && entry.legacyClass().equals("MultiTileEntityLongDistanceTransformer");
    }

    private static boolean isElectricTransformer(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityTransformerElectric")
            && entry.legacyId() >= 10040 && entry.legacyId() <= 10048;
    }

    private static boolean isTransformerGearbox(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityTransformerRotation")
            && rotationTransformerTier(entry.legacyId()) >= 0;
    }

    private boolean gearboxAcceptsFrom(Direction side) {
        if (!transformerGearbox || side == null || !connectionAllowed(side)) return false;
        Direction front = getBlockState().getValue(BlockStateProperties.FACING);
        return side == (gearboxReversed ? front.getOpposite() : front);
    }

    private long gearboxMinimumInput() {
        long lowMinimum = params.outRec() / 2;
        return gearboxReversed ? (lowMinimum <= 8 ? 1 : lowMinimum)
            : (params.inRec() <= 16 ? 1 : params.inRec() / 2);
    }

    public boolean isElectricTransformer() {
        return electricTransformer;
    }

    public boolean transformerAcceptsFrom(Direction side) {
        if (!electricTransformer || side == null || !connectionAllowed(side)) return false;
        Direction front = getBlockState().getValue(BlockStateProperties.FACING);
        return transformerReversed ? side != front : side == front;
    }

    long transformerMinimumInput() {
        long normalOutputMin = params.outRec() / 2;
        return transformerReversed ? (normalOutputMin <= 8 ? 1 : normalOutputMin) : params.inRec() / 2;
    }

    private boolean preservesPaidInputSign() {
        return electricDynamo || electricMotor || electricTransformer || transformerGearbox;
    }

    /** Legacy Base11Motor: a successful paid direction change discards the old capacitor. */
    ItemInteractionResult useMotorTool(ItemStack held, Player player, InteractionHand hand, BlockHitResult hit) {
        return electricMotor ? useDirectionTool(held, player, hand, hit) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    ItemInteractionResult useDirectionTool(ItemStack held, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!electricMotor && !electricTransformer && !transformerGearbox) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        String action = ToolItemStateAdapter.supportsAction(held, "monkeywrench") ? "monkeywrench"
            : ToolItemStateAdapter.supportsAction(held, "magnifyingglass") ? "magnifyingglass" : null;
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level == null) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!motorToolAuthorized(player, held, hand, hit)) return ItemInteractionResult.FAIL;
        ItemStack original = held.copy();
        var before = motorToolSnapshot();
        boolean reverse = action.equals("monkeywrench");
        var prepared = ToolItemStateAdapter.prepareUse(held, action, reverse ? 10000 : 1, level.random);
        if (prepared.isEmpty() || !motorToolAuthorized(player, held, hand, hit)
            || !ItemStack.matches(original, held) || !before.equals(motorToolSnapshot())) {
            return ItemInteractionResult.FAIL;
        }
        if (reverse) {
            storage = 0;
            if (electricTransformer) transformerReversed = !transformerReversed;
            else if (transformerGearbox) gearboxReversed = !gearboxReversed;
            else motorReversed = !motorReversed;
            setChanged();
            level.invalidateCapabilities(worldPosition);
            if (electricTransformer || transformerGearbox) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            }
        }
        ToolItemStateAdapter.write(held, prepared.orElseThrow());
        player.getInventory().setChanged();
        player.displayClientMessage(Component.translatable(
            electricTransformer || transformerGearbox ? "message.gt6modern.electric_transformer."
                + ((transformerGearbox ? gearboxReversed : transformerReversed) ? "reversed" : "normal")
                : "message.gt6modern.electric_motor." + (motorReversed ? "counterclockwise" : "clockwise")), false);
        return ItemInteractionResult.SUCCESS;
    }

    private boolean motorToolAuthorized(Player player, ItemStack held, InteractionHand hand, BlockHitResult hit) {
        return !isRemoved() && level.getBlockEntity(worldPosition) == this && player.level() == level
            && !player.isSpectator() && player.mayBuild() && hit.getBlockPos().equals(worldPosition)
            && level.mayInteract(player, worldPosition) && player.mayUseItemAt(worldPosition, hit.getDirection(), held)
            && player.getItemInHand(hand) == held;
    }

    private record MotorToolSnapshot(BlockState state, long storage, int mode, boolean stopped,
        int overloadStrikes, long totalEmitted, boolean negativeInput, boolean reversed) {}
    private MotorToolSnapshot motorToolSnapshot() {
        return new MotorToolSnapshot(getBlockState(), storage, mode, stopped, overloadStrikes, totalEmittedUnits,
            signedNegativeInput, transformerGearbox ? gearboxReversed : electricTransformer ? transformerReversed : motorReversed);
    }

    static long motorSignedOutput(long output, boolean negativeInput, boolean reversed) {
        return negativeInput ^ reversed ? -output : output;
    }

    /** MultiTileEntityEngineRotation.doConversion L36: BACK positive first, then FRONT. */
    static long rotationFrontSignedOutput(long output, long localTimer) {
        return localTimer % 32 < 16 ? -output : output;
    }

    private static boolean isThermoelectricCooler(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityCoolerElectric")
            && entry.legacyId() >= 10161 && entry.legacyId() <= 10165;
    }

    private static boolean isElectricLaserAbsorber(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityLaserAbsorberElectric")
            && entry.legacyId() >= 10151 && entry.legacyId() <= 10155;
    }

    private static boolean isQuantumEnergizer(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityQuantumEnergizerLaser")
            && entry.legacyId() >= 10121 && entry.legacyId() <= 10125;
    }

    private static boolean isElectricCo2Laser(MachineCatalogEntry entry) {
        return entry.legacyClass().equals("MultiTileEntityLaserElectric")
            && entry.legacyId() >= 10101 && entry.legacyId() <= 10105;
    }

    /** Per-legacy registration tables (Loader_MultiTileEntities pinned 3703e403). */
    private static ConverterParams paramsFor(MachineCatalogEntry entry) {
        int legacyId = entry.legacyId();
        return switch (entry.legacyClass()) {
            case "MultiTileEntityHeaterElectric" -> params(entry, StarterEnergyTypes.ELECTRICITY, StarterEnergyTypes.HEAT, true);
            case "MultiTileEntityMagnetElectric" -> isElectricElectromagnet(entry)
                ? params(entry, StarterEnergyTypes.ELECTRICITY, MAGNETIC, true) : null;
            case "MultiTileEntityEngineElectric" -> params(entry, StarterEnergyTypes.ELECTRICITY, StarterEnergyTypes.KINETIC_PUSH, true);
            case "MultiTileEntityMotorElectric" -> params(entry, StarterEnergyTypes.ELECTRICITY, StarterEnergyTypes.KINETIC_ROTATION, true);
            case "MultiTileEntityDynamoElectric" -> params(entry, StarterEnergyTypes.KINETIC_ROTATION, StarterEnergyTypes.ELECTRICITY, true);
            case "MultiTileEntityCoolerElectric" -> params(entry, StarterEnergyTypes.ELECTRICITY, StarterEnergyTypes.CRYO, true);
            // Electric CO2 Laser L929-935 (10101-10105): EU in, LU out; Laser Absorber
            // L975-981 (10151-10155): LU in, EU out. Both register NBT_WASTE_ENERGY, T.
            case "MultiTileEntityLaserElectric" -> params(entry, StarterEnergyTypes.ELECTRICITY, StarterEnergyTypes.LIGHT, true);
            case "MultiTileEntityLaserAbsorberElectric" -> params(entry, StarterEnergyTypes.LIGHT, StarterEnergyTypes.ELECTRICITY, true);
            case "MultiTileEntityQuantumEnergizerLaser" -> isQuantumEnergizer(entry)
                ? params(entry, StarterEnergyTypes.LIGHT, StarterEnergyTypes.QUANTUM, true) : null;
            // Electric Transformer L881-889: tiers 10040+i take V[i+1] in and emit V[i] out.
            case "MultiTileEntityTransformerElectric" -> {
                int tier = legacyId - 10040;
                if (tier < 0 || tier > 8) yield null;
                yield new ConverterParams(StarterEnergyTypes.ELECTRICITY, StarterEnergyTypes.ELECTRICITY,
                    LegacyVoltages.V[tier + 1], LegacyVoltages.V[tier], LegacyVoltages.V[tier + 1] / LegacyVoltages.V[tier],
                    false, true);
            }
            // Long Distance Transformer L905-909: 10064+k is the symmetric V[4+k] endpoint.
            case "MultiTileEntityLongDistanceTransformer" -> {
                int tier = legacyId - 10064;
                if (tier < 0 || tier > 4) yield null;
                long voltage = LegacyVoltages.V[tier + 4];
                yield new ConverterParams(StarterEnergyTypes.ELECTRICITY, StarterEnergyTypes.ELECTRICITY,
                    voltage, voltage, 1, false, false);
            }
            // Rotation Engine: material tier drives V[i] in, V[i]/2 out (wooden = tier 0).
            case "MultiTileEntityEngineRotation" -> {
                int tier = rotationEngineTier(legacyId);
                if (tier < 0) yield null;
                yield new ConverterParams(StarterEnergyTypes.KINETIC_ROTATION, StarterEnergyTypes.KINETIC_PUSH,
                    LegacyVoltages.V[tier], LegacyVoltages.V[tier] / 2, 1, true, false);
            }
            // Transformer Gearbox: V[i] in, V[i-1] out at multiplier 4 (wooden: V[0] in, 2 out).
            case "MultiTileEntityTransformerRotation" -> {
                int tier = rotationTransformerTier(legacyId);
                if (tier < 0) yield null;
                yield new ConverterParams(StarterEnergyTypes.KINETIC_ROTATION, StarterEnergyTypes.KINETIC_ROTATION,
                    LegacyVoltages.V[tier], tier == 0 ? 2 : LegacyVoltages.V[tier - 1], 4, true, false);
            }
            default -> null;
        };
    }

    private static int rotationEngineTier(int legacyId) {
        return switch (legacyId) {
            case 24807 -> 0;
            case 24777, 24787, 24797, 24817 -> 1;
            case 24827 -> 2;
            case 24837 -> 3;
            case 24847 -> 4;
            case 24857 -> 5;
            case 24867 -> 6;
            case 24877 -> 7;
            case 24887 -> 8;
            case 24897 -> 9;
            default -> -1;
        };
    }

    private static int rotationTransformerTier(int legacyId) {
        return switch (legacyId) {
            case 24808 -> 0;
            case 24778, 24788, 24798, 24818 -> 1;
            case 24828 -> 2;
            case 24838 -> 3;
            case 24848 -> 4;
            case 24858 -> 5;
            case 24868 -> 6;
            case 24878 -> 7;
            case 24888 -> 8;
            case 24898 -> 9;
            default -> -1;
        };
    }

    public long storageEnergy() {
        return storage;
    }

    /** Server contact projection, scoped to the exact source electric heaters. */
    float heaterContactDamage() {
        return electricHeater && !isRemoved()
            ? ElectricHeaterActivity.contactDamage(heaterActivityHistory, stopped, params.outRec()) : 0F;
    }

    private void updateHeaterActivity(boolean canEmit) {
        if (!electricHeater) return;
        long next = ElectricHeaterActivity.nextHistory(heaterActivityHistory, canEmit);
        if (heaterActivityHistory != next) {
            heaterActivityHistory = next;
            setChanged();
        }
    }

    public boolean emitsEnergyTo(EnergyTypeId type, Direction side) {
        Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
        if (transformerGearbox) {
            return side == (gearboxReversed ? facing : facing.getOpposite())
                && StarterEnergyTypes.KINETIC_ROTATION.equals(type) && connectionAllowed(side);
        }
        if (electricTransformer) {
            return side != null && StarterEnergyTypes.ELECTRICITY.equals(type) && connectionAllowed(side)
                && (transformerReversed ? side == facing : side != facing);
        }
        if (thermoelectricCooler) {
            return side != null && connectionAllowed(side)
                && (side == facing && StarterEnergyTypes.CRYO.equals(type)
                    || side == facing.getOpposite() && StarterEnergyTypes.HEAT.equals(type));
        }
        if (longDistanceEndpoint) {
            // Pinned LongDistance isOutput: source BACK alone advertises EU.
            return side == facing.getOpposite() && StarterEnergyTypes.ELECTRICITY.equals(type)
                && connectionAllowed(side);
        }
        return side != null && params.outType().equals(type)
            && (side == facing || (bipolarMagnet || rotationEngine) && side == facing.getOpposite())
            && connectionAllowed(side);
    }

    public long totalEmittedUnits() {
        return totalEmittedUnits;
    }

    public long inputRecommended() {
        return params.inRec();
    }

    public long storageCapacity() {
        // LongDistance is a relay, not a local capacitor. The inert old-world
        // compatibility payload is deliberately not exposed as active EU.
        return longDistanceEndpoint ? 0 : params.inRec() * 2;
    }

    /**
     * Native packet receiver boundary: input family on every side but FRONT
     * (legacy {@code isInput: aSide != mFacing}); FRONT emits only.
     * Electric bipolar magnets instead emit on both faces of the facing axis.
     * Rotation Engines expose only the four lateral RU receiving ports and emit KU on both axial faces.
     * Electric engines, electric dynamos and the five electric laser absorbers accept from the rear only; Thermoelectric Coolers accept
     * lateral EU and emit CU at the front, HU at the rear.
     */
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
        if (longDistanceEndpoint) {
            // Theoretical source FRONT only. No validated linked graph exists
            // in this scoped endpoint implementation, so even a previously
            // obtained legal handler cannot accept or store a local packet.
            if (side != facing || !connectionAllowed(side)) return null;
            return new Gt6EnergyHandler() {
                @Override public EnergyTypeId energyType() {
                    return StarterEnergyTypes.ELECTRICITY;
                }

                @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                    // A future true relay must revalidate the current face,
                    // stopped state and loaded matching target before forwarding.
                    // There is deliberately no fallback to generic converter storage.
                    return new EnergyReception(0, 0, false);
                }
            };
        }
        if (transformerGearbox && !gearboxAcceptsFrom(side)) return null;
        if ((electricEngine || electricDynamo || electricLaserAbsorber || quantumEnergizer) && side != facing.getOpposite()) return null;
        if ((thermoelectricCooler || rotationEngine) && (side == null || side.getAxis() == facing.getAxis())) return null;
        if (side != null && !connectionAllowed(side)) return null;
        return new Gt6EnergyHandler() {
            @Override
            public EnergyTypeId energyType() {
                return params.inType();
            }

            @Override
            public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                Direction currentFacing = getBlockState().getValue(BlockStateProperties.FACING);
                if (level == null || level.isClientSide || side == null
                    || (transformerGearbox
                        ? isRemoved() || level.getBlockEntity(worldPosition) != EnergyConverterBlockEntity.this || !gearboxAcceptsFrom(side)
                        : electricTransformer ? !transformerAcceptsFrom(side) : side == currentFacing)
                    || ((electricEngine || electricDynamo) && side != currentFacing.getOpposite())
                    || ((electricLaserAbsorber || quantumEnergizer) && (isRemoved() || level.getBlockEntity(worldPosition) != EnergyConverterBlockEntity.this
                        || side != currentFacing.getOpposite()))
                    || (bipolarMagnet && side == currentFacing.getOpposite())
                    || (rotationEngine && (isRemoved() || level.getBlockEntity(worldPosition) != EnergyConverterBlockEntity.this
                        || side.getAxis() == currentFacing.getAxis()))
                    || (thermoelectricCooler && side.getAxis() == currentFacing.getAxis()) || !connectionAllowed(side)
                    || !packet.energyType().equals(params.inType())) {
                    return new EnergyReception(0, storage, false);
                }
                return receiveFromNeighbour(packet, simulate);
            }
        };
    }

    /** Legacy {@code TE_Behavior_Energy_Stats.doInject} + the base-class overload handler. */
    private EnergyReception receiveFromNeighbour(EnergyPacket packet, boolean simulate) {
        // Legacy isEnergyAcceptingFrom: mStopped blocks current input admission in both
        // the probe and the real write, before the overload/storage branches. The
        // buffered conversion pass (see serverTick / L106-121 doConversion) runs every
        // server tick regardless of mStopped, so a stopped converter still emits and,
        // in waste-energy mode, drains its buffer without a sink.
        if (stopped) return new EnergyReception(0, storage, false);
        long size = packet.absoluteSize();
        long amount = packet.packetCount();
        // Electric Engine inherits TileEntityBase01Root.doEnergyInjection:
        // a legal rear subminimum offer reports consumed without storing charge.
        if (electricEngine && size < params.inRec() / 2) return new EnergyReception(amount, storage, false);
        // Exact electric laser absorber: source Base01Root consumes legal nonzero
        // subminimum LU offers without crediting the existing paid capacitor.
        if ((electricLaserAbsorber || quantumEnergizer) && size < params.inRec() / 2) return new EnergyReception(amount, storage, false);
        // Electric CO2 Laser inherits the same consumed-but-unstored subminimum contract,
        // including when a valid earlier EU payment is already buffered.
        if (electricCo2Laser && size < params.inRec() / 2) return new EnergyReception(amount, storage, false);
        // Source Base01Root consumes subminimum offers on a legal side without storing energy.
        if (electricTransformer && size < transformerMinimumInput()) return new EnergyReception(amount, storage, false);
        if (transformerGearbox && size < gearboxMinimumInput()) return new EnergyReception(amount, storage, false);
        if (size > params.inRec() * 2) {
            // TileEntityBase10EnergyConverter.overload: 100 tolerated strikes dump the
            // capacitor; afterwards the machine breaks. The probe reports the offer consumed.
            if (!simulate) {
                if (overloadStrikes < 100) {
                    overloadStrikes++;
                    storage = 0;
                    setChanged();
                } else {
                    level.destroyBlock(worldPosition, false);
                    level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(),
                        SoundSource.BLOCKS, 1, 1);
                }
            }
            return new EnergyReception(amount, storage, true);
        }
        if (storage >= storageCapacity()) return new EnergyReception(0, storage, false);
        long tInput = Math.min(storageCapacity() - storage, Math.multiplyExact(size, amount));
        long consumed = Math.min(amount, tInput / size + (tInput % size != 0 ? 1 : 0));
        if (!simulate && consumed > 0) {
            storage += consumed * size;
            // Source Dynamo/default Motor sign is transient. Unlike the legacy pre-admission
            // flag, a rejected or non-stored offer must not change paid output.
            if (preservesPaidInputSign()) signedNegativeInput = packet.signedSize() < 0;
            setChanged();
        }
        return new EnergyReception(consumed, storage, false);
    }

    /** Legacy onTick2: one conversion pass per tick with the front neighbour as emission target. */
    public static void serverTick(Level level, BlockPos pos, BlockState blockState, EnergyConverterBlockEntity converter) {
        if (level.isClientSide) return;
        converter.refreshAttachmentHostState(level, pos);
        converter.refreshMachineControl();
        // LongDistance has no local conversion pass. The old paid escrow
        // remains inert, and the separate linked graph is not implemented here.
        if (converter.longDistanceEndpoint) return;
        if (converter.electricEngine) {
            converter.tickElectricEngine(level, pos, blockState.getValue(BlockStateProperties.FACING));
            return;
        }
        long before = converter.storage;
        EnergyConverterLogic activeLogic = (converter.electricTransformer && converter.transformerReversed
            || converter.transformerGearbox && converter.gearboxReversed) ? converter.reverseTransformerLogic : converter.logic;
        // Rotation Engine needs the source local age, even across idle ticks.
        // All other existing converter timing paths remain unchanged.
        long conversionTimer = converter.rotationEngine ? ++converter.rotationTimer : level.getGameTime();
        EnergyConverterLogic.ConversionResult result =
            activeLogic.convert(converter.storage, converter.mode, conversionTimer);
        // Source mActivity.mActive is doConversion's return (mCanEmitEnergy),
        // not accepted packets: even a neighbourless waste pass can be hot.
        converter.updateHeaterActivity(result.canEmit());
        if (result.overloaded()) {
            // Base-class doConversion overload path: dump the capacitor (the strike
            // counter in receiveFromNeighbour guards the destructive escalation).
            converter.storage = 0;
            converter.setChanged();
            return;
        }
        // convert() returns the pass-end storage with the waste drain already applied;
        // the emission deduction happens here against that value (legacy doConversion).
        long passEnd = result.storageEnergy();
        if (result.canEmit() && result.outputUnits() > 0) {
            Direction facing = blockState.getValue(BlockStateProperties.FACING);
            if (converter.thermoelectricCooler) {
                // Source doTwinType: both thermal families use unit-sized packets.
                // The single conversion pass has already applied the source waste debit.
                long count = result.outputUnits() * converter.params.multiplier();
                long cold = converter.emitPacket(level, pos, facing,
                    new EnergyPacket(StarterEnergyTypes.CRYO, 1, count));
                long heat = converter.emitPacket(level, pos, facing.getOpposite(),
                    new EnergyPacket(StarterEnergyTypes.HEAT, 1, count));
                converter.totalEmittedUnits += cold + heat;
            } else if (converter.quantumEnergizer) {
                // The modern QU receiver normalizes packet size to one. Encode the
                // converted energy as whole unit packets, and count only accepted units.
                // Source waste drains the paid LU independently of receiver acceptance.
                long count = result.outputUnits() * converter.params.multiplier();
                long accepted = converter.emitPacket(level, pos, facing,
                    new EnergyPacket(StarterEnergyTypes.QUANTUM, 1, count));
                converter.totalEmittedUnits += accepted;
            } else {
                long signedOutput = converter.rotationEngine
                    ? rotationFrontSignedOutput(result.outputUnits(), converter.rotationTimer)
                    : converter.electricMotor
                        ? motorSignedOutput(result.outputUnits(), converter.signedNegativeInput, converter.motorReversed)
                        : (converter.electricDynamo || converter.electricTransformer || converter.transformerGearbox) && converter.signedNegativeInput
                            ? -result.outputUnits() : result.outputUnits();
                long packets;
                if (converter.transformerGearbox) {
                    // Source MultiTileEntityTransformerRotation: one physical axial output,
                    // standard four Q or reversed one H, signed from actual paid RU.
                    Direction output = converter.gearboxReversed ? facing : facing.getOpposite();
                    packets = converter.emitPacket(level, pos, output,
                        new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, signedOutput, activeLogic.multiplier()));
                } else if (converter.electricTransformer) {
                    packets = 0;
                    for (Direction side : Direction.values()) {
                        long remaining = activeLogic.multiplier() - packets;
                        if (remaining == 0) break;
                        if (converter.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY, side)) {
                            packets += converter.emitPacket(level, pos, side,
                                new EnergyPacket(StarterEnergyTypes.ELECTRICITY, signedOutput, remaining));
                        }
                    }
                } else if (converter.rotationEngine) {
                    // Source doBipolar performs the positive axial offer first, then
                    // the negative counterpart; both share this one paid conversion.
                    Direction positive = signedOutput > 0 ? facing : facing.getOpposite();
                    packets = converter.emitPackets(level, pos, positive, result.outputUnits());
                    packets += converter.emitPackets(level, pos, positive.getOpposite(), -result.outputUnits());
                } else packets = converter.emitPackets(level, pos, facing, signedOutput);
                if (converter.bipolarMagnet) {
                    // Legacy doBipolar: one signed field in each axial direction, from one
                    // conversion calculation. The pass-end waste drain is already applied once.
                    packets += converter.emitPackets(level, pos, facing.getOpposite(), -result.outputUnits());
                }
                if (packets > 0) {
                    converter.totalEmittedUnits += packets * result.outputUnits();
                    if (!converter.params.wasteEnergy()) {
                        passEnd = Math.max(0, passEnd - activeLogic.storageDeduction(packets, result.outputUnits()));
                    }
                }
            }
        }
        if (before != passEnd) {
            converter.storage = passEnd;
            converter.setChanged();
        }
    }

    private void tickElectricEngine(Level level, BlockPos pos, Direction facing) {
        // Source TileEntityBase02AdjacentTEBuffer timer starts at zero on creation/load
        // and increments before the natural engine pass; it is not persisted.
        var pulse = ElectricEngineLogic.tick(engineState, storage, params.inRec(), params.outRec(), ++engineTimer);
        long delivered = pulse.signedOutput() != 0
            ? emitPackets(level, pos, facing, pulse.signedOutput()) : 0;
        boolean emitting = delivered > 0;
        boolean changed = !engineState.equals(pulse.state()) || storage != pulse.remainingEnergy()
            || engineEmitting != emitting;
        engineState = pulse.state();
        storage = pulse.remainingEnergy();
        engineEmitting = emitting;
        if (emitting) totalEmittedUnits += delivered * Math.abs(pulse.signedOutput());
        if (changed || emitting) setChanged();
    }

    private long emitPackets(Level level, BlockPos pos, Direction side, long signedOutput) {
        return emitPacket(level, pos, side, new EnergyPacket(params.outType(), signedOutput, params.multiplier()));
    }

    private long emitPacket(Level level, BlockPos pos, Direction side, EnergyPacket packet) {
        Gt6EnergyHandler receiver = connectionAllowed(side) ? level.getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos.relative(side), side.getOpposite()
        ) : null;
        return receiver != null && receiver.acceptsEnergyType(packet.energyType())
            ? receiver.receive(packet, false).acceptedPackets()
            : 0;
    }

    private String machineId() {
        return ((EnergyConverterBlock) getBlockState().getBlock()).entry().id().toString();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt("schema_version", SCHEMA_VERSION);
        data.putString("machine_id", machineId());
        data.putLong("storage", storage);
        data.putInt("mode", mode);
        data.putBoolean("stopped", stopped);
        data.putInt("overload_strikes", overloadStrikes);
        data.putLong("total_emitted", totalEmittedUnits);
        if (longDistanceEndpoint) data.put(LongDistanceEndpointLegacyEscrow.KEY,longDistanceLegacyEscrow.save());
        if (electricMotor) data.putBoolean("motor_reversed", motorReversed);
        if (electricTransformer) data.putBoolean("transformer_reversed", transformerReversed);
        if (transformerGearbox) data.putBoolean("gearbox_reversed", gearboxReversed);
        if (electricHeater) data.putLong("heater_activity_history", heaterActivityHistory);
        if (electricEngine) {
            data.putInt("engine_source_state", engineState.sourceMode());
            data.putInt("engine_piston", engineState.piston());
            data.putBoolean("engine_active", engineState.active());
            data.putBoolean("engine_emitting", engineEmitting);
        }
        tag.put(DATA, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        // Machine control must not fire while the payload is still unvalidated. The own
        // current payload is parsed and validated BEFORE super's cover deserialization
        // runs, so an invalid own payload can never let a foreign/missing control payload
        // commit covers or install a switch: only a successful own parse (or a valid
        // legacy migration) permits the cover load to commit, still under the existing
        // suppression guard, alongside the existing valid field commits.
        boolean committed = false;
        suppressMachineControlLoad = true;
        try {
            if (tag.contains(DATA)) {
                if (!tag.contains(DATA, Tag.TAG_COMPOUND)) {
                    // Wrongtype at the persisted load boundary: keep current state, warn.
                    LOGGER.warn("Discarding incorrectly typed energy converter payload at {} for {}", worldPosition, machineId());
                    return;
                }
                CompoundTag raw = tag.getCompound(DATA);
                Parsed parsed = parse(raw);
                if (parsed == null) {
                    // Corrupt/unknown payload: keep current state.
                    LOGGER.warn("Discarding unrecognised energy converter payload at {} for {}", worldPosition, machineId());
                    return;
                }
                LongDistanceEndpointLegacyEscrow checkedEscrow = null;
                if (longDistanceEndpoint) {
                    checkedEscrow = LongDistanceEndpointLegacyEscrow.fromConverter(raw,machineId()).orElse(null);
                    if (checkedEscrow == null) {
                        LOGGER.warn("Rejecting malformed Long Distance endpoint escrow at {} for {}",worldPosition,machineId());
                        return;
                    }
                }
                // Validated own payload: only now may super's cover load commit.
                super.loadAdditional(tag, registries);
                // Stage validated locals, then commit atomically.
                if (longDistanceEndpoint) {
                    storage = 0;
                    longDistanceLegacyEscrow = checkedEscrow;
                    if (!raw.contains(LongDistanceEndpointLegacyEscrow.KEY) && checkedEscrow.magnitude() != 0) {
                        LOGGER.info("Preserved inert Long Distance old-world data at {} for {}: {} EU (not spendable)",
                            worldPosition,machineId(),checkedEscrow.magnitude());
                        setChanged();
                    }
                } else storage = Math.min(parsed.storage, storageCapacity());
                mode = parsed.mode;
                stopped = parsed.stopped;
                overloadStrikes = parsed.overloadStrikes;
                totalEmittedUnits = parsed.totalEmitted;
                // Source sign is not saved. Reset only on a validated load commit.
                if (preservesPaidInputSign()) signedNegativeInput = false;
                if (electricMotor) motorReversed = parsed.motorReversed;
                if (electricTransformer) transformerReversed = parsed.transformerReversed;
                if (transformerGearbox) gearboxReversed = parsed.gearboxReversed;
                if (electricHeater) heaterActivityHistory = parsed.heaterHistory;
                if (rotationEngine) rotationTimer = 0;
                if (electricEngine) {
                    engineState = parsed.engineState;
                    engineEmitting = parsed.engineEmitting;
                    engineTimer = 0;
                }
                committed = true;
                return;
            }
            if (tag.contains(LegacyMachineEnergyData.ROOT)) {
                LegacyMachineEnergyData legacy = LegacyMachineEnergyData.parse(
                    tag, machineId(), params.inType(), longDistanceEndpoint ? Long.MAX_VALUE : storageCapacity());
                if (legacy.valid()) {
                    super.loadAdditional(tag, registries);
                    if (legacy.machine() != null) {
                        loadLegacyCovers(legacy.machine());
                    }
                    if (longDistanceEndpoint) {
                        storage = 0;
                        longDistanceLegacyEscrow = LongDistanceEndpointLegacyEscrow.fromValidatedGeneric(machineId(),legacy.energy());
                        if (longDistanceLegacyEscrow.magnitude() != 0) {
                            LOGGER.info("Preserved inert Long Distance imported machine data at {} for {}: {} EU (not spendable)",
                                worldPosition,machineId(),longDistanceLegacyEscrow.magnitude());
                        }
                    } else storage = legacy.energy();
                    mode = 0;
                    stopped = false;
                    overloadStrikes = 0;
                    totalEmittedUnits = 0;
                    if (preservesPaidInputSign()) signedNegativeInput = false;
                    if (electricMotor) motorReversed = false;
                    if (electricTransformer) transformerReversed = false;
                    if (transformerGearbox) gearboxReversed = false;
                    if (electricHeater) heaterActivityHistory = 0;
                    if (rotationEngine) rotationTimer = 0;
                    if (electricEngine) {
                        engineState = ElectricEngineLogic.initial();
                        engineEmitting = false;
                        engineTimer = 0;
                    }
                    setChanged();
                    committed = true;
                } else if (legacy.present()) {
                    LOGGER.warn("Discarding unrecognised legacy energy converter payload at {} for {}",
                        worldPosition, machineId());
                }
            }
            return;
        } finally {
            suppressMachineControlLoad = false;
            // Only after a complete, validated commit: reapply an installed switch. A load
            // with no controller or an invalid payload leaves the stopped value untouched.
            if (committed) refreshMachineControl();
        }
    }
    private record Parsed(long storage, int mode, boolean stopped, int overloadStrikes, long totalEmitted,
                          long heaterHistory, ElectricEngineLogic.State engineState, boolean engineEmitting, boolean motorReversed,
                          boolean transformerReversed, boolean gearboxReversed) {
    }

    /**
     * Version-aware, type-strict payload reader. Current payloads carry
     * schema_version=1 with a string machine_id; only a genuinely absent version
     * marker is treated as v0 (pre-versioning layout, all owned fields present
     * with exact types). Wrongly typed/unknown version, mismatched machine_id,
     * or any malformed field fails closed (null); no state is mutated here.
     */
    private Parsed parse(CompoundTag raw) {
        if (raw.contains("schema_version")) {
            if (!raw.contains("schema_version", Tag.TAG_INT)
                || raw.getInt("schema_version") != SCHEMA_VERSION) {
                return null;
            }
            if (!raw.contains("machine_id", Tag.TAG_STRING) || !machineId().equals(raw.getString("machine_id"))) {
                return null;
            }
        }
        if (!raw.contains("storage", Tag.TAG_LONG)
            || !raw.contains("mode", Tag.TAG_INT)
            || !raw.contains("stopped", Tag.TAG_BYTE)
            || !raw.contains("overload_strikes", Tag.TAG_INT)
            || !raw.contains("total_emitted", Tag.TAG_LONG)) {
            return null;
        }
        long storage = raw.getLong("storage");
        if (storage < 0) return null;
        int mode = raw.getInt("mode");
        if (mode < 0 || mode > 15) return null;
        int overloadStrikes = raw.getInt("overload_strikes");
        if (overloadStrikes < 0) return null;
        long totalEmitted = raw.getLong("total_emitted");
        if (totalEmitted < 0) return null;
        // Only current identity-bound heater data can restore a hot history.
        // Versionless modern v0 accepted extra fields historically; ignore any
        // unbound history and migrate cold without rejecting its valid storage/stop data.
        boolean boundHeater = electricHeater && raw.contains("schema_version",Tag.TAG_INT);
        if (boundHeater && raw.contains("heater_activity_history")
            && !raw.contains("heater_activity_history", Tag.TAG_LONG)) return null;
        long heaterHistory = boundHeater ? raw.getLong("heater_activity_history") : 0;
        // Engine state belongs only to a complete, current identity-bound payload.
        // Old generic mode is preserved but is not the source engine's 0–31 state.
        var engine = ElectricEngineLogic.initial();
        boolean emitting = false;
        boolean boundEngine = electricEngine && raw.contains("schema_version", Tag.TAG_INT);
        if (boundEngine && (raw.contains("engine_source_state") || raw.contains("engine_piston")
            || raw.contains("engine_active") || raw.contains("engine_emitting"))) {
            if (!raw.contains("engine_source_state", Tag.TAG_INT) || !raw.contains("engine_piston", Tag.TAG_INT)
                || !raw.contains("engine_active", Tag.TAG_BYTE) || !raw.contains("engine_emitting", Tag.TAG_BYTE)) return null;
            int sourceState = raw.getInt("engine_source_state"), piston = raw.getInt("engine_piston");
            byte active = raw.getByte("engine_active"), emitted = raw.getByte("engine_emitting");
            if (sourceState < 0 || sourceState > 31 || piston < 0 || piston > 3
                || (active != 0 && active != 1) || (emitted != 0 && emitted != 1)) return null;
            engine = new ElectricEngineLogic.State(sourceState, piston, active == 1);
            emitting = emitted == 1;
        }
        // Reversal is a source persistent bit, not the transient accepted input sign.
        // An old typed payload with no reversal and any valid unbound v0 default clockwise.
        boolean reversed = false;
        if (electricMotor && raw.contains("schema_version", Tag.TAG_INT) && raw.contains("motor_reversed")) {
            if (!raw.contains("motor_reversed", Tag.TAG_BYTE)) return null;
            byte value = raw.getByte("motor_reversed");
            if (value != 0 && value != 1) return null;
            reversed = value == 1;
        }
        boolean transformerDirection = false;
        if (electricTransformer && raw.contains("schema_version", Tag.TAG_INT) && raw.contains("transformer_reversed")) {
            if (!raw.contains("transformer_reversed", Tag.TAG_BYTE)) return null;
            byte value = raw.getByte("transformer_reversed");
            if (value != 0 && value != 1) return null;
            transformerDirection = value == 1;
        }
        boolean gearboxDirection = false;
        if (transformerGearbox && raw.contains("schema_version", Tag.TAG_INT) && raw.contains("gearbox_reversed")) {
            if (!raw.contains("gearbox_reversed", Tag.TAG_BYTE)) return null;
            byte value = raw.getByte("gearbox_reversed");
            if (value != 0 && value != 1) return null;
            gearboxDirection = value == 1;
        }
        return new Parsed(storage, mode, raw.getBoolean("stopped"),
            overloadStrikes, totalEmitted, heaterHistory, engine, emitting, reversed, transformerDirection, gearboxDirection);
    }
}
