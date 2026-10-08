// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import com.mojang.serialization.MapCodec;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Generic connection-aware world shell used by all 1,096 catalog transports. */
public final class CatalogTransportBlock extends BaseEntityBlock {
    private final TransportCatalogEntry definition;
    private final MapCodec<CatalogTransportBlock> codec;

    public CatalogTransportBlock(TransportCatalogEntry definition, BlockBehaviour.Properties properties) {
        super(properties);
        this.definition = Objects.requireNonNull(definition, "definition");
        this.codec = MapCodec.unit(this);
        registerDefaultState(TransportConnectionGeometry.withoutConnections(stateDefinition.any()));
    }

    public TransportCatalogEntry definition() { return definition; }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return codec; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CatalogTransportBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        TransportConnectionGeometry.addProperties(builder);
    }

    @Override
    protected VoxelShape getShape(
        BlockState state, BlockGetter level, BlockPos pos, CollisionContext context
    ) {
        return TransportAttachmentGeometry.shape(
            level,
            pos,
            TransportConnectionGeometry.shape(state, definition.diameterPixels())
        );
    }

    @Override protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hit
    ) {
        return SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit
    ) {
        return SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
    }

    @Override protected boolean isSignalSource(BlockState state) { return true; }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity transport) {
            return Math.max(
                transport.transportHandler(direction).redstoneSignal(),
                level instanceof Level actual
                    ? SideAttachmentInteractions.weakSignal(actual, pos, direction) : 0
            );
        }
        return 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level instanceof Level actual
            ? SideAttachmentInteractions.strongSignal(actual, pos, direction) : 0;
    }

    @Override
    protected void onPlace(
        BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston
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
        BlockState state, Level level, BlockPos pos, Block neighborBlock,
        BlockPos neighborPos, boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        refreshConnections(level, pos, state);
    }

    static void refreshConnections(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;
        BlockEntity self = level.getBlockEntity(pos);
        BlockState updated = state;
        for (Direction side : Direction.values()) {
            BlockEntity neighbor = level.getBlockEntity(pos.relative(side));
            boolean open = allowsConnection(self, side)
                && allowsConnection(neighbor, side.getOpposite());
            boolean connected = open && self instanceof TransportNodeHost own
                && neighbor instanceof TransportNodeHost other
                && own.canConnectTransport(side, other)
                && other.canConnectTransport(side.getOpposite(), own);
            updated = TransportConnectionGeometry.withConnection(updated, side, connected);
        }
        if (!updated.equals(state)) level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
    }

    private static boolean allowsConnection(BlockEntity entity, Direction side) {
        return !(entity instanceof SideAttachmentHost host)
            || host.attachments().accessPolicy(AttachmentDirections.attachmentSide(side))
                .allowsConnection();
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type
    ) {
        return level.isClientSide ? null : createTickerHelper(
            type, Gt6BlockEntities.CATALOG_TRANSPORT.get(), CatalogTransportBlockEntity::serverTick
        );
    }
}
