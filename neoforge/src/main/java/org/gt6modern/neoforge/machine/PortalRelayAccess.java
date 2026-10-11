// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.ICapabilityInvalidationListener;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentAccessPolicy;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.machine.portal.PortalEndpoint;
import org.gt6modern.core.machine.portal.PortalPairing;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.PolicyGatedFluidHandler;
import org.gt6modern.neoforge.attachment.PolicyGatedItemHandler;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/**
 * B04: portal-only dynamic three-media facade.
 *
 * <p>Invariant: a capability query that a live pair cannot satisfy is reported honestly as
 * {@code null}, but that mere absence is NOT itself a recovery event. Only the capability
 * ENTRANCES (items/fluids/energy) record a missing media/side in a fixed 18-bit mask, and only
 * a real pair (re)bind or an official invalidation callback may trigger a re-resolution of the
 * bits still marked missing. A locally recovered bit then invalidates this owner once, so fresh
 * null queries re-arm their own bits. Operations of an already returned view never record
 * themselves, so two naturally adjacent portal pairs cannot ping-pong notifications forever.</p>
 */
final class PortalRelayAccess {

    private final MachineBlockEntity owner;
    private final IItemHandler[] itemViews = new IItemHandler[6];
    private final IFluidHandler[] fluidViews = new IFluidHandler[6];
    private final EnergyView[] energyViews = new EnergyView[6];
    /** Strongly retained official listener for the current pair, or null. */
    private PairWatch watch;
    /** Last observed current directed target identity, independent of listener registration. */
    private EndpointIdentity observedTarget;
    /**
     * Missing-bit mask: six sides x three media (item=0, fluid=1, energy=2). A set bit records
     * that the entrance for that side/media returned null since the last real recovery event.
     */
    private int missingMask;

    PortalRelayAccess(MachineBlockEntity owner) {
        this.owner = owner;
    }

    // ------------------------------------------------------------------
    // Capability entrances: the only place a null is recorded
    // ------------------------------------------------------------------

    IItemHandler items(Direction side) {
        if (side == null) return null;
        IItemHandler live = resolvedHandler(side, Capabilities.ItemHandler.BLOCK);
        if (live == null) {
            missingMask |= bit(side, 0);
            return null;
        }
        int index = side.ordinal();
        IItemHandler view = itemViews[index];
        if (view == null) {
            view = new PolicyGatedItemHandler(
                new ItemView(side), owner.attachments(), AttachmentDirections.attachmentSide(side));
            itemViews[index] = view;
        }
        return view;
    }

    IFluidHandler fluids(Direction side) {
        if (side == null) return null;
        if (resolvedHandler(side, Capabilities.FluidHandler.BLOCK) == null) {
            missingMask |= bit(side, 1);
            return null;
        }
        int index = side.ordinal();
        IFluidHandler view = fluidViews[index];
        if (view == null) {
            view = new PolicyGatedFluidHandler(
                new FluidView(side), owner.attachments(), AttachmentDirections.attachmentSide(side));
            fluidViews[index] = view;
        }
        return view;
    }

    Gt6EnergyHandler energy(Direction side) {
        if (side == null) return null;
        if (!energyConnectionAllowed(side)) return null;
        Gt6EnergyHandler live = resolvedHandler(side, Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY);
        EnergyTypeId localType = live == null ? null : live.energyType();
        if (localType == null) {
            missingMask |= bit(side, 2);
            return null;
        }
        int index = side.ordinal();
        EnergyView view = energyViews[index];
        if (view == null) {
            view = new EnergyView(side, localType);
            energyViews[index] = view;
        } else {
            view.lastKnownType = localType;
        }
        return view;
    }

    private static int bit(Direction side, int media) {
        return 1 << (side.ordinal() * 3 + media);
    }

    private boolean energyConnectionAllowed(Direction side) {
        SideAttachmentComponent attachments = owner.attachments();
        AttachmentSide attachmentSide = AttachmentDirections.attachmentSide(side);
        AttachmentAccessPolicy policy = attachments.accessPolicy(attachmentSide);
        return policy.allowsConnection();
    }

    // ------------------------------------------------------------------
    // Per-operation resolution: source identity + live pair + actual handler
    // ------------------------------------------------------------------

