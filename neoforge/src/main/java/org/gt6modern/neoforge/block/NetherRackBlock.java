// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.neoforge.worldgen.NetherRackContacts;

/**
 * T127G-W-I3b (D102): low, non-colliding Nether surface-rack indicator block that
 * carries one reviewed rack payload (modern port of legacy MTE 32757 rack).
 */
public final class NetherRackBlock extends Block {
    public static final MapCodec<NetherRackBlock> CODEC = simpleCodec(NetherRackBlock::new);
    public static final EnumProperty<NetherRackVariant> VARIANT =
        EnumProperty.create("variant", NetherRackVariant.class);

    private static final VoxelShape OUTLINE = Block.box(4.0, 0.0, 4.0, 12.0, 4.0, 12.0);
    private static final Direction[] LIQUID_NEIGHBOR_DIRECTIONS = {
        Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    public NetherRackBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VARIANT, NetherRackVariant.EMPTY));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    public BlockState stateForVariant(NetherRackVariant variant) {
        return defaultBlockState().setValue(VARIANT, Objects.requireNonNull(variant, "variant"));
    }

    public static NetherRackVariant variant(BlockState state) {
        Objects.requireNonNull(state, "state");
        if (!state.hasProperty(VARIANT)) {
            throw new IllegalArgumentException("Block state has no nether-rack variant");
        }
        return state.getValue(VARIANT);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos supportPos = pos.below();
        return canSurviveOn(
            level.getBlockState(supportPos),
            hasLiquidNeighbor(level, pos)
        );
    }

    /** Production-used support rule shared with the worldgen placement seam. */
    public static boolean canSurviveOn(BlockState support, boolean liquidNeighbor) {
        return NetherRackContacts.classify(support).isPresent() && !liquidNeighbor;
    }

    @Override
    protected BlockState updateShape(
        BlockState state, Direction direction, BlockState neighborState,
        LevelAccessor level, BlockPos pos, BlockPos neighborPos
    ) {
        if (!state.canSurvive(level, pos)) {
            if (level instanceof Level concreteLevel && !concreteLevel.isClientSide) {
                ItemStack payload = automaticRemovalPayload(state, false);
                if (!payload.isEmpty()) {
                    Block.popResource(concreteLevel, pos, payload);
                }
            }
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
        int fortuneLevel = tool == null
            ? 0 : NetherRackDrops.fortuneLevel(tool, builder.getLevel().registryAccess());
        ItemStack payload = NetherRackDrops.breakStack(
            variant(state), fortuneLevel, builder.getLevel().getRandom());
        return payload.isEmpty() ? List.of() : List.of(payload);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return NetherRackDrops.single(variant(state));
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit
    ) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!level.removeBlock(pos, false)) {
            return InteractionResult.FAIL;
        }
        ItemStack payload = pickupPayload(state);
        if (!payload.isEmpty() && !player.addItem(payload)) {
            Block.popResource(level, pos, payload);
        }
        return InteractionResult.CONSUME;
    }

    /** Exact one-item right-click payload, also used by automatic removal. */
    static ItemStack pickupPayload(BlockState state) {
        return NetherRackDrops.single(variant(state));
    }

    /** Client updates never spawn items; the server emits one payload once. */
    static ItemStack automaticRemovalPayload(BlockState state, boolean clientSide) {
        return clientSide ? ItemStack.EMPTY : pickupPayload(state);
    }

    private static boolean hasLiquidNeighbor(BlockGetter level, BlockPos pos) {
        for (Direction direction : LIQUID_NEIGHBOR_DIRECTIONS) {
            if (!level.getFluidState(pos.relative(direction)).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
