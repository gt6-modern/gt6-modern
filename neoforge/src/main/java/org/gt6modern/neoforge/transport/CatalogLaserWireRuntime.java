// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.transport.energy.LaserWireState;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/**
 * Server-side runtime for catalog laser wires (B04 LU). Native LIGHT only,
 * never EU/battery/converter algorithms.
 *
 * <p>Routing is an explicit-stack depth-first walk in legacy direction order
 * DOWN, UP, NORTH, SOUTH, WEST, EAST. A global visited set of (level, position)
 * keys marks the owner, all wires, and sink endpoints to follow the pinned legacy
 * MultiTileEntityWireLaser.transferLaser behaviour. The entry physical side is
 * skipped, but the source position elsewhere may be visited once.
 *
 * <p>Each segment's accepted packet count is accounted once on unwind through
 * {@link LaserWireState#accountAccepted} using the segment's own post-loss offer.
 * Child acceptance is summed into the parent frame's used count. No overload
 * billing, no loss, no burning, no contact damage.
 *
 * <p>Because the wire-to-wire traversal is iterative, the ThreadLocal context
 * exists only to break cyclic same-thread portal/feedback reentry with a shared
 * visited set; it is created at the outermost call and removed in that call's
 * finally block.
 *
 * <p>Telemetry is never persisted. {@link LaserWireState} begins in a default
 * state and only advances on real (non-simulated) frame creation at the live
 * owner.
 */
public final class CatalogLaserWireRuntime {

    private static final Direction[] ROUTE_ORDER = {
        Direction.DOWN, Direction.UP, Direction.NORTH,
        Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private static final ThreadLocal<RouteContext> ACTIVE_ROUTE = new ThreadLocal<>();

    private final CatalogTransportBlockEntity owner;
    private final LaserWireState state = new LaserWireState();
    private final Gt6EnergyHandler[] handlerCache = new Gt6EnergyHandler[Direction.values().length];

    public CatalogLaserWireRuntime(CatalogTransportBlockEntity owner) {
        this.owner = Objects.requireNonNull(owner, "owner");
        TransportCatalogEntry definition = owner.definition();
        if (!supports(definition.kind())) {
            throw new IllegalArgumentException("Not a laser wire: " + definition.id());
        }
    }

    public LaserWireState state() {
        return state;
    }

    public Gt6EnergyHandler handler(Direction side) {
        if (side == null) {
            return null;
        }
        Gt6EnergyHandler cached = handlerCache[side.ordinal()];
        if (cached == null) {
            cached = new WireHandler(side);
            handlerCache[side.ordinal()] = cached;
        }
        return cached;
    }

    public static boolean supports(TransportKind kind) {
        return kind == TransportKind.LASER_WIRE;
    }

    public boolean allowsConnection(Direction side) {
        if (side == null || owner.isRemoved()) {
            return false;
        }
        return owner.attachments()
            .accessPolicy(AttachmentDirections.attachmentSide(side))
            .allowsConnection();
    }

    /** Block-model endpoint fallback including native LIGHT sink and converter emitter. */
    public static boolean connectsTo(Level level, BlockPos ownerPos, Direction side) {
        if (level == null || ownerPos == null || side == null) {
            return false;
        }
        CatalogLaserWireRuntime runtime = ownerRuntime(level, ownerPos);
        if (runtime == null || !runtime.allowsConnection(side)) {
            return false;
        }
        BlockPos target = ownerPos.relative(side);
        Direction intoTarget = side.getOpposite();
        CatalogLaserWireRuntime next = adjacentWire(level, target);
        if (next != null) {
            if (!next.allowsConnection(intoTarget)) {
                return false;
            }
            return runtime.owner.canConnectTransport(side, next.owner)
                && next.owner.canConnectTransport(intoTarget, runtime.owner);
        }
        BlockEntity targetEntity = loadedBlockEntity(level, target);
        if (targetEntity instanceof org.gt6modern.neoforge.machine.EnergyConverterBlockEntity converter && intoTarget == converter.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING)) return converter.emitsEnergyTo(StarterEnergyTypes.LIGHT, intoTarget);
        return loadedEnergyEndpoint(level, target, intoTarget) != null;
    }

    /**
     * Typed, non-proxy native LIGHT endpoint lookup. Returns null for unloaded
     * chunks, removed block entities, other TransportNodeHost families, or
     * handlers not accepting LIGHT.
     */
    public static Gt6EnergyHandler loadedEnergyEndpoint(Level level, BlockPos target, Direction side) {
        if (level == null || target == null || side == null) {
            return null;
        }
        LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, target);
        if (chunk == null) {
            return null;
        }
        var state = chunk.getBlockState(target);
        BlockEntity be = chunk.getBlockEntities().get(target);
        if (be != null && be.isRemoved()) {
            return null;
        }
        if (state.hasBlockEntity() && be == null) {
            return null;
        }
        if (be instanceof TransportNodeHost) {
            return null;
        }
        if (be instanceof org.gt6modern.neoforge.attachment.SideAttachmentHost sh
                && !sh.attachments().accessPolicy(AttachmentDirections.attachmentSide(side)).allowsConnection()) {
            return null;
        }
        Gt6EnergyHandler handler = level.getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            target, state, be, side
        );
        if (handler == null || !handler.acceptsEnergyType(StarterEnergyTypes.LIGHT)) {
            return null;
        }
        return handler;
    }

    public void tickServer(Level level) {
        if (level == null || level.isClientSide || owner.isRemoved()) {
            return;
        }
        if (loadedBlockEntity(level, owner.getBlockPos()) != owner) {
            return;
        }
        state.advanceTick(level.getGameTime());
    }

    private EnergyReception receive(Direction side, EnergyPacket packet, boolean simulate) {
        if (side == null || packet == null
                || !StarterEnergyTypes.LIGHT.equals(packet.energyType())
                || packet.packetCount() <= 0) {
            return new EnergyReception(0L, 0L, false);
        }
        Level level = owner.getLevel();
        if (level == null || level.isClientSide || owner.isRemoved()) {
            return new EnergyReception(0L, 0L, false);
        }
        BlockPos ownerPos = owner.getBlockPos();
        if (loadedBlockEntity(level, ownerPos) != owner) {
            return new EnergyReception(0L, 0L, false);
        }

        boolean root = ACTIVE_ROUTE.get() == null;
        RouteContext context = root ? new RouteContext() : ACTIVE_ROUTE.get();
        if (root) {
            ACTIVE_ROUTE.set(context);
        }
        try {
            Key ownerKey = new Key(level, ownerPos);
            if (!context.visited.add(ownerKey)) {
                return new EnergyReception(0L, 0L, false);
            }
            long billed = route(level, this, ownerPos, side, packet, simulate, context);
            return new EnergyReception(billed, 0L, false);
        } finally {
            if (root) {
                ACTIVE_ROUTE.remove();
            }
        }
    }

    private static long route(Level level,
                              CatalogLaserWireRuntime root, BlockPos rootPos, Direction entrySide,
                              EnergyPacket packet, boolean simulate, RouteContext context) {
        Frame rootFrame = makeFrame(root, level, entrySide, packet, simulate, context);
        if (rootFrame == null) {
            return 0L;
        }
        Deque<Frame> stack = new ArrayDeque<>();
        stack.push(rootFrame);
        while (!stack.isEmpty()) {
            Frame frame = stack.peek();
            if (frame.cursor >= ROUTE_ORDER.length || frame.used >= frame.offer.packetCount()) {
                long billed = frame.accounting.accountAccepted(frame.offer, frame.used, simulate);
                stack.pop();
                if (stack.isEmpty()) {
                    return billed;
                }
                stack.peek().used = addSaturated(stack.peek().used, billed);
                continue;
            }
            Direction dir = ROUTE_ORDER[frame.cursor++];
            if (dir == frame.entrySide || !frame.runtime.allowsConnection(dir)) {
                continue;
            }
            long remaining = frame.offer.packetCount() - frame.used;
            if (remaining <= 0L) {
                continue;
            }
            BlockPos targetPos = frame.ownerPos.relative(dir);
            EnergyPacket output = new EnergyPacket(
                StarterEnergyTypes.LIGHT, frame.offer.signedSize(), remaining
            );
            CatalogLaserWireRuntime next = adjacentWire(level, targetPos);
            if (next != null) {
                Direction intoNext = dir.getOpposite();
                if (!next.owner.canConnectTransport(intoNext, frame.runtime.owner)
                        || !frame.runtime.owner.canConnectTransport(dir, next.owner)
                        || !next.allowsConnection(intoNext)) {
                    continue;
                }
                if (!context.visited.add(new Key(level, targetPos))) {
                    continue;
                }
                Frame nextFrame = makeFrame(next, level, intoNext, output, simulate, context);
                if (nextFrame != null) {
                    stack.push(nextFrame);
                }
                continue;
            }
            Gt6EnergyHandler endpoint = loadedEnergyEndpoint(level, targetPos, dir.getOpposite());
            if (endpoint == null) {
                continue;
            }
            if (!context.visited.add(new Key(level, targetPos))) {
                continue;
            }
            EnergyReception reception = endpoint.receive(output, simulate);
            long accepted = reception.acceptedPackets();
            if (accepted < 0L || accepted > remaining) {
                throw new IllegalStateException("Endpoint accepted " + accepted + " of " + remaining);
            }
            frame.used = addSaturated(frame.used, accepted);
        }
        return 0L;
    }

    private static Frame makeFrame(CatalogLaserWireRuntime runtime, Level level, Direction entrySide,
                                   EnergyPacket packet, boolean simulate, RouteContext context) {
        if (!simulate) {
            runtime.state.advanceTick(level.getGameTime());
        }
        context.visited.add(new Key(level, runtime.owner.getBlockPos()));
        return new Frame(runtime, runtime.owner.getBlockPos(), entrySide, packet, runtime.state);
    }

    private static CatalogLaserWireRuntime ownerRuntime(Level level, BlockPos pos) {
        BlockEntity be = loadedBlockEntity(level, pos);
        if (be instanceof CatalogTransportBlockEntity entry) {
            return entry.laserRuntime();
        }
        return null;
    }

    private static CatalogLaserWireRuntime adjacentWire(Level level, BlockPos pos) {
        CatalogLaserWireRuntime runtime = ownerRuntime(level, pos);
        return runtime != null && supports(runtime.owner.definition().kind()) ? runtime : null;
    }

    private static BlockEntity loadedBlockEntity(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return null;
        }
        LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
        if (chunk == null) {
            return null;
        }
        BlockEntity be = chunk.getBlockEntities().get(pos);
        if (be == null || be.isRemoved()) {
            return null;
        }
        return be;
    }

    private static long addSaturated(long a, long b) {
        long result = a + b;
        if (((a ^ result) & (b ^ result)) < 0) {
            return a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
        return result;
    }

    private final class WireHandler implements Gt6EnergyHandler {

        private final Direction side;

        WireHandler(Direction side) {
            this.side = side;
        }

        @Override
        public EnergyTypeId energyType() {
            return StarterEnergyTypes.LIGHT;
        }

        @Override
        public boolean acceptsEnergyType(EnergyTypeId offered) {
            return StarterEnergyTypes.LIGHT.equals(offered);
        }

        @Override
        public EnergyReception receive(EnergyPacket packet, boolean simulate) {
            // Recheck live owner and current access policy on every receive so a
            // stale cached handler cannot bypass a since-closed shutter or a
            // replaced block entity.
            Level level = owner.getLevel();
            if (level == null || level.isClientSide || owner.isRemoved()) {
                return new EnergyReception(0L, 0L, false);
            }
            if (loadedBlockEntity(level, owner.getBlockPos()) != owner) {
                return new EnergyReception(0L, 0L, false);
            }
            if (!allowsConnection(side)) {
                return new EnergyReception(0L, 0L, false);
            }
            return CatalogLaserWireRuntime.this.receive(side, packet, simulate);
        }
    }

    private static final class Frame {
        final CatalogLaserWireRuntime runtime;
        final BlockPos ownerPos;
        final Direction entrySide;
        final EnergyPacket offer;
        final LaserWireState accounting;

        int cursor;
        long used;

        Frame(CatalogLaserWireRuntime runtime, BlockPos ownerPos, Direction entrySide,
              EnergyPacket offer, LaserWireState accounting) {
            this.runtime = runtime;
            this.ownerPos = ownerPos;
            this.entrySide = entrySide;
            this.offer = offer;
            this.accounting = accounting;
        }
    }

    private static final class RouteContext {
        final Set<Key> visited = new HashSet<>();
    }

    private record Key(Level level, BlockPos pos) {
        Key {
            Objects.requireNonNull(level, "level");
            Objects.requireNonNull(pos, "pos");
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && key.level == this.level && key.pos.equals(this.pos);
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(level) * 31 + pos.hashCode();
        }
    }
}