    /** Full source physical identity gate; never touches the target. */
    private boolean resolveSource() {
        PortalRuntime portal = owner.portal();
        if (portal == null) return false;
        if (owner.isRemoved()) return false;
        Level level = owner.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) return false;
        BlockPos pos = owner.getBlockPos();
        LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(
            pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return false;
        if (chunk.getBlockEntities().get(pos) != owner) return false;

        PortalEndpoint endpoint = portal.registeredEndpoint();
        if (endpoint == null) return false;
        if (!endpoint.channel().equals(portal.channel())) return false;
        if (!endpoint.dimension().equals(serverLevel.dimension().location().toString())) return false;
        if (endpoint.x() != pos.getX() || endpoint.y() != pos.getY() || endpoint.z() != pos.getZ()) {
            return false;
        }
        return true;
    }

    /**
     * Resolves the current directed relay target: the paired portal's neighbour. Returns the
     * remote neighbour position plus the target level when the source identity, the source
     * endpoint, the physical target portal and the target endpoint all match.
     */
    private Target resolveTarget(Direction side) {
        if (!resolveSource()) return null;
        PortalRuntime portal = owner.portal();

        PortalEndpoint source = portal.registeredEndpoint();
        if (source == null) return null;
        long targetNodeId = portal.targetNodeId();
        if (targetNodeId < 0) return null;

        PortalRuntime.RelayTarget relay = portal.relay(owner.getLevel(), side);
        if (relay == null) return null;
        if (!(relay.level() instanceof ServerLevel targetLevel)) return null;

        // relay.pos() is already the remote neighbour (target portal pos relative(side opposite)).
        // Recover the target portal position as relay.pos().relative(side).
        BlockPos pairedPortalPos = relay.pos().relative(side);
        LevelChunk targetChunk = targetLevel.getChunkSource().getChunkNow(
            pairedPortalPos.getX() >> 4, pairedPortalPos.getZ() >> 4);
        if (targetChunk == null) return null;

        BlockEntity targetBe = targetChunk.getBlockEntities().get(pairedPortalPos);
        if (!(targetBe instanceof MachineBlockEntity targetPortal)) return null;
        if (targetPortal.isRemoved()) return null;
        PortalRuntime targetRuntime = targetPortal.portal();
        if (targetRuntime == null) return null;

        PortalEndpoint targetEndpoint = targetRuntime.registeredEndpoint();
        if (targetEndpoint == null) return null;
        if (targetEndpoint.nodeId() != targetNodeId) return null;
        if (!targetEndpoint.channel().equals(targetRuntime.channel())) return null;
        if (!targetEndpoint.channel().equals(source.channel())) return null;
        if (!targetEndpoint.dimension().equals(targetLevel.dimension().location().toString())) {
            return null;
        }
        if (targetEndpoint.x() != pairedPortalPos.getX()
                || targetEndpoint.y() != pairedPortalPos.getY()
                || targetEndpoint.z() != pairedPortalPos.getZ()) {
            return null;
        }

        return new Target(targetLevel, relay.pos(), relay.side());
    }

    /** Resolves the actual remote handler at the neighbour position, or null on any absence. */
    private <T> T resolvedHandler(Direction side, BlockCapability<T, Direction> capability) {
        Target target = resolveTarget(side);
        if (target == null) return null;
        LevelChunk chunk = target.level().getChunkSource().getChunkNow(
            target.pos().getX() >> 4, target.pos().getZ() >> 4);
        if (chunk == null) return null;
        BlockState state = chunk.getBlockState(target.pos());
        BlockEntity be = chunk.getBlockEntities().get(target.pos());
        if (be != null && be.isRemoved()) return null;
        if (state.hasBlockEntity() && be == null) return null;
        return target.level().getCapability(capability, target.pos(), state, be, target.side());
    }

    private record Target(ServerLevel level, BlockPos pos, Direction side) {
    }

    // ------------------------------------------------------------------
    // Dynamic item view (stable per side; source raw view only)
    // ------------------------------------------------------------------

    private final class ItemView implements IItemHandler {
        private final Direction side;

        ItemView(Direction side) {
            this.side = side;
        }

        private IItemHandler resolve() {
            return resolvedHandler(side, Capabilities.ItemHandler.BLOCK);
        }

