// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.logging.LogUtils;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.PolicyGatedFluidHandler;
import org.gt6modern.neoforge.attachment.PolicyGatedItemHandler;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.CompleteEnergyCatalog;
import org.gt6modern.core.energy.EnergyFamilyDefinition;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergyBuffer;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.machine.BasicProcessingTickResult;
import org.gt6modern.core.machine.CatalogSteamEngine;
import org.gt6modern.core.machine.EnergyMachinePhase;
import org.gt6modern.core.machine.EnergyMachineSnapshot;
import org.gt6modern.core.machine.EnergyMachineState;
import org.gt6modern.core.machine.EnergyTickResult;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.ProcessingTickEvent;
import org.gt6modern.core.machine.SolarPanelEnvironment;
import org.gt6modern.core.machine.SolarPanelSnapshot;
import org.gt6modern.core.machine.SolarPanelState;
import org.gt6modern.core.machine.SolidBurningBox;
import org.gt6modern.core.machine.LiquidBurningBox;
import org.gt6modern.core.machine.FluidBedBurningBox;
import org.gt6modern.core.machine.SteamBoiler;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.multiblock.BedrockDrillDeposit;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.energy.PacketEnergyCapabilityAdapter;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.slf4j.Logger;

/** Server-authoritative platform shell for energy-producing/converting catalog machines. */
public final class MachineBlockEntity extends BlockEntity implements SideAttachmentHost, FluidFunnelHost, FluidTapHost, FluidNozzleHost {
    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final String SCHEMA = "schema_version";
    private static final String MACHINE_ID = "machine_id";
    private static final String ENERGY = "energy";
    private static final String SOLAR = "solar";
    private static final String BASIC_PROCESSING = "basic_processing";
    static final int PERSISTENCE_SCHEMA_VERSION = 2;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long PROBE_PACKET_COUNT = Long.MAX_VALUE / 2;

