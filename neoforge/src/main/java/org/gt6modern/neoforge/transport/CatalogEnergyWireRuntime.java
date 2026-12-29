// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.transport.energy.ElectricWireState;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/**
 * Server-side production runtime for catalog electric wires and cables. EU only,
 * never Forge Energy, and never forged for RU/other families.
 *
 * <p>Routing is an explicit-stack depth-first walk in legacy direction order
 * DOWN, UP, NORTH, SOUTH, WEST, EAST. A global visited set of (level, position)
 * keys marks the owner, every traversed wire, and every visited sink. The
 * entry physical face is skipped; other faces may reach a source endpoint
 * once according to that endpoint's actual acceptance boundary. Each
 * segment attenuates the offer exactly once; the remaining packet count is offered
 * to permitted sides except the segment entry direction, with both the local cover
 * access policy and the reciprocal neighbour connection required.
 *
 * <p>Billing follows legacy accounting: each segment's real state is advanced
 * before routing and simulation copies it via {@link ElectricWireState#copyForTick}.
 * {@link ElectricWireState#accountAccepted} on unwind bills the accepted packet
 * count, except that an overloaded segment bills the whole current offer even when
 * a downstream branch only partially accepted. Accepted counts are summed into the
 * parent frame before its own accounting.
 *
 * <p>Endpoints are native
 * {@link Gt6EnergyCapabilities#NATIVE_PACKET_ENERGY} handlers that accept EU.
 * Because reception on adjacent wires is handled iteratively (never by recursive
 * handler calls), the ThreadLocal context exists only to break cyclic same-thread
 * portal/feedback reentry with a shared visited set; it is created at the
 * outermost call and removed in that call's finally block.
 *
 * <p>Tick handling advances the wire and replaces a burnt wire with fire. Contact
 * damage only applies to uninsulated CONTACT_DAMAGE definitions; legacy named
 * armour exclusions are not ported (B12).
 */
public final class CatalogEnergyWireRuntime {

    private static final Direction[] ROUTE_ORDER = {
        Direction.DOWN, Direction.UP, Direction.NORTH,
        Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private static final ThreadLocal<RouteContext> ACTIVE_ROUTE = new ThreadLocal<>();

    private final CatalogTransportBlockEntity owner;
    private final ElectricWireState state;
    private final Gt6EnergyHandler[] handlerCache = new Gt6EnergyHandler[Direction.values().length];

    public CatalogEnergyWireRuntime(CatalogTransportBlockEntity owner) {
        this.owner = Objects.requireNonNull(owner, "owner");
        TransportCatalogEntry definition = owner.definition();
        if (!supports(definition.kind())) {
            throw new IllegalArgumentException("Not an energy conductor: " + definition.id());
        }
        this.state = new ElectricWireState(
            definition.maximumPacketSize(),
            definition.bandwidth(),
            definition.perSegmentLoss()
        );
    }

    public ElectricWireState state() {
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
        return kind == TransportKind.ELECTRIC_WIRE || kind == TransportKind.ELECTRIC_CABLE;
    }

    public boolean allowsConnection(Direction side) {
        if (side == null || owner.isRemoved()) {
            return false;
        }
        return owner.attachments()
            .accessPolicy(AttachmentDirections.attachmentSide(side))
            .allowsConnection();
    }

    /** Block-model endpoint fallback including real machine native capability. */
    public static boolean connectsTo(Level level, BlockPos ownerPos, Direction side) {
        if (level == null || ownerPos == null || side == null) {
            return false;
        }
        CatalogEnergyWireRuntime runtime = ownerRuntime(level, ownerPos);
        if (runtime == null || !runtime.allowsConnection(side)) {
            return false;
        }
        BlockPos target = ownerPos.relative(side);
        Direction intoTarget = side.getOpposite();
        CatalogEnergyWireRuntime next = adjacentWire(level, target);
        if (next != null) {
            if (!next.allowsConnection(intoTarget)) {
                return false;
            }
            return runtime.owner.canConnectTransport(side, next.owner)
                && next.owner.canConnectTransport(intoTarget, runtime.owner);
        }
        BlockEntity targetEntity = loadedBlockEntity(level, target);
        if (targetEntity instanceof org.gt6modern.neoforge.machine.EnergyConverterBlockEntity converter) {
            if (converter.isElectricTransformer()) {
                return converter.transformerAcceptsFrom(intoTarget)
                    || converter.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY, intoTarget);
            }
            if (intoTarget == converter.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING)) {
                return converter.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY, intoTarget);
            }
        }
        return loadedEnergyEndpoint(level, target, intoTarget) != null;
    }

    /**
     * Typed, non-proxy native EU endpoint lookup. Returns null for unloaded chunks,
     * removed block entities, transport hosts, or handlers not accepting EU.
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
        if (be instanceof org.gt6modern.neoforge.attachment.SideAttachmentHost host
                && !host.attachments().accessPolicy(AttachmentDirections.attachmentSide(side)).allowsConnection()) {
            return null;
        }
        Gt6EnergyHandler handler = level.getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            target, state, be, side
        );
        if (handler == null || !handler.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY)) {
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
        if (!state.shouldBurn()) {
            return;
        }
        level.setBlock(owner.getBlockPos(), Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
    }

    public void entityInside(Entity entity) {
        Level level = owner.getLevel();
        if (level == null || level.isClientSide || owner.isRemoved()) {
            return;
        }
        if (!(entity instanceof LivingEntity living) || living.isDeadOrDying()) {
            return;
        }
        if (loadedBlockEntity(level, owner.getBlockPos()) != owner) {
            return;
        }
        TransportCatalogEntry definition = owner.definition();
        if (!definition.hasFlag("CONTACT_DAMAGE") || definition.hasFlag("INSULATED")) {
            return;
        }
        long damage = state.copyForTick(level.getGameTime()).contactDamage();
        if (damage <= 0L) {
            return;
        }
        living.hurt(level.damageSources().lightningBolt(), (float) damage);
    }

    // ------------------------------------------------------------------
    // EU routing
    // ------------------------------------------------------------------

    private EnergyReception receive(Direction side, EnergyPacket packet, boolean simulate) {
        if (side == null || packet == null
                || !StarterEnergyTypes.ELECTRICITY.equals(packet.energyType())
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
                              CatalogEnergyWireRuntime root, BlockPos rootPos, Direction entrySide,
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
                StarterEnergyTypes.ELECTRICITY, frame.offer.signedSize(), remaining
            );
            CatalogEnergyWireRuntime next = adjacentWire(level, targetPos);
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

    private static Frame makeFrame(CatalogEnergyWireRuntime runtime, Level level, Direction entrySide,
                                   EnergyPacket packet, boolean simulate, RouteContext context) {
        ElectricWireState active;
        if (simulate) {
            active = runtime.state.copyForTick(level.getGameTime());
        } else {
            runtime.state.advanceTick(level.getGameTime());
            active = runtime.state;
        }
        EnergyPacket postLoss = active.attenuate(packet).orElse(null);
        if (postLoss == null || postLoss.absoluteSize() <= 0L) {
            return null;
        }
        context.visited.add(new Key(level, runtime.owner.getBlockPos()));
        return new Frame(runtime, runtime.owner.getBlockPos(), entrySide, postLoss, active);
    }

    private static CatalogEnergyWireRuntime ownerRuntime(Level level, BlockPos pos) {
        BlockEntity be = loadedBlockEntity(level, pos);
        if (be instanceof CatalogTransportBlockEntity entry) {
            return entry.energyRuntime();
        }
        return null;
    }

    private static CatalogEnergyWireRuntime adjacentWire(Level level, BlockPos pos) {
        CatalogEnergyWireRuntime runtime = ownerRuntime(level, pos);
        return runtime != null && supports(runtime.owner.definition().kind()) ? runtime : null;
    }

    private static boolean isLiveOwner(Level level, BlockPos pos) {
        return loadedBlockEntity(level, pos) != null;
    }

    private static BlockEntity loadedBlockEntity(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return null;
        }
        net.minecraft.world.level.chunk.LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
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
            return StarterEnergyTypes.ELECTRICITY;
        }

        @Override
        public boolean acceptsEnergyType(EnergyTypeId offered) {
            return StarterEnergyTypes.ELECTRICITY.equals(offered);
        }

        @Override
        public EnergyReception receive(EnergyPacket packet, boolean simulate) {
            // Reception rechecks the current access policy, so a cached handler
            // never bypasses a shutter that has since closed.
            if (!allowsConnection(side)) {
                return new EnergyReception(0L, 0L, false);
            }
            return CatalogEnergyWireRuntime.this.receive(side, packet, simulate);
        }
    }

    private static final class Frame {
        final CatalogEnergyWireRuntime runtime;
        final BlockPos ownerPos;
        final Direction entrySide;
        final EnergyPacket offer;
        final ElectricWireState accounting;

        int cursor;
        long used;

        Frame(CatalogEnergyWireRuntime runtime, BlockPos ownerPos, Direction entrySide,
              EnergyPacket offer, ElectricWireState accounting) {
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