        @Override
        public int getSlots() {
            IItemHandler handler = resolve();
            return handler == null ? 0 : handler.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            IItemHandler handler = resolve();
            if (handler == null || slot < 0 || slot >= handler.getSlots()) return ItemStack.EMPTY;
            return handler.getStackInSlot(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            IItemHandler handler = resolve();
            if (handler == null || slot < 0 || slot >= handler.getSlots()) return 0;
            return handler.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            IItemHandler handler = resolve();
            if (handler == null || slot < 0 || slot >= handler.getSlots()) return false;
            if (!owner.attachments().accessPolicy(attachmentSide()).allowsItemInsert()) return false;
            return handler.isItemValid(slot, stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            IItemHandler handler = resolve();
            if (handler == null || slot < 0 || slot >= handler.getSlots()) return stack;
            if (!owner.attachments().accessPolicy(attachmentSide()).allowsItemInsert()) return stack;
            return handler.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            IItemHandler handler = resolve();
            if (handler == null || slot < 0 || slot >= handler.getSlots()) return ItemStack.EMPTY;
            if (!owner.attachments().accessPolicy(attachmentSide()).allowsItemExtract()) {
                return ItemStack.EMPTY;
            }
            return handler.extractItem(slot, amount, simulate);
        }

        private AttachmentSide attachmentSide() {
            return AttachmentDirections.attachmentSide(side);
        }
    }

    // ------------------------------------------------------------------
    // Dynamic fluid view (stable per side; source raw view only)
    // ------------------------------------------------------------------

    private final class FluidView implements IFluidHandler {
        private final Direction side;

        FluidView(Direction side) {
            this.side = side;
        }

        private IFluidHandler resolve() {
            return resolvedHandler(side, Capabilities.FluidHandler.BLOCK);
        }

        @Override
        public int getTanks() {
            IFluidHandler handler = resolve();
            return handler == null ? 0 : handler.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            IFluidHandler handler = resolve();
            if (handler == null || tank < 0 || tank >= handler.getTanks()) return FluidStack.EMPTY;
            return handler.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            IFluidHandler handler = resolve();
            if (handler == null || tank < 0 || tank >= handler.getTanks()) return 0;
            return handler.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            IFluidHandler handler = resolve();
            if (handler == null || tank < 0 || tank >= handler.getTanks()) return false;
            if (!owner.attachments().accessPolicy(attachmentSide()).allowsFluidFill()) return false;
            return handler.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            IFluidHandler handler = resolve();
            if (handler == null) return 0;
            if (!owner.attachments().accessPolicy(attachmentSide()).allowsFluidFill()) return 0;
            return handler.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            IFluidHandler handler = resolve();
            if (handler == null) return FluidStack.EMPTY;
            if (!owner.attachments().accessPolicy(attachmentSide()).allowsFluidDrain()) {
                return FluidStack.EMPTY;
            }
            return handler.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) return FluidStack.EMPTY;
            IFluidHandler handler = resolve();
            if (handler == null) return FluidStack.EMPTY;
            if (!owner.attachments().accessPolicy(attachmentSide()).allowsFluidDrain()) {
                return FluidStack.EMPTY;
            }
            return handler.drain(maxDrain, action);
        }

        private AttachmentSide attachmentSide() {
            return AttachmentDirections.attachmentSide(side);
        }
    }

    // ------------------------------------------------------------------
    // Dynamic energy view (stable, lazy, per side)
    // ------------------------------------------------------------------

    private final class EnergyView implements Gt6EnergyHandler {
        private final Direction side;
        private EnergyTypeId lastKnownType;

        EnergyView(Direction side, EnergyTypeId firstResolved) {
            this.side = side;
            this.lastKnownType = firstResolved;
        }

        private Gt6EnergyHandler resolve() {
            return resolvedHandler(side, Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY);
        }

        @Override
        public EnergyTypeId energyType() {
            Gt6EnergyHandler handler = resolve();
            if (handler != null) {
                EnergyTypeId type = handler.energyType();
                if (type != null) {
                    lastKnownType = type;
                    return type;
                }
            }
            // Unavailable: last known metadata only; never admits or receives.
            return lastKnownType;
        }

        @Override
        public boolean acceptsEnergyType(EnergyTypeId offered) {
            if (!energyConnectionAllowed(side)) return false;
            Gt6EnergyHandler handler = resolve();
            if (handler == null) return false;
            return handler.acceptsEnergyType(offered);
        }

        @Override
        public EnergyReception receive(EnergyPacket packet, boolean simulate) {
            if (!energyConnectionAllowed(side)) return new EnergyReception(0, 0, false);
            Gt6EnergyHandler handler = resolve();
            if (handler == null) return new EnergyReception(0, 0, false);
            return handler.receive(packet, simulate);
        }
    }

    // ------------------------------------------------------------------
    // Minimal null-cache recovery
    // ------------------------------------------------------------------

