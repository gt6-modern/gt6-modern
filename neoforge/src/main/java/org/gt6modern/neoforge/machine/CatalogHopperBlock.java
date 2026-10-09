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
        super(properties);
        this.entry = null;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.DOWN)
                .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }

    public CatalogHopperBlock(Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = Objects.requireNonNull(entry, "entry");
        String legacyClass = entry.legacyClass();
        if (!"MultiTileEntityHopper".equals(legacyClass) && !"MultiTileEntityQueueHopper".equals(legacyClass)) {
            throw new IllegalArgumentException("Unsupported catalog selector: " + legacyClass);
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

    private static final net.minecraft.world.phys.shapes.VoxelShape SUPPORT_SHAPE =
            Block.box(0, 10, 0, 16, 16, 16);

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return SUPPORT_SHAPE;
    }
}
