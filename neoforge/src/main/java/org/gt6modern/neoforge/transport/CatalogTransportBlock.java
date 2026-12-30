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
import net.minecraft.world.entity.Entity;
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
        super(definition.kind() == org.gt6modern.core.transport.TransportKind.FLUID_PIPE && definition.diameterPixels() < 16
            ? properties.dynamicShape() : properties);
        this.definition = Objects.requireNonNull(definition, "definition");
        this.codec = MapCodec.unit(this);
        registerDefaultState(TransportConnectionGeometry.withoutConnections(stateDefinition.any()));
    }

    public TransportCatalogEntry definition() { return definition; }
    private static boolean unreadableRetriever(net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity owner && (owner.hasUnreadableAxleState() || owner.hasUnreadableRetrieverSnapshot() || owner.hasUnreadablePressureValveState());
    }
    @Override
    protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
            net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        if (builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)
                instanceof CatalogTransportBlockEntity owner && (owner.hasUnreadableAxleState() || owner.hasUnreadableRetrieverSnapshot() || owner.hasUnreadablePressureValveState())) return java.util.List.of();
        var drops = super.getDrops(state, builder);
        if (builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)
                instanceof CatalogTransportBlockEntity owner && owner.foam() != null) {
            for (ItemStack stack : drops) if (stack.is(asItem())) owner.foam().writeItem(stack);
        }
        return drops;
    }
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, boolean willHarvest,
            net.minecraft.world.level.material.FluidState fluid) {
        return foamAllows(level, pos, player) && !unreadableRetriever(level, pos) && super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }
    @Override
    public boolean canHarvestBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.entity.player.Player player) {
        return foamAllows(level, pos, player) && !unreadableRetriever(level, pos) && super.canHarvestBlock(state, level, pos, player);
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
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return codec; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CatalogTransportBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return definition.kind() == org.gt6modern.core.transport.TransportKind.ROTATIONAL_AXLE
            ? TransportConnectionGeometry.withConnection(defaultBlockState(), context.getClickedFace().getOpposite(), true)
            : super.getStateForPlacement(context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
            net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity pipe && pipe.foam() != null)
            pipe.foam().place(stack, placer instanceof Player player ? player : null);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity owner
                && owner.axleRuntime() != null) owner.axleRuntime().placed(placer instanceof Player player ? player : null, stack);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        TransportConnectionGeometry.addProperties(builder);
    }

    @Override
    protected VoxelShape getShape(
        BlockState state, BlockGetter level, BlockPos pos, CollisionContext context
    ) {
        CatalogFluidPipeFoam foam = foam(level, pos);
        if (foam != null && foam.state().foamed()) return Shapes.block();
        return TransportAttachmentGeometry.shape(
            level,
            pos,
            TransportConnectionGeometry.shape(state, definition.diameterPixels())
        );
    }

    @Override protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        CatalogFluidPipeFoam foam = foam(level, pos);
        return foam != null && foam.state().dried() ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        CatalogFluidPipeFoam foam = foam(level, pos);
        if (foam != null && foam.state().dried()) return Shapes.block();
        return TransportAttachmentGeometry.collisionShape(
            level,
            pos,
            TransportConnectionGeometry.shape(state, definition.diameterPixels())
        );
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hit
    ) {
        if (!foamAllows(level, pos, player)) return ItemInteractionResult.FAIL;
        if (level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity axleOwner
                && axleOwner.axleRuntime() != null && axleOwner.hasUnreadableAxleState())
            return ItemInteractionResult.FAIL;
        var cover = SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
        if (cover != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return cover;
        if (level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity owner && owner.axleRuntime() != null)
            return owner.axleRuntime().useWrench(stack, player, hit);
        return cover;
    }

@Override
    protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit
    ) {
        if (!foamAllows(level, pos, player)) return InteractionResult.FAIL;
        if (level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity axleOwner
                && axleOwner.axleRuntime() != null && axleOwner.hasUnreadableAxleState())
            return InteractionResult.FAIL;
        InteractionResult attachmentResult =
            SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
        if (attachmentResult != InteractionResult.PASS) return attachmentResult;
        if (definition.kind() != org.gt6modern.core.transport.TransportKind.ITEM_PIPE) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity transport)) {
            return InteractionResult.PASS;
        }
        if (transport.itemPipeRuntime() == null) return InteractionResult.PASS;
        Direction side = hit.getDirection();
        BlockPos neighborPos = pos.relative(side);
        if (level.hasChunk(neighborPos.getX() >> 4, neighborPos.getZ() >> 4)
            && level.getBlockEntity(neighborPos) instanceof TypedTransportNodeHost host
            && org.gt6modern.core.transport.StarterTransportTypes.ITEM_PIPE_FAMILY.equals(host.transportType().familyId())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            transport.cycleItemPipeSideConfiguration(side);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (!level.isClientSide
            && level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity transport) {
            CatalogEnergyWireRuntime runtime = transport.energyRuntime();
            if (runtime != null) {
                runtime.entityInside(entity);
            }
            CatalogFluidPipeRuntime fluid = transport.fluidPipeRuntime();
            if (fluid != null) {
                fluid.entityInside(transport, entity);
            }
        }
    }

    private static CatalogFluidPipeFoam foam(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity pipe ? pipe.foam() : null;
    }
    private static boolean foamAllows(BlockGetter level, BlockPos pos, Player player) {
        CatalogFluidPipeFoam foam = foam(level, pos);
        return foam == null || foam.allows(player);
    }
    @Override protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return foamAllows(level, pos, player) ? super.getDestroyProgress(state, player, level, pos) : 0F;
    }
    @Override public ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        CatalogFluidPipeFoam foam = foam(level, pos);
        if (foam != null) foam.writeItem(stack);
        return stack;
    }
    @Override public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        CatalogFluidPipeFoam foam = foam(level, pos);
        return foam != null && foam.state().dried() ? 15 : super.getLightBlock(state, level, pos);
    }
    @Override protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        CatalogFluidPipeFoam foam = foam(level, pos);
        return foam != null && foam.state().dried() ? Shapes.block() : super.getBlockSupportShape(state, level, pos);
    }
    @Override public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        CatalogFluidPipeFoam foam = foam(level, pos);
        return foam != null && foam.state().foamed() ? 0 : super.getFlammability(state, level, pos, face);
    }
    @Override public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        CatalogFluidPipeFoam foam = foam(level, pos);
        return foam != null && foam.state().foamed() ? 0 : super.getFireSpreadSpeed(state, level, pos, face);
    }
    @Override public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion) {
        float bare = super.getExplosionResistance(state, level, pos, explosion);
        CatalogFluidPipeFoam foam = foam(level, pos);
        if (foam == null || !foam.state().foamed()) return bare;
        Block coating = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", foam.state().dried() ? "cfoam" : "cfoam_fresh"));
        return Math.max(bare, coating.getExplosionResistance());
    }

    @Override protected boolean isSignalSource(BlockState state) { return true; }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        CatalogTransportBlockEntity catalog = loadedCatalog(level, pos);
        if (catalog == null) {
            return 0;
        }
        int wire = catalog.redstoneRuntime() == null ? 0
                : catalog.redstoneRuntime().outputSignal(level, direction.getOpposite());
        int cover = SideAttachmentInteractions.weakSignal(level, pos, direction);
        return Math.max(wire, cover);
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        CatalogTransportBlockEntity catalog = loadedCatalog(level, pos);
        if (catalog == null) {
            return 0;
        }
        int wire = catalog.redstoneRuntime() == null ? 0
                : catalog.redstoneRuntime().outputSignal(level, direction.getOpposite());
        int cover = SideAttachmentInteractions.strongSignal(level, pos, direction);
        return Math.max(wire, cover);
    }

    private static CatalogTransportBlockEntity loadedCatalog(BlockGetter view, BlockPos pos) {
        net.minecraft.world.level.block.entity.BlockEntity be;
        if (view instanceof Level actual && !actual.isClientSide) {
            net.minecraft.world.level.chunk.LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(actual, pos);
            if (chunk == null) {
                return null;
            }
            be = chunk.getBlockEntities().get(pos);
        } else {
            be = view.getBlockEntity(pos);
        }
        return be instanceof CatalogTransportBlockEntity catalog && !catalog.isRemoved() ? catalog : null;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return definition != null
            && definition.kind() == org.gt6modern.core.transport.TransportKind.REDSTONE_WIRE;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        CatalogTransportBlockEntity catalog = loadedCatalog(level, pos);
        if (catalog != null && catalog.redstoneRuntime() != null) {
            return catalog.redstoneRuntime().comparatorSignal();
        }
        return 0;
    }

    @Override
    public boolean hasDynamicLightEmission(BlockState state) {
        return definition != null && definition.legacyId() == 27500;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        if (definition != null && definition.legacyId() == 27500) {
            CatalogTransportBlockEntity catalog = loadedCatalog(level, pos);
            if (catalog != null && catalog.redstoneRuntime() != null) {
                return catalog.redstoneRuntime().visualSignal();
            }
            return 0;
        }
        return state.getLightEmission();
    }

    @Override
    protected void onRemove(
        BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston
    ) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
            && level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity transport) {
            CatalogItemPipeRuntime runtime = transport.itemPipeRuntime();
            if (runtime != null) {
                for (ItemStack stack : runtime.drainContents()) {
                    net.minecraft.world.Containers.dropItemStack(
                        level, pos.getX(), pos.getY(), pos.getZ(), stack);
                }
            }
            CatalogFluidPipeRuntime fluidRuntime = transport.fluidPipeRuntime();
            if (fluidRuntime != null
                && level instanceof net.minecraft.server.level.ServerLevel server) {
                fluidRuntime.flushOnRemoval(server, transport);
            }
            SideAttachmentInteractions.dropCovers(level, pos, transport.attachments());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected void onPlace(
        BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston
    ) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide) level.getBlockEntity(pos);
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
        BlockState state, Level level, BlockPos pos, Block neighborBlock,
        BlockPos neighborPos, boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            var chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
            if (chunk != null) {
                var owner = chunk.getBlockEntities().get(pos);
                if (owner != null) org.gt6modern.neoforge.attachment.DrainCoverHosts.blockUpdated(server, owner);
            }
        }
        refreshConnections(level, pos, state);
        notifyBlockUpdate(level, pos);
    }

    private static void notifyBlockUpdate(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        net.minecraft.world.level.chunk.LevelChunk selfChunk =
            CatalogItemPipeRuntime.loadedChunk(level, pos);
        if (selfChunk == null
            || !(selfChunk.getBlockEntities().get(pos) instanceof CatalogTransportBlockEntity catalog)
            || catalog.redstoneRuntime() == null) {
            return;
        }
        catalog.dispatchSelectorEvent(
            org.gt6modern.core.attachment.SelectorAttachmentLogic.Event.BLOCK_UPDATE, level
        );
    }

