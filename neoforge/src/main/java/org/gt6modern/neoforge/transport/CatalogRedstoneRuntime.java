// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.Arrays;

import org.gt6modern.core.transport.redstone.RedstoneWireLogic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.PoweredRailBlock;

/**
 * Server-authoritative redstone runtime for one catalog transport node.
 * Reads six neighbours per tick and resolves the loaded component only when
 * its connection, external input or explicit mode changes.
 */
public class CatalogRedstoneRuntime {

    public static final int MAX_SIGNAL = 15;

    private final CatalogTransportBlockEntity owner;
    private final long loss;

    /** Raw wire value in {@code [0, MAX_SIGNAL * RedstoneWireLogic.MAX_RANGE]}, 0 when idle. */
    private long raw = 0;
    private int receivedSide = -1;
    private int mode = 0;
    private boolean dirty = true;
    private boolean notificationsRequested;
    private int pendingDustFaces;
    private Probe lastProbe = null;

    public CatalogRedstoneRuntime(CatalogTransportBlockEntity owner) {
        this.owner = owner;
        this.loss = RedstoneWireLogic.lossForLegacyId(owner.definition().legacyId());
    }

    // ------------------------------------------------------------------
    // Core-derived signal accessors (one raw argument each).
    // ------------------------------------------------------------------

    public long rawSignal() {
        return this.raw;
    }

    public int receivedSide() {
        return this.receivedSide;
    }

    public int mode() {
        return this.mode;
    }

    public int visualSignal() {
        return RedstoneWireLogic.visualSignal(this.raw);
    }

    public int comparatorSignal() {
        return RedstoneWireLogic.comparatorSignal(this.raw);
    }

    // ------------------------------------------------------------------
    // Mutation.
    // ------------------------------------------------------------------

    public void setMode(int mode) {
        if (mode < 0 || mode > MAX_SIGNAL) {
            throw new IllegalArgumentException("mode out of range: " + mode);
        }
        if (this.mode == mode) {
            return;
        }
        this.mode = mode;
        markDirty();
    }

    public void markDirty() {
        this.dirty = true;
        this.notificationsRequested = true;
        this.owner.setChanged();
    }

    // ------------------------------------------------------------------
    // Owner identity / server-tick gating.
    // ------------------------------------------------------------------

    /**
     * Returns {@code true} when {@code owner} is the live block entity at its
     * own position in a loaded chunk of {@code level}.
     */
    public boolean isOwnerLoaded(Level level) {
        if (level == null) {
            return false;
        }
        BlockPos pos = this.owner.getBlockPos();
        net.minecraft.world.level.chunk.LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
        if (chunk == null) {
            return false;
        }
        return chunk.getBlockEntities().get(pos) == this.owner && !this.owner.isRemoved();
    }

    public void tickServer(Level level) {
        if (level == null || level.isClientSide()) {
            return;
        }
        if (this.owner.isRemoved()) {
            return;
        }
        if (!isOwnerLoaded(level)) {
            return;
        }
        Probe now = probe(level);
        if (this.dirty || this.lastProbe == null || !this.lastProbe.same(now)) {
            rebuild(level, now);
        }
        retryPendingDust(level);
    }

    // ------------------------------------------------------------------
    // Probe.
    // ------------------------------------------------------------------

    /**
     * Snapshot of the six neighbour wire/connection values.
     */
    public static final class Probe {
        private final CatalogRedstoneRuntime[] neighbours;
        private final int[] levels;
        private final boolean[] connected;

        Probe(CatalogRedstoneRuntime[] neighbours, int[] levels, boolean[] connected) {
            this.neighbours = neighbours;
            this.levels = levels;
            this.connected = connected;
        }

        public CatalogRedstoneRuntime[] neighbours() {
            return this.neighbours;
        }

        public int[] levels() {
            return this.levels;
        }

        public boolean[] connected() {
            return this.connected;
        }

        public boolean same(Probe other) {
            if (other == null) {
                return false;
            }
            return Arrays.equals(this.neighbours, other.neighbours)
                && Arrays.equals(this.levels, other.levels)
                && Arrays.equals(this.connected, other.connected);
        }
    }

    // ------------------------------------------------------------------
    // Static helpers.
    // ------------------------------------------------------------------