    /**
     * Called after {@code portal.tickServer} on the owner's own tick. Compares the current
     * registered source + directed target identity against the last observed binding; on any
     * binding change (including unpair) it detaches and rebinds a single strongly retained
     * official listener at the remote portal's six adjacent positions, and re-resolves only the
     * bits actually recorded missing. It never invalidates the source solely because the pair
     * changed. When at least one recorded-missing bit is now actually available it clears the
     * whole mask before invalidating the source once, so fresh null queries re-arm their own
     * bits. If nothing recovered, the mask is kept for the next real event.
     */
    void tick() {
        PortalRuntime portal = owner.portal();
        PortalEndpoint source = portal == null ? null : portal.registeredEndpoint();
        EndpointIdentity current = source == null ? null : currentTargetIdentity(source);

        boolean dirty = false;
        if (watch != null && watch.dirty) {
            watch.dirty = false;
            dirty = true;
        }

        boolean bindingChanged = !Objects.equals(observedTarget, current);
        if (bindingChanged) {
            observedTarget = current;
            detachWatchPreservingMask();
            if (current != null) {
                bindWatch(current);
            }
            dirty = true;
        }

        if (!dirty || missingMask == 0) {
            return;
        }
        if (recoverMissingBits()) {
            missingMask = 0;
            invalidateOwner();
        }
    }

    /**
     * Re-resolves every recorded-missing side/media with the same physical-identity, no-force
     * actual handler lookup. Returns {@code true} as soon as any previously null entrance is
     * actually available now.
     */
    private boolean recoverMissingBits() {
        int pending = missingMask;
        for (int sideIndex = 0; sideIndex < 6 && pending != 0; sideIndex++) {
            Direction side = Direction.values()[sideIndex];
            if ((pending & bit(side, 0)) != 0
                    && resolvedHandler(side, Capabilities.ItemHandler.BLOCK) != null) {
                return true;
            }
            if ((pending & bit(side, 1)) != 0
                    && resolvedHandler(side, Capabilities.FluidHandler.BLOCK) != null) {
                return true;
            }
            if ((pending & bit(side, 2)) != 0
                    && energyConnectionAllowed(side)) {
                Gt6EnergyHandler handler =
                    resolvedHandler(side, Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY);
                if (handler != null && handler.energyType() != null) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Resolves the current directed target identity from the registry without chunk access. */
    private EndpointIdentity currentTargetIdentity(PortalEndpoint source) {
        long targetNodeId = owner.portal().targetNodeId();
        if (targetNodeId < 0) return null;
        PortalPairing pairing = PortalChannels.getExisting(source.channel());
        if (pairing == null) return null;
        PortalEndpoint target = pairing.targetOf(source.nodeId());
        if (target == null || target.nodeId() != targetNodeId) return null;
        return new EndpointIdentity(
            target.channel(), target.dimension(),
            target.x(), target.y(), target.z(), target.nodeId());
    }

    private record EndpointIdentity(
        String channel, String dimension, int x, int y, int z, long nodeId
    ) {
    }

    private void bindWatch(EndpointIdentity identity) {
        ServerLevel remote = resolveRemoteLevel(identity.dimension());
        if (remote == null) return;
        PairWatch binding = new PairWatch();
        ICapabilityInvalidationListener listener = () -> {
            if (!binding.active) return false;
            binding.dirty = true;
            return binding.active;
        };
        binding.listener = listener;
        this.watch = binding;

        BlockPos pos = new BlockPos(identity.x(), identity.y(), identity.z());
        for (Direction direction : Direction.values()) {
            remote.registerCapabilityListener(pos.relative(direction), listener);
        }
    }

    private ServerLevel resolveRemoteLevel(String dimension) {
        Level level = owner.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) return null;
        if (serverLevel.getServer() == null) return null;
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        if (id == null) return null;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        Level resolved = serverLevel.getServer().getLevel(key);
        return resolved instanceof ServerLevel target ? target : null;
    }

    private void invalidateOwner() {
        Level level = owner.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (owner.isRemoved()) return;
        BlockPos pos = owner.getBlockPos();
        LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null || chunk.getBlockEntities().get(pos) != owner) return;
        serverLevel.invalidateCapabilities(pos);
    }

    /** Marks the current watch invalid and drops the observed target plus every missing bit. */
    void releaseWatch() {
        detachWatchPreservingMask();
        observedTarget = null;
        missingMask = 0;
    }

    /** Drops the current watch but keeps pending missing bits for rebind. */
    private void detachWatchPreservingMask() {
        PairWatch current = watch;
        watch = null;
        if (current != null) current.active = false;
    }

    /** One strongly retained official listener per current pair; platform keeps weak refs. */
    private static final class PairWatch {
        private boolean active = true;
        private boolean dirty;
        private ICapabilityInvalidationListener listener;
    }
}
