// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Six-facing material Drawer shell; the existing four 36-slot inventories remain in the shared host. */
public final class CatalogDrawerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final MapCodec<CatalogDrawerBlock> CODEC = simpleCodec(CatalogDrawerBlock::new);
    private final MachineCatalogEntry entry;

    public CatalogDrawerBlock(Properties properties) {
        super(properties.requiresCorrectToolForDrops());
        entry = null;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP)
            .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }
    public CatalogDrawerBlock(Properties properties, MachineCatalogEntry entry) {
        super(properties.requiresCorrectToolForDrops());
        this.entry = Objects.requireNonNull(entry);
        if (org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry)
                .filter(org.gt6modern.core.machine.MaterialDrawerMassVariant::drawer).isEmpty()) {
            throw new IllegalArgumentException("Not a material Compartment Drawer");
        }
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP)
            .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }
    public MachineCatalogEntry entry() { return entry; }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MachineBlock.VISUAL_STATE);
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new MachineBlockEntity(pos, state, entry.id());
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || entry == null || type != Gt6BlockEntities.familyType(entry.family())) return null;
        return (tickLevel, tickPos, tickState, tickEntity) -> MachineBlockEntity.serverTick(
            tickLevel, tickPos, tickState, (MachineBlockEntity) tickEntity);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction front = player == null ? Direction.UP : player.getXRot() >= 65 ? Direction.UP
            : player.getXRot() <= -65 ? Direction.DOWN : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, front);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        MachineBlockEntity machine = host(level, pos);
        if (machine == null) return InteractionResult.PASS;
        if (!level.isClientSide && !machine.canUseStorage(player)) return InteractionResult.FAIL;
        InteractionResult cover = SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
        if (cover != InteractionResult.PASS) return cover;
        return DrawerLockerInteractions.useWithoutItem(state, level, pos, player, hit);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        MachineBlockEntity machine = host(level, pos);
        if (machine == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (player.getItemInHand(hand) != stack) return ItemInteractionResult.FAIL;
        if (!level.isClientSide && (!machine.canUseStorage(player)
                || !player.mayUseItemAt(pos, hit.getDirection(), stack))) return ItemInteractionResult.FAIL;
        // Base06Covers.onToolClick handles crowbar before cover-specific tools and
        // allows removal even where a new cover is forbidden (historical front covers).
        if (ToolItemStateAdapter.supportsAction(stack, "crowbar")) {
            var side = AttachmentDirections.attachmentSide(hit.getDirection());
            var installed = machine.attachments().attachment(side);
            if (installed.isPresent() && org.gt6modern.core.attachment.ConveyorCoverProfile.find(installed.get().id()).isEmpty()
                    && org.gt6modern.core.attachment.PumpCoverProfile.find(installed.get().id()).isEmpty()
                    && org.gt6modern.core.attachment.RobotArmCoverProfile.find(installed.get().id()).isEmpty()
                    && !org.gt6modern.core.attachment.CraftingCoverState.isCrafting(installed.get().id())) {
                if (level.isClientSide) return ItemInteractionResult.SUCCESS;
                var paid = ToolItemStateAdapter.prepareUse(stack, "crowbar", 10000, level.random);
                if (paid.isEmpty() || machine.attachments().remove(side).isEmpty()) return ItemInteractionResult.FAIL;
                ToolItemStateAdapter.write(stack, paid.get());
                ItemStack returned = SideAttachmentInteractions.returnedCover(installed.get());
                if (!player.addItem(returned)) Block.popResource(level, pos.relative(hit.getDirection()), returned);
                player.getInventory().setChanged();
                return ItemInteractionResult.SUCCESS;
            }
        }
        var cover = SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
        if (cover != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return cover;
        if (ToolItemStateAdapter.supportsAction(stack, "wrench")) {
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            Direction front = SensorPanelInteractions.wrenchTarget(hit.getDirection(),
                hit.getLocation().x - pos.getX(), hit.getLocation().y - pos.getY(), hit.getLocation().z - pos.getZ());
            if (front == null) return ItemInteractionResult.FAIL;
            var paid = ToolItemStateAdapter.prepareUse(stack, "wrench", 10000, level.random);
            if (paid.isEmpty()) return ItemInteractionResult.FAIL;
            if (front != state.getValue(FACING) && !level.setBlock(pos, state.setValue(FACING, front), Block.UPDATE_ALL)) {
                return ItemInteractionResult.FAIL;
            }
            // The source invalidates a paid cover on the new front, returning it exactly once.
            var newFront = AttachmentDirections.attachmentSide(front);
            machine.attachments().remove(newFront).ifPresent(removedCover -> Block.popResource(
                level, pos.relative(front), SideAttachmentInteractions.returnedCover(removedCover)));
            machine.invalidateCapabilities();
            ToolItemStateAdapter.write(stack, paid.get());
            player.getInventory().setChanged();
            return ItemInteractionResult.SUCCESS;
        }
        return DrawerLockerInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque
                && opaque.hasUnreadableB04StorageCovers()) return false;
        return entry != null && player != null && MechanicalSafeHarvest.canHarvest(
            entry, player.getMainHandItem(), state.getDestroySpeed(level, pos));
    }
    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
            boolean willHarvest, FluidState fluid) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque
                && opaque.hasUnreadableB04StorageCovers()) return false;
        ItemStack toolStack = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        var tool = MechanicalSafeHarvest.tool(toolStack, state.getDestroySpeed(level, pos));
        boolean removed = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        if (removed && !level.isClientSide && player != null && !player.isCreative()) {
            MechanicalSafeHarvest.pay(toolStack, tool, level.random);
        }
        return removed;
    }
    @Override public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            BlockEntity blockEntity, ItemStack tool) {
        player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(this));
        player.causeFoodExhaustion(0.005F);
        if (!(level instanceof ServerLevel server)) return;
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
        boolean collect = ToolItemStateAdapter.read(player.getMainHandItem())
            .map(current -> !current.electric() || current.storedEnergy() > 0).orElse(false);
        for (var entity : event.getDrops()) {
            if (collect) player.getInventory().add(entity.getItem());
            if (!entity.getItem().isEmpty()) server.addFreshEntity(entity);
        }
        state.spawnAfterBreak(server, pos, tool, false);
        if (event.getDroppedExperience() > 0) popExperience(server, pos, event.getDroppedExperience());
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide) {
            MachineBlockEntity machine = host(level, pos);
            if (machine != null) {
                for (ItemStack stack : machine.drawer().takeContentsForRemoval()) Block.popResource(level, pos, stack);
                SideAttachmentInteractions.dropCovers(level, pos, machine.attachments());
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return SideAttachmentInteractions.weakSignal(level, pos, direction);
    }
    @Override protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return SideAttachmentInteractions.strongSignal(level, pos, direction);
    }
    @Override protected boolean isSignalSource(BlockState state) { return entry != null; }

    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque
                && opaque.hasUnreadableB04StorageCovers()) return;
        MachineBlockEntity machine = host(level, pos);
        if (level instanceof ServerLevel server && machine != null) {
            machine.drawer().applyExplosionLoss(level.random, EnderGarbageItemPool.get(server));
        }
        super.onBlockExploded(state, level, pos, explosion);
    }
    /** Preserve the published Lead Drawer comparator without extending it to new identities. */
    @Override protected boolean hasAnalogOutputSignal(BlockState state) {
        return entry != null && entry.id().toString().equals("gt6modern:machine/storage_item/4000185");
    }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        MachineBlockEntity machine = host(level, pos);
        return hasAnalogOutputSignal(state) && machine != null && !machine.hasUnreadableB04StorageSnapshot()
            ? net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromContainer(machine.drawer()) : 0;
    }
    @Override public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return 0; }
    @Override public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return 0; }

    private static MachineBlockEntity host(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.drawer() != null ? machine : null;
    }

    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion, java.util.function.BiConsumer<ItemStack, BlockPos> drops) {
        // Loot precedes onBlockExploded; neither shell payout nor removal may consume opaque covers.
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque
                && opaque.hasUnreadableB04StorageCovers()) return;
        super.onExplosionHit(state, level, pos, explosion, drops);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos,
            net.minecraft.world.entity.Entity entity) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque
                && opaque.hasUnreadableB04StorageCovers()) return false;
        return super.canEntityDestroy(state, level, pos, entity);
    }

    @Override
    protected java.util.List<ItemStack> getDrops(BlockState state,
            net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        if (builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)
                instanceof MachineBlockEntity opaque && opaque.hasUnreadableB04StorageCovers()) return java.util.List.of();
        return super.getDrops(state, builder);
    }
}