    /**
     * Resolves the live runtime at {@code pos} and reports whether it is
     * connected toward {@code side}.
     */
    public static boolean connectsTo(Level level, BlockPos pos, Direction side) {
        if (level == null || pos == null || side == null) {
            return false;
        }
        net.minecraft.world.level.chunk.LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
        if (chunk == null) {
            return false;
        }
        net.minecraft.world.level.block.entity.BlockEntity be = chunk.getBlockEntities().get(pos);
        if (!(be instanceof CatalogTransportBlockEntity catalog) || be.isRemoved()) {
            return false;
        }
        CatalogRedstoneRuntime runtime = catalog.redstoneRuntime();
        if (runtime == null) {
            return false;
        }
        Probe probe = runtime.probe(level);
        return probe.connected()[side.ordinal()];
    }

    // ------------------------------------------------------------------
    // Persistence.
    // ------------------------------------------------------------------

    // ------------------------------------------------------------------
    // Sink classification.
    // ------------------------------------------------------------------

    private static boolean isSink(BlockState state) {
        Block block = state.getBlock();
        return block instanceof TntBlock
            || block instanceof PoweredRailBlock
            || block instanceof NoteBlock
            || block instanceof TrapDoorBlock
            || block instanceof DoorBlock
            || block instanceof PistonBaseBlock
            || block instanceof DispenserBlock
            || block instanceof RedstoneLampBlock;
    }
    private void rebuild(Level level, Probe first) {
        java.util.ArrayList<CatalogRedstoneRuntime> runtimes = new java.util.ArrayList<CatalogRedstoneRuntime>();
        java.util.ArrayList<Probe> probes = new java.util.ArrayList<Probe>();
        java.util.IdentityHashMap<CatalogRedstoneRuntime, Integer> ids = new java.util.IdentityHashMap<CatalogRedstoneRuntime, Integer>();

        runtimes.add(this);
        probes.add(first);
        ids.put(this, 0);

        for (int cursor = 0; cursor < runtimes.size(); cursor++) {
            CatalogRedstoneRuntime runtime = runtimes.get(cursor);
            Probe probe = probes.get(cursor);
            CatalogRedstoneRuntime[] neighbours = probe.neighbours();
            for (int face = 0; face < 6; face++) {
                CatalogRedstoneRuntime next = neighbours[face];
                if (next != null && !ids.containsKey(next)) {
                    ids.put(next, runtimes.size());
                    runtimes.add(next);
                    probes.add(next.probe(level));
                }
            }
        }

        java.util.ArrayList<RedstoneWireLogic.Node> nodes = new java.util.ArrayList<RedstoneWireLogic.Node>();
        for (int i = 0; i < runtimes.size(); i++) {
            CatalogRedstoneRuntime runtime = runtimes.get(i);
            Probe probe = probes.get(i);
            int[] neighbours = new int[6];
            java.util.Arrays.fill(neighbours, -1);
            CatalogRedstoneRuntime[] snapshot = probe.neighbours();
            for (int face = 0; face < 6; face++) {
                CatalogRedstoneRuntime reference = snapshot[face];
                if (reference != null) {
                    neighbours[face] = ids.get(reference);
                }
            }
            nodes.add(new RedstoneWireLogic.Node(runtime.loss, runtime.mode, runtime.receivedSide, probe.levels(), neighbours));
        }

        java.util.List<RedstoneWireLogic.Result> results = RedstoneWireLogic.solve(nodes);

        java.util.ArrayList<CatalogRedstoneRuntime> changed = new java.util.ArrayList<CatalogRedstoneRuntime>();
        for (int i = 0; i < runtimes.size(); i++) {
            CatalogRedstoneRuntime runtime = runtimes.get(i);
            Probe probe = probes.get(i);
            RedstoneWireLogic.Result result = results.get(i);
            boolean changedFlag = runtime.notificationsRequested
                    || runtime.raw != result.value() || runtime.receivedSide != result.receivedSide();
            runtime.raw = result.value();
            runtime.receivedSide = result.receivedSide();
            runtime.lastProbe = probe;
            runtime.dirty = false;
            runtime.notificationsRequested = false;
            if (changedFlag) {
                changed.add(runtime);
            }
        }

        for (int i = 0; i < changed.size(); i++) {
            CatalogRedstoneRuntime runtime = changed.get(i);
            CatalogTransportBlockEntity owner = runtime.owner;
            owner.setChanged();
            BlockPos pos = owner.getBlockPos();
            BlockState state = owner.getBlockState();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            runtime.pendingDustFaces = notifyLoadedNeighbours(level, pos, state, runtime.pendingDustFaces);
            if (owner.definition().legacyId() == 27500) {
                level.getChunkSource().getLightEngine().checkBlock(pos);
            }
        }
    }

