// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.gt6modern.core.transport.StarterTransportTypes;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;

/** Connection-aware world shell for the medium Bronze fluid pipe. */
public final class BronzeFluidPipeBlock extends BaseEntityBlock {
    public static final MapCodec<BronzeFluidPipeBlock> CODEC =
        simpleCodec(BronzeFluidPipeBlock::new);

    public BronzeFluidPipeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(TransportConnectionGeometry.withoutConnections(
            stateDefinition.any()
        ));
    }

    private static boolean unreadablePressureValve(net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BronzeFluidPipeBlockEntity owner && owner.hasUnreadablePressureValveState();
    }
    @Override
    protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
            net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        if (builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)
                instanceof BronzeFluidPipeBlockEntity owner && owner.hasUnreadablePressureValveState()) return java.util.List.of();
        return super.getDrops(state, builder);
    }
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, boolean willHarvest,
            net.minecraft.world.level.material.FluidState fluid) {
        return !unreadablePressureValve(level, pos) && super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }
    @Override
    public boolean canHarvestBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.entity.player.Player player) {
        return !unreadablePressureValve(level, pos) && super.canHarvestBlock(state, level, pos, player);
    }
    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion,
            java.util.function.BiConsumer<net.minecraft.world.item.ItemStack, BlockPos> drops) {
        if (unreadablePressureValve(level, pos)
                && explosion.getBlockInteraction() != net.minecraft.world.level.Explosion.BlockInteraction.TRIGGER_BLOCK) return;
        super.onExplosionHit(state, level, pos, explosion, drops);
    }
    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion) {
        if (!unreadablePressureValve(level, pos)) super.onBlockExploded(state, level, pos, explosion);
    }
    @Override
    public boolean canEntityDestroy(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.entity.Entity entity) {
        return !unreadablePressureValve(level, pos) && super.canEntityDestroy(state, level, pos, entity);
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
        return new BronzeFluidPipeBlockEntity(pos, state);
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
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return TransportAttachmentGeometry.collisionShape(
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
        return SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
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
    public void stepOn(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            var chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
            if (chunk != null) {
                var owner = chunk.getBlockEntities().get(pos);
                if (owner != null) org.gt6modern.neoforge.attachment.DrainCoverRuntime.walkOver(server, owner, entity);
            }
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
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            var chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
            if (chunk != null) {
                var owner = chunk.getBlockEntities().get(pos);
                if (owner != null) org.gt6modern.neoforge.attachment.DrainCoverHosts.blockUpdated(server, owner);
            }
        }
        refreshConnections(level, pos, state, true);
    }

    static void refreshConnections(Level level, BlockPos pos, BlockState state) {
        refreshConnections(level, pos, state, false);
    }
    static void refreshValveConnections(Level level, BlockPos pos, BlockState state) {
        refreshConnections(level, pos, state, true);
    }
    private static void refreshConnections(Level level, BlockPos pos, BlockState state, boolean loadedOnly) {
        if (level.isClientSide) {
            return;
        }
        BlockState updated = state;
        BlockEntity self = level.getBlockEntity(pos);
        boolean valveLocal = loadedOnly || self instanceof BronzeFluidPipeBlockEntity bronze && (org.gt6modern.neoforge.attachment.DrainCoverHosts.hasDrain(bronze) || bronze.hasUnreadablePressureValveState()
            || java.util.Arrays.stream(Direction.values()).anyMatch(d -> bronze.pressureValveDisconnected(d)
                || org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(bronze, d)));
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            net.minecraft.world.level.chunk.LevelChunk loaded = valveLocal && level instanceof net.minecraft.server.level.ServerLevel server
                ? server.getChunkSource().getChunkNow(neighborPos.getX() >> 4, neighborPos.getZ() >> 4) : null;
            if (valveLocal && loaded == null) {
                updated = TransportConnectionGeometry.withConnection(updated, side, false);
                continue;
            }
            BlockEntity neighbor = valveLocal ? loaded.getBlockEntities().get(neighborPos) : level.getBlockEntity(neighborPos);
            boolean faceOpen = !(org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(self, side)
                    && org.gt6modern.neoforge.attachment.PumpCoverHosts.isFluidPipe(neighbor))
                && !(org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(neighbor, side.getOpposite())
                    && org.gt6modern.neoforge.attachment.PumpCoverHosts.isFluidPipe(self))
                && allowsConnection(self, side)
                && allowsConnection(neighbor, side.getOpposite());
            boolean connected = faceOpen
                && neighbor instanceof TypedTransportNodeHost typed
                && StarterTransportTypes.FLUID_PIPE_FAMILY.equals(
                    typed.transportType().familyId()
                );
            if (faceOpen
                && !connected
                && neighbor instanceof BronzeSteamEngineBlockEntity engine) {
                Direction neighborSide = side.getOpposite();
                Direction engineFront = engine.getBlockState().getValue(
                    HorizontalDirectionalBlock.FACING
                );
                connected = neighborSide != engineFront;
            }
            if (faceOpen && !connected) {
                connected = level.getCapability(
                    Capabilities.FluidHandler.BLOCK,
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
        return !(blockEntity instanceof BronzeFluidPipeBlockEntity bronze && !bronze.pressureValveFaceOpen(side))
            && !(blockEntity instanceof CatalogTransportBlockEntity catalog && !catalog.pressureValveFaceOpen(side))
            && (!(blockEntity instanceof SideAttachmentHost host)
            || host.attachments().accessPolicy(
                AttachmentDirections.attachmentSide(side)
            ).allowsConnection());
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        net.minecraft.world.level.Level level,
        BlockState state,
        BlockEntityType<T> type
    ) {
        return level.isClientSide
            ? null
            : createTickerHelper(
                type,
                Gt6BlockEntities.BRONZE_FLUID_PIPE.get(),
                BronzeFluidPipeBlockEntity::serverTick
            );
    }
}
