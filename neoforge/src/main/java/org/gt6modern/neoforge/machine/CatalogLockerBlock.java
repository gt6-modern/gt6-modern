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
import net.minecraft.world.entity.LivingEntity;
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

/** Six-facing ordinary Locker shell; its existing four equipment slots remain in the shared host. */
public final class CatalogLockerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final MapCodec<CatalogLockerBlock> CODEC = simpleCodec(CatalogLockerBlock::new);
    private final MachineCatalogEntry entry;

    public CatalogLockerBlock(Properties properties) {
        super(properties.requiresCorrectToolForDrops());
        entry = null;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP)
            .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }
    public CatalogLockerBlock(Properties properties, MachineCatalogEntry entry) {
        super(properties.requiresCorrectToolForDrops());
        this.entry = Objects.requireNonNull(entry);
        if (org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry)
                .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::locker).isEmpty()) {
            throw new IllegalArgumentException("Not an ordinary material Locker");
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
        if (machine.hasUnreadableB04StorageCovers()) return InteractionResult.FAIL;
        if (!level.isClientSide && !machine.canUseStorage(player)) return InteractionResult.FAIL;
        InteractionResult cover = SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
        if (cover != InteractionResult.PASS) return cover;
        return DrawerLockerInteractions.useWithoutItem(state, level, pos, player, hit);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        MachineBlockEntity machine = host(level, pos);
        if (machine == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (machine.hasUnreadableB04StorageCovers()) return ItemInteractionResult.FAIL;
        if (player.getItemInHand(hand) != stack) return ItemInteractionResult.FAIL;
        if (!level.isClientSide && (!machine.canUseStorage(player)
                || !player.mayUseItemAt(pos, hit.getDirection(), stack))) return ItemInteractionResult.FAIL;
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
            // Every source face permits a cover, including the new front: never eject it.
            ToolItemStateAdapter.write(stack, paid.get());
            player.getInventory().setChanged();
            return ItemInteractionResult.SUCCESS;
        }
        // Let Minecraft's single default block activation perform the swap, once.
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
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
        MachineBlockEntity machine = host(level, pos);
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
        if (blockEntity instanceof MachineBlockEntity machine && machine.hasUnreadableB04StorageCovers()) return;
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
            if (machine != null && !machine.hasUnreadableB04StorageCovers()) {
                for (ItemStack stack : machine.locker().takeContentsForRemoval()) Block.popResource(level, pos, stack);
                SideAttachmentInteractions.dropCovers(level, pos, machine.attachments());
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        MachineBlockEntity machine = host(level, pos);
        if (machine != null && machine.hasUnreadableB04StorageCovers()) return 0;
        return SideAttachmentInteractions.weakSignal(level, pos, direction);
    }
    @Override protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        MachineBlockEntity machine = host(level, pos);
        if (machine != null && machine.hasUnreadableB04StorageCovers()) return 0;
        return SideAttachmentInteractions.strongSignal(level, pos, direction);
    }
    @Override protected boolean isSignalSource(BlockState state) { return entry != null; }

    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque
                && opaque.hasUnreadableB04StorageCovers()) return;
        MachineBlockEntity machine = host(level, pos);
        if (!level.isClientSide && machine != null) machine.applyChestLockerExplosion(level.random);
        super.onBlockExploded(state, level, pos, explosion);
    }
    /** Published Lead7300183 keeps the historical direct fullness comparator only. */
    @Override protected boolean hasAnalogOutputSignal(BlockState state) {
        return entry != null && entry.id().toString().equals("gt6modern:machine/storage_item/7300183");
    }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        MachineBlockEntity machine = host(level, pos);
        return hasAnalogOutputSignal(state) && machine != null && !machine.hasUnreadableB04StorageCovers()
            ? net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromContainer(machine.locker()) : 0;
    }
    @Override public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return 0; }
    @Override public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return 0; }

    private static MachineBlockEntity host(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.isMaterialLocker() ? machine : null;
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