    /**
     * 仅通知与 {@code sourcePos} 直接相邻的已加载方块，语义替代
     * {@code ServerLevel.updateNeighborsAt}/{@code Level.updateNeighbourForOutputSignal} 中的相邻通知步骤。
     * <p>
     * 本方法自身的查找不会主动加载区块：每个候选位置都经
     * {@code CatalogItemPipeRuntime.loadedChunk(Level, BlockPos)}（仅 {@code ServerChunkCache#getChunkNow}）取得
     * {@code LevelChunk}，返回 {@code null} 即跳过。但 NeoForge 事件与
     * {@code BlockState#onNeighborChange}/{@code #getWeakChanges}/{@code #neighborChanged}
     * 等第三方回调仍在真实 {@code Level} 上执行，这些回调可能进行自身查找、加载或其他副作用，
     * 因此本方法不保证任意第三方回调不会加载区块。
     */
    private static int notifyLoadedNeighbours(net.minecraft.world.level.Level level,
                                               net.minecraft.core.BlockPos sourcePos,
                                               net.minecraft.world.level.block.state.BlockState sourceState, int pendingDustFaces) {
        net.minecraft.server.level.ServerLevel serverLevel =
                level instanceof net.minecraft.server.level.ServerLevel sl ? sl : null;
        if (serverLevel != null) {
            net.neoforged.neoforge.event.EventHooks.onNeighborNotify(
                    serverLevel,
                    sourcePos,
                    sourceState,
                    java.util.EnumSet.allOf(net.minecraft.core.Direction.class),
                    false);
        }

        for (Direction direction : net.minecraft.world.level.redstone.NeighborUpdater.UPDATE_ORDER) {
            BlockPos target = sourcePos.relative(direction);
            int bit = 1 << direction.ordinal();
            net.minecraft.world.level.chunk.LevelChunk loadedChunk = CatalogItemPipeRuntime.loadedChunk(level, target);
            if (loadedChunk == null) {
                continue;
            }
            BlockState targetState = loadedChunk.getBlockState(target);
            if (targetState.is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE) && !vanillaDustDependenciesLoaded(level, target)) {
                pendingDustFaces |= bit;
                continue;
            }
            pendingDustFaces &= ~bit;
            level.neighborChanged(targetState, target, sourceState.getBlock(), sourcePos, false);
        }

        net.minecraft.world.level.block.Block sourceBlock = sourceState.getBlock();
        net.minecraft.world.level.block.state.BlockState firstState;
        net.minecraft.world.level.block.state.BlockState secondState;
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            net.minecraft.core.BlockPos firstPos = sourcePos.relative(side);
            net.minecraft.world.level.chunk.LevelChunk firstChunk =
                    CatalogItemPipeRuntime.loadedChunk(level, firstPos);
            if (firstChunk == null) {
                continue;
            }
            firstState = firstChunk.getBlockState(firstPos);
            firstState.onNeighborChange(level, firstPos, sourcePos);
            if (!firstState.isRedstoneConductor(CatalogTransportBlockEntity.loadedSignalView(level), firstPos)) {
                continue;
            }

