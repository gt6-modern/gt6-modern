// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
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
        BlockState lifecycleState = updateShape(
            state,
            level.getBlockState(pos.below()),
            hasLiquidNeighbor(level, pos),
            new AutomaticRemovalAccess() {
                @Override
                public boolean serverSide() {
                    return level instanceof Level concreteLevel
                        && !concreteLevel.isClientSide;
                }

                @Override
                public void pop(ItemStack payload) {
                    if (level instanceof Level concreteLevel) {
                        Block.popResource(concreteLevel, pos, payload);
                    }
                }
            }
        );
        if (lifecycleState.isAir()) {
            return lifecycleState;
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /**
     * Production-used neighbor-update seam. The real block override supplies
     * the actual support, liquid-neighbor state, side, and pop sink.
     */
    BlockState updateShape(
        BlockState state,
        BlockState support,
        boolean liquidNeighbor,
        AutomaticRemovalAccess access
    ) {
        if (canSurviveOn(support, liquidNeighbor)) {
            return state;
        }
        if (access.serverSide()) {
            ItemStack payload = automaticRemovalPayload(state, false);
            if (!payload.isEmpty()) {
                access.pop(payload);
            }
        }
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
        int fortuneLevel = tool == null
            ? 0 : NetherRackDrops.fortuneLevel(tool, builder.getLevel().registryAccess());
        return getDrops(state, fortuneLevel, builder.getLevel().getRandom());
    }

    /** Production-used block-drop seam after the real loot context resolves Fortune. */
    List<ItemStack> getDrops(
        BlockState state,
        int fortuneLevel,
        RandomSource random
    ) {
        ItemStack payload = NetherRackDrops.breakStack(variant(state), fortuneLevel, random);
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
        return useWithoutItem(state, new PickupAccess() {
            @Override
            public boolean clientSide() {
                return level.isClientSide;
            }

            @Override
            public boolean removeBlock() {
                return level.removeBlock(pos, false);
            }

            @Override
            public boolean give(ItemStack payload) {
                return player.addItem(payload);
            }

            @Override
            public void pop(ItemStack payload) {
                Block.popResource(level, pos, payload);
            }
        });
    }

    /** Production-used right-click seam supplied by the real block override. */
    InteractionResult useWithoutItem(BlockState state, PickupAccess access) {
        if (access.clientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!access.removeBlock()) {
            return InteractionResult.FAIL;
        }
        ItemStack payload = pickupPayload(state);
        if (!payload.isEmpty() && !access.give(payload)) {
            access.pop(payload);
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

    interface AutomaticRemovalAccess {
        boolean serverSide();

        void pop(ItemStack payload);
    }

    interface PickupAccess {
        boolean clientSide();

        boolean removeBlock();

        boolean give(ItemStack payload);

        void pop(ItemStack payload);
    }
}
