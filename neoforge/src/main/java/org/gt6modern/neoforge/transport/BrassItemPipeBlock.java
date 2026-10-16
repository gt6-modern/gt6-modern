// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.gt6modern.core.transport.StarterTransportTypes;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;

/** Connection-aware world shell for the medium Brass item pipe. */
public final class BrassItemPipeBlock extends BaseEntityBlock {
    public static final MapCodec<BrassItemPipeBlock> CODEC =
        simpleCodec(BrassItemPipeBlock::new);

    public BrassItemPipeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(TransportConnectionGeometry.withoutConnections(
            stateDefinition.any()
        ));
    }

    private static boolean unreadableRetriever(net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BrassItemPipeBlockEntity owner && owner.hasUnreadableRetrieverSnapshot();
    }
    @Override
    protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
            net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        if (builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)
                instanceof BrassItemPipeBlockEntity owner && owner.hasUnreadableRetrieverSnapshot()) return java.util.List.of();
        return super.getDrops(state, builder);
    }
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, boolean willHarvest,
            net.minecraft.world.level.material.FluidState fluid) {
        return !unreadableRetriever(level, pos) && super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }
    @Override
    public boolean canHarvestBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.entity.player.Player player) {
        return !unreadableRetriever(level, pos) && super.canHarvestBlock(state, level, pos, player);
    }
    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion,
            java.util.function.BiConsumer<net.minecraft.world.item.ItemStack, BlockPos> drops) {
        if (unreadableRetriever(level, pos)
                && explosion.getBlockInteraction() != net.minecraft.world.level.Explosion.BlockInteraction.TRIGGER_BLOCK) return;
        super.onExplosionHit(state, level, pos, explosion, drops);
    }
    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion) {
        if (!unreadableRetriever(level, pos)) super.onBlockExploded(state, level, pos, explosion);
    }
    @Override
    public boolean canEntityDestroy(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.entity.Entity entity) {
        return !unreadableRetriever(level, pos) && super.canEntityDestroy(state, level, pos, entity);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrassItemPipeBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        TransportConnectionGeometry.addProperties(builder);
    }

    @Override
    protected VoxelShape getShape(
        BlockState state,
        BlockGetter level,
        BlockPos pos,
        CollisionContext context
    ) {
        return TransportAttachmentGeometry.shape(
            level,
            pos,
            TransportConnectionGeometry.shape(state)
        );
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hit
    ) {
        return SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        return useWithoutItem(pos, hit, new SideConfigurationInteractionAccess() {
            @Override
            public InteractionResult useSideAttachment() {
                return SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
            }

            @Override
            public BlockEntity blockEntityAt(BlockPos target) {
                return level.getBlockEntity(target);
            }

            @Override
            public boolean isClientSide() {
                return level.isClientSide;
            }
        });
    }

    static InteractionResult useWithoutItem(
        BlockPos pos,
        BlockHitResult hit,
        SideConfigurationInteractionAccess access
    ) {
        InteractionResult attachmentResult = access.useSideAttachment();
        if (attachmentResult != InteractionResult.PASS) {
            return attachmentResult;
        }
        BlockEntity blockEntity = access.blockEntityAt(pos);
        BrassItemPipeBlockEntity pipe = blockEntity instanceof BrassItemPipeBlockEntity typed
            ? typed
            : null;
        BlockEntity adjacent = access.blockEntityAt(pos.relative(hit.getDirection()));
        if (pipe == null || isItemPipe(adjacent)) {
            return InteractionResult.PASS;
        }
        if (!access.isClientSide()) {
            pipe.cycleSideConfiguration(hit.getDirection());
        }
        return InteractionResult.SUCCESS;
    }

    interface SideConfigurationInteractionAccess {
        InteractionResult useSideAttachment();

        BlockEntity blockEntityAt(BlockPos pos);

        boolean isClientSide();
    }

    private static boolean isItemPipe(BlockEntity blockEntity) {
        return blockEntity instanceof TypedTransportNodeHost typed
            && StarterTransportTypes.ITEM_PIPE_FAMILY.equals(
                typed.transportType().familyId()
            );
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(
        BlockState state,
        BlockGetter level,
        BlockPos pos,
        Direction direction
    ) {
        return level instanceof Level actualLevel
            ? SideAttachmentInteractions.weakSignal(actualLevel, pos, direction)
            : 0;
    }

    @Override
    protected int getDirectSignal(
        BlockState state,
        BlockGetter level,
        BlockPos pos,
        Direction direction
    ) {
        return level instanceof Level actualLevel
            ? SideAttachmentInteractions.strongSignal(actualLevel, pos, direction)
            : 0;
    }

    @Override
    protected void onPlace(
        BlockState state,
        Level level,
        BlockPos pos,
        BlockState oldState,
        boolean movedByPiston
    ) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        refreshConnections(level, pos, state);
        if (!level.isClientSide) {
            // refreshConnections mutates this block's state through setBlock(UPDATE_CLIENTS), which
            // makes the placement's own neighbor notification (Level.markAndNotifyBlock) skip its
            // neighbor pass because the live state no longer equals the placed state. Re-notify
            // neighbors explicitly so they refresh their own connections back to this pipe.
            level.updateNeighborsAt(pos, state.getBlock());
        }
    }

    @Override
    protected void neighborChanged(
        BlockState state,
        Level level,
        BlockPos pos,
        net.minecraft.world.level.block.Block neighborBlock,
        BlockPos neighborPos,
        boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        refreshConnections(level, pos, state);
    }

    static void refreshConnections(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) {
            return;
        }
        BlockState updated = state;
        BlockEntity self = level.getBlockEntity(pos);
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            BlockEntity neighbor = level.getBlockEntity(neighborPos);
            boolean faceOpen = allowsConnection(self, side)
                && allowsConnection(neighbor, side.getOpposite());
            boolean connected;
            if (self instanceof TransportNodeHost own
                && neighbor instanceof TransportNodeHost other) {
                connected = faceOpen
                    && own.canConnectTransport(side, other)
                    && other.canConnectTransport(side.getOpposite(), own);
            } else {
                connected = faceOpen
                    && !(neighbor instanceof TransportNodeHost)
                    && level.getCapability(
                        Capabilities.ItemHandler.BLOCK,
                        neighborPos,
                        side.getOpposite()
                    ) != null;
            }
            updated = TransportConnectionGeometry.withConnection(updated, side, connected);
        }
        if (!updated.equals(state)) {
            level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
        }
    }

    private static boolean allowsConnection(BlockEntity blockEntity, Direction side) {
        return !(blockEntity instanceof SideAttachmentHost host)
            || host.attachments().accessPolicy(
                AttachmentDirections.attachmentSide(side)
            ).allowsConnection();
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level,
        BlockState state,
        BlockEntityType<T> type
    ) {
        return level.isClientSide
            ? null
            : createTickerHelper(
                type,
                Gt6BlockEntities.BRASS_ITEM_PIPE.get(),
                BrassItemPipeBlockEntity::serverTick
            );
    }
}