    private final MachineCatalogEntry entry;
    private final AdvancedButtonRuntime advancedButton;
    public AdvancedButtonRuntime advancedButton() { return advancedButton; }
    boolean advancedButtonUnloaded() { return chunkUnloaded; }
    private final UsbSwitchRuntime usbSwitch;
    public UsbSwitchRuntime usbSwitch() { return usbSwitch; }
    boolean usbSwitchUnloaded() { return chunkUnloaded; }
    SideAttachmentComponent stageUsbCovers(Tag tag) { return stageChestLockerCovers(tag); }
    void clearUsbCovers() {
        attachments.loadPersistent(new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { }).savePersistent());
    }
    private final EnergyMachineState energy;
    private final PacketEnergyBuffer buffer;
    private final Gt6EnergyHandler nativeHandler;
    private final BasicProcessingMachineRuntime basicProcessing;
    /** A real completion belongs only to this live source world and its current tick. */
    private Long processingCompletedGameTime;
    private ServerLevel processingCompletedLevel;
    private long observedServerTicks;
    /** NeoForge calls onChunkUnloaded() before setRemoved() on chunk unload; a pure unload must not schedule block updates. */
    private boolean chunkUnloaded;
    private long lastEmittedUnits;
    private SolarPanelState solar;
    private final SurvivalSteamRuntime survivalSteam;
    private final CatalogSteamEngineRuntime catalogSteamEngine;
    private final LiquidBurningBoxRuntime liquidBurningBox;
    private final FluidBedBurningBoxRuntime fluidBedBurningBox;
    // Retain the entire rejected envelope; defaults or stale live state must never overwrite it.
    private Tag survivalSteamUnreadableEnvelope;

    boolean hasUnreadableSurvivalSteamState() { return survivalSteamUnreadableEnvelope != null; }
    /** Ordinary Chest world-host runtime, or null for every non-chest machine. */
    private final CatalogChestRuntime chest;
    private final org.gt6modern.core.machine.MaterialChestLockerVariant chestLockerVariant;
    private final MaterialChestOpeners chestOpeners;
    private SideAttachmentComponent chestLegacyCovers;
    /** Whole rejected Chest snapshot, preserved without exposing stale inventory or paid covers. */
    private Tag chestUnreadableEnvelope;
    private Tag lockerUnreadableEnvelope;
    /** Scoped storage outer/main failures retain the original complete owner snapshot. */
    private Tag storageUnreadableEnvelope;
    /** Opaque live covers belong to the bounded, implemented B04 storage families only. */
    private Tag storageUnreadableLiveCovers;
    private boolean chestLockerExplosionApplied;
    private final IItemHandler chestItems;
    private final CatalogDrawerRuntime drawer;
    private final CatalogLockerRuntime locker;
    private final CatalogMechanicalSafeRuntime mechanicalSafe;
    private Tag mechanicalSafeUnreadableEnvelope;
    private final CatalogKeyLockedSafeRuntime keyLockedSafe;
    /** Present unreadable keyed envelopes retain their original tag, never become fresh hosts. */
    private Tag keyLockedSafeUnreadableEnvelope;
    private Tag mechanicalSafeUnreadableLiveCovers;
    private final CatalogBookshelfRuntime bookshelf;
    private final CatalogBottleCrateRuntime bottleCrate;
    /** Catalog Hopper world-host runtime, or null for every non-hopper machine. */
    private final CatalogHopperRuntime hopper;

    /**
     * P12-E02 S2: the six-side attachment component. It uses the shared behavior registry so
     * the reviewed cover behaviors (filters, shutter, controller) resolve exactly as they do on
     * transports; that plus {@link SideAttachmentHost} is what makes the machine a real cover
     * host for the interaction, policy and rendering paths.
     */
    // Historical Oak generic-shell covers are recoverable data, never public host policy/visuals.
    private SideAttachmentComponent bottleCrateLegacyCovers;
    private Tag bottleCrateUnreadableEnvelope;
    /** Displaced pre-runtime safe covers: persistent recovery only, never live cover policy. */
    private SideAttachmentComponent mechanicalSafeLegacyCovers;
    private Tag mechanicalSafeUnreadableLegacyCovers;
    private SideAttachmentComponent mechanicalSafeQuarantinedCovers;
    private Tag mechanicalSafeUnreadableQuarantinedCovers;
    private boolean mechanicalSafeLegacyCoverOverflow;
    /** Keyed safe recovery is independent of its lock and of Mechanical ownership. */
    private SideAttachmentComponent keyLockedSafeLegacyCovers;
    private Tag keyLockedSafeUnreadableLegacyCovers;
    private SideAttachmentComponent keyLockedSafeQuarantinedCovers;
    private Tag keyLockedSafeUnreadableQuarantinedCovers;
    private boolean keyLockedSafeLegacyCoverOverflow;
    private final SideAttachmentComponent attachments =
        new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::attachmentChanged);
    /**
     * H03 S2: last visual state this server shell computed. Client shells mirror the
     * synced value in {@link #clientVisualState} instead.
     */
    private MachineVisualState visualState = MachineVisualState.IDLE;
    private MachineVisualState clientVisualState = MachineVisualState.IDLE;
    /** H03 S2: per-machine declaration hook; set by the runtime that owns "running". */
    private java.util.function.Supplier<MachineVisualState> visualStateSource;
    /**
     * B04: true while this shell is restoring its saved machine data.  Cover callbacks triggered
     * during the load body must not resolve/apply a fresh machine-control command before the
     * validated processing state (including its stopped flag) has committed.
     */
    private boolean suppressMachineControl;
    /** Transient faces also retain one removal edge for source strong-power neighbour updates. */
    private int lockerRunningDetectorFaces;

    @Override
    public SideAttachmentComponent attachments() {
        return attachments;
    }

    /** True while at least one face carries a cover; keeps the unwrapped fast path honest. */
    boolean hasCovers() {
        for (AttachmentSide candidate : AttachmentSide.values()) {
            if (attachments.attachment(candidate).isPresent()) return true;
        }
        return false;
    }

    /**
     * P12-E02 S2: advertises the capabilities this shell really exposes, so a catalog cover whose
     * requirement is ITEM/FLUID is accepted instead of being dropped as an incompatible host.
     * The machine's own runtimes decide availability; every other requirement keeps the inherited
     * ANY_TICKING/RUNNING_STATE answer.
     */
    @Override
    public boolean supportsAttachment(AttachmentHostRequirement requirement) {
        if (advancedButton != null) return false;
        if (usbSwitch != null) return !usbSwitch.unreadable() && switch (requirement) {
            case ITEM, ANY_TICKING, SWITCHABLE_MODE -> true;
            default -> false;
        };
        if (enderGarbageBin != null || bottleCrate != null || isMaterialChest()) return false;
        return switch (requirement) {
            case ITEM -> itemCapable();
            case FLUID -> fluidCapable();
            case PROGRESS -> massStorage != null || UniversalControlPorts.universal(this);
            case SWITCHABLE_MODE -> UniversalControlPorts.universal(this);
            default -> SideAttachmentHost.super.supportsAttachment(requirement);
        };
    }

    private boolean itemCapable() {
        return mechanicalSafe != null || keyLockedSafe != null || chest != null || drawer != null || locker != null || bookshelf != null || bottleCrate != null || hopper != null || massStorage != null || basicProcessing != null || bedrockDrill != null
            || (survivalSteam != null && survivalSteam.box != null)
            || fluidBedBurningBox != null
            || multiblockInventory != null || portal != null
            || (filter != null && filter.profile().inventory())
            || (extender != null && extender.profile().inventory);
    }

    private boolean fluidCapable() {
        return catalogSteamEngine != null || basicProcessing != null || bedrockDrill != null
            || (survivalSteam != null && survivalSteam.boiler != null)
            || liquidBurningBox != null || fluidBedBurningBox != null
            || portal != null
            || (filter != null && filter.profile().fluid())
            || (extender != null && extender.profile().fluid);
    }

    /**
     * P12-E02 S2: a cover change dirties the shell, drops the cached capability lookups (otherwise
     * automation keeps the raw handler it resolved before the cover existed), pushes the new visual
     * state and notifies the neighbours (a redstone emitter cover must reach them).
     */
    private void attachmentChanged() {
        setChanged();
        if (massStorage != null) {
            massStorage.adjacentInventoryChanged(Direction.DOWN);
        }
        if (level == null || level.isClientSide) {
            // Disk restoration runs before setLevel; retain the first removal edge too.
            lockerRunningDetectorFaces = currentLockerRunningDetectorFaces();
            return;
        }
        if (!suppressMachineControl) {
            refreshMachineControl();
        }
        level.invalidateCapabilities(getBlockPos());
        BlockState state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        level.updateNeighborsAt(getBlockPos(), state.getBlock());
        notifyLockerRunningDetectorNeighbours(state);
    }

    private int currentLockerRunningDetectorFaces() {
        if (!isMaterialLocker() && !UniversalControlPorts.universal(this)) return 0;
        int currentFaces = 0;
        for (AttachmentSide side : AttachmentSide.values()) {
            var installed = attachments.attachment(side).orElse(null);
            if (installed != null && Gt6Attachments.REGISTRY.require(installed.id())
                    instanceof org.gt6modern.core.attachment.CatalogAttachmentBehavior catalog
                    && (SideAttachmentComponent.isLockerRunningDetector(catalog.definition())
                        || (UniversalControlPorts.universal(this) && catalog.isProgressScale()))) {
                currentFaces |= 1 << side.ordinal();
            }
        }
        return currentFaces;
    }

    private void notifyLockerRunningDetectorNeighbours(BlockState state) {
        if (!isMaterialLocker() && !UniversalControlPorts.universal(this)) return;
        int currentFaces = currentLockerRunningDetectorFaces();
        int changedFaces = currentFaces | lockerRunningDetectorFaces;
        lockerRunningDetectorFaces = currentFaces;
        for (AttachmentSide side : AttachmentSide.values()) {
            if ((changedFaces & (1 << side.ordinal())) == 0) continue;
            Direction direction = org.gt6modern.neoforge.attachment.AttachmentDirections.direction(side);
            BlockPos conductor = getBlockPos().relative(direction);
            // Source Base01Root.doBlockUpdate also notifies neighbours of adjacent normal cubes.
            if (level.hasChunkAt(conductor) && level.getBlockState(conductor).isRedstoneConductor(level, conductor)) {
                level.updateNeighborsAtExceptFromFacing(conductor, state.getBlock(), direction.getOpposite());
            }
        }
    }

    private static AttachmentSide toAttachmentSide(Direction direction) {
        return AttachmentSide.parse(direction.getName());
    }
    /** P12-E09 S3: multiblock controller runtime for machines with a mapped structure. */
    private MultiblockControllerRuntime multiblockController;

    /** G08/E09 review: part-side binding runtime; every machine shell can serve as a part. */
    private final MultiblockPartRuntime multiblockPart = new MultiblockPartRuntime();
    /** P12-E09 S5: formed-only energy interface for controllers without a processing runtime. */
    private MultiblockEnergyRuntime multiblockEnergy;
    /** P12-E09 S5: formed-only shared hatch inventory for controllers without a processing runtime. */
    private MultiblockInventoryRuntime multiblockInventory;
    /** P12-G03 S4 gap 5: the bedrock mining drill's own runtime (legacy 17999). */
    private BedrockDrillRuntime bedrockDrill;
    /** B04: mass storage runtime, or null for every non-mass-storage machine. */
    private final CatalogMassStorageRuntime massStorage;
    private final CatalogEnderGarbageDumpRuntime enderGarbageDump;
    private final CatalogEnderGarbageBinRuntime enderGarbageBin;
    /** B04: one-instance removal owner for the mass storage runtime, or null. */
    private final MassStorageRemoval massStorageRemoval;
    /** P12-E08 S3: portal pairing/relay runtime for PORTAL-family catalog machines. */
    private PortalRuntime portal;
    /** B04: portal-only dynamic three-media facade, or null for non-portal machines. */
    private PortalRelayAccess portalRelayAccess;
    /** P12-E08 S2: sensor runtime for SENSOR-family catalog machines. */
    private SensorRuntime sensor;
    /** B04: extender/bridge inventory/fluid relay runtime, or null for other machines. */
    private ExtenderRuntime extender;
    private boolean universalControlBlocked;
    private Tag universalControlUnreadableEnvelope;
    private final FilterRuntime filter;
    /** B04: sensor panel front/input facings; null until explicitly set or legacy-migrated. */
    private Direction sensorFront;
    private Direction sensorInput;
    /** B04: compact client-only visual snapshot received from the update tag; never authoritative. */
    private SensorPanelCodec.Visual clientSensorVisual;
    /** D1: server-side baseline of the last mass storage display captured for change detection. */
    private MassStorageDisplayState lastMassStorageDisplay;
    /** D1: client-only projection of the mass storage display received from the update tag. */
    private MassStorageDisplayState clientMassStorageDisplay;
    private boolean restoringMassStorageDisplay;

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        this(
            Gt6BlockEntities.familyType(entryOf(state.getBlock()).family()),
            pos,
            state,
            entryOf(state.getBlock())
        );
    }

    public MachineBlockEntity(BlockPos pos, BlockState state, NamespacedId machineId) {
        this(
            Gt6BlockEntities.familyType(entryOf(machineId).family()),
            pos,
            state,
            entryOf(machineId)
        );
    }

    private static MachineCatalogEntry entryOf(net.minecraft.world.level.block.Block block) {
        if (block instanceof MechanicalSafeBlock safe) return safe.entry();
        if (block instanceof KeyLockedSafeBlock safe) return safe.entry();
        if (block instanceof CatalogLockerBlock lockerBlock) return lockerBlock.entry();
        if (block instanceof CatalogDrawerBlock drawerBlock) return drawerBlock.entry();
        return entryOf(((MachineBlock) block).machineId());
    }

    private static MachineCatalogEntry entryOf(NamespacedId machineId) {
        return MachineCatalog.loadDefault().get(machineId).orElseThrow(
            () -> new IllegalArgumentException("Unknown machine id " + machineId)
        );
    }


    @SuppressWarnings("unchecked")
    MachineBlockEntity(
        BlockEntityType<?> type,
        BlockPos pos,
        BlockState state,
        MachineCatalogEntry entry
    ) {
        super((BlockEntityType<MachineBlockEntity>) type, pos, state);
        this.entry = entry;
        this.advancedButton = AdvancedButtonRuntime.handles(entry) ? new AdvancedButtonRuntime(this) : null;
        this.usbSwitch = UsbSwitchRuntime.handles(entry) ? new UsbSwitchRuntime(this) : null;
        this.chestLockerVariant = org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry).orElse(null);
        this.chestOpeners = (isMaterialChest() || CatalogChestRuntime.isLootChest(entry)) ? new MaterialChestOpeners(this) : null;
        this.mechanicalSafe = CatalogMechanicalSafeRuntime.handles(entry)
            ? new CatalogMechanicalSafeRuntime(this::setChanged,
                player -> mechanicalSafeUnreadableEnvelope == null && canUseStorage(player)) : null;
        this.keyLockedSafe = CatalogKeyLockedSafeRuntime.handles(entry)
            ? new CatalogKeyLockedSafeRuntime(this::setChanged,
                player -> keyLockedSafeUnreadableEnvelope == null && canUseStorage(player)) : null;
        this.chest = CatalogChestRuntime.handles(entry)
            ? new CatalogChestRuntime(this::setChanged, this::chestStillValid,
                player -> { if (chestOpeners != null) chestOpeners.start(player); },
                player -> { if (chestOpeners != null) chestOpeners.stop(player); }) : null;
        this.chestItems = chest == null ? null : createChestItemHandler();
        this.drawer = CatalogDrawerRuntime.handles(entry)
            ? new CatalogDrawerRuntime(this::setChanged, this::canUseStorage, this::facing, this::storageAutomationAllowed) : null;
        this.bottleCrate = CatalogBottleCrateRuntime.handles(entry)
            ? new CatalogBottleCrateRuntime(this::bottleCrateChanged,
                player -> !hasUnreadableBottleCrateSnapshot() && canUseStorage(player),
                () -> !hasUnreadableBottleCrateSnapshot() && storageAutomationAllowed()) : null;
        this.locker = CatalogLockerRuntime.handles(entry)
            ? new CatalogLockerRuntime(this::setChanged, this::canUseStorage, this::storageAutomationAllowed) : null;
        this.bookshelf = CatalogBookshelfRuntime.handles(entry)
            ? new CatalogBookshelfRuntime(org.gt6modern.core.machine.MaterialStorageVariant.forEntry(entry)
                .map(org.gt6modern.core.machine.MaterialStorageVariant::magical).orElse(false),
                this::bookshelfChanged, this::bookshelfSignalChanged,
                this::storageAutomationAllowed, this::bookshelfCanInsert, this::bookshelfCanExtract) : null;
        var hopperProfile = org.gt6modern.core.machine.storage.HopperProfile.forEntry(entry).orElse(null);
        this.hopper = hopperProfile == null ? null
            : new CatalogHopperRuntime(hopperProfile.queue(), hopperProfile.slots(), this::setChanged,
                this::canUseStorage, this::facing, this::storageAutomationAllowed);
        if (CatalogMassStorageRuntime.handles(entry)) {
            this.massStorage = new CatalogMassStorageRuntime(
                CatalogMassStorageRuntime.capacityFor(entry),
                this::massStorageDisplayChanged,
                this::massStorageAutomationAllowed,
                this::massStorageDownwardTarget);
            this.massStorageRemoval = new MassStorageRemoval(massStorage);
            this.lastMassStorageDisplay = MassStorageDisplayState.capture(massStorage);
        } else {
            this.massStorage = null;
            this.massStorageRemoval = null;
        }
        this.enderGarbageDump = CatalogEnderGarbageDumpRuntime.handles(entry) ? new CatalogEnderGarbageDumpRuntime(this, this::storageAutomationAllowed) : null;
        this.enderGarbageBin = CatalogEnderGarbageBinRuntime.handles(entry) ? new CatalogEnderGarbageBinRuntime(this, this::storageAutomationAllowed) : null;

        this.portal = entry.family() == MachineFamily.PORTAL ? new PortalRuntime(entry, this::setChanged) : null;
        this.portalRelayAccess = this.portal != null ? new PortalRelayAccess(this) : null;
        this.sensor = entry.family() == MachineFamily.SENSOR
            ? new SensorRuntime(entry.legacyClass()) : null;
        this.extender = ExtenderRuntime.supports(entry) ? new ExtenderRuntime(this, entry) : null;
        this.filter = FilterRuntime.supports(entry) ? new FilterRuntime(this, entry, this::storageAutomationAllowed) : null;
        survivalSteam = SolidBurningBox.supports(entry.legacyId()) || SteamBoiler.supports(entry.legacyId())
            ? new SurvivalSteamRuntime(entry.legacyId(), this::setChanged, () -> !hasUnreadableSurvivalSteamState()) : null;
        catalogSteamEngine = CatalogSteamEngine.supports(entry) ? new CatalogSteamEngineRuntime(this) : null;
        liquidBurningBox = Gt6MachineCapabilities.exposesLiquidBurningBoxFuelCapabilities(entry)
            ? new LiquidBurningBoxRuntime(this,entry.legacyId()) : null;
        fluidBedBurningBox = Gt6MachineCapabilities.exposesFluidBedBurningBoxCapabilities(entry)
            ? new FluidBedBurningBoxRuntime(this,entry.legacyId()) : null;
        if (entry.family() == MachineFamily.BASIC_PROCESSING
                || MultiblockMachineStructures.forEntry(entry).isPresent()) {
            // Final fields are assigned exactly once below; the try/catch works on locals.
            BasicProcessingMachineRuntime processing;
            PacketEnergyBuffer resolvedBuffer;
            Gt6EnergyHandler resolvedHandler;
            EnergyMachineState resolvedEnergy;
            try {
                processing = new BasicProcessingMachineRuntime(entry, this::setChanged);
                if (BasicProcessingMachineRuntime.isCannerFluidBoundary(entry)) {
                    processing.bindCannerFluidRecipeIndex(() -> level == null ? null
                        : org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager.instance().index(level.registryAccess()));
                }
                if (BasicProcessingMachineRuntime.isSmelterFluidBoundary(entry)) {
                    processing.bindSmelterFluidRecipeIndex(() -> level == null ? null
                        : org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager.instance().index(level.registryAccess()));
                }
                resolvedBuffer = processing.energyBuffer();
                resolvedHandler = processing.nativeEnergyHandler();
                EnergyTypeId accepted = processing.config().acceptedEnergyType();
                long capacity = resolvedBuffer.capacity();
                resolvedEnergy = new EnergyMachineState(new EnergyMachineSnapshot(
                    accepted, accepted, 0, capacity, 0,
                    entry.efficiency() > 0 ? entry.efficiency() : 10000, 0, 0, 0, 1
                ));
            } catch (RuntimeException exception) {
                // A multiblock machine whose catalog row lacks a usable processing config
                // still becomes a valid (dormant) controller.
                LOGGER.warn("Machine {} has no usable processing config: {}",
                    entry.id(), exception.getMessage());
                processing = null;
                EnergyTypeId accepted = energyType(entry.energyAccepted());
                EnergyTypeId emitted = energyType(entry.energyEmitted());
                resolvedBuffer = new PacketEnergyBuffer(fallbackEmittedFamily(emitted), 1, 4096, 4096, 4096);
                resolvedHandler = new PacketEnergyCapabilityAdapter(resolvedBuffer, this::setChanged);
                resolvedEnergy = new EnergyMachineState(new EnergyMachineSnapshot(
                    accepted, emitted, 0, 4096, 16, 10000, 0, 0, 0, 1
                ));
            }
            basicProcessing = processing;
            buffer = resolvedBuffer;
            nativeHandler = resolvedHandler;
            energy = resolvedEnergy;
            solar = null;
        } else {
            basicProcessing = null;
            EnergyTypeId accepted = energyType(entry.energyAccepted());
            EnergyTypeId emitted = energyType(entry.energyEmitted());
            long capacity = entry.capacity() > 0 ? entry.capacity() : 4096;
            long production = entry.input() > 0 ? entry.input() : 16;
            EnergyFamilyDefinition family = CompleteEnergyCatalog.loadDefault().require(emitted);
            buffer = new PacketEnergyBuffer(
                family, 1, capacity, capacity, capacity
            );
            nativeHandler = new PacketEnergyCapabilityAdapter(buffer, this::setChanged);
            energy = new EnergyMachineState(new EnergyMachineSnapshot(
                accepted, emitted, 0, capacity, production,
                entry.efficiency() > 0 ? entry.efficiency() : 10000, 0, 0, 0, 1
            ));
            solar = isElectricSolarPanel(entry)
                ? new SolarPanelState(expectedSolarOutput(entry)) : null;
        }
        // P12-E02 S2: wire the shared visual state to the non-processing families, so their
        // `active` (overlay_active) variants are reachable; processing machines keep the phase
        // projection in computeVisualState(). A solar panel is active while its runtime reports
        // generation, an energy machine while it holds produced energy.
        if (fluidBedBurningBox != null) {
            setVisualStateSource(() -> !hasUnreadableSurvivalSteamState() && fluidBedBurningBox.box.snapshot().burning()
                ? MachineVisualState.ACTIVE : MachineVisualState.IDLE);
        } else if (liquidBurningBox != null) {
            setVisualStateSource(() -> !hasUnreadableSurvivalSteamState() && liquidBurningBox.box.snapshot().burning()
                ? MachineVisualState.ACTIVE : MachineVisualState.IDLE);
        } else if (catalogSteamEngine != null) {
            setVisualStateSource(() -> !hasUnreadableSurvivalSteamState() && catalogSteamEngine.snapshot().active()
                ? MachineVisualState.ACTIVE : MachineVisualState.IDLE);
        } else if (solar != null) {
            setVisualStateSource(() -> solar.snapshot().active()
                ? MachineVisualState.ACTIVE : MachineVisualState.IDLE);
        } else if (basicProcessing == null) {
            setVisualStateSource(() -> buffer.storedUnits() > 0
                ? MachineVisualState.ACTIVE : MachineVisualState.IDLE);
        }
        // P12-E09 S3: machines with a mapped structure (coke oven first) run periodic rechecks.
        this.multiblockController = MultiblockMachineStructures.forEntry(entry)
            .map(definition -> new MultiblockControllerRuntime(definition, this::setChanged))
            .orElse(null);
        // P12-E09 S5: controllers without their own processing runtime (MULTIBLOCK_ENERGY
        // / MULTIBLOCK_STORAGE shapes) still need the formed-only energy interface and the
        // shared hatch inventory (legacy parts delegate storage to the controller).
        if (this.multiblockController != null && basicProcessing == null) {
            this.multiblockEnergy = new MultiblockEnergyRuntime(buffer, nativeHandler,
                () -> multiblockController.formedState().formed());
            this.multiblockInventory = new MultiblockInventoryRuntime(this::setChanged);
        }
        // P12-G03 S4 gap 5: the bedrock drill owns the deposit sampler, the RU
        // input guard, the lubricant-only tank, its single output slot and the
        // upward auto-output, so it replaces the generic controller shell.
        if (entry.legacyId() == MultiblockMachineStructures.BEDROCK_DRILL_LEGACY_ID) {
            this.bedrockDrill = new BedrockDrillRuntime(
                energyType(entry.energyAccepted()),
                java.util.Set.of(BedrockDrillRuntime.LUBRICANT),
                samplePos -> {
                    Level level = getLevel();
                    return level == null
                        ? java.util.List.of(BedrockDrillDeposit.Sample.foreign())
                        : BedrockDrillRuntime.worldSamples(level, samplePos);
                },
                (controllerPos, stack) -> {
                    Level level = getLevel();
                    if (level == null) {
                        return stack;
                    }
                    var sink = level.getCapability(
                        net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                        controllerPos.above(), Direction.DOWN);
                    if (sink == null) {
                        return stack;
                    }
                    net.minecraft.world.item.ItemStack remainder = stack;
                    for (int slot = 0; slot < sink.getSlots() && !remainder.isEmpty(); slot++) {
                        remainder = sink.insertItem(slot, remainder, false);
                    }
                    return remainder;
                },
                () -> {
                    Level level = getLevel();
                    if (level != null) {
                        level.explode(null, getBlockPos().getX() + 0.5,
                            getBlockPos().getY() + 0.5, getBlockPos().getZ() + 0.5,
                            BedrockDrillRuntime.EXPLOSION_POWER,
                            Level.ExplosionInteraction.BLOCK);
                    }
                },
                this::setChanged
            );
        }
    }

    /** P12-E08 S3: exposed portal runtime, or null for non-portal machines. */
    public PortalRuntime portal() {
        return portal;
    }

    /** B04: exposed extender/bridge runtime, or null for non-extender machines. */
    public FilterRuntime filter() { return filter; }
    public CatalogBookshelfRuntime bookshelf() { return bookshelf; }
    public CatalogMechanicalSafeRuntime mechanicalSafe() { return mechanicalSafe; }
    public CatalogKeyLockedSafeRuntime keyLockedSafe() { return keyLockedSafe; }

    boolean hasUnreadableKeyLockedSafeState() {
        return keyLockedSafeUnreadableEnvelope != null
            || keyLockedSafe != null && keyLockedSafe.hasUnreadableWorldState();
    }

    public net.minecraft.world.MenuProvider keyLockedSafeMenuProvider() {
        if (keyLockedSafe == null) return null;
        return new net.minecraft.world.SimpleMenuProvider(
            (id, inventory, player) -> keyLockedSafe.stillValid(player)
                ? new MechanicalSafeMenu(org.gt6modern.neoforge.registration.Gt6Menus.MECHANICAL_SAFE.get(),
                    id, inventory, keyLockedSafe) : null,
            getBlockState().getBlock().asItem().getName(getBlockState().getBlock().asItem().getDefaultInstance()));
    }


    boolean hasUnreadableMechanicalSafeState() {
        return mechanicalSafeUnreadableEnvelope != null
            || mechanicalSafe != null && mechanicalSafe.hasUnreadableWorldState();
    }

    public net.minecraft.world.MenuProvider mechanicalSafeMenuProvider() {
        if (mechanicalSafe == null) return null;
        return new net.minecraft.world.SimpleMenuProvider(
            (id, inventory, player) -> mechanicalSafe.stillValid(player)
                ? new MechanicalSafeMenu(org.gt6modern.neoforge.registration.Gt6Menus.MECHANICAL_SAFE.get(),
                    id, inventory, mechanicalSafe) : null,
            getBlockState().getBlock().asItem().getName(getBlockState().getBlock().asItem().getDefaultInstance()));
    }

    private boolean bookshelfCanInsert(Direction side, ItemStack stack) {
        return side == null || attachments.allowsItemInsert(toAttachmentSide(side), stack);
    }
    private boolean bookshelfCanExtract(Direction side, ItemStack stack) {
        return side == null || attachments.allowsItemExtract(toAttachmentSide(side), stack);
    }
    private void bookshelfChanged() {
        setChanged();
        if (level != null && !level.isClientSide && storageAutomationAllowed()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 2);
        }
    }
    private void bookshelfSignalChanged() {
        if (level != null && !level.isClientSide && storageAutomationAllowed()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 2);
            level.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
        }
    }

    /** Current server owner plus existing storage-recovery guard; cached control ports recheck this. */
    boolean controlAccessAllowed() {
        return !universalControlBlocked && !suppressMachineControl && storageAutomationAllowed();
    }

    @Override public int attachmentMode() {
        if (usbSwitch != null) return usbSwitch.mode();
        if (UniversalControlPorts.universal(this)) {
            var port = UniversalControlPorts.port(this, null);
            return port == null ? 0 : port.mode();
        }
        return SideAttachmentHost.super.attachmentMode();
    }

    @Override public void setAttachmentMode(int mode) {
        if (usbSwitch != null) { usbSwitch.setMode(mode); return; }
        if (UniversalControlPorts.universal(this)) {
            var port = UniversalControlPorts.port(this, null);
            if (port != null) port.setMode(mode);
            return;
        }
        SideAttachmentHost.super.setAttachmentMode(mode);
    }

    public ExtenderRuntime extender() {
        return extender;
    }

    /**
     * P12-E08 S3: server-authoritative diamond activation (legacy
     * {@code onBlockActivated2}); callers consume the diamond.
     */
    public boolean activatePortalByPlayer(boolean holdingDiamond) {
        return portal != null && portal.activateByPlayer(holdingDiamond);
    }

    public MachineCatalogEntry entry() {
        return entry;    }

    public EnergyMachineSnapshot energyState() {
        return catalogSteamEngine != null ? catalogSteamEngine.energyState() : energy.snapshot();
    }

    CatalogSteamEngineRuntime catalogSteamEngine() { return catalogSteamEngine; }

    public long observedServerTicks() {
        return observedServerTicks;
    }

    public long lastEmittedUnits() {
        return lastEmittedUnits;
    }

    public net.minecraft.world.MenuProvider basicProcessingMenuProvider() {
        if (entry.family() != MachineFamily.BASIC_PROCESSING || basicProcessing == null) return null;
        return new net.minecraft.world.SimpleMenuProvider(
            (id, inventory, player) -> basicProcessing.hasLvAutocrafterPaperSlot()
                ? BasicProcessingMenu.lvAutocrafter(id, inventory, this)
                : new BasicProcessingMenu(id, inventory, this),
            net.minecraft.network.chat.Component.translatable(
                org.gt6modern.neoforge.data.StarterTranslations.machineVariantTranslationKey(entry)));
    }

    public BasicProcessingMachineRuntime basicProcessing() {
        return basicProcessing;
    }

    /** Read-only modern task progress; an invalid source stays a present absent-source ZERO. */
    Optional<SensorReading> processingProgressReading() {
        if (!storageAutomationAllowed()) return Optional.of(SensorReading.ZERO);
        MachineBlockEntity source = this;
        if (basicProcessing == null) {
            if (entry.family() != MachineFamily.MULTIBLOCK_PART || !multiblockPart.isBound()) {
                return Optional.of(SensorReading.ZERO);
            }
            var binding = multiblockPart.binding();
            BlockPos controllerPos = BlockPos.of(binding.controllerPos());
            ServerLevel serverLevel = (ServerLevel) level;
            var chunk = serverLevel.getChunkSource().getChunkNow(
                controllerPos.getX() >> 4, controllerPos.getZ() >> 4);
            if (chunk == null
                    || !(chunk.getBlockEntities().get(controllerPos) instanceof MachineBlockEntity controller)
                    || controller.getLevel() != serverLevel || !controller.storageAutomationAllowed()
                    || controller.basicProcessing == null || controller.multiblockController == null
                    || !controller.multiblockController.definition().id().equals(binding.structureId())
                    || !controller.multiblockController.formedState().formed()
                    || !controller.multiblockController.isBound(getBlockPos().asLong())) {
                return Optional.of(SensorReading.ZERO);
            }
            source = controller;
        }
        if (source.processingCompletedGameTime != null
                && source.processingCompletedLevel == source.getLevel()
                && source.processingCompletedLevel.getGameTime() == source.processingCompletedGameTime) {
            return Optional.of(new SensorReading(1, 1));
        }
        return source.basicProcessing.state().progressReading();
    }

    private void recordProcessingResult(Level sourceLevel, BasicProcessingTickResult result) {
        if (result.event() == ProcessingTickEvent.COMPLETED && sourceLevel instanceof ServerLevel serverLevel) {
            processingCompletedGameTime = serverLevel.getGameTime();
            processingCompletedLevel = serverLevel;
        } else {
            clearProcessingCompletion();
        }
    }

    private void clearProcessingCompletion() {
        processingCompletedGameTime = null;
        processingCompletedLevel = null;
    }

    /** Existing machine control endpoint, including the source gas-only off command. */
    @Override
    public boolean supportsMachineControl() {
        return liquidBurningBox != null && liquidBurningBox.box.gas()
            || entry.family() == MachineFamily.BASIC_PROCESSING
            && basicProcessing != null && multiblockController == null
            || UniversalControlPorts.universal(this);
    }

    /** B04: applies an on/off command only for a supported host. */
    @Override
    public void setMachineOn(boolean on) {
        if (liquidBurningBox != null && liquidBurningBox.box.gas()) {
            if (!hasUnreadableSurvivalSteamState()) {
                var before=liquidBurningBox.box.snapshot();
                liquidBurningBox.box.setGasOn(on);
                if (!before.equals(liquidBurningBox.box.snapshot())) setChanged();
            }
            return;
        }
        if (UniversalControlPorts.universal(this)) {
            var control = UniversalControlPorts.port(this, null);
            if (control != null) control.setOn(on);
            return;
        }
        if (!supportsMachineControl()) {
            throw new UnsupportedOperationException(
                "Machine " + entry.id() + " does not support machine control"
            );
        }
        basicProcessing.setMachineOn(on);
    }

    /** B04: server-only refresh of an installed Redstone Machine Switch command. */
    public void refreshMachineControl() {
        if (level == null || level.isClientSide) return;
        if (suppressMachineControl) return;
        if (UniversalControlPorts.universal(this) && !controlAccessAllowed()) return;
        if (!supportsMachineControl()) return;
        var signalView = (UniversalControlPorts.universal(this)
                || org.gt6modern.neoforge.attachment.PumpCoverHosts.hasPump(this)
                || org.gt6modern.neoforge.attachment.VentCoverHosts.hasVent(this))
            ? org.gt6modern.neoforge.transport.CatalogTransportBlockEntity.loadedSignalView(level)
            : org.gt6modern.neoforge.attachment.ConveyorCoverHosts.signalView(level, this);
        attachments.refreshMachineControl(
            side -> signalView.getSignal(
                getBlockPos().relative(AttachmentDirections.direction(side)),
                AttachmentDirections.direction(side)
            ),
            this::setMachineOn
        );
    }

    /** P12-G03 S4 gap 5: the drill runtime, or null for other machines. */
    public BedrockDrillRuntime bedrockDrill() {
        return bedrockDrill;
    }

    /** Ordinary Chest storage runtime, or null for every non-chest machine. */
    public CatalogChestRuntime chest() {
        return chest;
    }

    /** Catalog Drawer storage runtime, or null for every non-drawer machine. */
    public CatalogDrawerRuntime drawer() {
        return drawer;
    }

    /** Catalog Locker storage runtime, or null for every non-locker machine. */
    public CatalogLockerRuntime locker() {
        return locker;
    }

    public boolean isMaterialChest() { return chestLockerVariant != null && chestLockerVariant.chest(); }
    public boolean isMaterialLocker() { return chestLockerVariant != null && chestLockerVariant.locker(); }
    public boolean lockerRunning() { return isMaterialLocker() && lockerUnreadableEnvelope == null && locker != null && !locker.isEmpty(); }
    public boolean lockerRunningPossible() { return lockerRunning(); }
    public boolean lockerRunningActively() { return lockerRunning(); }
    public boolean lockerRunningPassively() { return lockerRunning(); }
    public boolean lockerRunningSuccessfully() { return lockerRunning(); }
    public float materialChestLid(float partialTick) { return chestOpeners == null ? 0 : chestOpeners.openness(partialTick); }
    int materialChestOpenerCount() { return chestOpeners == null ? 0 : chestOpeners.count(); }
    void recheckMaterialChestOpeners() { if (chestOpeners != null) chestOpeners.recheck(); }
    public static void clientTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity host) {
        if (host.chestOpeners != null) host.chestOpeners.clientTick();
    }
    boolean hasUnreadableChestSnapshot() { return chestUnreadableEnvelope != null; }
    boolean hasUnreadableB04StorageCovers() {
        return storageUnreadableLiveCovers != null || hasUnreadableB04StorageSnapshot();
    }

    boolean hasUnreadableB04StorageSnapshot() {
        if (usbSwitch != null && usbSwitch.unreadable()) return true;
        return lockerUnreadableEnvelope != null || storageUnreadableEnvelope != null;
    }

    /** Finite supported B04 owners; material Chest/Bottle recovery stays on its dedicated path. */
    boolean preservesB04LiveCovers() {
        return isMaterialLocker()
            || org.gt6modern.core.machine.MaterialStorageVariant.forEntry(entry)
                .filter(org.gt6modern.core.machine.MaterialStorageVariant::bookshelf).isPresent()
            || org.gt6modern.core.machine.NativeWoodStorageVariant.forEntry(entry)
                .filter(wood -> wood.bookshelf(entry)).isPresent()
            || org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry).isPresent()
            || org.gt6modern.core.machine.MaterialHopperVariant.forEntry(entry).isPresent()
            || org.gt6modern.core.machine.BookshelfVariant.forEntry(entry).isPresent()
            || org.gt6modern.core.machine.ItemBarrelBoxVariant.forEntry(entry).isPresent()
            || massStorage != null && entry.id().toString().equals("gt6modern:machine/storage_item/6200187")
            || chest != null && entry.id().toString().equals("gt6modern:machine/storage_item/32745")
            // Historical generic Bin covers remain recovery-only, never active or installable.
            || enderGarbageBin != null && entry.id().toString().equals("gt6modern:machine/storage_item/32709");
    }

    boolean hasChestLegacyCover(AttachmentSide side) {
        return !hasUnreadableChestSnapshot() && chestLegacyCovers != null && chestLegacyCovers.attachment(side).isPresent();
    }
    java.util.Optional<org.gt6modern.core.attachment.AttachmentId> chestLegacyCoverId(AttachmentSide side) {
        return chestLegacyCovers == null ? java.util.Optional.empty()
            : chestLegacyCovers.attachment(side).map(org.gt6modern.core.attachment.SideAttachment::id);
    }
    java.util.Optional<org.gt6modern.core.attachment.SideAttachment> removeChestLegacyCover(AttachmentSide side) {
        return hasUnreadableChestSnapshot() || chestLegacyCovers == null
            ? java.util.Optional.empty() : chestLegacyCovers.remove(side);
    }
    void dropChestLegacyCovers(Level level, BlockPos pos) {
        if (hasUnreadableChestSnapshot()) return;
        if (chestLegacyCovers != null) {
            org.gt6modern.neoforge.attachment.SideAttachmentInteractions.dropCovers(level, pos, chestLegacyCovers);
            chestLegacyCovers = null;
        }
    }
    /** Base05Inventories trashes selected whole slots into the overworld pool exactly once. */
    void applyChestLockerExplosion(net.minecraft.util.RandomSource random) {
        if (level instanceof ServerLevel server) {
            applyChestLockerExplosion(random, EnderGarbageItemPool.get(server));
        }
    }

    // Minimal no-world seam for deterministic source-contract unit tests.
    void applyChestLockerExplosion(net.minecraft.util.RandomSource random, EnderGarbageItemPool pool) {
        if (chestLockerVariant == null || chestLockerExplosionApplied || hasUnreadableChestSnapshot() || lockerUnreadableEnvelope != null) return;
        chestLockerExplosionApplied = true;
        net.minecraft.world.Container inventory = isMaterialChest() ? chest : locker;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (random.nextInt(3) != 0) {
                ItemStack stack = inventory.getItem(slot);
                pool.deposit(stack, stack.getCount());
                inventory.removeItemNoUpdate(slot);
            }
        }
        inventory.setChanged();
    }

    public CatalogBottleCrateRuntime bottleCrate() { return bottleCrate; }

    private boolean isHistoricalCoveredBottleCrate() {
        return bottleCrate != null && (entry.id().toString().equals("gt6modern:machine/storage_item/8700229")
            || entry.id().toString().equals("gt6modern:machine/storage_item/8600189"));
    }

    /** The exact incoming snapshot owns both stored bottles and paid legacy covers. */
    boolean hasUnreadableBottleCrateSnapshot() { return bottleCrateUnreadableEnvelope != null; }

    void dropBottleCrateLegacyCovers(Level level, BlockPos pos) {
        if (hasUnreadableBottleCrateSnapshot()) return;
        if (bottleCrateLegacyCovers != null) {
            org.gt6modern.neoforge.attachment.SideAttachmentInteractions.dropCovers(level, pos, bottleCrateLegacyCovers);
            bottleCrateLegacyCovers = null;
        }
    }

    /** Unreadable paid-cover records must stay with the host until their codec is available. */
    boolean hasUnrecoverableMechanicalSafeCovers() {
        return mechanicalSafeUnreadableLiveCovers != null || mechanicalSafeUnreadableLegacyCovers != null
            || mechanicalSafeUnreadableQuarantinedCovers != null || mechanicalSafeLegacyCoverOverflow;
    }

    /** Only fully decoded records can return items; clear each before exposing its drops. */
    void dropMechanicalSafeLegacyCovers(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        var pending = mechanicalSafeLegacyCovers;
        var quarantined = mechanicalSafeQuarantinedCovers;
        if (pending == null && quarantined == null) return;
        mechanicalSafeLegacyCovers = null;
        mechanicalSafeQuarantinedCovers = null;
        setChanged();
        if (pending != null) org.gt6modern.neoforge.attachment.SideAttachmentInteractions.dropCovers(level, pos, pending);
        if (quarantined != null) org.gt6modern.neoforge.attachment.SideAttachmentInteractions.dropCovers(level, pos, quarantined);
    }

    /** Decode off-host: even a late host_state failure must never commit a partial paid record. */
    private SideAttachmentComponent stageMechanicalSafePendingCover(Tag payload) {
        if (payload == null) return null;
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::setChanged);
        try {
            if (!(payload instanceof CompoundTag compound)) {
                throw new IllegalArgumentException("Pending covers are not a compound");
            }
            validateCoverShape(compound);
            staged.loadPersistent(compound);
            return staged;
        } catch (Exception exception) {
            LOGGER.warn("Preserving unreadable paid Safe covers for {} at {}: {}. Harvest/explosion removal is "
                + "blocked; restore the missing attachment registration or supported schema and reload to recover.",
                entry.id(), getBlockPos(), exception.getMessage());
            return null;
        }
    }

    private void readMechanicalSafePendingCovers(CompoundTag machine) {
        Tag pending = machine.get("mechanical_safe_displaced_covers");
        mechanicalSafeLegacyCovers = stageMechanicalSafePendingCover(pending);
        mechanicalSafeUnreadableLegacyCovers = pending != null && mechanicalSafeLegacyCovers == null ? pending.copy() : null;
        Tag quarantined = machine.get("mechanical_safe_quarantined_covers");
        mechanicalSafeQuarantinedCovers = stageMechanicalSafePendingCover(quarantined);
        mechanicalSafeUnreadableQuarantinedCovers = quarantined != null && mechanicalSafeQuarantinedCovers == null
            ? quarantined.copy() : null;
        mechanicalSafeLegacyCoverOverflow = false;
    }

    /** Unreadable paid-cover records must stay with the host until their codec is available. */
    boolean hasUnrecoverableKeyLockedSafeCovers() {
        return keyLockedSafeUnreadableLegacyCovers != null
            || keyLockedSafeUnreadableQuarantinedCovers != null || keyLockedSafeLegacyCoverOverflow;
    }

    /** Only fully decoded records can return items; clear each before exposing its drops. */
    void dropKeyLockedSafeLegacyCovers(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        var pending = keyLockedSafeLegacyCovers;
        var quarantined = keyLockedSafeQuarantinedCovers;
        if (pending == null && quarantined == null) return;
        keyLockedSafeLegacyCovers = null;
        keyLockedSafeQuarantinedCovers = null;
        setChanged();
        if (pending != null) org.gt6modern.neoforge.attachment.SideAttachmentInteractions.dropCovers(level, pos, pending);
        if (quarantined != null) org.gt6modern.neoforge.attachment.SideAttachmentInteractions.dropCovers(level, pos, quarantined);
    }

    /** Decode off-host: even a late host_state failure must never commit a partial paid record. */
    private SideAttachmentComponent stageKeyLockedSafePendingCover(Tag payload) {
        if (payload == null) return null;
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::setChanged);
        try {
            if (!(payload instanceof CompoundTag compound)) {
                throw new IllegalArgumentException("Pending covers are not a compound");
            }
            validateKeyLockedSafeCoverLayout(compound);
            staged.loadPersistent(compound);
            return staged;
        } catch (Exception exception) {
            LOGGER.warn("Preserving unreadable paid Key Locked Safe covers for {} at {}: {}. Harvest/explosion removal is "
                + "blocked; restore the missing attachment registration or supported schema and reload to recover.",
                entry.id(), getBlockPos(), exception.getMessage());
            return null;
        }
    }

    private void readKeyLockedSafePendingCovers(CompoundTag machine) {
        Tag pending = machine.get("key_locked_safe_displaced_covers");
        keyLockedSafeLegacyCovers = stageKeyLockedSafePendingCover(pending);
        keyLockedSafeUnreadableLegacyCovers = pending != null && keyLockedSafeLegacyCovers == null ? pending.copy() : null;
        Tag quarantined = machine.get("key_locked_safe_quarantined_covers");
        keyLockedSafeQuarantinedCovers = stageKeyLockedSafePendingCover(quarantined);
        keyLockedSafeUnreadableQuarantinedCovers = quarantined != null && keyLockedSafeQuarantinedCovers == null
            ? quarantined.copy() : null;
        keyLockedSafeLegacyCoverOverflow = false;
    }

    private void bottleCrateChanged() {
        setChanged();
        if (level != null && !level.isClientSide && !isRemoved() && !chunkUnloaded) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    /** Catalog Hopper world-host runtime, or null for every non-hopper machine. */
    public CatalogHopperRuntime hopper() {
        return hopper;
    }

    /**
     * B04: transient per-BE explosion-context flag. Set only while this block entity's
     * protected {@code onExplosionHit} delegates to super, read by {@code getDrops} for the
     * mass-storage preview, and restored from the saved previous value. No static, thread or
     * block-singleton state.
     */
    private boolean massStorageExplosionContext;

    /** Whether this block entity is currently inside a wrapped explosion loot evaluation. */
    boolean massStorageExplosionContext() {
        return massStorageExplosionContext;
    }

    /** Sets this block entity's explosion-context flag. */
    void setMassStorageExplosionContext(boolean value) {
        this.massStorageExplosionContext = value;
    }

    /** B04: mass storage runtime, or null for every non-mass-storage machine. */
    public CatalogMassStorageRuntime massStorage() {
        return massStorage;
    }

    /** D1: current mass storage display, client projection when present else a fresh capture. */
    public MassStorageDisplayState massStorageDisplay() {
        if (massStorage == null) return null;
        return clientMassStorageDisplay != null ? clientMassStorageDisplay : MassStorageDisplayState.capture(massStorage);
    }

    /** D1: mass runtime change callback; marks dirty and syncs display only for mass machines. */
    public void massStorageDisplayChanged() {
        setChanged();
        if (massStorage == null) return;
        MassStorageDisplayState fresh = MassStorageDisplayState.capture(massStorage);
        boolean changed = !fresh.equals(lastMassStorageDisplay);
        lastMassStorageDisplay = fresh;
        if (!restoringMassStorageDisplay && changed && massStorageAutomationAllowed() && level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    public CatalogEnderGarbageBinRuntime enderGarbageBin() {
        return enderGarbageBin;
    }

    @Override
    public FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side) {
        if (fluidBedBurningBox != null) return fluidBedBurningBox.transaction(side,false);
        if (liquidBurningBox != null) return liquidBurningBox.transaction(side,false);
        return enderGarbageBin == null ? null : enderGarbageBin.openFluidFunnelTarget(side);
    }

    @Override
    public FluidTapTransactionalSource openFluidTapSource(Direction side) {
        if (fluidBedBurningBox != null) return fluidBedBurningBox.transaction(side,true);
        if (liquidBurningBox != null) return liquidBurningBox.transaction(side,true);
        return enderGarbageDump == null ? null : enderGarbageDump.openFluidTapSource(side);
    }

    @Override
    public FluidTapTransactionalSource openFluidNozzleSource(Direction side) {
        return enderGarbageDump == null ? null : enderGarbageDump.openFluidNozzleSource(side);
    }

    public net.minecraft.world.MenuProvider enderGarbageBinMenuProvider() {
        if (enderGarbageBin == null) return null;
        return new net.minecraft.world.SimpleMenuProvider(
            (id, inventory, player) -> enderGarbageBin.stillValid(player)
                ? enderGarbageBin.createMenu(id, inventory) : null,
            getBlockState().getBlock().asItem().getName(getBlockState().getBlock().asItem().getDefaultInstance()));
    }

    public CatalogEnderGarbageDumpRuntime enderGarbageDump() {
        return enderGarbageDump;
    }

    /** B04: one-instance removal owner for the next lifecycle stage, or null. */
    MassStorageRemoval massStorageRemoval() {
        return massStorageRemoval;
    }

    @Override
    public boolean canInstallAttachment(AttachmentSide side) {
        if (hasUnreadableSurvivalSteamState()) return false;
        if (advancedButton != null) return false;
        if (hasUnreadableB04StorageCovers()) return false;
        if (enderGarbageBin != null || bottleCrate != null || isMaterialChest() || StorageInserterInteractions.handles(entry)) return false;
        if (mechanicalSafe != null) return mechanicalSafeUnreadableLiveCovers == null && side != toAttachmentSide(facing());
        if (keyLockedSafe != null) return side != toAttachmentSide(facing());
        if (bookshelf != null) return AttachmentDirections.direction(side).getAxis() != facing().getAxis();
        if (hopper != null) return side == AttachmentSide.UP;
        return drawer == null || side != toAttachmentSide(facing());
    }

    public boolean canUseStorage(Player player) {
        if (hasUnreadableB04StorageSnapshot()) return false;
        if (level == null || player == null) return false;
        if (isRemoved() || chunkUnloaded) return false;
        if (!(level instanceof ServerLevel serverLevel)) return false;
        if (!(player.level() instanceof ServerLevel playerLevel) || playerLevel != serverLevel) return false;
        if (player.isSpectator()) return false;
        if (!player.mayBuild()) return false;
        if (!level.mayInteract(player, getBlockPos())) return false;
        var chunk = serverLevel.getChunkSource().getChunkNow(getBlockPos().getX() >> 4, getBlockPos().getZ() >> 4);
        if (chunk == null || chunk.getBlockEntities().get(getBlockPos()) != this) return false;
        double dx = player.getX() - (getBlockPos().getX() + 0.5);
        double dy = player.getY() - (getBlockPos().getY() + 0.5);
        double dz = player.getZ() - (getBlockPos().getZ() + 0.5);
        return dx * dx + dy * dy + dz * dz <= 64.0;
    }

    /** Inserter targets use the current-owner and player gates, without an 8-block target cap. */
    boolean canUseStorageInserterTarget(Player player) {
        if (massStorage == null || !massStorageAutomationAllowed()) return false;
        if (!(level instanceof ServerLevel serverLevel) || player == null
                || player.level() != serverLevel) return false;
        return !player.isSpectator() && player.mayBuild()
                && serverLevel.mayInteract(player, getBlockPos());
    }

    private boolean storageAutomationAllowed() {
        if (hasUnreadableB04StorageSnapshot()) return false;
        if (isRemoved() || chunkUnloaded) return false;
        if (!(level instanceof ServerLevel serverLevel)) return false;
        var chunk = serverLevel.getChunkSource().getChunkNow(getBlockPos().getX() >> 4, getBlockPos().getZ() >> 4);
        return chunk != null && chunk.getBlockEntities().get(getBlockPos()) == this;
    }

    public boolean chestStillValid(Player player) {
        if (chest == null || hasUnreadableChestSnapshot() || level == null || player == null) return false;
        if (level.isClientSide || isRemoved() || chunkUnloaded) return false;
        if (!storageAutomationAllowed()) return false;
        if (player.level() != getLevel()) return false;
        if (player.isSpectator()) return false;
        if (!player.mayBuild()) return false;
        if (!level.mayInteract(player, getBlockPos())) return false;
        double dx = player.getX() - (getBlockPos().getX() + 0.5);
        double dy = player.getY() - (getBlockPos().getY() + 0.5);
        double dz = player.getZ() - (getBlockPos().getZ() + 0.5);
        return dx * dx + dy * dy + dz * dz <= 64.0;
    }

    public boolean canOpenChest(Player player) {
        if (!chestStillValid(player)) return false;
        BlockPos above = getBlockPos().above();
        return !level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN);
    }

    public net.minecraft.world.MenuProvider chestMenuProvider() {
        if (chest == null) {
            return null;
        }
        net.minecraft.world.item.Item item = getBlockState().getBlock().asItem();
        net.minecraft.network.chat.Component title = item.getName(item.getDefaultInstance());
        return new net.minecraft.world.SimpleMenuProvider(
            (id, inventory, player) -> canOpenChest(player) ? chest.createMenu(id, inventory) : null,
            title
        );
    }

    private IItemHandler createChestItemHandler() {
        final IItemHandler delegate = chest.itemHandler();
        return new IItemHandler() {
            @Override public int getSlots() { return delegate.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) {
                if (!chestAutomationAllowed()) return ItemStack.EMPTY;
                return delegate.getStackInSlot(slot);
            }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (!chestAutomationAllowed()) return stack;
                return delegate.insertItem(slot, stack, simulate);
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!chestAutomationAllowed()) return ItemStack.EMPTY;
                return delegate.extractItem(slot, amount, simulate);
            }
            @Override public int getSlotLimit(int slot) { return delegate.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                if (!chestAutomationAllowed()) return false;
                return delegate.isItemValid(slot, stack);
            }
        };
    }

    private boolean chestAutomationAllowed() {
        if (chest == null || hasUnreadableChestSnapshot() || hasUnreadableB04StorageSnapshot() || isRemoved() || chunkUnloaded) return false;
        if (!(level instanceof ServerLevel serverLevel)) return false;
        var chunk = serverLevel.getChunkSource().getChunkNow(getBlockPos().getX() >> 4, getBlockPos().getZ() >> 4);
        return chunk != null && chunk.getBlockEntities().get(getBlockPos()) == this;
    }

    public IItemHandler itemHandler(Direction side) {
        if (advancedButton != null) return null;
        // Unsupported historical generic-shell covers remain recoverable, but never gate a Bin.
        if (enderGarbageBin != null) return enderGarbageBin.itemHandler(side);
        if (bottleCrate != null) return bottleCrate.itemHandler();
        if (isMaterialChest()) return chestItems;
        IItemHandler raw = rawItemHandler(side);
        if (raw == null || side == null) return raw;
        var attachmentSide = toAttachmentSide(side);
        var policy = attachments.accessPolicy(attachmentSide);
        if (!policy.allowsItemInsert() && !policy.allowsItemExtract()) return null;
        // P12-E02 S2: a configured cover enforces its resource-level list per operation;
        // with no cover the raw view is returned unchanged.
        if (attachments.attachment(attachmentSide).isPresent()) {
            return new PolicyGatedItemHandler(raw, attachments, attachmentSide);
        }
        return raw;
    }

    /** One operation, retaining the actual side/cover gates for extraction. */
    public IItemHandler conveyorSource(Direction side) {
        if (side == null || !(bookshelf != null || drawer != null || locker != null
                || hopper != null || massStorage != null)) return null;
        IItemHandler sided = itemHandler(side);
        if (sided == null) return null;
        if (massStorage != null) return massStorage.conveyorSource(sided);
        if (hopper != null) {
            // Queue view slot 1 is the physical last slot; public insertion admits only slot 0.
            return org.gt6modern.neoforge.attachment.ConveyorCoverHosts.ownedSource(sided,
                (slot, stack) -> hopper.internalItemHandler().insertItem(hopper.policy().globalSlot(slot), stack, false));
        }
        // Bookshelf's sided raw handler already embeds cover predicates; its known owned
        // unsided slots have the same indices and are used for restitution only, never extraction.
        IItemHandler raw = bookshelf != null ? bookshelf.itemHandler(null) : rawItemHandler(side);
        return org.gt6modern.neoforge.attachment.ConveyorCoverHosts.ownedSource(
            sided, (slot, stack) -> raw.insertItem(slot, stack, false));
    }

    private IItemHandler rawItemHandler(Direction side) {
        if (usbSwitch != null) return usbSwitch.live() ? usbSwitch.inventory() : null;
        if (filter != null) return filter.items(side);
        if (extender != null) return extender.items(side);
        if (bookshelf != null) return bookshelf.itemHandler(side);
        if (chest != null) return chestItems;
        if (drawer != null) return drawer.itemHandler(side);
        if (locker != null) return locker.itemHandler();
        if (bottleCrate != null) return bottleCrate.itemHandler();
        if (hopper != null) return hopper.itemHandler(side);
        if (massStorage != null) return massStorage.itemHandler(side);

        if (enderGarbageDump != null) return enderGarbageDump.itemHandler();
        // P12-E08 S3/B04: legacy portals relay sided item access to the paired portal's
        // neighbour through the dynamic facade, which re-resolves the live pair per operation.
        if (portalRelayAccess != null) {
            return portalRelayAccess.items(side);
        }
        if (bedrockDrill != null) {
            return bedrockDrill.itemHandler();
        }
        // P12-E09 S4: legacy unformed multiblocks accept nothing.
        if (multiblockController != null && !multiblockController.formedState().formed()) return null;
        if (fluidBedBurningBox != null) return fluidBedBurningBox.itemHandler(side);
        if (survivalSteam != null) return survivalSteam.items(side, facing());
        if (basicProcessing == null) {
            // P12-E09 S5: formed controllers without a processing runtime expose the
            // shared hatch inventory instead (legacy part → controller delegation).
            if (multiblockController != null && multiblockInventory != null) {
                return side == Direction.DOWN
                    ? multiblockInventory.outputView() : multiblockInventory.inputView();
            }
            return null;
        }
        return side == Direction.DOWN
            ? basicProcessing.inventory().outputView()
            : basicProcessing.inventory().inputView();
    }

    public IFluidHandler fluidHandler(Direction side) {
        if (advancedButton != null) return null;
        if (usbSwitch != null) return null;
        if (enderGarbageBin != null) return enderGarbageBin.fluidHandler();
        IFluidHandler raw = rawFluidHandler(side);
        if (raw == null || side == null) return raw;
        var attachmentSide = toAttachmentSide(side);
        var policy = attachments.accessPolicy(attachmentSide);
        if (!policy.allowsFluidFill() && !policy.allowsFluidDrain()) return null;
        // P12-E02 S2: a configured cover enforces its resource-level list per operation;
        // with no cover the raw view is returned unchanged.
        if (attachments.attachment(attachmentSide).isPresent()) {
            return new PolicyGatedFluidHandler(raw, attachments, attachmentSide);
        }
        return raw;
    }

    /** Actual bottom output policy plus a private per-original-tank Pump rollback session. */
    public FluidTapTransactionalSource pumpSource(Direction side) {
        if (basicProcessing == null || side != Direction.DOWN || !(level instanceof ServerLevel server)
                || !org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this)) return null;
        IFluidHandler sided = fluidHandler(side);
        if (sided == null) return null;
        return basicProcessing.fluids().openPumpOutputSource(sided,
            () -> org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this));
    }

    private IFluidHandler rawFluidHandler(Direction side) {
        if (enderGarbageDump != null) return enderGarbageDump.fluidHandler();
        if (filter != null) return filter.fluids(side);
        if (extender != null) return extender.fluids(side);
        // P12-E08 S3/B04: legacy portals relay sided fluid access to the paired portal's
        // neighbour through the dynamic facade, which re-resolves the live pair per operation.
        if (portalRelayAccess != null) {
            return portalRelayAccess.fluids(side);
        }
        if (bedrockDrill != null) {
            return bedrockDrill.fluidHandler();
        }
        // P12-E09 S4: legacy unformed multiblocks accept nothing.
        if (multiblockController != null && !multiblockController.formedState().formed()) return null;
        if (fluidBedBurningBox != null) return fluidBedBurningBox.fluidHandler(side);
        if (liquidBurningBox != null) return liquidBurningBox.fluidHandler(side);
        if (survivalSteam != null) return survivalSteam.fluids(side);
        if (catalogSteamEngine != null) return catalogSteamEngine.fluids(side);
        if (basicProcessing == null) {
            return null;
        }
        // Canner (Loader_MultiTileEntities 1379–1383): top/left input, bottom/right output.
        if (BasicProcessingMachineRuntime.isCannerFluidBoundary(entry)) {
            if (side == null) return basicProcessing.fluids().inputView();
            if (org.gt6modern.core.machine.MachineEnergySides.sideAllowed(2 | 4, facing().ordinal(), side.ordinal()))
                return basicProcessing.fluids().inputView();
            if (org.gt6modern.core.machine.MachineEnergySides.sideAllowed(1 | 16, facing().ordinal(), side.ordinal()))
                return basicProcessing.fluids().outputView();
            return null;
        }
        // Smelter (Loader_MultiTileEntities 1431–1434): top input, source-relative right output.
        if (BasicProcessingMachineRuntime.isSmelterFluidBoundary(entry)) {
            if (side == null || side == Direction.UP) return basicProcessing.fluids().inputView();
            if (org.gt6modern.core.machine.MachineEnergySides.sideAllowed(16, facing().ordinal(), side.ordinal()))
                return basicProcessing.fluids().outputView();
            return null;
        }
        // Dryer (Loader_MultiTileEntities 1477–1480): top fluid outlet, back/left inlet.
        if (entry.family() == MachineFamily.BASIC_PROCESSING
                && entry.legacyId() >= 20311 && entry.legacyId() <= 20314) {
            if (side == null) return basicProcessing.fluids().inputView();
            if (side == Direction.UP) return basicProcessing.fluids().outputView();
            return org.gt6modern.core.machine.MachineEnergySides.sideAllowed(
                32 | 4, facing().ordinal(), side.ordinal()) ? basicProcessing.fluids().inputView() : null;
        }
        return side == Direction.DOWN
            ? basicProcessing.fluids().outputView()
            : basicProcessing.fluids().inputView();
    }

    /**
     * Native GT packet receiver boundary.  Generic catalog machines retain their
     * family-wide receive handler; solar panels are active emitters and expose none.
     */
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (advancedButton != null) return null;
        if (usbSwitch != null) return null;
        // P12-E02 S2: the cover connection policy gates every energy route this shell exposes, so
        // it is evaluated before any family-specific early return (portal relay, survival steam,
        // drill, multiblock controller, basic processing).
        // Null side = context-free probe, skips the cover filter.
        if (side != null) {
            var policy = attachments.accessPolicy(toAttachmentSide(side));
            if (!policy.allowsConnection()) return null;
        }
        // P12-E08 S3/B04: legacy portals relay sided GT energy access to the paired portal's
        // neighbour through the dynamic facade, which re-resolves the live pair per operation.
        if (portalRelayAccess != null) {
            return portalRelayAccess.energy(side);
        }
        if (liquidBurningBox != null || fluidBedBurningBox != null || catalogSteamEngine != null) return null; // paid fuel, not an energy receiver
        if (survivalSteam != null) return survivalSteam.energy();
        // P12-G03 S4 gap 5: the drill exposes its own RU input guard (capacity
        // 40000, size window 4096, over-size explosion) instead of the shell.
        if (bedrockDrill != null) {
            return multiblockController == null || multiblockController.formedState().formed()
                ? bedrockDrill.energyHandler() : null;
        }
        // P12-E09 S5: unformed multiblocks accept no energy (extends the S4 item/fluid
        // invariant to the energy boundary).
        if (multiblockController != null && !multiblockController.formedState().formed()) return null;
        // P12-E09 S5: formed controllers without a processing runtime expose the
        // shared multiblock energy interface on every side.
        if (multiblockController != null && basicProcessing == null) {
            return multiblockEnergy == null ? null : multiblockEnergy.handler();
        }
        // ISSUE-178 S1c: the cover connection policy already gated this method at its entry
        // (P12-E02 S2 moved it before every family-specific early return).
        if (basicProcessing != null) {
            if (entry.family() == MachineFamily.BASIC_PROCESSING && side != null
                && !org.gt6modern.core.machine.MachineEnergySides.sideAllowed(
                    org.gt6modern.core.machine.MachineEnergySides.parseLegacyMask(entry.energyAcceptedSides()),
                    facing().ordinal(), side.ordinal())) return null;
            return nativeHandler;
        }
        if (!isEnergyFamily(entry.family())) return null;
        // GT energy handlers are receive-only. Solar generation actively queries its
        // neighbour during the server tick and must never masquerade as a receiver.
        if (solar != null) return null;
        return nativeHandler;
    }

    /** Server-authoritative on/off state; retained across restart for electric solar panels. */
    public boolean setSolarStopped(boolean stopped) {
        if (solar == null) return false;
        solar.setStopped(stopped);
        setChanged();
        return true;
    }

    /** ISSUE-178 S1b / P12-E02 S2: installs a cover attachment on the given face. */
    public void installCover(Direction side, org.gt6modern.core.attachment.SideAttachment attachment) {
        if (advancedButton != null) throw new IllegalArgumentException("Advanced buttons cannot host covers");
        if (hasUnreadableB04StorageCovers()) throw new IllegalArgumentException("Unreadable storage covers");
        if (enderGarbageBin != null || bottleCrate != null || isMaterialChest()) throw new IllegalArgumentException("This storage cannot host covers");
        attachments.install(toAttachmentSide(side), attachment);
    }

    /** ISSUE-178 S1b / P12-E02 S2: removes the cover attachment on the given face. */
    public void removeCover(Direction side) {
        attachments.remove(toAttachmentSide(side));
    }

    /** Invalidates the legacy top-sky cache after a neighbouring block changes. */
    public void invalidateSolarSkyCache() {
        if (solar == null) return;
        solar.invalidateSkyCache();
        setChanged();
    }

    /** Server-side caller for the validated empty-hand solar-panel control. */
    public boolean toggleSolarStoppedByPlayer() {
        if (solar == null) return false;
        setSolarStopped(!solar.snapshot().stopped());
        return solar.snapshot().stopped();
    }

    public SolarPanelSnapshot solarState() {
        return solar == null ? null : solar.snapshot();
    }

    /**
     * H03 S2: declares where this machine's visual state comes from. The supplier runs
     * once per server tick; family runtimes that mean "running" register themselves,
     * otherwise the built-in basic-processing projection (or IDLE) applies.
     */
    public void setVisualStateSource(java.util.function.Supplier<MachineVisualState> source) {
        this.visualStateSource = java.util.Objects.requireNonNull(source, "source");
    }

    /** Server: freshly computed state. Client: last value synced through the update tag. */
    public MachineVisualState visualState() {
        return getLevel() != null && getLevel().isClientSide
            ? clientVisualState : computeVisualState();
    }

    /** Package-visible client mirror (mirrors the BronzeSteamEngine test accessor). */
    MachineVisualState synchronizedVisualState() {
        return clientVisualState;
    }

    private MachineVisualState computeVisualState() {
        if (hasUnreadableB04StorageSnapshot()) return MachineVisualState.IDLE;
        if (keyLockedSafe != null) return keyLockedSafe.opened() ? MachineVisualState.ACTIVE : MachineVisualState.IDLE;
        if (visualStateSource != null) return visualStateSource.get();
        if (basicProcessing != null) {
            return MachineVisualState.fromProcessing(basicProcessing.state().phase());
        }
        return MachineVisualState.IDLE;
    }

    /**
     * H03 S2: pushes the computed visual state to clients. Two channels, mirroring the
     * reviewed Crusher/SteamEngine pattern: the {@code machine_state} blockstate property
     * (drives model variants) and the BE update tag (for consumers reading data instead
     * of blockstates). Only a real change writes the world.
     */
    void syncVisualState(Level level) {
        visualState = computeVisualState();
        BlockState state = getBlockState();
        if (state.hasProperty(MachineBlock.VISUAL_STATE)
            && state.getValue(MachineBlock.VISUAL_STATE) != visualState) {
            level.setBlock(
                getBlockPos(),
                state.setValue(MachineBlock.VISUAL_STATE, visualState),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS
            );
        }
    }

    /** B04: sensor panel front facing; falls back to the pre-panel sampling convention. */
    public Direction sensorFrontFacing() {
        if (getLevel() != null && getLevel().isClientSide && clientSensorVisual != null) {
            return clientSensorVisual.front();
        }
        return sensorFront != null ? sensorFront : facing().getOpposite();
    }

    /** B04: sensor panel input facing; falls back to the pre-panel sampling convention. */
    public Direction sensorInputFacing() {
        if (getLevel() != null && getLevel().isClientSide && clientSensorVisual != null) {
            return clientSensorVisual.input();
        }
        return sensorInput != null ? sensorInput : facing();
    }

    /** B04: sets the panel facings; only the sensor fields change, never the block state. */
    public void setSensorFacings(Direction front, Direction input) {
        java.util.Objects.requireNonNull(front, "front");
        java.util.Objects.requireNonNull(input, "input");
        if (front == input) {
            throw new IllegalArgumentException("Sensor front and input must differ");
        }
        this.sensorFront = front;
        this.sensorInput = input;
    }

    /** B04: compact client visual for the renderer, or null for non-sensor machines. */
    public SensorPanelCodec.Visual sensorPanelVisual() {
        if (clientSensorVisual != null) {
            return clientSensorVisual;
        }
        if (sensor == null) return null;
        return SensorPanelCodec.visual(sensor.state(), sensorFrontFacing(), sensorInputFacing());
    }

    /** B04: common post-mutation bookkeeping for sensor panel state changes. */
    public void sensorPanelChanged(boolean notifyNeighbors) {
        if (sensor == null) return;
        setChanged();
        Level level = getLevel();
        if (level == null || level.isClientSide) return;
        BlockPos pos = getBlockPos();
        BlockState state = getBlockState();
        net.minecraft.world.level.block.Block block = state.getBlock();
        level.sendBlockUpdated(pos, state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        if (notifyNeighbors) {
            level.updateNeighborsAt(pos, block);
            level.updateNeighbourForOutputSignal(pos, block);
        }
    }

    /** P12-E08 S2/B04: exposed redstone level toward {@code side}; 0 on the input side. */
    public int sensorRedstoneOn(Direction side) {
        if (sensor == null) return 0;
        // An unsupported source never derives a measured level, so it must not
        // fabricate a FULL-mode signal; the connection-face rule still applies
        // to supported families.
        if (!sensor.supportsMeasurement()) return 0;
        // Legacy isProvidingWeakPower2: no output toward the connected neighbour.
        return side == sensorInputFacing() ? 0 : sensor.state().redstone();
    }

    /** B04 S2: true when this sensor samples any of the eight supported measurement families. */
    public boolean sensorMeasurementSupported() {
        return sensor != null && sensor.supportsMeasurement();
    }

    /**
     * B04 S2: last source-derived reading; empty before the first real sample
     * and for unsupported sources (which are deliberately distinct from a
     * faithful measured {@code (0, 0)} of an absent relevant container).
     */
    public java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> sensorReading() {
        return sensor == null ? java.util.Optional.empty() : sensor.lastReading();
    }

    /** P12-E08 S2: current sensor runtime state, or null for non-sensor machines. */
    public org.gt6modern.core.machine.sensor.SensorState sensorState() {
        return sensor == null ? null : sensor.state();
    }

    /** B04: true only for the TPS meter shell; gates the server-post registration. */
    boolean sensorIsTpsMeter() {
        return sensor != null && sensor.isTpsMeter();
    }

    /** B04: true when the sensor samples during the shared server-post phase. */
    boolean sensorIsPostTickMeasurement() {
        return sensor != null && sensor.isPostTickMeasurement();
    }

    /** B04: true for transport-flow metres (electrometer / laserometer). */
    boolean sensorIsTransportFlowMeter() {
        return sensor != null && sensor.isTransportFlowMeter();
    }

    /**
     * B04: fast, load-safe validity check for the server-post phase. The host
     * must be a live TPS meter or transport-flow meter that is not removed,
     * whose chunk has not unloaded, whose level still belongs to the given
     * server, and whose block entity at this position is still this instance.
     * Never loads a chunk.
     */
    boolean sensorPostStillValid(net.minecraft.server.MinecraftServer server) {
        if (!sensorIsPostTickMeasurement()) return false;
        if (isRemoved() || chunkUnloaded) return false;
        if (!(getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return false;
        if (serverLevel.getServer() != server) return false;
        BlockPos pos = getBlockPos();
        var chunk = serverLevel.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && chunk.getBlockEntities().get(pos) == this;
    }

    /**
     * B04: transport-flow server-post commit. Sampling happens inside
     * {@code runtime.commitTransportPost} (which drives helper.measure then
     * state.tick); the flow runtime's {@code sampledThisTick} flag is not used
     * here because it is exclusively normal-tick bookkeeping. Mirror the real
     * TPS Post commit and dirty the host unconditionally. Client payload fires
     * only on displayed change; neighbour + comparator only on redstone change.
     */
    void commitSensorTransportPost() {
        if (sensor == null || !sensor.isTransportFlowMeter()) return;
        int previousDisplayed = sensor.state().displayed();
        boolean redstoneChanged = sensor.commitTransportPost(getLevel(), getBlockPos(), sensorInputFacing());
        boolean displayedChanged = sensor.state().displayed() != previousDisplayed;
        setChanged();
        Level level = getLevel();
        if (displayedChanged) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        if (redstoneChanged) {
            notifySensorPostNeighbours(serverLevel);
        } else if (this.pendingSensorPostDustFaces != 0) {
            retrySensorPostDust(serverLevel);
        }
    }

    /** B04: true for pressure meters (runtime reports isPressureMeter). */
    boolean sensorIsPressureMeter() {
        return sensor != null && sensor.isPressureMeter();
    }

    /** Progress: true for progress meters (runtime reports isProgressMeter). */
    boolean sensorIsProgressMeter() {
        return sensor != null && sensor.isProgressMeter();
    }

    /** Deferred physical pressure-dust faces awaiting loaded dependencies. */
    private transient int pendingSensorPostDustFaces;

    /** Per-face cache of the first freshly missing dependency. */
    private transient BlockPos[] sensorPostDustMissing;
    /** Per-face retry countdown (100 Posts). */
    private transient int[] sensorPostDustCountdown100;

    /**
     * B04: pressure server-post commit. Mirrors the transport-flow post wrapper:
     * sampling in {@code commitPressurePost}; dirty host unconditionally, client
     * payload only on displayed change, neighbour + comparator only on redstone change.
     * Deferred retry resumes after dependencies load even when signal is unchanged.
     */
    void commitSensorPressurePost() {
        if (sensor == null || !sensor.isPressureMeter()) return;
        int previousDisplayed = sensor.state().displayed();
        boolean redstoneChanged = sensor.commitPressurePost(getLevel(), getBlockPos(), sensorInputFacing());
        boolean displayedChanged = sensor.state().displayed() != previousDisplayed;
        setChanged();
        Level level = getLevel();
        if (displayedChanged) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        if (redstoneChanged) {
            notifySensorPostNeighbours(serverLevel);
        } else if (this.pendingSensorPostDustFaces != 0) {
            retrySensorPostDust(serverLevel);
        }
    }

    /**
     * Progress server-post commit. Mirrors the pressure post wrapper: reads the
     * live provider after the normal tick; the unconditional setChanged already
     * has implicit comparator callbacks, and the explicit notifier runs on signal
     * change or retries pending work even when the signal is unchanged.
     */
    void commitSensorProgressPost() {
        if (sensor == null || !sensor.isProgressMeter()) return;
        int previousDisplayed = sensor.state().displayed();
        boolean previouslyAvailable = sensor.lastReading().isPresent();
        boolean redstoneChanged = sensor.commitProgressPost(getLevel(), getBlockPos(), sensorInputFacing());
        boolean displayedChanged = sensor.state().displayed() != previousDisplayed;
        boolean availabilityChanged = sensor.lastReading().isPresent() != previouslyAvailable;
        setChanged();
        Level level = getLevel();
        if (level != null && (displayedChanged || redstoneChanged || availabilityChanged)) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        if (redstoneChanged) {
            notifySensorPostNeighbours(serverLevel);
        } else if (this.pendingSensorPostDustFaces != 0) {
            retrySensorPostDust(serverLevel);
        }
    }

    /**
     * B04: pressure/progress direct-neighbor notifier. Signal change clears cached
     * per-face state and pending bits before notifying.
     */
    private void notifySensorPostNeighbours(net.minecraft.server.level.ServerLevel level) {
        if (this.sensorPostDustMissing == null) {
            this.sensorPostDustMissing = new BlockPos[6];
            this.sensorPostDustCountdown100 = new int[6];
        }
        for (int i = 0; i < 6; i++) {
            this.sensorPostDustMissing[i] = null;
            this.sensorPostDustCountdown100[i] = 0;
        }
        this.pendingSensorPostDustFaces = 0;

        BlockPos sourcePos = getBlockPos();
        BlockState sourceState = getBlockState();
        net.minecraft.world.level.block.Block sourceBlock = sourceState.getBlock();

        net.neoforged.neoforge.event.EventHooks.onNeighborNotify(
                level,
                sourcePos,
                sourceState,
                java.util.EnumSet.allOf(net.minecraft.core.Direction.class),
                false);

        for (Direction direction : net.minecraft.world.level.redstone.NeighborUpdater.UPDATE_ORDER) {
            int bit = 1 << direction.ordinal();
            int faceIndex = direction.ordinal();
            BlockPos target = sourcePos.relative(direction);
            net.minecraft.world.level.chunk.LevelChunk loadedChunk =
                    level.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4);
            if (loadedChunk == null) {
                // Direct absent face MUST mark pending.
                this.pendingSensorPostDustFaces |= bit;
                continue;
            }
            BlockState targetState = loadedChunk.getBlockState(target);
            if (targetState.is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE)
                    && !sensorPostDustDependenciesLoaded(level, target, faceIndex)) {
                this.pendingSensorPostDustFaces |= bit;
                continue;
            }
            this.pendingSensorPostDustFaces &= ~bit;
            level.neighborChanged(targetState, target, sourceBlock, sourcePos, false);
        }

        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            BlockPos firstPos = sourcePos.relative(side);
            net.minecraft.world.level.chunk.LevelChunk firstChunk =
                    level.getChunkSource().getChunkNow(firstPos.getX() >> 4, firstPos.getZ() >> 4);
            if (firstChunk == null) {
                continue;
            }
            BlockState firstState = firstChunk.getBlockState(firstPos);
            firstState.onNeighborChange(level, firstPos, sourcePos);
            if (!firstState.isRedstoneConductor(org.gt6modern.neoforge.transport.CatalogTransportBlockEntity.loadedSignalView(level), firstPos)) {
                continue;
            }

            BlockPos secondPos = firstPos.relative(side);
            net.minecraft.world.level.chunk.LevelChunk secondChunk =
                    level.getChunkSource().getChunkNow(secondPos.getX() >> 4, secondPos.getZ() >> 4);
            if (secondChunk == null) {
                continue;
            }
            BlockState secondState = secondChunk.getBlockState(secondPos);
            if (secondState.getWeakChanges(level, secondPos)) {
                level.neighborChanged(secondState, secondPos, sourceBlock, sourcePos, false);
            }
        }
    }

    /**
     * B04: deferred pressure redstone-dust retry. Checks direct target first,
     * clears on non-dust, then uses per-face cached missing dependency with
     * a countdown to avoid re-walking the closure every tick.
     */
    private void retrySensorPostDust(net.minecraft.server.level.ServerLevel level) {
        if (this.pendingSensorPostDustFaces == 0) {
            return;
        }
        BlockPos sourcePos = getBlockPos();
        BlockState sourceState = getBlockState();
        net.minecraft.world.level.block.Block sourceBlock = sourceState.getBlock();
        for (Direction direction : net.minecraft.world.level.redstone.NeighborUpdater.UPDATE_ORDER) {
            int bit = 1 << direction.ordinal();
            int faceIndex = direction.ordinal();
            if ((this.pendingSensorPostDustFaces & bit) == 0) {
                continue;
            }
            BlockPos target = sourcePos.relative(direction);
            net.minecraft.world.level.chunk.LevelChunk loadedChunk =
                    level.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4);
            if (loadedChunk == null) {
                continue;
            }
            BlockState targetState = loadedChunk.getBlockState(target);
            if (!targetState.is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE)) {
                this.pendingSensorPostDustFaces &= ~bit;
                this.sensorPostDustMissing[faceIndex] = null;
                this.sensorPostDustCountdown100[faceIndex] = 0;
                continue;
            }
            if (sensorPostDustDependenciesLoaded(level, target, faceIndex)) {
                this.pendingSensorPostDustFaces &= ~bit;
                level.neighborChanged(targetState, target, sourceBlock, sourcePos, false);
            }
        }
    }

    /**
     * Walks the iterative closure of actual vanilla redstone dust cells reachable within
     * Manhattan distance 2 of each preceding dust cell; all dependencies must be loaded
     * before the real callback fires. Arbitrary third-party block callbacks outside this
     * guarantee are not covered. A cached first-missing chunk avoids a full walk while
     * blocked. The countdown is measured in 100 posts; a cached chunk load causes a fresh
     * walk immediately, and every 100 blocked posts triggers a fresh walk to rediscover
     * changed topology. The first walk and every full walk remain O(reachable dust); this
     * amortizes repeat work but does not bound per-scan cost.
     */
    private boolean sensorPostDustDependenciesLoaded(
            net.minecraft.server.level.ServerLevel level, BlockPos firstDust, int faceIndex) {
        BlockPos cachedMissing = this.sensorPostDustMissing[faceIndex];
        if (cachedMissing != null) {
            net.minecraft.world.level.chunk.LevelChunk cachedChunk =
                    level.getChunkSource().getChunkNow(cachedMissing.getX() >> 4, cachedMissing.getZ() >> 4);
            if (cachedChunk == null) {
                if (--this.sensorPostDustCountdown100[faceIndex] > 0) {
                    return false;
                }
            }
            // Cached dependency loaded (or countdown expired): fall through and re-walk.
            this.sensorPostDustMissing[faceIndex] = null;
            this.sensorPostDustCountdown100[faceIndex] = 0;
        }

        net.minecraft.world.level.chunk.LevelChunk firstChunk =
                level.getChunkSource().getChunkNow(firstDust.getX() >> 4, firstDust.getZ() >> 4);
        if (firstChunk == null) {
            this.sensorPostDustMissing[faceIndex] = firstDust.immutable();
            this.sensorPostDustCountdown100[faceIndex] = 100;
            return false;
        }
        if (!firstChunk.getBlockState(firstDust).is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE)) {
            return true;
        }

        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.HashSet<BlockPos> visited = new java.util.HashSet<>();
        BlockPos firstImmutable = firstDust.immutable();
        queue.addLast(firstImmutable);
        visited.add(firstImmutable);

        while (!queue.isEmpty()) {
            BlockPos current = queue.pollFirst();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 2) {
                            continue;
                        }
                        BlockPos dependency = current.offset(dx, dy, dz).immutable();
                        net.minecraft.world.level.chunk.LevelChunk chunk =
                                level.getChunkSource().getChunkNow(
                                        dependency.getX() >> 4, dependency.getZ() >> 4);
                        if (chunk == null) {
                            this.sensorPostDustMissing[faceIndex] = dependency;
                            this.sensorPostDustCountdown100[faceIndex] = 100;
                            return false;
                        }
                        if (!chunk.getBlockState(dependency).is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE)) {
                            continue;
                        }
                        if (visited.add(dependency)) {
                            queue.addLast(dependency);
                        }
                    }
                }
            }
        }
        // Success: clear per-face state.
        this.sensorPostDustMissing[faceIndex] = null;
        this.sensorPostDustCountdown100[faceIndex] = 0;
        return true;
    }

    /**
     * B04: TPS server-post commit (legacy onServerTickPost, SERVER_TIME%20).
     * Surfaces the committed reading and fires block/comparator updates only
     * when the derived redstone level actually changed.
     */
    void commitSensorTpsPost() {
        if (sensor == null) return;
        int previousDisplayed = sensor.state().displayed();
        boolean redstoneChanged = sensor.commitTpsPost();
        boolean displayedChanged = sensor.state().displayed() != previousDisplayed;
        setChanged();
        Level level = getLevel();
        if (displayedChanged) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
        if (redstoneChanged) {
            level.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
            level.updateNeighbourForOutputSignal(getBlockPos(), getBlockState().getBlock());
        }
    }

    /** B04: screwdriver mode seam; kept for existing tests. */
    public boolean cycleSensorModeByPlayer() {
        if (sensor == null) return false;
        int previousRedstone = sensor.state().redstone();
        sensor.state().cycleMode();
        // Legacy screwdriver cycling only calls causeBlockUpdate() when the
        // emitted level actually dropped (MultiTileEntitySensorTE L238); that
        // call is the full neighbour notification, not just the comparator one.
        sensorPanelChanged(sensor.state().redstone() != previousRedstone);
        return true;
    }

    /** P12-E09 S3: current formed state of a mapped multiblock controller, or null. */
    public org.gt6modern.core.multiblock.MultiblockFormedState multiblockFormedState() {
        return multiblockController == null ? null : multiblockController.formedState();
    }

    /** P12-E09 S3: true when this machine acts as a multiblock controller. */
    public boolean isMultiblockController() {
        return multiblockController != null;
    }

    /**
     * G08/E09 review: push the reconciled controller bindings onto the part
     * block entities (legacy checkAndSetTarget re-targets every part on each
     * structure check), so formed parts actually gain the controller proxy
     * capability instead of only the controller-side link bookkeeping.
     */
    private void applyMultiblockPartBindings(Level level) {
        if (basicProcessing != null && level instanceof ServerLevel serverLevel) {
            applyProcessingPartBindings(serverLevel);
            return;
        }
        var diff = multiblockController.lastDiff();
        String structureId = multiblockController.definition().id();
        java.util.Map<Long, Integer> designs = partDesigns();
        for (long partPos : diff.added()) {
            BlockPos pos = BlockPos.of(partPos);
            if (level.getBlockEntity(pos) instanceof MachineBlockEntity part) {
                // Legacy checkAndSetTarget asserts *and sets* the cell design: the
                // controller hands each part its required design (the drill's y-1 edge
                // midpoints get design 3, every other cell 0). Comparing designs in the
                // structure check instead would deadlock a freshly built machine, so the
                // design travels with the binding (P12-G03 S4 gap 5, D156).
                part.multiblockPart.bind(
                    org.gt6modern.core.multiblock.MultiblockPartBinding.of(
                        structureId, getBlockPos().asLong(),
                        designs.getOrDefault(partPos, 0), 0));
                part.setChanged();
            }
        }
        for (long partPos : diff.removed()) {
            BlockPos pos = BlockPos.of(partPos);
            if (level.getBlockEntity(pos) instanceof MachineBlockEntity part
                && part.multiblockPart.isBound()) {
                part.multiblockPart.detach();
                part.setChanged();
            }
        }
    }

    /** Reassert reconstructed parts only during the controller's normal structure recheck. */
    private void applyProcessingPartBindings(ServerLevel level) {
        if (getLevel() != level || !storageAutomationAllowed()) return;
        String structureId = multiblockController.definition().id();
        if (multiblockController.formedState().formed()) {
            for (var design : partDesigns().entrySet()) {
                long partPos = design.getKey();
                if (!multiblockController.isBound(partPos)) continue;
                BlockPos pos = BlockPos.of(partPos);
                var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
                if (chunk == null
                        || !(chunk.getBlockEntities().get(pos) instanceof MachineBlockEntity part)
                        || part.entry.family() != MachineFamily.MULTIBLOCK_PART
                        || part.getLevel() != level || !part.storageAutomationAllowed()) continue;
                var binding = org.gt6modern.core.multiblock.MultiblockPartBinding.of(
                    structureId, getBlockPos().asLong(), design.getValue(), 0);
                if (!binding.equals(part.multiblockPart.binding())) {
                    part.multiblockPart.bind(binding);
                    part.setChanged();
                }
            }
        }
        for (long partPos : multiblockController.lastDiff().removed()) {
            BlockPos pos = BlockPos.of(partPos);
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null
                    || !(chunk.getBlockEntities().get(pos) instanceof MachineBlockEntity part)
                    || part.getLevel() != level || !part.storageAutomationAllowed()) continue;
            var binding = part.multiblockPart.binding();
            if (binding.bound() && binding.controllerPos() == getBlockPos().asLong()
                    && structureId.equals(binding.structureId())) {
                part.multiblockPart.detach();
                part.setChanged();
            }
        }
    }

    /**
     * P12-G03 S4 gap 5: world part positions of the current structure mapped to
     * the design their spec asks for (legacy {@code checkAndSetTarget}'s design
     * argument, e.g. the drill's four y-1 edge midpoints).
     */
    private java.util.Map<Long, Integer> partDesigns() {
        java.util.Map<Long, Integer> result = new java.util.HashMap<>();
        for (org.gt6modern.core.multiblock.MultiblockPartSpec spec
                : multiblockController.definition().parts()) {
            if (spec.kind() != org.gt6modern.core.multiblock.MultiblockPartSpec.Kind.MACHINE_PART) {
                continue;
            }
            BlockPos pos = MultiblockStructureRuntime.offset(
                getBlockPos(), facing(), spec.dx(), spec.dy(), spec.dz());
            result.put(pos.asLong(), spec.mode());
        }
        return result;
    }

    /** G08/E09 review: a neighbor casing change invalidates a formed structure at once. */
    public void invalidateMultiblockFormation(Level level) {        if (multiblockController != null && multiblockController.formedState().formed()) {
            multiblockController.recheck(level, getBlockPos(), facing());
            applyMultiblockPartBindings(level);
        }
    }

    /** G08/E09 review: part-side binding (test + capability access). */
    public MultiblockPartRuntime multiblockPartRuntime() {
        return multiblockPart;
    }

    void recheckMultiblock(org.gt6modern.core.multiblock.MultiblockFormationCheck.Probe probe) {
        if (multiblockController != null) {
            multiblockController.recheck(probe, getBlockPos(), facing());
        }
    }

    /**
     * P12-E09 S5 test hook: install a controller runtime from an explicit definition
     * (future structures map by catalog row; tests attach one directly).
     */
    void attachMultiblockControllerForTest(
        org.gt6modern.core.multiblock.MultiblockStructureDefinition definition) {
        if (multiblockController != null) return;
        this.multiblockController = new MultiblockControllerRuntime(definition, this::setChanged);
        if (basicProcessing == null) {
            this.multiblockEnergy = new MultiblockEnergyRuntime(buffer, nativeHandler,
                () -> multiblockController.formedState().formed());
            this.multiblockInventory = new MultiblockInventoryRuntime(this::setChanged);
        }
    }

    /** P12-E09 S4 test hook: run the formed-only processing loop from explicit indexes. */
    void tickMultiblockProcessingForTest(
            org.gt6modern.core.recipe.RecipeIndex index,
            org.gt6modern.core.recipe.FluidRecipeIndex fluidIndex) {
        if (multiblockController != null && basicProcessing != null
                && multiblockController.formedState().formed()) {
            basicProcessing.tick(index, fluidIndex);
        }
    }

    /** P12-E09 S3 test hook: observes {@code setChanged} calls (formed-state flips). */
    private Runnable testChangedListener;

    /** P12-E09 S3 test hook: register an observer for {@code setChanged}. */
    void observeChangedForTest(Runnable listener) {
        this.testChangedListener = listener;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (testChangedListener != null) {
            testChangedListener.run();
        }
    }
    /**
     * P12-E08 lifecycle: teardown drops the portal's pairing/relay registry slot
     * (legacy disableThisPortal). While the block entity is still placed, its
     * redstone neighbours are rescheduled so comparators/wires drop immediately;
     * a pure chunk-unload path only unregisters (the output is zero anyway).
     */
    @Override
    public void onChunkUnloaded() {
        clearProcessingCompletion();
        this.chunkUnloaded = true;
        if (portalRelayAccess != null) {
            portalRelayAccess.releaseWatch();
        }
        if (portal != null) {
            portal.unregister();
        }
    }

    @Override
    public void clearRemoved() {
        this.chunkUnloaded = false;
        super.clearRemoved();
    }

    @Override
    public void setRemoved() {
        clearProcessingCompletion();
        boolean unloadOnly = this.chunkUnloaded;
        this.chunkUnloaded = false;
        if (portalRelayAccess != null) {
            portalRelayAccess.releaseWatch();
        }
        super.setRemoved();
        if (portal != null && portal.isRegistered()) {
            portal.unregister();
            if (!unloadOnly && getLevel() instanceof ServerLevel serverLevel) {
                serverLevel.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
                serverLevel.updateNeighbourForOutputSignal(getBlockPos(), getBlockState().getBlock());
            }
        }
    }

    public static void serverTick(
        Level level,
        BlockPos pos,
        BlockState state,
        MachineBlockEntity blockEntity
    ) {
        // Do not consume cached pending covers while their complete disk envelope is opaque.
        if (blockEntity.keyLockedSafeUnreadableEnvelope != null) return;
        if (blockEntity.mechanicalSafeUnreadableEnvelope != null) return;
        if (blockEntity.hasUnreadableSurvivalSteamState()) return;
        if (blockEntity.hasUnreadableB04StorageSnapshot()) return;
        blockEntity.dropMechanicalSafeLegacyCovers(level, pos);
        blockEntity.dropKeyLockedSafeLegacyCovers(level, pos);
        blockEntity.tickServer(level);
        // Source Base06Covers invokes detector post after this host's ordinary tick.
        if (blockEntity.isMaterialLocker()) {
            blockEntity.attachments.refreshLockerRunningDetectors(blockEntity.lockerRunning());
        }
        UniversalDetectorCovers.post(blockEntity);
        blockEntity.syncVisualState(level);
    }

    /**
     * P12-E08 S3b: legacy portal redstone/comparator relay
     * ({@code MultiTileEntityMiniPortal.onTickStart/onTick} L111-181): commit
     * the staged samples first (block updates on change), then sample the own
     * six faces into the paired portal's staged arrays — the 1-tick commit
     * latency and the face-preserving mapping are legacy-exact.
     */
    private void tickPortalRedstone(Level level) {
        if (level.isClientSide || !portal.active()) return;
        var relay = portal.redstoneRelay();
        if (relay != null && relay.commitTick()) {
            setChanged();
            level.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
            level.updateNeighbourForOutputSignal(getBlockPos(), getBlockState().getBlock());
        }
        long targetNodeId = portal.targetNodeId();
        if (targetNodeId < 0) return;
        for (Direction face : Direction.values()) {
            BlockPos neighbour = getBlockPos().relative(face);
            BlockState neighbourState = level.getBlockState(neighbour);
            // Legacy getComparatorIncoming: the neighbour's analog output,
            // which is what a comparator on that face would read.
            int comparator = neighbourState.hasAnalogOutputSignal()
                ? neighbourState.getAnalogOutputSignal(level, neighbour) : 0;
            PortalRedstoneChannels.stage(targetNodeId, face.ordinal(),
                level.getSignal(neighbour, face), comparator);
        }
    }

    /** B04: notifies the mass runtime that its target below may have changed. */
    void adjacentMassStorageInventoryChanged(Direction side) {
        if (massStorage != null) {
            massStorage.adjacentInventoryChanged(side);
        }
    }

    /**
     * B04: owner/current-BE gate for the mass runtime, delegating the existing automation
     * check and additionally rejecting a runtime whose one-instance removal owner already
     * consumed it. Reused as the runtime's active supplier and by the downward lookup, so a
     * cached handler can never act with a null level, a removed/unloaded owner or a no
     * longer current or already-consumed block entity.
     */
    private boolean massStorageAutomationAllowed() {
        if (massStorageRemoval != null && massStorageRemoval.removed()) return false;
        return storageAutomationAllowed();
    }

    /**
     * B04: resolves the BELOW neighbour as a downward item sink. Ordinary targets use the
     * shared loaded {@code loadedItemEndpoint} (unloaded double-chest safe); existing
     * TransportNodeHost machines (item pipes) are read straight from the block capability
     * since the shared endpoint deliberately excludes them. The runtime only ever offers
     * copies of its current filter stack, so the single synchronous check here is the own
     * DOWN cover coarse extract gate plus the per-item filter restriction on that filter
     * stack. Never force-loads a chunk or creates a missing BE; returns null for absent
     * world, unloaded/stale/consumed owner, blocked own cover or absent target.
     */
    private IItemHandler massStorageDownwardTarget() {
        if (!massStorageAutomationAllowed()) return null;
        if (!(level instanceof ServerLevel serverLevel)) return null;
        var policy = attachments.accessPolicy(AttachmentSide.DOWN);
        if (!policy.allowsItemExtract()) return null;
        ItemStack filterStack = massStorage.filterStack();
        if (!attachments.attachment(AttachmentSide.DOWN).isEmpty()
            && !attachments.allowsItemExtract(AttachmentSide.DOWN, filterStack)) {
            return null;
        }
        BlockPos target = getBlockPos().below();
        var chunk = serverLevel.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4);
        if (chunk == null) return null;
        IItemHandler resolved = org.gt6modern.neoforge.transport.CatalogItemPipeRuntime.loadedItemEndpoint(serverLevel, target, Direction.UP);
        if (resolved != null) {
            return resolved;
        }
        BlockState targetState = chunk.getBlockState(target);
        BlockEntity targetBe = chunk.getBlockEntities().get(target);
        if (targetBe instanceof org.gt6modern.neoforge.transport.TransportNodeHost && !targetBe.isRemoved()) {
            return serverLevel.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                target, targetState, targetBe, Direction.UP);
        }
        return null;
    }

    private void tickServer(Level level) {
        // 32711 is a passive, no-cover host; never enter generic energy conversion.
        if (advancedButton != null) { advancedButton.tick(); return; }
        // Check the physical owner before any cover callbacks, including cached handles.
        if (usbSwitch != null && !usbSwitch.live()) return;
        observedServerTicks++;
        boolean bookshelfConveyor = bookshelf != null
            && (org.gt6modern.neoforge.attachment.ConveyorCoverHosts.hasConveyor(this)
                || java.util.Arrays.stream(AttachmentSide.values()).anyMatch(side -> attachments.attachment(side)
                    .filter(cover -> org.gt6modern.core.attachment.RobotArmCoverProfile.find(cover.id()).isPresent()).isPresent()));
        if (bookshelf != null && !bookshelfConveyor) {
            if (bookshelf.redstoneDelay() > 0) setChanged();
            bookshelf.tick();
        }
        // Legacy generic-shell covers are recoverable data, never an active Bin feature.
        if (enderGarbageBin != null) {
            enderGarbageBin.tick(observedServerTicks);
            return;
        }
        if (bottleCrate != null || isMaterialChest()) return; // Historical paid covers are recovery-only.
        // P12-E02 S2: covers react to the neighbour signal, so the host state is refreshed for
        // every family before any family-specific early return below.
        if (level instanceof ServerLevel serverLevel) {
            var signalView = (usbSwitch != null || UniversalControlPorts.universal(this)
                || org.gt6modern.neoforge.attachment.PumpCoverHosts.hasPump(this)
                || org.gt6modern.neoforge.attachment.VentCoverHosts.hasVent(this))
                ? org.gt6modern.neoforge.transport.CatalogTransportBlockEntity.loadedSignalView(serverLevel)
                : org.gt6modern.neoforge.attachment.ConveyorCoverHosts.signalView(serverLevel, this);
            attachments.refreshHostState(side -> {
                Direction direction = AttachmentDirections.direction(side);
                return extender != null && extender.supportsRedstone()
                    ? ExtenderSignalAccess.redstoneIncoming(this, direction)
                    : signalView.getSignal(getBlockPos().relative(direction), direction);
            });
            refreshMachineControl();
            org.gt6modern.neoforge.attachment.ConveyorCoverRuntime.tick(serverLevel, this);
            org.gt6modern.neoforge.attachment.RobotArmCoverRuntime.tick(serverLevel, this);
            org.gt6modern.neoforge.attachment.PumpCoverRuntime.tick(serverLevel, this);
            org.gt6modern.neoforge.attachment.VentCoverRuntime.tick(serverLevel, this);
        }
        // USB keeps applicable cover pre-ticks but never reaches generic power production.
        if (usbSwitch != null) { usbSwitch.tick(); return; }
        if (bookshelfConveyor) {
            if (bookshelf.redstoneDelay() > 0) setChanged();
            bookshelf.tick();
        }
        // These implemented inventories still execute cover pre-ticks and Bookshelf post-work,
        // but never enter the generic shell's default energy production/emission path.
        if (mechanicalSafe != null || keyLockedSafe != null || locker != null || drawer != null || chest != null || bookshelf != null) return;
        if (extender != null) {
            extender.tickSignals();
            UniversalControlCoverHooks.event(this, org.gt6modern.core.attachment.SelectorAttachmentLogic.Event.PRE_TICK);
            UniversalControlCoverHooks.event(this, org.gt6modern.core.attachment.SelectorAttachmentLogic.Event.POST_TICK);
            return; // Passive relay: never enter generic energy generation.
        }
        if (portal != null) {
            // P12-E08 S3: legacy portals register on the first active tick and
            // re-evaluate their target periodically (aTimer % 100 == 5).
            portal.tickServer(level, getBlockPos(), observedServerTicks);
            // B04: minimal null-cache recovery — compare the current live pair and
            // invalidate/rebind the local invalidation watch on any binding change.
            if (portalRelayAccess != null) {
                portalRelayAccess.tick();
            }
            // P12-E08 S3b: legacy redstone/comparator relay (collect on tick,
            // commit on the next tick start with a 20-tick drop debounce).
            tickPortalRedstone(level);
            return;
        }
        if (sensor != null) {
            // P12-E08 S2/B04: sample the neighbour on the input side. Only a
            // tick that actually executes a persisted sample dirties the block
            // entity (the ring is persisted on every real sample, so the host is
            // dirty on each real sample); the TPS local window sample is
            // non-persistent and must not dirty. Notifications fire only when the
            // derived redstone level changes and the compact client payload only
            // when the displayed value changes (legacy causeBlockUpdate
            // semantics).
            int previousDisplayed = sensor.state().displayed();
            boolean redstoneChanged = sensor.tick(level, getBlockPos(), sensorInputFacing());
            boolean displayedChanged = sensor.state().displayed() != previousDisplayed;
            if (sensor.sampledThisTick()) {
                setChanged();
            }
            if (displayedChanged) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(),
                    net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
            if (redstoneChanged) {
                level.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
                level.updateNeighbourForOutputSignal(getBlockPos(), getBlockState().getBlock());
            }
            // B04: every post-tick-measured sensor registers for the shared
            // server-post phase after its normal tick. The TPS meter commits
            // only on the SERVER_TIME%20 boundary; the EU/LU meters commit
            // every tick. Neither commit happens in this normal tick.
            if (sensor.isPostTickMeasurement()) {
                SensorPostTickEvents.register(this);
            }
            return;
        }
        if (multiblockController != null) {
            // Legacy TileEntityBase10MultiBlockBase: check on the first tick, then every 600.
            if (observedServerTicks == 1 || observedServerTicks % 600 == 5) {
                multiblockController.recheck(level, getBlockPos(), facing());
                applyMultiblockPartBindings(level);
            }
            // P12-E09 S4: legacy multiblock machines only process while formed.
            if (bedrockDrill != null) {
                if (multiblockController.formedState().formed()) {
                    bedrockDrill.tickServer(level, getBlockPos(), true);
                }
                return;
            }
            if (basicProcessing != null && multiblockController.formedState().formed()) {
                recordProcessingResult(level, basicProcessing.tick(
                    org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager.instance()
                        .index(level.registryAccess()),
                    level.registryAccess()
                ));
            }
            // P12-E09 S5: formed energy/storage controllers emit their production through
            // the same generic shell path (probe/commit, overflow returned).
            if (basicProcessing == null && multiblockEnergy != null
                    && multiblockController.formedState().formed()) {
                tickEnergyEmission(level);
            }
            return;
        }
        if (massStorage != null) {
            massStorage.tick(observedServerTicks);
            attachments().refreshProgressScale(
                massStorage.wholeCount(), massStorage.capacity()
            );
            return;
        }

        if (enderGarbageDump != null) {
            enderGarbageDump.tick();
            return;
        }
        if (hopper != null) {
            int moved = HopperWorldRuntime.tick(this, hopper, facing());
            if (moved > 0 && level instanceof ServerLevel serverLevel) {
                Direction hopperFacing = facing();
                for (Direction candidate : Direction.values()) {
                    if (candidate == Direction.UP || candidate == hopperFacing) continue;
                    BlockPos neighbourPos = getBlockPos().relative(candidate);
                    if (HopperWorldRuntime.loadedChunk(serverLevel, neighbourPos) == null) continue;
                    var neighbourChunk = serverLevel.getChunkSource().getChunkNow(
                        neighbourPos.getX() >> 4, neighbourPos.getZ() >> 4);
                    if (neighbourChunk == null) continue;
                    if (neighbourChunk.getBlockEntities().get(neighbourPos) instanceof MachineBlockEntity other
                        && other.hopper() != null && !other.isRemoved()) {
                        other.hopper().adjacentInventoryChanged(candidate.getOpposite());
                    }
                }
            }
            return;
        }
        if (fluidBedBurningBox != null) {
            fluidBedBurningBox.tick(level);
            return;
        }
        if (liquidBurningBox != null) {
            liquidBurningBox.tick(level);
            return;
        }
        if (survivalSteam != null) {
            survivalSteam.tick(level, getBlockPos(), facing());
            return;
        }
        if (basicProcessing != null) {
            var recipes = org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager.instance()
                .index(level.registryAccess());
            recordProcessingResult(level, basicProcessing.supportsLvAutocrafterPaperProcessing()
                ? basicProcessing.tick(recipes, level)
                : basicProcessing.tick(recipes, level.registryAccess()));
            return;
        }
        if (catalogSteamEngine != null) {
            lastEmittedUnits = catalogSteamEngine.tick(level, observedServerTicks);
            return;
        }
        if (solar != null) {
            tickSolar(level);
            return;
        }
        tickEnergyEmission(level);
    }

    /**
     * Generic catalog-shell emission: probes neighbour demand, produces one tick of
     * production and commits it; any probe/commit race shortfall is returned.
     */
    private void tickEnergyEmission(Level level) {
        EnergyMachineSnapshot before = energy.snapshot();
        java.util.List<Gt6EnergyHandler> neighbors = receivers(level);
        long demand = probeDemand(neighbors, energyType(entry.energyEmitted()));
        EnergyTickResult result = energy.tick(true, demand);
        lastEmittedUnits = 0;
        if (result.phase() == EnergyMachinePhase.EMITTED && result.emittedUnits() > 0) {
            long emitted = emitToReceivers(neighbors, result.emittedType(), result.emittedUnits());
            lastEmittedUnits = emitted;
            if (emitted < result.emittedUnits()) {
                // Probe/commit race: neighbours accepted less than the probed demand.
                energy.returnUndelivered(result.emittedUnits() - emitted);
            }
        }
        if (!energy.snapshot().equals(before)) {
            setChanged();
        }
    }

    private void tickSolar(Level level) {
        SolarPanelSnapshot before = solar.snapshot();
        if (before.stopped()) {
            lastEmittedUnits = 0;
            return;
        }
        boolean refreshSky = shouldRefreshSolarSky(observedServerTicks, before.skyKnown());
        boolean skyVisible = refreshSky ? solarSkyVisibleAt(level, getBlockPos().above()) : before.skyVisible();
        SolarPanelEnvironment environment = new SolarPanelEnvironment(
            skyVisible, level.isThundering(),
            level.dimension().location().getNamespace().equals("twilightforest"),
            level.isDay(), level.isRaining(),
            level.getBiome(getBlockPos()).value().getModifiedClimateSettings().downfall() > 0
        );
        // The legacy panel offers its freshly generated amount in one packet only to front.
        long offered = SolarPanelState.generated(environment, skyVisible, before.outputPerTick());
        boolean emitted = false;
        if (!before.stopped() && offered >= before.minimumOutput()) {
            Gt6EnergyHandler receiver = level.getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, getBlockPos().relative(facing()), facing().getOpposite()
            );
            if (receiver != null && receiver.acceptsEnergyType(energyType(entry.energyEmitted()))) {
                emitted = receiver.receive(new EnergyPacket(energyType(entry.energyEmitted()), offered, 1), false)
                    .acceptedPackets() > 0;
            }
        }
        solar.tick(environment, refreshSky, emitted);
        lastEmittedUnits = emitted ? offered : 0;
        if (!solar.snapshot().equals(before)) setChanged();
    }

    public Direction facing() {
        if (drawer != null && getBlockState().hasProperty(CatalogDrawerBlock.FACING)) {
            return getBlockState().getValue(CatalogDrawerBlock.FACING);
        }
        if (isMaterialLocker() && getBlockState().hasProperty(CatalogLockerBlock.FACING)) {
            return getBlockState().getValue(CatalogLockerBlock.FACING);
        }
        if ((mechanicalSafe != null || keyLockedSafe != null) && getBlockState().hasProperty(MechanicalSafeBlock.FACING)) {
            return getBlockState().getValue(MechanicalSafeBlock.FACING);
        }
        if (hopper != null && getBlockState().hasProperty(CatalogHopperBlock.FACING)) {
            return getBlockState().getValue(CatalogHopperBlock.FACING);
        }
        return getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)
            ? getBlockState().getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
    }

    SurvivalSteamRuntime survivalSteam() { return survivalSteam; }
    LiquidBurningBoxRuntime liquidBurningBox() { return liquidBurningBox; }
    FluidBedBurningBoxRuntime fluidBedBurningBox() { return fluidBedBurningBox; }

    static boolean isElectricSolarPanel(MachineCatalogEntry entry) {
        return entry.legacyId() == 10050 || entry.legacyId() == 10051;
    }

    private static boolean solarSkyVisibleAt(Level level, BlockPos pos) {
        // The legacy height-based sky query observes column changes immediately.
        // LevelChunk updates skylight sources before queued light propagation, so
        // a neighbor invalidation cannot latch an obsolete brightness sample.
        return solarColumnHasSky(level.dimensionType().hasSkyLight(), pos.getY(), () ->
            level.getChunkAt(pos).getSkyLightSources().getLowestSourceY(pos.getX() & 15, pos.getZ() & 15));
    }

    static boolean solarColumnHasSky(boolean hasSkyLight, int y, java.util.function.IntSupplier lowestSourceY) {
        return hasSkyLight && y >= lowestSourceY.getAsInt();
    }

    static boolean shouldRefreshSolarSky(long serverTicks, boolean skyKnown) {
        return !skyKnown || serverTicks % 600 == 5;
    }

    private static long expectedSolarOutput(MachineCatalogEntry entry) {
        long literal = switch (entry.legacyId()) {
            case 10050 -> 8;
            case 10051 -> 16;
            default -> throw new IllegalArgumentException("not an electric solar panel: " + entry.id());
        };
        final long catalogOutput;
        try {
            catalogOutput = Long.parseLong(entry.output());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("solar catalog output is not numeric: " + entry.id(), exception);
        }
        if (catalogOutput != literal) {
            throw new IllegalArgumentException("solar catalog output tier mismatch: " + entry.id());
        }
        return catalogOutput;
    }

    private java.util.List<Gt6EnergyHandler> receivers(Level level) {
        java.util.List<Gt6EnergyHandler> receivers =
            new java.util.ArrayList<>(Direction.values().length);
        for (Direction side : Direction.values()) {
            Gt6EnergyHandler receiver = level.getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                getBlockPos().relative(side),
                side.getOpposite()
            );
            if (receiver != null) {
                receivers.add(receiver);
            }
        }
        return receivers;
    }

    /**
     * Sums how many units the given receivers would accept right now, using simulated
     * (non-mutating) reception; type-mismatched receivers are skipped.
     */
    static long probeDemand(java.util.List<Gt6EnergyHandler> receivers, EnergyTypeId emitted) {
        long demand = 0;
        for (Gt6EnergyHandler receiver : receivers) {
            if (receiver == null || !receiver.acceptsEnergyType(emitted)) continue;
            demand += receiver.receive(
                new EnergyPacket(emitted, 1, PROBE_PACKET_COUNT), true
            ).acceptedPackets();
        }
        return demand;
    }

    /**
     * Distributes {@code units} as whole one-unit packets across receivers in order,
     * skipping type mismatches; returns the total units actually accepted.
     */
    static long emitToReceivers(
        java.util.List<Gt6EnergyHandler> receivers,
        EnergyTypeId emitted,
        long units
    ) {
        long remaining = units;
        for (Gt6EnergyHandler receiver : receivers) {
            if (remaining <= 0) break;
            if (receiver == null || !receiver.acceptsEnergyType(emitted)) continue;
            long accepted = receiver.receive(
                new EnergyPacket(emitted, 1, remaining), false
            ).acceptedPackets();
            remaining -= accepted;
        }
        return units - remaining;
    }

    private static boolean isEnergyFamily(MachineFamily family) {
        return switch (family) {
            case BURNING_BOX_GENERATOR, BOILER_TANK, STEAM_ENGINE, ENERGY_CONVERTER,
                 BATTERY_BOX, CRYSTAL_CHARGER, LASER_CHAIN, GEAR_BOX,
                 MULTIBLOCK_ENERGY, NUCLEAR_REACTOR -> true;
            default -> false;
        };
    }

    private static final java.util.Map<String, EnergyTypeId> ENERGY_SYMBOLS = buildEnergySymbols();

    private static java.util.Map<String, EnergyTypeId> buildEnergySymbols() {
        java.util.Map<String, EnergyTypeId> result = new java.util.HashMap<>();
        for (EnergyFamilyDefinition family : CompleteEnergyCatalog.loadDefault().entries()) {
            result.put(family.legacySymbol().toUpperCase(Locale.ROOT), family.id());
        }
        return java.util.Map.copyOf(result);
    }

    private static EnergyFamilyDefinition fallbackEmittedFamily(EnergyTypeId emitted) {
        CompleteEnergyCatalog catalog = CompleteEnergyCatalog.loadDefault();
        try {
            return catalog.require(emitted);
        } catch (RuntimeException missingEmitted) {
            try {
                return catalog.require(energyType(null));
            } catch (RuntimeException noFallbackFamily) {
                return catalog.entries().iterator().next();
            }
        }
    }

    private static EnergyTypeId energyType(String raw) {
        if (raw == null || raw.isBlank()) return EnergyTypeId.gt6Modern("heat");
        EnergyTypeId mapped = ENERGY_SYMBOLS.get(raw.toUpperCase(Locale.ROOT));
        return mapped != null ? mapped : EnergyTypeId.gt6Modern(raw.toLowerCase(Locale.ROOT));
    }

    private static final String VISUAL_STATE_NBT = "gt6modern_visual_state";
    private static final String FILTER_RUNTIME_NBT = "gt6modern_filter_runtime";
    private static final String EXTENDER_RUNTIME_NBT = "gt6modern_extender_runtime";
    private static final String ATTACHMENT_VISUALS_NBT = "gt6modern_attachment_visuals";
    /** B04: compact client sensor panel payload key. */
    private static final String SENSOR_VISUAL_NBT = "gt6modern_sensor_visual";
    /** D1: compact client mass storage display key. */
    private static final String MASS_STORAGE_VISUAL_NBT = "gt6modern_mass_storage_visual";

    /** H03 S2 / P12-E02 S2: chunk-sync payload carries the visual state and the cover visuals. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (advancedButton != null) { tag.put("advanced_button", advancedButton.visual()); return tag; }
        if (usbSwitch != null) tag.putBoolean("usb_switch_unreadable", usbSwitch.unreadable());
        if (chestOpeners != null) tag.putInt("gt6modern_chest_openers", chestOpeners.count());
        // Server shells compute fresh so a never-ticked BE still reports its current state.
        tag.putString(VISUAL_STATE_NBT, visualState().getSerializedName());
        if (bookshelf != null) tag.put("catalog_bookshelf", bookshelf.saveVisual(registries));
        if (filter != null) tag.put(FILTER_RUNTIME_NBT, filter.save(registries));
        if (bottleCrate != null) tag.put("gt6modern_bottle_crate_visual", bottleCrate.saveVisual(registries));
        tag.put(ATTACHMENT_VISUALS_NBT, attachments.createVisualUpdateTag());
        if (extender != null) {
            tag.put(EXTENDER_RUNTIME_NBT, extender.save());
        }
        // B04: compact sensor panel payload; deliberately omits the averaging ring.
        SensorPanelCodec.Visual sensorVisual = sensor == null ? null : sensorPanelVisual();
        if (sensorVisual != null) {
            tag.put(SENSOR_VISUAL_NBT, SensorPanelCodec.saveVisual(sensorVisual));
        }
        // D1: pure capture of the mass storage display; never advances the change baseline.
        if (massStorage != null) {
            tag.put(MASS_STORAGE_VISUAL_NBT, MassStorageDisplayState.capture(massStorage).save(registries));
        }
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        if (advancedButton != null) { advancedButton.loadVisual(tag.getCompound("advanced_button")); return; }
        if (usbSwitch != null) usbSwitch.loadVisual(tag.getBoolean("usb_switch_unreadable"));
        clientVisualState = MachineVisualState.parse(tag.getString(VISUAL_STATE_NBT));
        if (chestOpeners != null && tag.contains("gt6modern_chest_openers", Tag.TAG_INT)) {
            chestOpeners.receive(tag.getInt("gt6modern_chest_openers"));
        }
        if (bookshelf != null && tag.contains("catalog_bookshelf", Tag.TAG_COMPOUND)) {
            try { bookshelf.loadVisual(tag.getCompound("catalog_bookshelf"), registries); }
            catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring malformed bookshelf sync: {}", exception.getMessage());
            }
        }
        if (bottleCrate != null && tag.contains("gt6modern_bottle_crate_visual", Tag.TAG_COMPOUND)) {
            try {
                bottleCrate.loadVisual(tag.getCompound("gt6modern_bottle_crate_visual"), registries);
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring malformed Bottle Crate visual: {}", exception.getMessage());
            }
        }
        if (filter != null && tag.contains(FILTER_RUNTIME_NBT, Tag.TAG_COMPOUND)) {
            try {
                filter.load(tag.getCompound(FILTER_RUNTIME_NBT), registries);
                requestModelDataUpdate();
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring malformed Filter runtime sync: {}", exception.getMessage());
            }
        }
        // B04: versioned full extender state, loaded silently (never via setters, so
        // client load cannot emit server notifications). Malformed payloads are ignored.
        if (extender != null && tag.contains(EXTENDER_RUNTIME_NBT, Tag.TAG_COMPOUND)) {
            try {
                extender.load(tag.getCompound(EXTENDER_RUNTIME_NBT));
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring malformed extender runtime sync: {}", exception.getMessage());
            }
        }
        if (tag.contains(ATTACHMENT_VISUALS_NBT, Tag.TAG_COMPOUND)) {
            try {
                attachments.applyVisualUpdateTag(tag.getCompound(ATTACHMENT_VISUALS_NBT));
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring malformed attachment visuals: {}", exception.getMessage());
            }
        }
        // B04: apply the compact client-only sensor payload; never touches authoritative state.
        clientSensorVisual = null;
        if (tag.contains(SENSOR_VISUAL_NBT, Tag.TAG_COMPOUND)) {
            try {
                clientSensorVisual = SensorPanelCodec.loadVisual(tag.getCompound(SENSOR_VISUAL_NBT));
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring malformed sensor visual: {}", exception.getMessage());
            }
        }
        // D1: apply the compact client-only mass storage display; never loads runtime state.
        clientMassStorageDisplay = null;
        if (massStorage != null && tag.contains(MASS_STORAGE_VISUAL_NBT, Tag.TAG_COMPOUND)) {
            try {
                clientMassStorageDisplay = MassStorageDisplayState.load(tag.getCompound(MASS_STORAGE_VISUAL_NBT), registries);
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring malformed mass storage visual: {}", exception.getMessage());
            }
        }
    }

    @Override
    public net.neoforged.neoforge.client.model.data.ModelData getModelData() {
        return filter == null ? super.getModelData() : FilterModelData.data(filter.front(), filter.second());
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet,
            HolderLookup.Provider registries) {
        if (!packet.getTag().isEmpty()) handleUpdateTag(packet.getTag(), registries);
    }

    /** P12-E02 S2: writes the complete cover payload for every machine family. */
    private void writeCovers(CompoundTag machine) {
        if (keyLockedSafeUnreadableLegacyCovers != null) {
            machine.put("key_locked_safe_displaced_covers", keyLockedSafeUnreadableLegacyCovers.copy());
        } else if (keyLockedSafeLegacyCovers != null) {
            machine.put("key_locked_safe_displaced_covers", keyLockedSafeLegacyCovers.savePersistent());
        }
        if (keyLockedSafeUnreadableQuarantinedCovers != null) {
            machine.put("key_locked_safe_quarantined_covers", keyLockedSafeUnreadableQuarantinedCovers.copy());
        } else if (keyLockedSafeQuarantinedCovers != null) {
            machine.put("key_locked_safe_quarantined_covers", keyLockedSafeQuarantinedCovers.savePersistent());
        }
        if (mechanicalSafeUnreadableLegacyCovers != null) {
            machine.put("mechanical_safe_displaced_covers", mechanicalSafeUnreadableLegacyCovers.copy());
        } else if (mechanicalSafeLegacyCovers != null) {
            machine.put("mechanical_safe_displaced_covers", mechanicalSafeLegacyCovers.savePersistent());
        }
        if (mechanicalSafeUnreadableQuarantinedCovers != null) {
            machine.put("mechanical_safe_quarantined_covers", mechanicalSafeUnreadableQuarantinedCovers.copy());
        } else if (mechanicalSafeQuarantinedCovers != null) {
            machine.put("mechanical_safe_quarantined_covers", mechanicalSafeQuarantinedCovers.savePersistent());
        }
        if (chestLegacyCovers != null) {
            machine.put("covers", chestLegacyCovers.savePersistent());
            return;
        }
        if (bottleCrateLegacyCovers != null) {
            machine.put("covers", bottleCrateLegacyCovers.savePersistent());
            return;
        }
        if (storageUnreadableLiveCovers != null) {
            machine.put("covers", storageUnreadableLiveCovers.copy());
        } else if (mechanicalSafeUnreadableLiveCovers != null) {
            machine.put("covers", mechanicalSafeUnreadableLiveCovers.copy());
        } else if (hasCovers()) {
            machine.put("covers", attachments.savePersistent());
        }
    }

    /** Chest/Locker snapshots decode paid covers before committing either component. */
    private SideAttachmentComponent stageChestLockerCovers(Tag payload) {
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        if (payload == null) return staged;
        if (payload instanceof CompoundTag compound) {
            // The shared codec's getList fallback would otherwise silently turn a wrong
            // element type into an empty layout; optional host_state must not lose its type.
            if (!(compound.get("sides") instanceof net.minecraft.nbt.ListTag sides)
                    || !sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND
                    || compound.contains("host_state") && !compound.contains("host_state", Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Malformed Chest/Locker cover layout");
            }
            staged.loadPersistent(compound);
        } else if (payload instanceof net.minecraft.nbt.ListTag legacy) {
            if (!legacy.isEmpty() && legacy.getElementType() != Tag.TAG_COMPOUND) {
                throw new IllegalArgumentException("Malformed Chest/Locker legacy cover list");
            }
            for (int index = 0; index < legacy.size(); index++) {
                CompoundTag cover = legacy.getCompound(index);
                if (!cover.contains("side", Tag.TAG_STRING) || !cover.contains("id", Tag.TAG_STRING)) {
                    throw new IllegalArgumentException("Malformed Chest/Locker legacy cover identity");
                }
                var side = AttachmentSide.parse(cover.getString("side"));
                var id = org.gt6modern.core.attachment.AttachmentId.parse(cover.getString("id"));
                staged.install(side, Gt6Attachments.REGISTRY.require(id).defaultAttachment());
            }
        } else {
            throw new IllegalArgumentException("Unsupported Chest/Locker cover tag type");
        }
        return staged;
    }


    /** Historical Oak/Lead snapshots stage paid covers without applying cover policies. */
    private SideAttachmentComponent stageBottleCrateLegacyCovers(Tag payload) {
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        if (payload == null) return staged;
        if (payload instanceof CompoundTag compound) {
            // The shared codec's getList fallback would otherwise silently turn a wrong
            // element type into an empty layout; optional host_state must not lose its type.
            if (!(compound.get("sides") instanceof net.minecraft.nbt.ListTag sides)
                    || !sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND
                    || compound.contains("host_state") && !compound.contains("host_state", Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Malformed bottle-crate cover layout");
            }
            staged.loadPersistent(compound);
        } else if (payload instanceof net.minecraft.nbt.ListTag legacy) {
            if (!legacy.isEmpty() && legacy.getElementType() != Tag.TAG_COMPOUND) {
                throw new IllegalArgumentException("Malformed bottle-crate legacy cover list");
            }
            for (int index = 0; index < legacy.size(); index++) {
                CompoundTag cover = legacy.getCompound(index);
                if (!cover.contains("side", Tag.TAG_STRING) || !cover.contains("id", Tag.TAG_STRING)) {
                    throw new IllegalArgumentException("Malformed bottle-crate legacy cover identity");
                }
                var side = AttachmentSide.parse(cover.getString("side"));
                var id = org.gt6modern.core.attachment.AttachmentId.parse(cover.getString("id"));
                staged.install(side, Gt6Attachments.REGISTRY.require(id).defaultAttachment());
            }
        } else {
            throw new IllegalArgumentException("Unsupported bottle-crate cover tag type");
        }
        return staged;
    }


    /** Shared keyed preflight: NBT getters must not normalize paid records into emptiness. */
    private static void validateKeyLockedSafeCoverLayout(CompoundTag compound) {
        if (!(compound.get("sides") instanceof net.minecraft.nbt.ListTag sides)
                || !sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND
                || compound.contains("host_state") && !compound.contains("host_state", Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Malformed keyed cover layout");
        }
    }

    /** Keyed full snapshots must validate paid live covers before any host-state commit. */
    private SideAttachmentComponent stageKeyLockedSafeLiveCovers(Tag payload) {
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        if (payload == null) return staged;
        if (payload instanceof CompoundTag compound) {
            validateKeyLockedSafeCoverLayout(compound);
            staged.loadPersistent(compound);
        } else if (payload instanceof net.minecraft.nbt.ListTag legacy) {
            if (!legacy.isEmpty() && legacy.getElementType() != Tag.TAG_COMPOUND) {
                throw new IllegalArgumentException("Malformed keyed legacy cover list");
            }
            for (int index = 0; index < legacy.size(); index++) {
                CompoundTag cover = legacy.getCompound(index);
                if (!cover.contains("side", Tag.TAG_STRING) || !cover.contains("id", Tag.TAG_STRING)) {
                    throw new IllegalArgumentException("Malformed keyed legacy cover identity");
                }
                var side = AttachmentSide.parse(cover.getString("side"));
                var id = org.gt6modern.core.attachment.AttachmentId.parse(cover.getString("id"));
                staged.install(side, Gt6Attachments.REGISTRY.require(id).defaultAttachment());
            }
        } else {
            throw new IllegalArgumentException("Unsupported keyed live-cover tag type");
        }
        return staged;
    }

    /**
     * P12-E02 S2: restores the complete cover payload from the versioned codec, and still accepts
     * the legacy side+id list (identity only) so an old save loads instead of failing. Callers run
     * this only after the machine's own identity/schema validation, so a malformed or foreign save
     * never mutates the live cover state.
     */
    private boolean readCovers(CompoundTag machine) {
        if (preservesB04LiveCovers()) {
            // This is reached only after the main runtime has accepted its staged snapshot.
            storageUnreadableEnvelope = null;
            try {
                var staged = stageChestLockerCovers(machine.get("covers"));
                storageUnreadableLiveCovers = null;
                commitStagedCovers(staged);
                return true;
            } catch (Exception exception) {
                storageUnreadableLiveCovers = machine.get("covers").copy();
                // The incoming record owns the paid covers, not a previous cached layout.
                commitStagedCovers(new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { }));
                LOGGER.warn("Preserving unreadable B04 storage covers for {} at {}: {}; cover installation and removal blocked.",
                    entry.id(), getBlockPos(), exception.getMessage());
                return false;
            }
        }
        if (machine.contains("covers", Tag.TAG_COMPOUND)) {
            SideAttachmentComponent staged =
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            try {
                if (mechanicalSafe != null || survivalSteam != null || liquidBurningBox != null || fluidBedBurningBox != null) validateCoverShape(machine.getCompound("covers"));
                staged.loadPersistent(machine.getCompound("covers"));
            } catch (Exception exception) {
                LOGGER.warn("Skipping corrupt cover attachments for {}: {}",
                    entry.id(), exception.getMessage());
                return false;
            }
            commitStagedCovers(staged);
            return true;
        } else if (machine.contains("covers", Tag.TAG_LIST)) {
            // Legacy payload carries identity only: restore the default attachment per face so
            // the machine still loads, and say that its configuration could not be recovered.
            net.minecraft.nbt.ListTag coverList = (net.minecraft.nbt.ListTag) machine.get("covers");
            if (!coverList.isEmpty() && coverList.getElementType() != Tag.TAG_COMPOUND) {
                LOGGER.warn("Skipping legacy cover list with non-compound entries for {}",
                    entry.id());
                return false;
            }
            SideAttachmentComponent staged =
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            try {
                for (int i = 0; i < coverList.size(); i++) {
                    CompoundTag coverEntry = coverList.getCompound(i);
                    if (!coverEntry.contains("side", Tag.TAG_STRING)
                        || !coverEntry.contains("id", Tag.TAG_STRING)) {
                        throw new IllegalArgumentException("Malformed legacy cover entry " + i);
                    }
                    AttachmentSide attachmentSide =
                        AttachmentSide.parse(coverEntry.getString("side"));
                    var attachmentId = org.gt6modern.core.attachment.AttachmentId.parse(
                        coverEntry.getString("id")
                    );
                    staged.install(
                        attachmentSide,
                        Gt6Attachments.REGISTRY.require(attachmentId).defaultAttachment()
                    );
                }
            } catch (Exception exception) {
                LOGGER.warn("Skipping legacy cover attachments for {}: {}",
                    entry.id(), exception.getMessage());
                return false;
            }
            commitStagedCovers(staged);
            if (!coverList.isEmpty()) {
                LOGGER.warn("Upgraded legacy side+id cover payload for {}; the old format did "
                    + "not persist cover configuration", entry.id());
            }
            return true;
        }
        return !machine.contains("covers");
    }

    /** Reject shapes that the shared legacy codec otherwise normalizes to empty/default state. */
    private static void validateCoverShape(CompoundTag covers) {
        if (covers.get("sides") instanceof net.minecraft.nbt.ListTag sides
                && !sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Cover sides are not compounds");
        }
        if (covers.contains("host_state") && !covers.contains("host_state", Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Cover host state is not a compound");
        }
    }

    /** The saved live record is authoritative, even when this version cannot interpret it. */
    private void readMechanicalSafeCovers(CompoundTag machine) {
        boolean readable = readCovers(machine);
        mechanicalSafeUnreadableLiveCovers = readable ? null : machine.get("covers").copy();
        if (!readable) LOGGER.warn("Preserving unreadable live Safe covers for {} at {}; new covers and removal "
            + "are blocked until the attachment registration or supported payload is restored and reloaded.", entry.id(), getBlockPos());
        if (!readable || !machine.contains("covers")) {
            // Never expose cached covers for refund or accept new paid covers underneath an
            // opaque record. A supported snapshot with no covers also replaces the old set.
            var empty = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            attachments.loadPersistent(empty.savePersistent());
            attachmentChanged();
        }
    }

    /**
     * Replaces the whole live cover set atomically from a fully staged component. The staged
     * component re-serializes through the same codec, so the host-state carried by a save is
     * preserved, and the whole swap produces exactly one change notification.
     */
    private void commitStagedCovers(SideAttachmentComponent staged) {
        if (isMaterialChest()) {
            if (chestLegacyCovers == null) chestLegacyCovers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::setChanged);
            chestLegacyCovers.loadPersistent(staged.savePersistent());
            setChanged();
            return;
        }
        if (bottleCrate != null) {
            if (bottleCrateLegacyCovers == null) {
                bottleCrateLegacyCovers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::setChanged);
            }
            bottleCrateLegacyCovers.loadPersistent(staged.savePersistent());
            setChanged();
            return;
        }
        if (mechanicalSafe != null) {
            // Generic Lead shells accepted a paid cover on every face. Keep the current
            // front out of live policy/visuals immediately, even before the first tick.
            AttachmentSide front = toAttachmentSide(facing());
            staged.attachment(front).ifPresent(displaced -> {
                // A previously unreadable pending record and a newly displaced paid cover
                // have independent slots. Never overwrite either with the other.
                if (mechanicalSafeUnreadableLegacyCovers != null
                        && mechanicalSafeUnreadableQuarantinedCovers == null && mechanicalSafeQuarantinedCovers == null) {
                    mechanicalSafeUnreadableQuarantinedCovers = mechanicalSafeUnreadableLegacyCovers;
                    mechanicalSafeUnreadableLegacyCovers = null;
                }
                if (mechanicalSafeUnreadableLegacyCovers == null
                        && (mechanicalSafeLegacyCovers == null || mechanicalSafeLegacyCovers.attachment(front).isEmpty())) {
                    if (mechanicalSafeLegacyCovers == null) {
                        mechanicalSafeLegacyCovers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::setChanged);
                    }
                    mechanicalSafeLegacyCovers.install(front, displaced);
                    staged.remove(front);
                } else if (mechanicalSafeUnreadableQuarantinedCovers == null
                        && (mechanicalSafeQuarantinedCovers == null || mechanicalSafeQuarantinedCovers.attachment(front).isEmpty())) {
                    if (mechanicalSafeQuarantinedCovers == null) {
                        mechanicalSafeQuarantinedCovers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::setChanged);
                    }
                    mechanicalSafeQuarantinedCovers.install(front, displaced);
                    staged.remove(front);
                } else {
                    // Not produced by supported saves: two occupied slots plus another live
                    // front. Keep that live cover too; do not claim this external damage healed.
                    mechanicalSafeLegacyCoverOverflow = true;
                    LOGGER.warn("Safe {} at {} has two occupied paid-cover records and an extra live front; "
                        + "preserving all three and blocking removal. Restore the records and reload.", entry.id(), getBlockPos());
                }
            });
        }
        if (keyLockedSafe != null) {
            // Generic Lead3000180 shells accepted a paid cover on every face. Keep the current
            // front out of live policy/visuals immediately, even before the first tick.
            AttachmentSide front = toAttachmentSide(facing());
            staged.attachment(front).ifPresent(displaced -> {
                // A previously unreadable pending record and a newly displaced paid cover
                // have independent slots. Never overwrite either with the other.
                if (keyLockedSafeUnreadableLegacyCovers != null
                        && keyLockedSafeUnreadableQuarantinedCovers == null && keyLockedSafeQuarantinedCovers == null) {
                    keyLockedSafeUnreadableQuarantinedCovers = keyLockedSafeUnreadableLegacyCovers;
                    keyLockedSafeUnreadableLegacyCovers = null;
                }
                if (keyLockedSafeUnreadableLegacyCovers == null
                        && (keyLockedSafeLegacyCovers == null || keyLockedSafeLegacyCovers.attachment(front).isEmpty())) {
                    if (keyLockedSafeLegacyCovers == null) {
                        keyLockedSafeLegacyCovers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::setChanged);
                    }
                    keyLockedSafeLegacyCovers.install(front, displaced);
                    staged.remove(front);
                } else if (keyLockedSafeUnreadableQuarantinedCovers == null
                        && (keyLockedSafeQuarantinedCovers == null || keyLockedSafeQuarantinedCovers.attachment(front).isEmpty())) {
                    if (keyLockedSafeQuarantinedCovers == null) {
                        keyLockedSafeQuarantinedCovers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::setChanged);
                    }
                    keyLockedSafeQuarantinedCovers.install(front, displaced);
                    staged.remove(front);
                } else {
                    // Not produced by supported saves: two occupied slots plus another live
                    // front. Keep that live cover too; do not claim this external damage healed.
                    keyLockedSafeLegacyCoverOverflow = true;
                    LOGGER.warn("Key Locked Safe {} at {} has two occupied paid-cover records and an extra live front; "
                        + "preserving all three and blocking removal. Restore the records and reload.", entry.id(), getBlockPos());
                }
            });
        }
        attachments.loadPersistent(staged.savePersistent());
        attachmentChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (survivalSteamUnreadableEnvelope != null) {
            tag.put(MACHINE_DATA, survivalSteamUnreadableEnvelope.copy());
            return;
        }
        if (advancedButton != null) { tag.put(MACHINE_DATA, advancedButton.save()); return; }
        if (usbSwitch != null) { tag.put(MACHINE_DATA, usbSwitch.save(registries)); return; }
        // Preserve rejected control routing separately: do not discard existing paid cover/wrench updates.
        if (UniversalControlPorts.universal(this) && universalControlBlocked) {
            tag.put("gt6modern_universal_control_recovery", universalControlUnreadableEnvelope.copy());
        } else {
            tag.remove("gt6modern_universal_control_recovery");
        }
        if (mechanicalSafeUnreadableEnvelope != null) {
            tag.put(MACHINE_DATA, mechanicalSafeUnreadableEnvelope.copy());
            return;
        }
        if (storageUnreadableEnvelope != null) {
            tag.put(MACHINE_DATA, storageUnreadableEnvelope.copy());
            return;
        }
        if (lockerUnreadableEnvelope != null) {
            tag.put(MACHINE_DATA, lockerUnreadableEnvelope.copy());
            return;
        }
        if (chestUnreadableEnvelope != null) {
            tag.put(MACHINE_DATA, chestUnreadableEnvelope.copy());
            return;
        }
        if (bottleCrateUnreadableEnvelope != null) {
            tag.put(MACHINE_DATA, bottleCrateUnreadableEnvelope.copy());
            return;
        }
        if (keyLockedSafeUnreadableEnvelope != null) {
            tag.put(MACHINE_DATA, keyLockedSafeUnreadableEnvelope.copy());
            return;
        }
        CompoundTag machine = new CompoundTag();
        machine.putInt(SCHEMA, PERSISTENCE_SCHEMA_VERSION);
        machine.putString(MACHINE_ID, entry.id().toString());
        // P12-E02 S2: covers are written before every family-specific early return, so the
        // survival-steam shells (whose payload returns just below) keep their cover state.
        writeCovers(machine);
        if (mechanicalSafe != null) machine.put("mechanical_safe", mechanicalSafe.saveWorldState(registries));
        if (keyLockedSafe != null) machine.put("key_locked_safe", keyLockedSafe.saveWorldState(registries));
        if (bookshelf != null) machine.put("catalog_bookshelf", bookshelf.save(registries));
        if (enderGarbageBin != null) {
            machine.put("ender_garbage_bin", enderGarbageBin.save(registries));
        }
        if (chest != null) {
            machine.put("catalog_chest", chest.save(registries));
        }
        if (drawer != null) {
            machine.put("catalog_drawer", drawer.save(registries));
        }
        if (locker != null) {
            machine.put("catalog_locker", locker.save(registries));
        }
        if (bottleCrate != null) machine.put("catalog_bottle_crate", bottleCrate.save(registries));
        if (hopper != null) {
            machine.put("catalog_hopper", hopper.save(registries));
        }
        if (massStorage != null) {
            machine.put("catalog_mass_storage", massStorage.save(registries));
        }
        if (catalogSteamEngine != null) {
            // Keep the native receiver view empty; historical paid external packets are kept
            // separately as opaque-inert legacy data, never as new source-paid steam energy.
            machine.put(ENERGY, PacketEnergyNbt.write(buffer.snapshot()));
            machine.put("catalog_steam_engine", catalogSteamEngine.save());
            tag.put(MACHINE_DATA, machine);
            return;
        }
        if (fluidBedBurningBox != null) {
            machine.put("fluid_bed", fluidBedBurningBox.save());
            tag.put(MACHINE_DATA, machine);
            return;
        }
        if (liquidBurningBox != null) {
            machine.put("liquid_burning_box", liquidBurningBox.save());
            tag.put(MACHINE_DATA, machine);
            return;
        }
        if (survivalSteam != null) {
            machine.put("survival_steam", survivalSteam.save());
            tag.put(MACHINE_DATA, machine);
            return;
        }
        machine.put(ENERGY, PacketEnergyNbt.write(buffer.snapshot()));
        if (basicProcessing != null) {
            machine.put(BASIC_PROCESSING, basicProcessing.save(registries));
        }
        if (solar != null) {
            SolarPanelSnapshot state = solar.snapshot();
            CompoundTag solarTag = new CompoundTag();
            solarTag.putInt(SCHEMA, state.schemaVersion());
            solarTag.putLong("output", state.outputPerTick());
            solarTag.putLong(ENERGY, state.storedEnergy());
            solarTag.putBoolean("stopped", state.stopped());
            solarTag.putBoolean("active", state.active());
            solarTag.putBoolean("emitted", state.emittedEnergy());
            solarTag.putBoolean("sky_known", state.skyKnown());
            solarTag.putBoolean("sky_visible", state.skyVisible());
            machine.put(SOLAR, solarTag);
        }
        // P12-E02 S2: persist the complete cover state (identity, configuration, state) through
        // the versioned codec; the old side+id list silently dropped filter/shutter settings.
        // P12-E08 S3: persist the portal activation flag; pairing is rebuilt at runtime.
        if (portal != null) {
            machine.put("portal", portal.save());
        }
        // B04: persist the full sensor panel state (ring, readings, facings).
        if (sensor != null) {
            machine.put("sensor", SensorPanelCodec.save(
                sensor.state(), sensorFrontFacing(), sensorInputFacing()));
        }
        // P12-E09 S3: persist the multiblock controller's formed state.
        if (multiblockController != null) {
            machine.put("multiblock", multiblockController.save());
        }
        // P12-E09 S5: persist the shared hatch inventory (energy rides the generic payload).
        if (multiblockInventory != null) {
            machine.put("multiblock_inventory", multiblockInventory.save(registries));
        }
        // P12-G03 S4 gap 5: the drill persists its energy/lubricant/stone type/output.
        if (bedrockDrill != null) {
            machine.put("bedrock_drill", bedrockDrill.save(registries));
        }
        if (filter != null) machine.put("filter", filter.save(registries));
        // B04: persist the extender/bridge double-facing state (versioned schema).
        if (extender != null) {
            machine.put("extender", extender.save());
        }
        tag.put(MACHINE_DATA, machine);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        UniversalControlCoverHooks.event(this, org.gt6modern.core.attachment.SelectorAttachmentLogic.Event.LOADED);
        if (level != null && !level.isClientSide) {
            refreshMachineControl();
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (advancedButton != null) { advancedButton.load(tag.get(MACHINE_DATA)); return; }
        if (usbSwitch != null) { usbSwitch.load(tag.get(MACHINE_DATA), registries); return; }
        if (UniversalControlPorts.universal(this)) {
            universalControlBlocked = true;
            if (tag.contains("gt6modern_universal_control_recovery")) {
                universalControlUnreadableEnvelope = tag.get("gt6modern_universal_control_recovery").copy();
            } else {
                CompoundTag recovery = new CompoundTag();
                recovery.putInt("schema_version", 1);
                Tag incoming = tag.get(MACHINE_DATA);
                if (incoming != null) recovery.put("original", incoming.copy());
                universalControlUnreadableEnvelope = recovery;
            }
        }
        suppressMachineControl = true;
        try {
            loadMachineData(tag, registries);
        } finally {
            suppressMachineControl = false;
        }
        refreshMachineControl();
    }

    /** A supported snapshot replaces both fields; a rejected one is retained whole and inert. */
    private void loadHistoricalBottleCrateSnapshot(Tag incoming, HolderLookup.Provider registries) {
        SideAttachmentComponent stagedCovers;
        var stagedMain = new CatalogBottleCrateRuntime(() -> { }, player -> false, () -> false);
        try {
            if (!(incoming instanceof CompoundTag machine)
                    || !machine.contains(MACHINE_ID, Tag.TAG_STRING)
                    || !machine.getString(MACHINE_ID).equals(entry.id().toString())
                    || !machine.contains(SCHEMA, Tag.TAG_INT)
                    || machine.getInt(SCHEMA) != 1 && machine.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION) {
                throw new IllegalArgumentException("Unsupported historical bottle-crate envelope");
            }
            stagedCovers = stageBottleCrateLegacyCovers(machine.get("covers"));
            Tag main = machine.get("catalog_bottle_crate");
            if (main != null) {
                if (!(main instanceof CompoundTag compound)) {
                    throw new IllegalArgumentException("Malformed bottle-crate main state");
                }
                stagedMain.load(compound, registries);
            }
        } catch (Exception exception) {
            bottleCrateUnreadableEnvelope = incoming.copy();
            LOGGER.warn("Preserving unreadable historical bottle-crate snapshot for {} at {}: {}; access and removal blocked.",
                entry.id(), getBlockPos(), exception.getMessage());
            return;
        }
        // Missing main is a genuine old empty shell; missing covers is an empty layout.
        // Both drafts are fully decoded before either replaces the previous host's state.
        bottleCrate.load(stagedMain.save(registries), registries);
        commitStagedCovers(stagedCovers);
        bottleCrateUnreadableEnvelope = null;
    }

    /** Material Chest restores the full owner or keeps the incoming snapshot opaque. */
    private void loadMaterialChestSnapshot(Tag incoming, HolderLookup.Provider registries) {
        SideAttachmentComponent stagedCovers;
        var stagedMain = new CatalogChestRuntime(() -> { }, player -> false);
        try {
            if (!(incoming instanceof CompoundTag machine)
                    || !machine.contains(MACHINE_ID, Tag.TAG_STRING)
                    || !machine.getString(MACHINE_ID).equals(entry.id().toString())
                    || !machine.contains(SCHEMA, Tag.TAG_INT)
                    || machine.getInt(SCHEMA) != 1 && machine.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION) {
                throw new IllegalArgumentException("Unsupported material Chest envelope");
            }
            stagedCovers = stageChestLockerCovers(machine.get("covers"));
            Tag main = machine.get("catalog_chest");
            if (main != null) {
                if (!(main instanceof CompoundTag compound)) {
                    throw new IllegalArgumentException("Malformed Chest inventory");
                }
                stagedMain.load(compound, registries);
            }
        } catch (Exception exception) {
            chestUnreadableEnvelope = incoming.copy();
            setChanged(); // Notify comparator consumers only after the opaque gate is active.
            LOGGER.warn("Preserving unreadable Chest snapshot for {} at {}: {}; access and removal blocked.",
                entry.id(), getBlockPos(), exception.getMessage());
            return;
        }
        // An identified old empty shell has no inventory. A coverless full snapshot is
        // genuinely empty recovery, rather than permission to retain the previous covers.
        chest.load(stagedMain.save(registries), registries);
        commitStagedCovers(stagedCovers);
        chestUnreadableEnvelope = null;
        setChanged(); // Earlier load callbacks still saw opaque state; now publish restored output.
    }

    /** A rejected Locker update cannot replace just inventory or just the detector faces. */
    private void loadMaterialLockerSnapshot(Tag incoming, HolderLookup.Provider registries) {
        SideAttachmentComponent stagedCovers;
        var stagedMain = new CatalogLockerRuntime(() -> { }, player -> false, () -> false);
        try {
            if (!(incoming instanceof CompoundTag machine)
                    || !machine.contains(MACHINE_ID, Tag.TAG_STRING)
                    || !machine.getString(MACHINE_ID).equals(entry.id().toString())
                    || !machine.contains(SCHEMA, Tag.TAG_INT)
                    || machine.getInt(SCHEMA) != 1 && machine.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION) {
                throw new IllegalArgumentException("Unsupported Locker envelope");
            }
            if (lockerUnreadableEnvelope != null && !machine.contains("catalog_locker")) return;
            stagedCovers = stageChestLockerCovers(machine.get("covers"));
            Tag main = machine.get("catalog_locker");
            if (main != null) {
                if (!(main instanceof CompoundTag compound)) {
                    throw new IllegalArgumentException("Malformed Locker inventory");
                }
                stagedMain.load(compound, registries);
            }
        } catch (Exception exception) {
            lockerUnreadableEnvelope = incoming.copy();
            // Keep the atomic inventory draft rejected; disable its previous live policies.
            commitStagedCovers(new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { }));
            LOGGER.warn("Preserving unreadable Locker snapshot for {}: {}; access and removal blocked.", entry.id(), exception.getMessage());
            return;
        }
        lockerUnreadableEnvelope = null;
        locker.load(stagedMain.save(registries), registries);
        commitStagedCovers(stagedCovers);
    }

    /** Existing per-family codecs stage supported B04 main state before any live mutation.
     * Healthy old-shell updates without main retain their established partial-update semantics.
     * Cover-only failures remain independent; outer/main failures preserve the whole owner.
     */
    private CompoundTag stageB04StorageMain(CompoundTag machine, HolderLookup.Provider registries) {
        String key = bookshelf != null ? "catalog_bookshelf" : drawer != null ? "catalog_drawer"
            : hopper != null ? "catalog_hopper" : massStorage != null ? "catalog_mass_storage"
            : chest != null ? "catalog_chest" : "ender_garbage_bin";
        Tag raw = machine.get(key);
        if (raw == null) return machine.copy();
        if (!(raw instanceof CompoundTag)) throw new IllegalArgumentException("Malformed " + key);
        CompoundTag main = (CompoundTag) raw;
        CompoundTag staged;
        if (bookshelf != null) {
            var draft = new CatalogBookshelfRuntime(() -> { }, () -> { }, () -> false, (side, stack) -> false, (side, stack) -> false);
            draft.load(main, registries);
            staged = draft.save(registries);
        } else if (drawer != null) {
            var draft = new CatalogDrawerRuntime(() -> { }, player -> false, this::facing, () -> false);
            draft.load(main, registries);
            staged = draft.save(registries);
        } else if (hopper != null) {
            var draft = new CatalogHopperRuntime(hopper.policy().queue(), hopper.getContainerSize(), () -> { }, player -> false, this::facing, () -> false);
            draft.load(main, registries);
            staged = draft.save(registries);
        } else if (massStorage != null) {
            var draft = new CatalogMassStorageRuntime(CatalogMassStorageRuntime.capacityFor(entry), () -> { }, () -> false);
            draft.load(main, registries);
            staged = draft.save(registries);
        } else if (chest != null) {
            var draft = new CatalogChestRuntime(() -> { }, player -> false);
            draft.load(main, registries);
            staged = draft.save(registries);
        } else {
            var draft = new CatalogEnderGarbageBinRuntime(() -> { }, player -> false,
                () -> false, () -> false, () -> { throw new IllegalStateException("No pool during storage decode"); });
            draft.load(main, registries);
            staged = draft.save(registries);
        }
        var result = machine.copy();
        result.put(key, staged);
        return result;
    }

    private void retainB04StorageSnapshot(Tag incoming, Exception exception) {
        storageUnreadableEnvelope = incoming.copy();
        // Never refund or execute the previous live covers under a different opaque owner.
        commitStagedCovers(new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { }));
        LOGGER.warn("Preserving unreadable B04 storage snapshot for {} at {}: {}; access and removal blocked.",
            entry.id(), getBlockPos(), exception.getMessage());
    }

    private void loadMachineData(CompoundTag tag, HolderLookup.Provider registries) {
        // A missing root can be a partial update and retains the historical no-op contract.
        // Present unreadable data is different: never apply it, but retain its exact type and bytes.
        Tag rawMachine = tag.get(MACHINE_DATA);
        if (catalogSteamEngine != null) {
            if (rawMachine == null) return;
            boolean recovering = hasUnreadableSurvivalSteamState();
            try {
                if (!(rawMachine instanceof CompoundTag machine)) throw new IllegalArgumentException("non-compound catalog steam envelope");
                require(machine, SCHEMA, Tag.TAG_INT);
                require(machine, MACHINE_ID, Tag.TAG_STRING);
                require(machine, ENERGY, Tag.TAG_COMPOUND);
                if (!machine.getString(MACHINE_ID).equals(entry.id().toString()))
                    throw new IllegalArgumentException("foreign catalog steam identity");
                boolean oldShell = !machine.contains("catalog_steam_engine");
                if (machine.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION && !(oldShell && machine.getInt(SCHEMA) == 1))
                    throw new IllegalArgumentException("unsupported catalog steam schema");
                CatalogSteamEngineRuntime.Restored staged;
                if (oldShell) {
                    if (!java.util.Set.of(SCHEMA, MACHINE_ID, ENERGY, "covers").containsAll(machine.getAllKeys()))
                        throw new IllegalArgumentException("unknown old catalog steam fields");
                    staged = catalogSteamEngine.readOld(machine.getCompound(ENERGY));
                } else {
                    require(machine, "catalog_steam_engine", Tag.TAG_COMPOUND);
                    if (!java.util.Set.of(SCHEMA, MACHINE_ID, ENERGY, "catalog_steam_engine", "covers").containsAll(machine.getAllKeys()))
                        throw new IllegalArgumentException("unknown catalog steam fields");
                    var empty = PacketEnergyNbt.read(machine.getCompound(ENERGY));
                    if (empty.schemaVersion() != PacketEnergySnapshot.CURRENT_SCHEMA_VERSION
                        || !empty.energyType().equals(buffer.family().id()) || empty.storedUnits() != 0)
                        throw new IllegalArgumentException("catalog steam native receiver must be inert");
                    staged = catalogSteamEngine.read(machine.getCompound("catalog_steam_engine"));
                }
                if (recovering && !machine.contains("covers"))
                    commitStagedCovers(new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}));
                else if (!readCovers(machine)) throw new IllegalArgumentException("unreadable catalog steam covers");
                catalogSteamEngine.restore(staged);
                survivalSteamUnreadableEnvelope = null;
            } catch (IllegalArgumentException exception) {
                survivalSteamUnreadableEnvelope = rawMachine.copy();
                LOGGER.warn("Preserving unreadable catalog steam state for {} at {}: {}",
                    entry.id(), getBlockPos(), exception.getMessage());
            }
            if (recovering != hasUnreadableSurvivalSteamState() && level != null && !level.isClientSide)
                level.invalidateCapabilities(getBlockPos());
            return;
        }
        if (fluidBedBurningBox != null) {
            if (rawMachine == null) return;
            boolean recovering = hasUnreadableSurvivalSteamState();
            try {
                if (!(rawMachine instanceof CompoundTag machine)) throw new IllegalArgumentException("non-compound fluid bed envelope");
                require(machine,SCHEMA,Tag.TAG_INT);
                require(machine,MACHINE_ID,Tag.TAG_STRING);
                if (!machine.getString(MACHINE_ID).equals(entry.id().toString()))
                    throw new IllegalArgumentException("foreign fluid bed identity");
                boolean oldShell = !machine.contains("fluid_bed");
                if (machine.getInt(SCHEMA)!=PERSISTENCE_SCHEMA_VERSION&&!(oldShell&&machine.getInt(SCHEMA)==1))
                    throw new IllegalArgumentException("unsupported fluid bed schema");
                FluidBedBurningBox.Snapshot staged;
                if(oldShell){
                    require(machine,ENERGY,Tag.TAG_COMPOUND);
                    PacketEnergySnapshot old=PacketEnergyNbt.read(machine.getCompound(ENERGY));
                    if(old.schemaVersion()!=PacketEnergySnapshot.CURRENT_SCHEMA_VERSION||!old.energyType().equals(buffer.family().id())
                        ||old.storedUnits()!=0||!java.util.Set.of(SCHEMA,MACHINE_ID,ENERGY,"covers").containsAll(machine.getAllKeys()))
                        throw new IllegalArgumentException("nonempty or incompatible generic fluid bed payload");
                    staged=new FluidBedBurningBox(entry.legacyId()).snapshot();
                }else{
                    require(machine,"fluid_bed",Tag.TAG_COMPOUND);
                    staged=fluidBedBurningBox.read(machine.getCompound("fluid_bed"));
                }
                if(recovering&&!machine.contains("covers"))
                    commitStagedCovers(new SideAttachmentComponent(Gt6Attachments.REGISTRY,()->{}));
                else if(!readCovers(machine))throw new IllegalArgumentException("unreadable fluid bed covers");
                fluidBedBurningBox.box.restore(staged);
                survivalSteamUnreadableEnvelope=null;
            }catch(IllegalArgumentException exception){
                survivalSteamUnreadableEnvelope=rawMachine.copy();
                LOGGER.warn("Preserving unreadable fluid bed burning box state for {} at {}: {}",entry.id(),getBlockPos(),exception.getMessage());
            }
            if(recovering!=hasUnreadableSurvivalSteamState()&&level!=null&&!level.isClientSide){
                level.invalidateCapabilities(getBlockPos());
                level.updateNeighborsAt(getBlockPos(),getBlockState().getBlock());
            }
            return;
        }
        if (liquidBurningBox != null) {
            if (rawMachine == null) return;
            boolean recovering = hasUnreadableSurvivalSteamState();
            try {
                if (!(rawMachine instanceof CompoundTag machine)) throw new IllegalArgumentException("non-compound liquid box envelope");
                require(machine,SCHEMA,Tag.TAG_INT);
                require(machine,MACHINE_ID,Tag.TAG_STRING);
                if (!machine.getString(MACHINE_ID).equals(entry.id().toString()))
                    throw new IllegalArgumentException("foreign liquid box identity");
                boolean oldShell = !machine.contains("liquid_burning_box");
                if (machine.getInt(SCHEMA)!=PERSISTENCE_SCHEMA_VERSION&&!(oldShell&&machine.getInt(SCHEMA)==1))
                    throw new IllegalArgumentException("unsupported liquid box schema");
                LiquidBurningBox.Snapshot staged;
                if(oldShell){
                    require(machine,ENERGY,Tag.TAG_COMPOUND);
                    PacketEnergySnapshot old=PacketEnergyNbt.read(machine.getCompound(ENERGY));
                    if(old.schemaVersion()!=PacketEnergySnapshot.CURRENT_SCHEMA_VERSION||!old.energyType().equals(buffer.family().id())
                        ||old.storedUnits()!=0||!java.util.Set.of(SCHEMA,MACHINE_ID,ENERGY,"covers").containsAll(machine.getAllKeys()))
                        throw new IllegalArgumentException("nonempty or incompatible generic liquid box payload");
                    staged=new LiquidBurningBox(entry.legacyId()).snapshot();
                }else{
                    require(machine,"liquid_burning_box",Tag.TAG_COMPOUND);
                    staged=liquidBurningBox.read(machine.getCompound("liquid_burning_box"));
                }
                if(recovering&&!machine.contains("covers"))
                    commitStagedCovers(new SideAttachmentComponent(Gt6Attachments.REGISTRY,()->{}));
                else if(!readCovers(machine))throw new IllegalArgumentException("unreadable liquid box covers");
                liquidBurningBox.box.restore(staged);
                survivalSteamUnreadableEnvelope=null;
            }catch(IllegalArgumentException exception){
                survivalSteamUnreadableEnvelope=rawMachine.copy();
                LOGGER.warn("Preserving unreadable liquid burning box state for {} at {}: {}",entry.id(),getBlockPos(),exception.getMessage());
            }
            if(recovering!=hasUnreadableSurvivalSteamState()&&level!=null&&!level.isClientSide){
                level.invalidateCapabilities(getBlockPos());
                level.updateNeighborsAt(getBlockPos(),getBlockState().getBlock());
            }
            return;
        }
        if (survivalSteam != null) {
            if (rawMachine == null) return; // Partial updates do not discard a retained envelope.
            boolean recovering = hasUnreadableSurvivalSteamState();
            try {
                if (!(rawMachine instanceof CompoundTag machine))
                    throw new IllegalArgumentException("non-compound machine envelope");
                require(machine, SCHEMA, Tag.TAG_INT);
                require(machine, MACHINE_ID, Tag.TAG_STRING);
                if (!machine.getString(MACHINE_ID).equals(entry.id().toString()))
                    throw new IllegalArgumentException("foreign machine identity");
                boolean genericBoiler = survivalSteam.boiler != null && entry.legacyId() != 1202
                    && !machine.contains("survival_steam");
                boolean genericSolid = survivalSteam.box != null && entry.legacyId() != 1102
                    && entry.legacyId() != 1199 && !machine.contains("survival_steam");
                if (machine.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION
                    && !((genericBoiler || genericSolid) && machine.getInt(SCHEMA) == 1))
                    throw new IllegalArgumentException("unsupported machine schema");
                SteamBoiler.Snapshot stagedBoiler = null;
                SolidBurningBox.Snapshot stagedSolid = null;
                if (genericBoiler || genericSolid) {
                    require(machine, ENERGY, Tag.TAG_COMPOUND);
                    PacketEnergySnapshot old = PacketEnergyNbt.read(machine.getCompound(ENERGY));
                    if (old.schemaVersion() != PacketEnergySnapshot.CURRENT_SCHEMA_VERSION
                        || !old.energyType().equals(buffer.family().id()) || old.storedUnits() != 0)
                        throw new IllegalArgumentException("nonempty or incompatible generic steam energy");
                    // Catalog-shell energy cannot be interpreted as paid fuel or HU.
                    // New solid hosts accept only their exact, empty old shell payload.
                    if (genericSolid) {
                        if (!java.util.Set.of(SCHEMA, MACHINE_ID, ENERGY, "covers").containsAll(machine.getAllKeys()))
                            throw new IllegalArgumentException("unsupported generic solid payload");
                        stagedSolid = new SolidBurningBox(entry.legacyId()).snapshot();
                    } else stagedBoiler = new SteamBoiler(entry.legacyId()).snapshot();
                } else {
                    require(machine, "survival_steam", Tag.TAG_COMPOUND);
                    if (survivalSteam.boiler != null)
                        stagedBoiler = survivalSteam.readBoilerState(machine.getCompound("survival_steam"));
                    else stagedSolid = survivalSteam.readSolidState(machine.getCompound("survival_steam"));
                }
                if (recovering && !machine.contains("covers")) {
                    // Recovery must not revive stale covers. Ordinary omitted-cover loads keep their old contract.
                    commitStagedCovers(new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { }));
                } else if (!readCovers(machine)) throw new IllegalArgumentException("unreadable steam covers");
                if (stagedBoiler != null) survivalSteam.boiler.restore(stagedBoiler);
                if (stagedSolid != null) survivalSteam.box.restore(stagedSolid);
                survivalSteamUnreadableEnvelope = null;
            } catch (IllegalArgumentException exception) {
                survivalSteamUnreadableEnvelope = rawMachine.copy();
                LOGGER.warn("Preserving unreadable survival steam state for {} at {}; access and removal blocked: {}",
                    entry.id(), getBlockPos(), exception.getMessage());
            }
            if (recovering != hasUnreadableSurvivalSteamState() && level != null && !level.isClientSide) {
                BlockPos pos = getBlockPos();
                var block = getBlockState().getBlock();
                level.updateNeighborsAt(pos, block);
                for (Direction direction : Direction.values()) {
                    BlockPos conductor = pos.relative(direction);
                    if (level.hasChunkAt(conductor) && level.getBlockState(conductor).isRedstoneConductor(level, conductor)) {
                        level.updateNeighborsAtExceptFromFacing(conductor, block, direction.getOpposite());
                    }
                }
            }
            return;
        }
        CompoundTag stagedStorageMachine = null;
        if (rawMachine != null && preservesB04LiveCovers() && !isMaterialLocker()) {
            try {
                if (!(rawMachine instanceof CompoundTag candidate)
                        || !candidate.contains(MACHINE_ID, Tag.TAG_STRING)
                        || !candidate.getString(MACHINE_ID).equals(entry.id().toString())
                        || !candidate.contains(SCHEMA, Tag.TAG_INT)
                        || candidate.getInt(SCHEMA) != 1 && candidate.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION) {
                    throw new IllegalArgumentException("Unsupported B04 storage envelope");
                }
                String mainKey = bookshelf != null ? "catalog_bookshelf" : drawer != null ? "catalog_drawer"
                    : hopper != null ? "catalog_hopper" : massStorage != null ? "catalog_mass_storage"
                    : chest != null ? "catalog_chest" : "ender_garbage_bin";
                if (storageUnreadableEnvelope != null && !candidate.contains(mainKey)) return;
                stagedStorageMachine = stageB04StorageMain(candidate, registries);
            } catch (Exception exception) {
                retainB04StorageSnapshot(rawMachine, exception);
                return;
            }
        }
        if (isMaterialLocker() && rawMachine != null) {
            loadMaterialLockerSnapshot(rawMachine, registries);
            return;
        }
        if (isMaterialChest() && rawMachine != null) {
            loadMaterialChestSnapshot(rawMachine, registries);
            return;
        }
        if (isHistoricalCoveredBottleCrate() && rawMachine != null) {
            loadHistoricalBottleCrateSnapshot(rawMachine, registries);
            return;
        }
        if (mechanicalSafe != null && rawMachine != null
                && (!(rawMachine instanceof CompoundTag candidate)
                    || !candidate.contains(MACHINE_ID, Tag.TAG_STRING)
                    || !candidate.getString(MACHINE_ID).equals(entry.id().toString())
                    || !candidate.contains(SCHEMA, Tag.TAG_INT)
                    || candidate.getInt(SCHEMA) != 1 && candidate.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION)) {
            mechanicalSafeUnreadableEnvelope = rawMachine.copy();
            LOGGER.warn("Preserving unreadable Mechanical Safe envelope for {} at {}; access and removal blocked.",
                entry.id(), getBlockPos());
            return;
        }
        if (keyLockedSafe != null && rawMachine != null
                && (!(rawMachine instanceof CompoundTag candidate)
                    || !candidate.contains(MACHINE_ID, Tag.TAG_STRING)
                    || !candidate.getString(MACHINE_ID).equals(entry.id().toString())
                    || !candidate.contains(SCHEMA, Tag.TAG_INT)
                    || candidate.getInt(SCHEMA) != 1 && candidate.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION)) {
            keyLockedSafeUnreadableEnvelope = rawMachine.copy();
            LOGGER.warn("Preserving unreadable Key Locked Safe envelope for {} at {}; access and removal blocked.",
                entry.id(), getBlockPos());
            return;
        }
        if (!tag.contains(MACHINE_DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag machine = stagedStorageMachine == null ? tag.getCompound(MACHINE_DATA) : stagedStorageMachine;
        int schemaVersion = machine.getInt(SCHEMA);
        if (schemaVersion != 1 && schemaVersion != PERSISTENCE_SCHEMA_VERSION) {
            LOGGER.warn(
                "Skipping machine {} save data: unsupported schema version {} (expected {})",
                entry.id(), machine.getInt(SCHEMA), PERSISTENCE_SCHEMA_VERSION
            );
            return;
        }
        // The envelope must prove it belongs to this machine before the first mutation: a
        // missing, non-string or foreign machine_id must not replace live covers/host state or
        // apply energy/basic-processing.
        if (!machine.contains(MACHINE_ID, Tag.TAG_STRING)
            || !machine.getString(MACHINE_ID).equals(entry.id().toString())) {
            LOGGER.warn(
                "Skipping machine {} save data: missing or foreign machine_id",
                entry.id()
            );
            return;
        }
        if (keyLockedSafe != null) {
            SideAttachmentComponent stagedCovers;
            try {
                stagedCovers = stageKeyLockedSafeLiveCovers(machine.get("covers"));
            } catch (Exception exception) {
                // Keep the whole incoming snapshot: neither its main state nor its pending
                // refunds can be combined with the previous host's still-live attachments.
                keyLockedSafeUnreadableEnvelope = machine.copy();
                LOGGER.warn("Preserving unreadable Key Locked Safe live covers for {} at {}: {}; access and removal blocked.",
                    entry.id(), getBlockPos(), exception.getMessage());
                return;
            }
            // Earlier generic template hosts have no lock payload: empty, unbound and closed.
            keyLockedSafe.restoreWorldState(machine.get("key_locked_safe"), registries);
            // The supported envelope is now understood; a bad inner state stays independently opaque.
            keyLockedSafeUnreadableEnvelope = null;
            readKeyLockedSafePendingCovers(machine);
            commitStagedCovers(stagedCovers);
            if (machine.get("covers") instanceof net.minecraft.nbt.ListTag legacy && !legacy.isEmpty()) {
                LOGGER.warn("Upgraded legacy side+id cover payload for {}; the old format did not persist cover configuration", entry.id());
            }
            return;
        }
        if (mechanicalSafe != null) {
            // Pre-runtime template saves have no safe payload and remain empty/unclaimed.
            // A present malformed payload is retained, with interaction denied, rather than unlocked.
            mechanicalSafe.restoreWorldState(machine.get("mechanical_safe"), registries);
            // A supported envelope releases only the outer guard; malformed inner data stays opaque.
            mechanicalSafeUnreadableEnvelope = null;
            // Saving/unloading before the refund tick must retain recovery. Successful
            // post-refund snapshots omit this field, so reload cannot issue it again.
            readMechanicalSafePendingCovers(machine);
            readMechanicalSafeCovers(machine);
            return;
        }
        if (bookshelf != null) {
            if (machine.contains("catalog_bookshelf")) {
                if (!machine.contains("catalog_bookshelf", Tag.TAG_COMPOUND)) {
                    LOGGER.warn("Ignoring malformed bookshelf payload for {}", entry.id());
                    return;
                }
                try { bookshelf.load(machine.getCompound("catalog_bookshelf"), registries); }
                catch (IllegalArgumentException exception) {
                    LOGGER.warn("Ignoring corrupted bookshelf payload for {}: {}", entry.id(), exception.getMessage());
                    return;
                }
            }
            readCovers(machine);
            return;
        }
        if (enderGarbageBin != null) {
            if (machine.contains("ender_garbage_bin")) {
                if (!machine.contains("ender_garbage_bin", Tag.TAG_COMPOUND)) {
                    LOGGER.warn("Ignoring malformed ender_garbage_bin payload for {}", entry.id());
                    return;
                }
                try {
                    enderGarbageBin.load(machine.getCompound("ender_garbage_bin"), registries);
                } catch (IllegalArgumentException exception) {
                    LOGGER.warn("Ignoring corrupted ender_garbage_bin payload for {}: {}", entry.id(), exception.getMessage());
                    return;
                }
            }
            // Old generic-shell covers stay removable; this runtime never applies them.
            readCovers(machine);
            return;
        }
        if (chest != null) {
            if (!machine.contains("catalog_chest")) {
                readCovers(machine);
                return;
            }
            if (!machine.contains("catalog_chest", Tag.TAG_COMPOUND)) {
                LOGGER.warn("Ignoring malformed catalog_chest payload for {}", entry.id());
                return;
            }
            try {
                chest.load(machine.getCompound("catalog_chest"), registries);
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring corrupted catalog_chest payload for {}: {}", entry.id(), exception.getMessage());
                return;
            }
            readCovers(machine);
            return;
        }


        if (drawer != null) {
            if (!machine.contains("catalog_drawer")) {
                readCovers(machine);
                return;
            }
            if (!machine.contains("catalog_drawer", Tag.TAG_COMPOUND)) {
                LOGGER.warn("Ignoring malformed catalog_drawer payload for {}", entry.id());
                return;
            }
            try {
                drawer.load(machine.getCompound("catalog_drawer"), registries);
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring corrupted catalog_drawer payload for {}: {}", entry.id(), exception.getMessage());
                return;
            }
            readCovers(machine);
            return;
        }

        if (bottleCrate != null) {
            if (machine.contains("catalog_bottle_crate")) {
                if (!machine.contains("catalog_bottle_crate", Tag.TAG_COMPOUND)) {
                    LOGGER.warn("Ignoring malformed bottle crate payload for {}", entry.id());
                    return;
                }
                try {
                    bottleCrate.load(machine.getCompound("catalog_bottle_crate"), registries);
                } catch (IllegalArgumentException exception) {
                    LOGGER.warn("Ignoring corrupted bottle crate payload for {}: {}", entry.id(), exception.getMessage());
                    return;
                }
            }
            // Only the old Oak identity existed as a cover-capable generic shell. Paid covers
            // survive migration/resave and drop once on removal, but never operate this crate.
            if (entry.id().toString().equals("gt6modern:machine/storage_item/8700229")
                    || entry.id().toString().equals("gt6modern:machine/storage_item/8600189")) readCovers(machine);
            return;
        }

        if (locker != null) {
            if (isMaterialLocker()) {
                loadMaterialLockerSnapshot(machine, registries);
                return;
            }
            if (!machine.contains("catalog_locker")) {
                readCovers(machine);
                return;
            }
            if (!machine.contains("catalog_locker", Tag.TAG_COMPOUND)) {
                LOGGER.warn("Ignoring malformed catalog_locker payload for {}", entry.id());
                return;
            }
            try {
                locker.load(machine.getCompound("catalog_locker"), registries);
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring corrupted catalog_locker payload for {}: {}", entry.id(), exception.getMessage());
                return;
            }
            readCovers(machine);
            return;
        }

        if (hopper != null) {
            if (!machine.contains("catalog_hopper")) {
                readCovers(machine);
                return;
            }
            if (!machine.contains("catalog_hopper", Tag.TAG_COMPOUND)) {
                LOGGER.warn("Ignoring malformed catalog_hopper payload for {}", entry.id());
                return;
            }
            try {
                hopper.load(machine.getCompound("catalog_hopper"), registries);
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring corrupted catalog_hopper payload for {}: {}", entry.id(), exception.getMessage());
                return;
            }
            readCovers(machine);
            return;
        }
        if (massStorage != null) {
            if (!machine.contains("catalog_mass_storage")) {
                readCovers(machine);
                return;
            }
            if (!machine.contains("catalog_mass_storage", Tag.TAG_COMPOUND)) {
                LOGGER.warn("Ignoring malformed catalog_mass_storage payload for {}", entry.id());
                return;
            }
            try {
                boolean previousRestoringMassStorageDisplay = restoringMassStorageDisplay;
                restoringMassStorageDisplay = true;
                try {
                    massStorage.load(machine.getCompound("catalog_mass_storage"), registries);
                } finally {
                    restoringMassStorageDisplay = previousRestoringMassStorageDisplay;
                }
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Ignoring corrupted catalog_mass_storage payload for {}: {}",
                    entry.id(), exception.getMessage());
                return;
            }
            // D1: refresh the change baseline after a successful load, silently.
            lastMassStorageDisplay = MassStorageDisplayState.capture(massStorage);
            readCovers(machine);
            return;
        }

        // The outer schema and identity are valid.  For a supported basic-processing host whose
        // schema-2 nested processing payload still has to be validated, stage the cover payload so
        // a missing/corrupt nested state cannot install a fresh 1005 command via readCovers.
        boolean stageCoversForBasic = entry.family() == MachineFamily.BASIC_PROCESSING
            && basicProcessing != null && multiblockController == null && schemaVersion >= 2;
        if (!stageCoversForBasic) {
            readCovers(machine);
        }
        boolean legacyBasicValidated = basicProcessing != null && schemaVersion == 1
            && !machine.contains(ENERGY);
        if (machine.contains(ENERGY, Tag.TAG_COMPOUND)) {
            try {
                PacketEnergySnapshot snapshot = PacketEnergyNbt.read(machine.getCompound(ENERGY));
                if (basicProcessing != null && schemaVersion == 1
                    && !snapshot.energyType().equals(buffer.family().id())) {
                    LOGGER.warn(
                        "Discarding legacy placeholder energy for {}: {} cannot convert to {}",
                        entry.id(), snapshot.energyType(), buffer.family().id()
                    );
                } else {
                    buffer.restore(snapshot);
                }
                legacyBasicValidated = basicProcessing != null && schemaVersion == 1;
            } catch (IllegalArgumentException exception) {
                LOGGER.warn(
                    "Skipping corrupt machine energy for {}: {}",
                    entry.id(), exception.getMessage()
                );
            }
        }
        if (legacyBasicValidated) {
            clearProcessingCompletion();
        }
        boolean basicValidated = false;
        if (basicProcessing != null && schemaVersion >= 2
            && machine.contains(BASIC_PROCESSING, Tag.TAG_COMPOUND)) {
            try {
                basicProcessing.load(machine.getCompound(BASIC_PROCESSING), registries);
                clearProcessingCompletion();
                basicValidated = true;
            } catch (IllegalArgumentException exception) {
                LOGGER.warn(
                    "Skipping corrupt basic-processing state for {}: {}",
                    entry.id(), exception.getMessage()
                );
            }
        }
        if (stageCoversForBasic) {
            if (basicValidated) {
                readCovers(machine);
            }
            // A schema-2 basic host with a missing/corrupt nested payload keeps its existing
            // covers (fail-closed); no new 1005 command is adopted.
        }
        if (solar != null && machine.contains(SOLAR, Tag.TAG_COMPOUND)) {
            try {
                solar = new SolarPanelState(readSolar(machine.getCompound(SOLAR), expectedSolarOutput(entry)));
            } catch (IllegalArgumentException exception) {
                // A corrupt nested payload must not crash chunk loading or be trusted to
                // manufacture a higher tier.  Fail closed until a player explicitly resumes it.
                solar = new SolarPanelState(expectedSolarOutput(entry));
                solar.setStopped(true);
                LOGGER.warn("Skipping corrupt solar state for {}: {}", entry.id(), exception.getMessage());
            }
        }
        // P12-G03 S4 gap 5: restore the drill's energy/lubricant/stone type/output.
        if (bedrockDrill != null && machine.contains("bedrock_drill", Tag.TAG_COMPOUND)) {
            bedrockDrill.load(machine.getCompound("bedrock_drill"), registries);
        }
        if (filter != null && machine.contains("filter", Tag.TAG_COMPOUND)) {
            try {
                filter.load(machine.getCompound("filter"), registries);
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Skipping corrupt Filter state for {}: {}", entry.id(), exception.getMessage());
            }
        }
        // B04: restore the extender/bridge double-facing state; corrupt payloads fail
        // closed by keeping the previous valid facings (ExtenderRuntime.load is atomic).
        if (extender != null) {
            if (machine.contains("extender", Tag.TAG_COMPOUND)) {
                try {
                    extender.load(machine.getCompound("extender"));
                    if (machine.contains(SCHEMA, Tag.TAG_INT)
                            && !tag.contains("gt6modern_universal_control_recovery")
                            && machine.getCompound("extender").getAllKeys().equals(java.util.Set.of("schema_version", "front", "second"))) {
                        universalControlBlocked = false;
                        universalControlUnreadableEnvelope = null;
                    }
                } catch (IllegalArgumentException exception) {
                    LOGGER.warn("Skipping corrupt extender state for {}: {}",
                        entry.id(), exception.getMessage());
                }
            } else {
                LOGGER.warn("Skipping extender state for {}: missing payload", entry.id());
            }
        }
        // P12-E08 S3: restore the portal activation flag (fail closed to inactive).
        if (portal != null && machine.contains("portal", Tag.TAG_COMPOUND)) {
            try {
                portal.load(machine.getCompound("portal"));
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Skipping corrupt portal state for {}: {}", entry.id(), exception.getMessage());
            }
        }
        // B04: reset sensor panel state and facings first so a reused block entity
        // can never keep stale values from a corrupt or missing payload.
        if (sensor != null) {
            sensor.load(org.gt6modern.core.machine.sensor.SensorMode.DISPLAY, 0);
            sensorFront = null;
            sensorInput = null;
            if (machine.contains("sensor", Tag.TAG_COMPOUND)) {
                try {
                    SensorPanelCodec.Loaded loaded = SensorPanelCodec.load(
                        machine.getCompound("sensor"), facing());
                    sensor.load(loaded.state().snapshot());
                    setSensorFacings(loaded.front(), loaded.input());
                } catch (IllegalArgumentException exception) {
                    LOGGER.warn("Skipping corrupt sensor state for {}: {}", entry.id(), exception.getMessage());
                }
            }
        }
        // P12-E09 S3: restore formed state; corrupt payloads fail closed to UNFORMED.
        if (multiblockController != null && machine.contains("multiblock", Tag.TAG_COMPOUND)) {
            try {
                multiblockController.load(machine.getCompound("multiblock"));
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Skipping corrupt multiblock state for {}: {}", entry.id(), exception.getMessage());
            }
        }
        // P12-E09 S5: restore the shared hatch inventory; corrupt payloads fail closed to empty.
        if (multiblockInventory != null && machine.contains("multiblock_inventory", Tag.TAG_COMPOUND)) {
            try {
                multiblockInventory.load(machine.getCompound("multiblock_inventory"), registries);
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Skipping corrupt multiblock inventory for {}: {}",
                    entry.id(), exception.getMessage());
                multiblockInventory.setSize(MultiblockInventoryRuntime.SLOT_COUNT);
            }
        }
    }

    private static SolarPanelSnapshot readSolar(CompoundTag tag, long expectedOutput) {
        require(tag, SCHEMA, Tag.TAG_INT);
        require(tag, "output", Tag.TAG_LONG);
        require(tag, ENERGY, Tag.TAG_LONG);
        require(tag, "stopped", Tag.TAG_BYTE);
        require(tag, "active", Tag.TAG_BYTE);
        require(tag, "emitted", Tag.TAG_BYTE);
        require(tag, "sky_known", Tag.TAG_BYTE);
        require(tag, "sky_visible", Tag.TAG_BYTE);
        if (tag.getInt(SCHEMA) != 1) throw new IllegalArgumentException("unsupported solar schema");
        if (tag.getLong("output") != expectedOutput) throw new IllegalArgumentException("solar output tier mismatch");
        return new SolarPanelSnapshot(1, expectedOutput, tag.getLong(ENERGY),
            tag.getBoolean("stopped"), tag.getBoolean("active"), tag.getBoolean("emitted"),
            tag.getBoolean("sky_known"), tag.getBoolean("sky_visible"));
    }

    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) throw new IllegalArgumentException("missing solar field " + key);
    }

    public void writeHopperSettingsToItem(ItemStack stack, HolderLookup.Provider registries) {
        if (hopper == null) return;
        CompoundTag config = hopper.save(registries);
        config.put("Items", new ListTag());
        CompoundTag machine = new CompoundTag();
        machine.putInt(SCHEMA, PERSISTENCE_SCHEMA_VERSION);
        machine.putString(MACHINE_ID, entry.id().toString());
        machine.put("catalog_hopper", config);
        CompoundTag root = new CompoundTag();
        root.put(MACHINE_DATA, machine);
        BlockItem.setBlockEntityData(stack, getType(), root);
    }
}
