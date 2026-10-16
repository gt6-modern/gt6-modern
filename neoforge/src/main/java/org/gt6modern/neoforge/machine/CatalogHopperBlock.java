// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.List;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Six-facing world shell for ordinary/Queue Hopper blocks. Delegates all
 * behaviour to the shared {@code MachineBlockEntity}; carries no own inventory
 * or lifecycle state.
 */
public final class CatalogHopperBlock extends BaseEntityBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public static final MapCodec<CatalogHopperBlock> CODEC = simpleCodec(CatalogHopperBlock::new);

    private final MachineCatalogEntry entry;

    public CatalogHopperBlock(Properties properties) {
        super(properties.requiresCorrectToolForDrops());
        this.entry = null;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.DOWN)
                .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }

    public CatalogHopperBlock(Properties properties, MachineCatalogEntry entry) {
        super(properties.requiresCorrectToolForDrops());
        this.entry = Objects.requireNonNull(entry, "entry");
        if (org.gt6modern.core.machine.MaterialHopperVariant.forEntry(entry).isEmpty()) {
            throw new IllegalArgumentException("Not a material Hopper: " + entry.id());
        }
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.DOWN)
            .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }

    public MachineCatalogEntry entry() {
        return this.entry;
    }

    public NamespacedId machineId() {
        return this.entry == null ? null : this.entry.id();
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MachineBlock.VISUAL_STATE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (this.entry == null) {
            return null;
        }
        return new MachineBlockEntity(pos, state, this.entry.id());
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || this.entry == null) {
            return null;
        }
        if (type != Gt6BlockEntities.familyType(this.entry.family())) {
            return null;
        }
        return (BlockEntityTicker<T>) (tickLevel, tickPos, tickState, tickEntity) ->
                MachineBlockEntity.serverTick(tickLevel, tickPos, tickState,
                        (MachineBlockEntity) tickEntity);
    }

@Override
protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof MachineBlockEntity machineBlockEntity && machineBlockEntity.hopper() != null) {
        InteractionResult result = org.gt6modern.neoforge.attachment.SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
        if (result != InteractionResult.PASS) {
            return result;
        }
    }
    return HopperInteractions.useWithoutItem(state, level, pos, player, hit);
}

@Override
protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof MachineBlockEntity machineBlockEntity && machineBlockEntity.hopper() != null) {
        // Base06Covers handles a paid crowbar before cover configuration or Hopper tools.
        if (org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.supportsAction(stack, "crowbar")) {
            var side = org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(hit.getDirection());
            var installed = machineBlockEntity.attachments().attachment(side);
            if (installed.isPresent() && org.gt6modern.core.attachment.ConveyorCoverProfile.find(installed.get().id()).isEmpty()
                    && org.gt6modern.core.attachment.PumpCoverProfile.find(installed.get().id()).isEmpty()
                    && org.gt6modern.core.attachment.RobotArmCoverProfile.find(installed.get().id()).isEmpty()
                    && !org.gt6modern.core.attachment.CraftingCoverState.isCrafting(installed.get().id())) {
                if (player.getItemInHand(hand) != stack) return ItemInteractionResult.FAIL;
                if (level.isClientSide) return ItemInteractionResult.SUCCESS;
                if (!machineBlockEntity.canUseStorage(player) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) return ItemInteractionResult.FAIL;
                var paid = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.prepareUse(stack, "crowbar", 10000, level.random);
                if (paid.isEmpty() || machineBlockEntity.attachments().remove(side).isEmpty()) return ItemInteractionResult.FAIL;
                org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(stack, paid.get());
                ItemStack returned = org.gt6modern.neoforge.attachment.SideAttachmentInteractions.returnedCover(installed.get());
                if (!player.addItem(returned)) Block.popResource(level, pos.relative(hit.getDirection()), returned);
                player.getInventory().setChanged();
                return ItemInteractionResult.SUCCESS;
            }
        }
        ItemInteractionResult result = org.gt6modern.neoforge.attachment.SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
        if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return result;
        }
    }
    return HopperInteractions.useItemOn(stack, state, level, pos, player, hand, hit);
}