            net.minecraft.core.BlockPos secondPos = firstPos.relative(side);
            net.minecraft.world.level.chunk.LevelChunk secondChunk =
                    CatalogItemPipeRuntime.loadedChunk(level, secondPos);
            if (secondChunk == null) {
                continue;
            }
            secondState = secondChunk.getBlockState(secondPos);
            if (secondState.getWeakChanges(level, secondPos)) {
                level.neighborChanged(secondState, secondPos, sourceBlock, sourcePos, false);
            }
        }
        return pendingDustFaces;
    }


    private void retryPendingDust(Level level) {
        if (this.pendingDustFaces == 0) {
            return;
        }
        for (Direction direction : net.minecraft.world.level.redstone.NeighborUpdater.UPDATE_ORDER) {
            int bit = 1 << direction.ordinal();
            if ((this.pendingDustFaces & bit) == 0) {
                continue;
            }
            BlockPos target = owner.getBlockPos().relative(direction);
            net.minecraft.world.level.chunk.LevelChunk loadedChunk = CatalogItemPipeRuntime.loadedChunk(level, target);
            if (loadedChunk == null) {
                continue;
            }
            BlockState targetState = loadedChunk.getBlockState(target);
            if (!targetState.is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE)) {
                this.pendingDustFaces &= ~bit;
                continue;
            }
            if (!vanillaDustDependenciesLoaded(level, target)) {
                continue;
            }
            this.pendingDustFaces &= ~bit;
            level.neighborChanged(targetState, target, owner.getBlockState().getBlock(), owner.getBlockPos(), false);
        }
    }

    /**
     * Read-only prerequisite check performed before deferring invocation of the original
     * vanilla redstone-dust callback.
     *
     * <p>The vanilla dust update path is a conservative local closure: an initial dust
     * cell can cause neighbouring (and stepped/diagonal neighbouring) dust cells to be
     * notified, and those may recursively notify further actual dust cells. This helper
     * walks the iterative closure of <em>actual</em> vanilla {@link net.minecraft.world.level.block.Blocks#REDSTONE_WIRE}
     * cells reachable within Manhattan distance 2 of each preceding actual dust cell,
     * verifying that every dependency position is resident in a currently loaded chunk
     * (via {@code CatalogItemPipeRuntime.loadedChunk}). It never computes or substitutes
     * power values; it only guarantees that the existing callback can be invoked against
     * loaded state.
     *
     * <p>Cells that hold something other than vanilla redstone wire are treated as
     * outside this guarantee: arbitrary third-party blocks may implement their own,
     * unbounded callback behaviour, which this conservative loaded-closure check does
     * not model.
     *
     * @param level     the level to query, read-only
     * @param firstDust the initial dust position whose deferred callback is being guarded
     * @return {@code false} if any examined dependency position lies in an unloaded
     *         chunk; {@code true} otherwise (including when {@code firstDust} does not
     *         actually hold vanilla redstone wire, in which case the caller handles the
     *         changed target)
     */
    private static boolean vanillaDustDependenciesLoaded(Level level, BlockPos firstDust) {
        net.minecraft.world.level.chunk.LevelChunk firstChunk =
                CatalogItemPipeRuntime.loadedChunk(level, firstDust);
        if (firstChunk == null) {
            return false;
        }
        if (!firstChunk.getBlockState(firstDust).is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE)) {
            return true;
        }

        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.HashSet<BlockPos> visited = new java.util.HashSet<>();
        BlockPos firstImmutable = firstDust.immutable();
        queue.addLast(firstImmutable);
        visited.add(firstImmutable);

        while (!queue.isEmpty()) {
            BlockPos current = queue.pollFirst();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 2) {
                            continue;
                        }
                        BlockPos dependency = current.offset(dx, dy, dz).immutable();
                        net.minecraft.world.level.chunk.LevelChunk chunk =
                                CatalogItemPipeRuntime.loadedChunk(level, dependency);
                        if (chunk == null) {
                            return false;
                        }
                        if (!chunk.getBlockState(dependency).is(net.minecraft.world.level.block.Blocks.REDSTONE_WIRE)) {
                            continue;
                        }
                        if (visited.add(dependency)) {
                            queue.addLast(dependency);
                        }
                    }
                }
            }
        }
        return true;
    }

    public Probe probe(Level level) {
        CatalogRedstoneRuntime[] neighbours = new CatalogRedstoneRuntime[6];
        int[] levels = new int[6];
        boolean[] connected = new boolean[6];
        if (!isOwnerLoaded(level)) {
            return new Probe(neighbours, levels, connected);
        }
        net.minecraft.world.level.SignalGetter view = CatalogTransportBlockEntity.loadedSignalView(level);
        for (Direction side : Direction.values()) {
            BlockPos target = owner.getBlockPos().relative(side);
            net.minecraft.world.level.chunk.LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, target);
            if (chunk == null) {
                continue;
            }
            BlockState state = chunk.getBlockState(target);
            net.minecraft.world.level.block.entity.BlockEntity be = chunk.getBlockEntities().get(target);
            if (state.isAir()) {
                continue;
            }
            if (be != null && be.isRemoved()) {
                continue;
            }
            if (state.hasBlockEntity() && be == null) {
                continue;
            }
            if (!allows(owner, side) || !allows(be, side.getOpposite())) {
                continue;
            }
            connected[side.ordinal()] = true;
            if (be instanceof CatalogTransportBlockEntity catalog && catalog.redstoneRuntime() != null) {
                neighbours[side.ordinal()] = catalog.redstoneRuntime();
                continue;
            }
            if (!isSink(state)) {
                levels[side.ordinal()] = Math.clamp(view.getSignal(target, side), 0, 15);
            }
        }
        return new Probe(neighbours, levels, connected);
    }

    private static boolean allows(net.minecraft.world.level.block.entity.BlockEntity entity, Direction side) {
        if (!(entity instanceof org.gt6modern.neoforge.attachment.SideAttachmentHost host)) {
            return true;
        }
        return host.attachments().accessPolicy(org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(side)).allowsConnection();
    }

    public int outputSignal(BlockGetter view, Direction physicalSide) {
        if (view == null || physicalSide == null || owner.isRemoved()) {
            return 0;
        }
        BlockPos target = owner.getBlockPos().relative(physicalSide);
        BlockState state;
        net.minecraft.world.level.block.entity.BlockEntity be;
        BlockGetter bounded;
        if (view instanceof Level actual) {
            net.minecraft.world.level.chunk.LevelChunk chunk =
                    CatalogItemPipeRuntime.loadedChunk(actual, target);
            if (chunk == null) {
                return 0;
            }
            state = chunk.getBlockState(target);
            be = chunk.getBlockEntities().get(target);
            bounded = CatalogTransportBlockEntity.loadedSignalView(actual);
        } else {
            state = view.getBlockState(target);
            be = view.getBlockEntity(target);
            bounded = view;
        }
        if (state.isAir() || (be != null && be.isRemoved())) {
            return 0;
        }
        if (state.hasBlockEntity() && be == null) {
            return 0;
        }
        boolean connected = allows(owner, physicalSide) && allows(be, physicalSide.getOpposite());
        boolean targetWire = be instanceof CatalogTransportBlockEntity catalog
                && catalog.redstoneRuntime() != null;
        boolean dustOrSolid = state.getBlock() instanceof RedStoneWireBlock
                || state.isRedstoneConductor(bounded, target);
        return RedstoneWireLogic.outputSignal(raw, receivedSide, physicalSide.ordinal(),
                connected, targetWire, dustOrSolid);
    }

    public long progressValue() {
        return RedstoneWireLogic.progress(raw);
    }

    public void restoreLegacySignal(int signal) {
        if (signal < 0 || signal > 15) {
            throw new IllegalArgumentException("signal out of range: " + signal);
        }
        this.raw = (long) signal * RedstoneWireLogic.MAX_RANGE;
        this.receivedSide = -1;
        markDirty();
    }

    public static boolean supports(org.gt6modern.core.transport.TransportKind kind) {
        return kind == org.gt6modern.core.transport.TransportKind.REDSTONE_WIRE;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putInt("legacy_id", owner.definition().legacyId());
        tag.putInt("mode", mode);
        tag.putLong("raw", raw);
        tag.putInt("received", receivedSide);
        return tag;
    }

    public void load(CompoundTag tag) {
        if (!tag.contains("schema_version", net.minecraft.nbt.Tag.TAG_INT)) {
            throw new IllegalArgumentException("missing schema_version");
        }
        if (tag.getInt("schema_version") != 1) {
            throw new IllegalArgumentException("unsupported schema_version");
        }
        if (!tag.contains("legacy_id", net.minecraft.nbt.Tag.TAG_INT)) {
            throw new IllegalArgumentException("missing legacy_id");
        }
        if (tag.getInt("legacy_id") != owner.definition().legacyId()) {
            throw new IllegalArgumentException("legacy_id mismatch");
        }
        if (!tag.contains("mode", net.minecraft.nbt.Tag.TAG_INT)) {
            throw new IllegalArgumentException("missing mode");
        }
        if (!tag.contains("raw", net.minecraft.nbt.Tag.TAG_LONG)) {
            throw new IllegalArgumentException("missing raw");
        }
        if (!tag.contains("received", net.minecraft.nbt.Tag.TAG_INT)) {
            throw new IllegalArgumentException("missing received");
        }

        int candidateMode = tag.getInt("mode");
        long candidateRaw = tag.getLong("raw");
        int candidateReceived = tag.getInt("received");

        if (candidateMode < 0 || candidateMode > 15) {
            throw new IllegalArgumentException("mode out of range: " + candidateMode);
        }
        if (candidateRaw < 0L || candidateRaw > 15L * RedstoneWireLogic.MAX_RANGE) {
            throw new IllegalArgumentException("raw out of range: " + candidateRaw);
        }
        if (candidateReceived < -1 || candidateReceived > 5) {
            throw new IllegalArgumentException("received out of range: " + candidateReceived);
        }

        this.mode = candidateMode;
        this.raw = candidateRaw;
        this.receivedSide = candidateReceived;
        markDirty();
    }

}