static void refreshConnections(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;
        net.minecraft.world.level.chunk.LevelChunk selfChunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
        BlockEntity self = selfChunk == null ? null : selfChunk.getBlockEntities().get(pos);
        if (self instanceof CatalogTransportBlockEntity catalog && catalog.axleRuntime() != null) {
            catalog.axleRuntime().projectConnections();
            return;
        }
        BlockState updated = state;
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            Direction opposite = side.getOpposite();
            boolean connected = false;
            net.minecraft.world.level.chunk.LevelChunk neighborChunk = CatalogItemPipeRuntime.loadedChunk(level, neighborPos);
            if (self != null && !self.isRemoved() && neighborChunk != null) {
                BlockEntity neighbor = neighborChunk.getBlockEntities().get(neighborPos);
                if (neighbor != null && neighbor.isRemoved()) {
                    connected = false;
                } else if (self instanceof CatalogTransportBlockEntity catalog && catalog.redstoneRuntime() != null) {
                    connected = CatalogRedstoneRuntime.connectsTo(level, pos, side);
                } else if (neighbor instanceof TransportNodeHost other
                    && self instanceof TransportNodeHost own) {
                    connected = allowsConnection(self, side)
                        && allowsConnection(neighbor, opposite)
                        && own.canConnectTransport(side, other)
                        && other.canConnectTransport(opposite, own);
                } else if (!(neighbor instanceof TransportNodeHost)
                    && self instanceof CatalogTransportBlockEntity catalog
                    && catalog.energyRuntime() != null) {
                    connected = allowsConnection(self, side)
                        && allowsConnection(neighbor, opposite)
                        && CatalogEnergyWireRuntime.connectsTo(level, pos, side);
                } else if (!(neighbor instanceof TransportNodeHost)
                        && self instanceof CatalogTransportBlockEntity catalog
                        && catalog.laserRuntime() != null) {
                    connected = allowsConnection(self, side)
                            && allowsConnection(neighbor, opposite)
                            && CatalogLaserWireRuntime.connectsTo(level, pos, side);
                } else if (!(neighbor instanceof TransportNodeHost)
                    && self instanceof CatalogTransportBlockEntity catalog
                    && catalog.definition().kind() == org.gt6modern.core.transport.TransportKind.ITEM_PIPE) {
                    boolean endpoint = allowsItemEndpoint(self, side)
                        && allowsItemEndpoint(neighbor, opposite);
                    connected = endpoint
                        && CatalogItemPipeRuntime.loadedItemEndpoint(level, neighborPos, opposite) != null;
                } else if (!(neighbor instanceof TransportNodeHost)
                    && self instanceof CatalogTransportBlockEntity catalog
                    && catalog.definition().kind() == org.gt6modern.core.transport.TransportKind.FLUID_PIPE) {
                    BlockState neighborState = neighborChunk.getBlockState(neighborPos);
                    boolean cauldron = neighborState.is(net.minecraft.world.level.block.Blocks.CAULDRON) || neighborState.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON);
                    boolean endpoint = allowsConnection(self, side) && allowsConnection(neighbor, opposite);
                    connected = endpoint && fluidCauldronEndpoint(neighborState, catalog.definition().capacity(), !cauldron && CatalogFluidPipeRuntime.loadedFluidEndpoint(level, neighborPos, opposite) != null);
                }
            }
            updated = TransportConnectionGeometry.withConnection(updated, side, connected);
        }
        if (!updated.equals(state)) level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
    }

    /**
     * Pure endpoint predicate for the fluid-pipe/cauldron special case.
     *
     * <p>Vanilla cauldrons (empty or water, any level) may connect only when
     * each channel capacity is 334 mB or more, with or without a fluid-handler
     * capability. Non-cauldron blocks are only endpoints via capability.</p>
     */
    static boolean fluidCauldronEndpoint(BlockState neighborState, long channelCapacity, boolean hasCapability) {
        boolean cauldron = neighborState.is(net.minecraft.world.level.block.Blocks.CAULDRON)
            || neighborState.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON);
        return cauldron ? channelCapacity >= 334L : hasCapability;
    }

    private static boolean allowsItemEndpoint(BlockEntity entity, Direction side) {
        if (entity instanceof SideAttachmentHost host) {
            var policy = host.attachments().accessPolicy(
                AttachmentDirections.attachmentSide(side));
            return policy.allowsItemInsert() || policy.allowsItemExtract();
        }
        return true;
    }

    private static boolean allowsConnection(BlockEntity entity, Direction side) {
        return !(entity instanceof BronzeFluidPipeBlockEntity bronze && !bronze.pressureValveFaceOpen(side))
            && !(entity instanceof CatalogTransportBlockEntity catalog && !catalog.pressureValveFaceOpen(side))
            && (!(entity instanceof SideAttachmentHost host)
                || host.attachments().accessPolicy(AttachmentDirections.attachmentSide(side)).allowsConnection());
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
