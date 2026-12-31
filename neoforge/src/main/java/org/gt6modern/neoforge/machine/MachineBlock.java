// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MaterialStorageVariant;
import org.gt6modern.core.machine.SolidBurningBox;
import org.gt6modern.core.machine.LiquidBurningBox;
import org.gt6modern.core.machine.SteamBoiler;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.network.ToggleSolarPanelPayload;

/** Catalog-driven world shell for every T127E machine variant. */
public class MachineBlock extends BaseEntityBlock {
    public static final MapCodec<MachineBlock> CODEC = simpleCodec(MachineBlock::new);
    /**
     * H03 S2: generic server-owned running/overlay_active channel. Generated catalog
     * blockstates keep the catch-all default variant, so machines opt in per texture
     * batch by emitting {@code machine_state=} variants; untouched machines are
     * unaffected visually.
     */
    public static final EnumProperty<MachineVisualState> VISUAL_STATE =
        EnumProperty.create("machine_state", MachineVisualState.class);
    private final NamespacedId machineId;
    private final MachineCatalogEntry entry;
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context,
        java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (CatalogEnderGarbageBinRuntime.handles(entry)) {
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.gt6modern.ender_garbage_bin.recovery"));
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.gt6modern.ender_garbage_bin.redstone"));
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.gt6modern.ender_garbage_bin.limits"));
        }
    }

    /**
     * Source crossings are an eleven-box sparse table: MultiTileEntityCrossing declares no opaque
     * face, no solid side and no light opacity, so the full block shape must not cull neighbours.
     * The predicate is a string compare on the cached catalog entry, never a catalog scan.
     */
    private boolean isToolCrossing() {
        return entry != null && entry.legacyClass().equals("MultiTileEntityCrossing");
    }

    /**
     * The miniature portals are a thin frame around an animated pane. Legacy declares
     * {@code getLightOpacity() = LIGHT_OPACITY_LEAVES} and {@code isSurfaceSolid() = false},
     * so they attenuate light without sealing it, and their frame must not cull the
     * neighbouring faces of the pane they surround. The predicate reads the cached catalog
     * entry's family, never a catalog scan.
     */
    private boolean isPortalPane() {
        return entry != null && entry.family() == org.gt6modern.core.machine.MachineFamily.PORTAL;
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(
        BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos
    ) {
        if (isToolCrossing() || isPortalPane()) {
            return net.minecraft.world.phys.shapes.Shapes.empty();
        }
        return super.getOcclusionShape(state, level, pos);
    }

    @Override
    public int getLightBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        // Tool crossings are an eleven-box sparse table (MultiTileEntityCrossing getLightOpacity NONE).
        if (isToolCrossing()) return 0;
        // LIGHT_OPACITY_LEAVES (1): the pane darkens by one step instead of sealing the light.
        if (isPortalPane()) return 1;
        // Base07 declares maximum opacity even though aUtilWood is not an opaque normal cube.
        if (org.gt6modern.core.machine.ItemBarrelBoxVariant.forEntry(entry).isPresent()) return 15;
        if (CatalogBottleCrateRuntime.handles(entry) || isMaterialChest() || CatalogChestRuntime.isLootChest(entry)) return 0;
        if (CatalogEnderGarbageBinRuntime.handles(entry)) return 3;
        if (entry != null && entry.legacyClass().equals("MultiTileEntityLuminometer")) {
            return 0;
        }
        return super.getLightBlock(state, level, pos);
    }

    /**
     * Properties-only constructor used by {@link #CODEC} (de)serialization. Codec-created
     * instances carry no machine identity ({@code machineId}/{@code entry} are null) and
     * never produce a BlockEntity; real catalog blocks are created through the
     * {@code (Properties, MachineCatalogEntry)} constructor during registration.
     */
    public MachineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.machineId = null;
        this.entry = null;
        registerDefaultState(
            stateDefinition.any()
                .setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.NORTH)
                .setValue(VISUAL_STATE, MachineVisualState.IDLE)
        );
    }

    public MachineBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(org.gt6modern.core.machine.ItemBarrelBoxVariant.forEntry(entry).isPresent()
            ? properties.sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()
            : org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry)
            .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::woodChest).isPresent()
            ? properties.sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()
                .strength(Float.parseFloat(entry.hardness()), Float.parseFloat(entry.resistance()))
            : org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry)
            .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::metalChest).isPresent()
            ? properties.sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion()
                .strength(Float.parseFloat(entry.hardness()), Float.parseFloat(entry.resistance())).requiresCorrectToolForDrops()
            : org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry)
                .filter(org.gt6modern.core.machine.MaterialDrawerMassVariant::standardMassStorage).isPresent()
            ? properties.sound(net.minecraft.world.level.block.SoundType.METAL)
                .strength(Float.parseFloat(entry.hardness()), Float.parseFloat(entry.resistance())).requiresCorrectToolForDrops()
            : MaterialStorageVariant.forEntry(entry).isPresent()
            ? properties.sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion()
                .strength(Float.parseFloat(entry.hardness()), Float.parseFloat(entry.resistance())).requiresCorrectToolForDrops()
            : CatalogBookshelfRuntime.handles(entry)
            ? properties.sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion().strength(2.0F, 2.0F)
            : CatalogBottleCrateRuntime.handles(entry)
                ? properties.sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion()
                : CatalogChestRuntime.isLootChest(entry) ? properties.noOcclusion() : properties);
        this.machineId = entry.id();
        this.entry = entry;
        registerDefaultState(
            stateDefinition.any()
                .setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.NORTH)
                .setValue(VISUAL_STATE, MachineVisualState.IDLE)
        );
    }

    public NamespacedId machineId() {
        return machineId;
    }

    public MachineCatalogEntry entry() {
        return entry;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(
            HorizontalDirectionalBlock.FACING,
            FilterRuntime.supports(entry) ? context.getHorizontalDirection() : context.getHorizontalDirection().getOpposite()
        );
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
        net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (CatalogBottleCrateRuntime.handles(entry)) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineBlockEntity host
                    && host.bottleCrate() != null) {
                try {
                    BottleCratePortable.read(stack, asItem(), entry, level.registryAccess())
                        .ifPresent(data -> host.bottleCrate().load(data, level.registryAccess()));
                } catch (IllegalArgumentException invalid) {
                    // BlockItem preflight refuses malformed envelopes before world or item mutation.
                }
            }
            return;
        }
        if (!level.isClientSide && FilterRuntime.supports(entry)
                && level.getBlockEntity(pos) instanceof MachineBlockEntity filterHost && filterHost.filter() != null) {
            try {
                var configuration = FilterPortable.read(stack, asItem(), entry, level.registryAccess());
                filterHost.filter().initializePlacement(placer);
                configuration.ifPresent(value -> filterHost.filter().loadConfiguration(value, level.registryAccess()));
            } catch (IllegalArgumentException ignored) {
                // BlockItem preflight refuses malformed portable state before placement.
            }
            return;
        }
        if (level.isClientSide || entry == null || !CatalogMassStorageRuntime.handles(entry)) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)
            || machine.massStorage() == null || machine.massStorageRemoval() == null
            || machine.massStorageRemoval().removed()) {
            return;
        }
        ItemStack placed = stack;
        if (placed.isEmpty() || placed.getItem() != asItem()) {
            return;
        }
        try {
            MassStoragePortable.read(placed, asItem(), entry, level.registryAccess())
                .ifPresent(portable -> machine.massStorage().load(portable, level.registryAccess()));
        } catch (IllegalArgumentException ignored) {
            // Preflight is the actual placement refusal; a direct invalid setPlacedBy must not
            // overwrite live state.
        }
    }

    @Override
    protected void createBlockStateDefinition(
        StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder
    ) {
        builder.add(HorizontalDirectionalBlock.FACING, VISUAL_STATE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new MachineBlockEntity(pos, state, machineId);
    }

    @Override
    protected java.util.List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (entry != null && entry.legacyId() == 32710) {
            return java.util.List.of();
        }
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineBlockEntity host
                && (host.hasUnreadableSurvivalSteamState() || host.hasUnreadableBottleCrateSnapshot() || host.hasUnreadableChestSnapshot()
                    || host.hasUnreadableB04StorageCovers()
                        // Final UsbSwitchBlock decorates its self-loot with the complete opaque owner.
                        // Only loot preview/export is allowed; destruction and tool gates stay closed.
                        && !(this instanceof UsbSwitchBlock && host.usbSwitch() != null
                            && host.usbSwitch().unreadable()))) return java.util.List.of();
        java.util.List<ItemStack> loot = super.getDrops(state, builder);
        if (CatalogBottleCrateRuntime.handles(entry)
                && builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineBlockEntity host
                && host.bottleCrate() != null) {
            return BottleCratePortable.decorateDrops(loot, asItem(), entry,
                host.bottleCrate().previewPortableState(builder.getLevel().registryAccess()));
        }
        if (FilterRuntime.supports(entry)
                && builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineBlockEntity host
                && host.filter() != null) {
            return FilterPortable.decorateDrops(loot, asItem(), host.filter(), builder.getLevel().registryAccess());
        }
        if (entry == null || !CatalogMassStorageRuntime.handles(entry)) {
            return loot;
        }
        MachineBlockEntity machine = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineBlockEntity be
            ? be : null;
        if (machine == null || machine.massStorageRemoval() == null) {
            return loot;
        }
        var serverLevel = builder.getLevel();
        var portable = machine.massStorageRemoval()
            .previewPortableState(serverLevel.registryAccess(), machine.massStorageExplosionContext());
        if (portable == null) {
            return loot;
        }
        return MassStoragePortable.decorateDrops(loot, asItem(), entry, portable);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult
    ) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.hasUnreadableSurvivalSteamState())
            return InteractionResult.FAIL;
        if (CatalogBookshelfRuntime.handles(entry)) {
            InteractionResult shelfResult = BookshelfInteractions.useWithoutItem(state, level, pos, player, hitResult);
            if (shelfResult != InteractionResult.PASS) return shelfResult;
        }
        if (CatalogBottleCrateRuntime.handles(entry)) {
            return BottleCrateInteractions.useWithoutItem(level, pos, player, hitResult);
        }
        // B04: an uncovered Inserter owns its click before cover installation handling.
        // Denied source clicks are consumed before any saved-cover mutation as well.
        if (StorageInserterInteractions.handles(entry)
                && (!StorageInserterInteractions.canUse(level, pos, player)
                    || !StorageInserterInteractions.hasCover(level, pos, hitResult.getDirection()))) {
            return StorageInserterInteractions.useWithoutItem(state, level, pos, player, hitResult);
        }
        // P12-E02 S2: an installed cover owns the empty-hand click; anything but PASS falls
        // through to the family-specific handling below.
        InteractionResult coverResult =
            SideAttachmentInteractions.useWithoutItem(level, pos, player, hitResult);
        if (coverResult != InteractionResult.PASS) {
            return coverResult;
        }
        if (StorageInserterInteractions.handles(entry)) {
            return StorageInserterInteractions.useWithoutItem(state, level, pos, player, hitResult);
        }
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity filterHost && filterHost.filter() != null) {
            return FilterInteractions.useWithoutItem(level, pos, player, hitResult, filterHost.filter());
        }
        InteractionResult massStorageResult =
            MassStorageInteractions.useWithoutItem(state, level, pos, player, hitResult);
        if (massStorageResult != InteractionResult.PASS) {
            return massStorageResult;
        }

        InteractionResult drawerLockerResult =
            DrawerLockerInteractions.useWithoutItem(state, level, pos, player, hitResult);
        if (drawerLockerResult != InteractionResult.PASS) {
            return drawerLockerResult;
        }
        if (CatalogEnderGarbageBinRuntime.handles(entry)) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && machine.enderGarbageBin() != null && machine.enderGarbageBin().stillValid(player)) {
                player.openMenu(machine.enderGarbageBinMenuProvider());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (entry.family() == org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING) {
            if (!level.isClientSide && !player.isSpectator() && level.mayInteract(player, pos)
                    && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
                var menu = machine.basicProcessingMenuProvider();
                if (menu != null) player.openMenu(menu);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (isChest()) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && machine.canOpenChest(player)) {
                var provider = machine.chestMenuProvider();
                if (provider != null) {
                    player.openMenu(provider);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity bedHost && bedHost.fluidBedBurningBox()!=null) {
            if(hitResult.getDirection()!=bedHost.facing())return InteractionResult.PASS;
            var result=bedHost.fluidBedBurningBox().use(ItemStack.EMPTY,player,net.minecraft.world.InteractionHand.MAIN_HAND,hitResult);
            return result==net.minecraft.world.ItemInteractionResult.FAIL?InteractionResult.FAIL:InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (isSurvivalSteam()) {
            if (!level.isClientSide && player.mayBuild() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && machine.survivalSteam() != null) {
                SurvivalSteamRuntime runtime = machine.survivalSteam();
                if (runtime.boiler != null) {
                    player.displayClientMessage(boilerStatus(runtime.boiler), true);
                    return InteractionResult.SUCCESS;
                }
                if (hitResult.getDirection() != state.getValue(HorizontalDirectionalBlock.FACING))
                    return InteractionResult.PASS;
                boolean hotAsh = runtime.box != null && runtime.box.snapshot().burning() && runtime.box.snapshot().ashCount() > 0;
                net.minecraft.world.item.ItemStack extracted = runtime.playerExtract();
                if (!extracted.isEmpty()) {
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, extracted);
                    if (hotAsh) player.hurt(level.damageSources().hotFloor(), Math.max(1.0f, Math.min(5.0f, runtime.box.rate() / 20.0f)));
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (isSensor()) {
            if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
                return SensorPanelInteractions.useWithoutItem(level, pos, player, hitResult, machine);
            }
            return InteractionResult.PASS;
        }
        if (!isElectricSolarPanel()) return InteractionResult.PASS;
        return useSolarPanelWithoutItem(level.isClientSide, pos, PacketDistributor::sendToServer);
    }


    @Override
    public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
        net.minecraft.core.Direction direction) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.hasUnreadableSurvivalSteamState()) return 0;
        if (CatalogEnderGarbageBinRuntime.handles(entry) || CatalogBottleCrateRuntime.handles(entry) || isMaterialChest()) return 0;
        if (CatalogBookshelfRuntime.handles(entry)
                && level.getBlockEntity(pos) instanceof MachineBlockEntity shelfHost
                && !shelfHost.hasUnreadableB04StorageSnapshot() && shelfHost.bookshelf() != null && shelfHost.bookshelf().weakSignal() > 0) {
            return shelfHost.bookshelf().weakSignal();
        }
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity universal
            && universal.extender() != null && universal.extender().supportsRedstone()) {
            return SideAttachmentInteractions.relayWeakSignal(level, pos, direction,
                universal.extender().weakSignal(direction));
        }
        // P12-E02 S2: a redstone emitter cover reports through the host exactly like the
        // transport hosts do; without an emitter the attachment value is zero.
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.hasCovers()) {
            int coverSignal = SideAttachmentInteractions.weakSignal(level, pos, direction);
            if (coverSignal > 0) return coverSignal;
        }
        // P12-E08 S3b: legacy isProvidingWeakPower(OPOS[side]) → mRedstone[side];
        // the emitted face carries the committed relay face of the same index.
        if (isPortal() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.portal() != null) {
            return machine.portal().redstoneOutput(direction.ordinal());
        }
        /**
         * P12-E08 S2: weak redstone output for SENSOR-family machines. Legacy
         * {@code isProvidingWeakPower2} emits the sensor level on every side except
         * the connection side (here: the block facing), and nothing otherwise.
         */
        if (isSensor() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            // P12-E08 S2 fix: vanilla SignalGetter queries getSignal(side, direction) with
            // `direction` pointing from the querying neighbour toward this source block;
            // MachineBlockEntity.sensorRedstoneOn takes the physical emitted face (the
            // side the wire attaches to), which is the opposite of the query direction.
            return machine.sensorRedstoneOn(direction.getOpposite());
        }
        return super.getSignal(state, level, pos, direction);
    }

    /**
     * B04: wraps super in a per-BE transient explosion-context scope with saved previous value
     * and guaranteed restore. Radius absence distinguishes DESTROY from DESTROY_WITH_DECAY; both
     * are wrapped because the context only gates the mass-storage preview path.
     */
    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos,
        net.minecraft.world.level.Explosion explosion,
        java.util.function.BiConsumer<ItemStack, BlockPos> dropConsumer) {
        MachineBlockEntity machine = level.getBlockEntity(pos) instanceof MachineBlockEntity be ? be : null;
        if (machine != null && (machine.hasUnreadableSurvivalSteamState() || machine.hasUnreadableBottleCrateSnapshot() || machine.hasUnreadableChestSnapshot() || machine.hasUnreadableB04StorageCovers())
                && explosion.getBlockInteraction() != net.minecraft.world.level.Explosion.BlockInteraction.TRIGGER_BLOCK) return;
        if (explosion.getBlockInteraction() == net.minecraft.world.level.Explosion.BlockInteraction.TRIGGER_BLOCK
            || machine == null || machine.massStorageRemoval() == null) {
            super.onExplosionHit(state, level, pos, explosion, dropConsumer);
            return;
        }
        boolean previous = machine.massStorageExplosionContext();
        machine.setMassStorageExplosionContext(true);
        try {
            super.onExplosionHit(state, level, pos, explosion, dropConsumer);
        } finally {
            machine.setMassStorageExplosionContext(previous);
        }
    }

    /**
     * P12-E08 S3b: legacy getComparatorInputOverride(side) → mComparator[side].
     * The modern analog-output channel is unsided, so the strongest committed
     * face is emitted (intentional difference recorded in the slice report).
     */
    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return isUniversalSignalRelay() || isPortal() || isChest() || isDrawer() || isLocker()
            || super.hasAnalogOutputSignal(state);
    }

    private boolean isUniversalSignalRelay() {
        if (entry == null) return false;
        ExtenderRuntime.Profile profile = ExtenderRuntime.Profile.lookup(entry.legacyId(), entry.legacyClass());
        return profile != null && profile.redstone;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque && opaque.hasUnreadableB04StorageSnapshot()) return 0;
        if (isUniversalSignalRelay() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.extender() != null) {
            return machine.extender().unsidedComparator();
        }
        if (isChest() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.chest() != null) {
            return machine.hasUnreadableChestSnapshot() ? 0
                : AbstractContainerMenu.getRedstoneSignalFromContainer(machine.chest());
        }
        if (isDrawer() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.drawer() != null) {
            return AbstractContainerMenu.getRedstoneSignalFromContainer(machine.drawer());
        }
        if (isLocker() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.locker() != null) {
            return AbstractContainerMenu.getRedstoneSignalFromContainer(machine.locker());
        }
        if (isPortal() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.portal() != null) {
            return machine.portal().comparatorOutput();
        }
        return super.getAnalogOutputSignal(state, level, pos);
    }

    @Override
    protected int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level,
        BlockPos pos, net.minecraft.core.Direction direction) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.hasUnreadableSurvivalSteamState()) return 0;
        if (CatalogEnderGarbageBinRuntime.handles(entry) || CatalogBottleCrateRuntime.handles(entry) || isMaterialChest()) return 0;
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity universal
            && universal.extender() != null && universal.extender().supportsRedstone()) {
            return SideAttachmentInteractions.relayStrongSignal(level, pos, direction, 0);
        }
        // P12-E02 S2: the emitter's strong signal, mirroring the transport hosts.
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.hasCovers()) {
            int coverSignal = SideAttachmentInteractions.strongSignal(level, pos, direction);
            if (coverSignal > 0) return coverSignal;
        }
        return super.getDirectSignal(state, level, pos, direction);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        if (CatalogEnderGarbageBinRuntime.handles(entry) || CatalogBottleCrateRuntime.handles(entry)) return false;
        // P12-E02 S2: any catalog-identity machine can host a redstone emitter cover, which
        // reports through getSignal/getDirectSignal and notifies neighbours through
        // attachmentChanged(); since cover presence is not part of the block state, every such
        // machine stays a constant signal source. Codec-only entries (no catalog identity) and
        // the block base fall back to super.
        return entry != null || super.isSignalSource(state);
    }



    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(
        net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit
    ) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.hasUnreadableSurvivalSteamState())
            return net.minecraft.world.ItemInteractionResult.FAIL;
        if (isMaterialChest()) {
            var chestResult = ChestInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
            if (chestResult != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return chestResult;
        }
        if (CatalogBookshelfRuntime.handles(entry)) {
            var shelfResult = BookshelfInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
            if (shelfResult != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return shelfResult;
        }
        if (CatalogBottleCrateRuntime.handles(entry)) {
            return BottleCrateInteractions.useItemOn(stack, level, pos, player, hand, hit);
        }
        if (StorageInserterInteractions.handles(entry)) {
            if (hand != net.minecraft.world.InteractionHand.MAIN_HAND
                    || !StorageInserterInteractions.canUse(level, pos, player)) {
                return net.minecraft.world.ItemInteractionResult.SUCCESS;
            }
            if (!StorageInserterInteractions.hasCover(level, pos, hit.getDirection())) {
                return StorageInserterInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
            }
        }
        // P12-E02 S2: an installed cover owns the click (install/configure/remove); a pass falls
        // through to the machine's own activation below.
        net.minecraft.world.ItemInteractionResult coverResult =
            SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
        if (coverResult != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return coverResult;
        }
        if (StorageInserterInteractions.handles(entry)) {
            return StorageInserterInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity filterHost && filterHost.filter() != null) {
            return FilterInteractions.useItemOn(stack, level, pos, player, hand, hit, filterHost.filter());
        }
        net.minecraft.world.ItemInteractionResult massStorageResult = MassStorageToolInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
        if (massStorageResult != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return massStorageResult;
        }

        // B04: mass storage basic click owns item interaction before the sensor panel.
        net.minecraft.world.ItemInteractionResult massStorageItemResult =
            MassStorageInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
        if (massStorageItemResult != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return massStorageItemResult;
        }

        // B04: the sensor panel owns tool clicks (screwdriver/wrench/monkeywrench/softhammer).
        if (isSensor() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            net.minecraft.world.ItemInteractionResult sensorResult =
                SensorPanelInteractions.useItemOn(stack, level, pos, player, hit, machine);
            if (sensorResult != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
                return sensorResult;
            }
        }
        net.minecraft.world.ItemInteractionResult drawerLockerResult =
            DrawerLockerInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
        if (drawerLockerResult != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return drawerLockerResult;
        }
        // P12-E08 S3: legacy onBlockActivated2 — any diamond activates the portal.
        if (isPortal() && !stack.isEmpty() && stack.is(net.minecraft.world.item.Items.DIAMOND)) {
            if (!level.isClientSide && player.mayBuild()
                && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && machine.activatePortalByPlayer(true)) {
                if (!player.isCreative()) stack.shrink(1);
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.gt6modern.portal.activated"), true);
            }
            return net.minecraft.world.ItemInteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity bedHost && bedHost.fluidBedBurningBox()!=null)
            return bedHost.fluidBedBurningBox().use(stack,player,hand,hit);
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity liquidHost && liquidHost.liquidBurningBox()!=null)
            return liquidHost.liquidBurningBox().use(stack,player,hand,hit);
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity steamHost && steamHost.catalogSteamEngine()!=null)
            return steamHost.catalogSteamEngine().useSoftHammer(stack, player, hand, hit);
        if (!isSurvivalSteam()) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (stack.isEmpty()) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return net.minecraft.world.ItemInteractionResult.SUCCESS;
        if (!player.mayBuild() || !(level.getBlockEntity(pos) instanceof MachineBlockEntity machine))
            return net.minecraft.world.ItemInteractionResult.FAIL;
        SurvivalSteamRuntime runtime = machine.survivalSteam();
        if (runtime == null) return net.minecraft.world.ItemInteractionResult.FAIL;
        if (runtime.boiler != null) {
            net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection());
        } else if (hit.getDirection() == state.getValue(HorizontalDirectionalBlock.FACING)) {
            if (stack.is(net.minecraft.world.item.Items.FLINT_AND_STEEL)) {
                runtime.ignite();
                stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
            } else {
                net.minecraft.world.item.ItemStack remainder = runtime.insert(stack);
                if (remainder.getCount() == stack.getCount()) player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("message.gt6modern.solid_bronze.fuel_hint"), true);
                else if (!player.isCreative()) player.setItemInHand(hand, remainder);
            }
        }
        return net.minecraft.world.ItemInteractionResult.SUCCESS;
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(
        BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
        net.minecraft.world.phys.shapes.CollisionContext context
    ) {
        if (isMaterialChest()) return Block.box(1, 0, 1, 15, 14, 15);
        if (CatalogBookshelfRuntime.handles(entry)) return bookshelfShape(state);
        if (CatalogBottleCrateRuntime.handles(entry)) return Block.box(0, 0, 0, 16, 10, 16);
        if (entry != null && (SolidBurningBox.supports(entry.legacyId())||LiquidBurningBox.supports(entry.legacyId()))) return Block.box(0, 0, 0, 16, 14, 16);
        if (entry != null && SteamBoiler.supports(entry.legacyId())) return Block.box(2, 2, 2, 14, 14, 14);
        return super.getCollisionShape(state, level, pos, context);
    }

    private static net.minecraft.world.phys.shapes.VoxelShape bookshelfShape(BlockState state) {
        return state.getValue(HorizontalDirectionalBlock.FACING).getAxis() == net.minecraft.core.Direction.Axis.X
            ? Block.box(2, 0, 0, 14, 16, 16) : Block.box(0, 0, 2, 16, 16, 14);
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext context) {
        if (CatalogBottleCrateRuntime.handles(entry)) return Block.box(0, 0, 0, 16, 6, 16);
        if (isMaterialChest()) return Block.box(1, 0, 1, 15, 14, 15);
        return CatalogBookshelfRuntime.handles(entry) ? bookshelfShape(state) : super.getShape(state, level, pos, context);
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getBlockSupportShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        if (CatalogBottleCrateRuntime.handles(entry) || isMaterialChest()) return net.minecraft.world.phys.shapes.Shapes.empty();
        if (!CatalogBookshelfRuntime.handles(entry)) return super.getBlockSupportShape(state, level, pos);
        // Source declares the four non-shelf faces solid, independently of its inset collision bounds.
        var topBottom = net.minecraft.world.phys.shapes.Shapes.or(Block.box(0, 0, 0, 16, 1, 16), Block.box(0, 15, 0, 16, 16, 16));
        return state.getValue(HorizontalDirectionalBlock.FACING).getAxis() == net.minecraft.core.Direction.Axis.X
            ? net.minecraft.world.phys.shapes.Shapes.or(topBottom, Block.box(0, 0, 0, 16, 16, 1), Block.box(0, 0, 15, 16, 16, 16))
            : net.minecraft.world.phys.shapes.Shapes.or(topBottom, Block.box(0, 0, 0, 1, 16, 16), Block.box(15, 0, 0, 16, 16, 16));
    }

    @Override
    public float getEnchantPowerBonus(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        if (CatalogBookshelfRuntime.handles(entry)) {
            return level.getBlockEntity(pos) instanceof MachineBlockEntity host && !host.hasUnreadableB04StorageSnapshot() && host.bookshelf() != null
                ? host.bookshelf().enchantPowerBonus() : 0.0F;
        }
        return super.getEnchantPowerBonus(state, level, pos);
    }

    @Override
    public int getFlammability(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.core.Direction direction) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host
                && (host.hasUnreadableSurvivalSteamState() || host.hasUnreadableBottleCrateSnapshot() || host.hasUnreadableChestSnapshot() || host.hasUnreadableB04StorageCovers())) return 0;
        var barrelBox = org.gt6modern.core.machine.ItemBarrelBoxVariant.forEntry(entry);
        if (barrelBox.isPresent()) return barrelBox.get().fire(); // Base07 consumes the declared0/100.
        // L133 declares fire NBT, but Chest extends Base05 and never reads it: wood defaults to 150.
        return org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry)
                .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::woodChest).isPresent() ? 150
            : MaterialStorageVariant.forEntry(entry).isPresent()
                || org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry).isPresent() ? 0
            : CatalogBookshelfRuntime.handles(entry) || CatalogBottleCrateRuntime.handles(entry) ? 150 : super.getFlammability(state, level, pos, direction);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.core.Direction direction) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host
                && (host.hasUnreadableSurvivalSteamState() || host.hasUnreadableBottleCrateSnapshot() || host.hasUnreadableChestSnapshot() || host.hasUnreadableB04StorageCovers())) return 0;
        var barrelBox = org.gt6modern.core.machine.ItemBarrelBoxVariant.forEntry(entry);
        if (barrelBox.isPresent()) return barrelBox.get().fire(); // Base07 consumes the declared0/100.
        // L133 declares fire NBT, but Chest extends Base05 and never reads it: wood defaults to 150.
        return org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry)
                .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::woodChest).isPresent() ? 150
            : MaterialStorageVariant.forEntry(entry).isPresent()
                || org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry).isPresent() ? 0
            : CatalogBookshelfRuntime.handles(entry) || CatalogBottleCrateRuntime.handles(entry) ? 150 : super.getFireSpreadSpeed(state, level, pos, direction);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, net.minecraft.world.level.BlockGetter level, BlockPos pos){
        float progress=super.getDestroyProgress(state,player,level,pos);
        if(entry!=null&&LiquidBurningBox.supports(entry.legacyId())
            &&entry.legacyClass().equals("MultiTileEntityGeneratorLiquid")
            &&state.hasProperty(VISUAL_STATE)&&state.getValue(VISUAL_STATE)==MachineVisualState.ACTIVE)return progress/16f;
        return progress;
    }

    @Override
    public boolean canEntityDestroy(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.entity.Entity entity) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host
                && (host.hasUnreadableSurvivalSteamState() || host.hasUnreadableBottleCrateSnapshot() || host.hasUnreadableChestSnapshot() || host.hasUnreadableB04StorageCovers())) return false;
        return super.canEntityDestroy(state, level, pos, entity);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.survivalSteam() != null) {
            float damage = machine.survivalSteam().contactDamage();
            if (damage > 0) entity.hurt(level.damageSources().hotFloor(), damage);
        }
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof MachineBlockEntity liquidHost&&liquidHost.liquidBurningBox()!=null){
            float damage=liquidHost.liquidBurningBox().contactDamage();
            if(damage>0)entity.hurt(level.damageSources().hotFloor(),damage);
        }
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof MachineBlockEntity bedHost&&bedHost.fluidBedBurningBox()!=null){
            float damage=bedHost.fluidBedBurningBox().contactDamage();
            if(damage>0)entity.hurt(level.damageSources().hotFloor(),damage);
        }
        super.entityInside(state, level, pos, entity);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
        boolean willHarvest, net.minecraft.world.level.material.FluidState fluid) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && (machine.hasUnreadableSurvivalSteamState() || machine.hasUnreadableBottleCrateSnapshot() || machine.hasUnreadableChestSnapshot() || machine.hasUnreadableB04StorageCovers())) return false;
        if (!level.isClientSide && !player.isCreative() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.survivalSteam() != null && machine.survivalSteam().boiler != null
            && machine.survivalSteam().boiler.pressurizedBreak()) machine.survivalSteam().explode(level, pos);
        ItemStack toolStack = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        var tool = isMaterialWrenchStorage() ? MechanicalSafeHarvest.tool(toolStack, state.getDestroySpeed(level, pos)) : null;
        boolean removed = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        if (removed && !level.isClientSide && player != null && !player.isCreative() && isMaterialWrenchStorage()) {
            MechanicalSafeHarvest.pay(toolStack, tool, level.random);
        }
        return removed;
    }

    private boolean isMaterialWrenchStorage() {
        return isMaterialBookshelf() || org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry)
            .filter(org.gt6modern.core.machine.MaterialDrawerMassVariant::standardMassStorage).isPresent();
    }

    private boolean isMaterialBookshelf() {
        return MaterialStorageVariant.forEntry(entry).filter(MaterialStorageVariant::bookshelf).isPresent();
    }

    @Override
    public boolean canHarvestBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && (machine.hasUnreadableSurvivalSteamState() || machine.hasUnreadableBottleCrateSnapshot() || machine.hasUnreadableChestSnapshot() || machine.hasUnreadableB04StorageCovers())) return false;
        if (isMaterialWrenchStorage()) return player != null && MechanicalSafeHarvest.canHarvest(
            entry, player.getMainHandItem(), state.getDestroySpeed(level, pos));
        return super.canHarvestBlock(state, level, pos, player);
    }

    @Override public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            BlockEntity blockEntity, ItemStack tool) {
        if (!isMaterialWrenchStorage()) { super.playerDestroy(level, player, pos, state, blockEntity, tool); return; }
        player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(this));
        player.causeFoodExhaustion(0.005F);
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        var drops = new java.util.ArrayList<net.minecraft.world.entity.item.ItemEntity>();
        if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)
                && !level.restoringBlockSnapshots) {
            for (ItemStack drop : Block.getDrops(state, server, pos, blockEntity, player, tool)) {
                if (drop.isEmpty()) continue;
                var entity = new net.minecraft.world.entity.item.ItemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
                entity.setDefaultPickUpDelay();
                drops.add(entity);
            }
        }
        var event = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
            new net.neoforged.neoforge.event.level.BlockDropsEvent(server, pos, state, blockEntity, drops, player, tool));
        if (event.isCanceled()) return;
        // GT_Tool_Wrench.canCollect applies to the shell loot, not breakBlock's loose contents.
        // A depleted electric tool loses collection after its already-earned final harvest.
        boolean collect = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(player.getMainHandItem())
            .map(current -> !current.electric() || current.storedEnergy() > 0).orElse(false);
        for (var entity : event.getDrops()) {
            if (collect) player.getInventory().add(entity.getItem());
            if (!entity.getItem().isEmpty()) server.addFreshEntity(entity);
        }
        state.spawnAfterBreak(server, pos, tool, false);
        if (event.getDroppedExperience() > 0) popExperience(server, pos, event.getDroppedExperience());
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.Explosion explosion) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && (machine.hasUnreadableSurvivalSteamState() || machine.hasUnreadableBottleCrateSnapshot() || machine.hasUnreadableChestSnapshot() || machine.hasUnreadableB04StorageCovers())) return;
        if (!level.isClientSide && isMaterialChest() && level.getBlockEntity(pos) instanceof MachineBlockEntity host) {
            host.applyChestLockerExplosion(level.random);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.enderGarbageBin() != null) machine.enderGarbageBin().onExploded();
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.survivalSteam() != null && machine.survivalSteam().boiler != null
            && machine.survivalSteam().boiler.pressurizedBreak()) machine.survivalSteam().explode(level, pos);
        if (!level.isClientSide
            && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
            && machine.massStorageRemoval() != null) {
            machine.massStorageRemoval().takeDropsForRemoval(level.registryAccess(), true);
        }
        super.onBlockExploded(state, level, pos, explosion);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide
            && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            // Forced replacement must not export stale contents or covers from a rejected owner.
            if (machine.hasUnreadableSurvivalSteamState()) {
                super.onRemove(state, level, pos, replacement, moving);
                return;
            }
            // The LV paper slot is separate from ordinary processing storage and is droppable.
            var processing = machine.basicProcessing();
            if (processing != null && processing.hasLvAutocrafterPaperSlot()) {
                Block.popResource(level, pos, processing.takeLvAutocrafterPaperForRemoval());
            }
            // B04: consume the one-instance removal owner before any cover cleanup so cached
            // handlers are disabled before dropCovers callbacks run.
            if (machine.massStorageRemoval() != null) {
                for (ItemStack stack : machine.massStorageRemoval().takeDropsForRemoval(
                        level.registryAccess(), false, (item, count) -> {
                            // Saturation (false) is final source handling; ignore the deposit result.
                            org.gt6modern.neoforge.machine.EnderGarbageItemPool
                                .get((net.minecraft.server.level.ServerLevel) level).deposit(item, count);
                        })) {
                    Block.popResource(level, pos, stack);
                }
            }
            if (machine.bookshelf() != null) {
                for (ItemStack stack : machine.bookshelf().takeContentsForRemoval()) Block.popResource(level, pos, stack);
            }
            if (machine.bottleCrate() != null) {
                machine.bottleCrate().removeForRemoval(level.registryAccess());
                machine.dropBottleCrateLegacyCovers(level, pos);
            }
            if (machine.enderGarbageBin() != null) machine.enderGarbageBin().removeWithoutRecovery();
            SideAttachmentInteractions.dropCovers(level, pos, machine.attachments());
            if (machine.isMaterialChest()) machine.dropChestLegacyCovers(level, pos);
            if (machine.chest() != null && !machine.hasUnreadableChestSnapshot()) {
                for (ItemStack stack : machine.chest().takeContentsForRemoval()) {
                    Block.popResource(level, pos, stack);
                }
            }
            if (machine.drawer() != null) {
                for (ItemStack stack : machine.drawer().takeContentsForRemoval()) {
                    Block.popResource(level, pos, stack);
                }
            }
            if (machine.locker() != null) {
                for (ItemStack stack : machine.locker().takeContentsForRemoval()) {
                    Block.popResource(level, pos, stack);
                }
            }
            if (machine.fluidBedBurningBox() != null) {
                var snapshot=machine.fluidBedBurningBox().box.snapshot();
                Block.popResource(level,pos,FluidBedBurningBoxRuntime.stack(snapshot.fuel()));
                Block.popResource(level,pos,FluidBedBurningBoxRuntime.stack(snapshot.ash()));
                Block.popResource(level,pos,FluidBedBurningBoxRuntime.stack(snapshot.pending()));
            }
            if (machine.survivalSteam() != null && machine.survivalSteam().box != null) {
                var items = machine.survivalSteam().items(null, net.minecraft.core.Direction.NORTH);
                Block.popResource(level, pos, items.getStackInSlot(0));
                Block.popResource(level, pos, items.getStackInSlot(1));
                Block.popResource(level, pos, machine.survivalSteam().pendingAsh());
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    static net.minecraft.network.chat.Component boilerStatus(SteamBoiler boiler) {
        var snapshot = boiler.snapshot();
        return boiler.legacyId() == 1202
            ? net.minecraft.network.chat.Component.translatable(
                "message.gt6modern.boiler_bronze.status", snapshot.water(), snapshot.steam())
            : net.minecraft.network.chat.Component.translatable(
                "message.gt6modern.boiler_family.status", snapshot.water(), snapshot.steam(), boiler.capacity());
    }

    private boolean isSurvivalSteam() { return entry != null && (SolidBurningBox.supports(entry.legacyId()) || SteamBoiler.supports(entry.legacyId())); }

    private boolean isChest() {
        return CatalogChestRuntime.handles(entry);
    }

    private boolean isDrawer() {
        return CatalogDrawerRuntime.handles(entry);
    }

    private boolean isLocker() {
        return CatalogLockerRuntime.handles(entry);
    }

    private boolean isPortal() {
        return entry != null && entry.family() == org.gt6modern.core.machine.MachineFamily.PORTAL;
    }

    private boolean isSensor() {
        return entry != null && entry.family() == org.gt6modern.core.machine.MachineFamily.SENSOR;
    }

    /**
     * Shared client interaction path for the two electric solar panels.  Keeping the packet
     * dispatch decision here makes the side boundary explicit: the client requests a toggle,
     * while the server only returns the matching interaction result and waits for the validated
     * payload handler.
     */
    static InteractionResult useSolarPanelWithoutItem(
        boolean clientSide,
        BlockPos pos,
        Consumer<ToggleSolarPanelPayload> sendToServer
    ) {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(sendToServer, "sendToServer");
        if (clientSide) sendToServer.accept(new ToggleSolarPanelPayload(pos));
        return InteractionResult.sidedSuccess(clientSide);
    }

    @Override
    protected void neighborChanged(
        BlockState state, Level level, BlockPos pos, Block changedBlock, BlockPos changedPos,
        boolean moving
    ) {
        super.neighborChanged(state, level, pos, changedBlock, changedPos, moving);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            if (changedPos.equals(pos.below())) {
                machine.adjacentMassStorageInventoryChanged(net.minecraft.core.Direction.DOWN);
            }
            if (machine.enderGarbageBin() != null) machine.enderGarbageBin().neighborChanged();
            machine.invalidateSolarSkyCache();
            machine.refreshMachineControl();
            UniversalControlCoverHooks.event(machine, org.gt6modern.core.attachment.SelectorAttachmentLogic.Event.BLOCK_UPDATE);
            // G08/E09 review: a casing change invalidates a formed multiblock
            // immediately (legacy re-checks structure integrity on neighbor
            // changes, not only on the 600-tick timer).
            machine.invalidateMultiblockFormation(level);
        }
    }

    private boolean isMaterialChest() {
        return org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry)
            .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::chest).isPresent();
    }

    @Override protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
            net.minecraft.util.RandomSource random) {
        if ((isMaterialChest() || CatalogChestRuntime.isLootChest(entry))
                && level.getBlockEntity(pos) instanceof MachineBlockEntity host) {
            host.recheckMaterialChestOpeners();
        }
        super.tick(state, level, pos, random);
    }

    private boolean isElectricSolarPanel() {
        return entry != null && (entry.legacyId() == 10050 || entry.legacyId() == 10051);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level,
        BlockState state,
        BlockEntityType<T> type
    ) {
        if (entry == null) return null;
        if (level.isClientSide) {
            if (!(isMaterialChest() || CatalogChestRuntime.isLootChest(entry))
                    || type != Gt6BlockEntities.familyType(entry.family())) return null;
            return (tickLevel, tickPos, tickState, tickEntity) -> MachineBlockEntity.clientTick(
                tickLevel, tickPos, tickState, (MachineBlockEntity) tickEntity);
        }
        BlockEntityType<?> familyType = Gt6BlockEntities.familyType(entry.family());
        if (familyType == null || familyType != type) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<?>) (
            net.minecraft.world.level.Level tickLevel,
            BlockPos tickPos,
            BlockState tickState,
            BlockEntity tickEntity
        ) -> MachineBlockEntity.serverTick(
            tickLevel, tickPos, tickState, (MachineBlockEntity) tickEntity
        );
    }
}