@Override
protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean movedByPiston) {
    if (!state.is(replacement.getBlock()) && !level.isClientSide()) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof MachineBlockEntity machineBlockEntity && machineBlockEntity.hopper() != null) {
            org.gt6modern.neoforge.attachment.SideAttachmentInteractions.dropCovers(level, pos, machineBlockEntity.attachments());
            for (ItemStack stack : machineBlockEntity.hopper().takeContentsForRemoval()) {
                Block.popResource(level, pos, stack);
            }
        }
    }
    super.onRemove(state, level, pos, replacement, movedByPiston);
}

@Override
protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block changedBlock, BlockPos changedPos, boolean moving) {
    super.neighborChanged(state, level, pos, changedBlock, changedPos, moving);
    if (!level.isClientSide()) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof MachineBlockEntity machineBlockEntity && machineBlockEntity.hopper() != null) {
            machineBlockEntity.hopper().blockUpdated();
        }
    }
}

@Override
public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
    if (!level.isClientSide() && entity.getClass() == net.minecraft.world.entity.animal.SnowGolem.class) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof MachineBlockEntity machineBlockEntity && machineBlockEntity.hopper() != null) {
            machineBlockEntity.hopper().addSnowball();
        }
    }
    super.stepOn(level, pos, state, entity);
}

@Override
public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
    return 3;
}

@Override
public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction direction) {
    return org.gt6modern.neoforge.attachment.SideAttachmentInteractions.weakSignal(level, pos, direction);
}

@Override
protected int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction direction) {
    return org.gt6modern.neoforge.attachment.SideAttachmentInteractions.strongSignal(level, pos, direction);
}

@Override
protected boolean isSignalSource(BlockState state) {
    return entry != null;
}

    @Override
protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
    if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineBlockEntity opaque
            && opaque.hasUnreadableB04StorageCovers()) return List.of();
    return postProcessHopperDrops(
            super.getDrops(state, builder),
            builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY),
            builder.getLevel().registryAccess());
}

List<ItemStack> postProcessHopperDrops(
        List<ItemStack> drops,
        BlockEntity be,
        net.minecraft.core.HolderLookup.Provider registries) {
    if (be instanceof MachineBlockEntity mbe && mbe.hopper() != null) {
        for (ItemStack stack : drops) {
            if (stack.is(this.asItem())) {
                mbe.writeHopperSettingsToItem(stack, registries);
            }
        }
    }
    return drops;
}

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = new ItemStack(this);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachineBlockEntity mbe && mbe.hopper() != null && mbe.getLevel() != null) {
            mbe.writeHopperSettingsToItem(stack, mbe.getLevel().registryAccess());
        }
        return stack;
    }

    @Override public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque
                && opaque.hasUnreadableB04StorageCovers()) return false;
        if (entry == null || player == null) return false;
        var tool = MechanicalSafeHarvest.tool(player.getMainHandItem(), state.getDestroySpeed(level, pos));
        // Loader L145/L146 explicitly register quality zero, independent of casing material.
        return tool != null && tool.quality() >= 0;
    }
    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
            boolean willHarvest, net.minecraft.world.level.material.FluidState fluid) {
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
    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity opaque
                && opaque.hasUnreadableB04StorageCovers()) return;
        if (level instanceof net.minecraft.server.level.ServerLevel server
                && level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.hopper() != null) {
            machine.hopper().applyExplosionLoss(level.random, EnderGarbageItemPool.get(server));
        }
        super.onBlockExploded(state, level, pos, explosion);
    }

    @Override public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return 0; }
    @Override public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return 0; }

    private static final net.minecraft.world.phys.shapes.VoxelShape SUPPORT_SHAPE =
            Block.box(0, 10, 0, 16, 16, 16);

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return SUPPORT_SHAPE;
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
}
