// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.attachment.DrainCoverProfile;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Source-backed finite CoverDrain pre-work and walk-over consumers. */
public final class DrainCoverRuntime {
    private static final DrainCoverProfile PROFILE = DrainCoverProfile.all().getFirst();
    private DrainCoverRuntime() { }

    public static void tick(ServerLevel level, BlockEntity owner) {
        if (!DrainCoverHosts.current(level, owner) || !(owner instanceof SideAttachmentHost host)) return;
        if (host.attachments().hostState().stopped()) return;
        boolean update = DrainCoverHosts.takeBlockUpdate(owner);
        long time = level.getServer().getTickCount(); // signed global server phase, not local pipe age
        for (Direction side : Direction.values()) {
            if (!DrainCoverHosts.active(owner, side)) continue;
            if (PROFILE.rainDue(time)) collectRain(level, owner, side);
            if (PROFILE.worldFluidDue(time, update)) collectWorld(level, owner, side);
        }
    }

    private static BlockState loadedState(ServerLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return null;
        var chunk = PumpCoverHosts.loadedChunk(level, pos);
        return chunk == null ? null : chunk.getBlockState(pos);
    }

    static void collectRain(ServerLevel level, BlockEntity owner, Direction side) {
        if (side == Direction.DOWN || !level.isRaining()) return;
        BlockPos front = owner.getBlockPos().relative(side);
        BlockState state = loadedState(level, front);
        if (state == null || !state.getFluidState().isEmpty()) return;
        var view = CatalogTransportBlockEntity.loadedSignalView(level);
        if (state.isFaceSturdy(view, front, side.getOpposite()) || state.isFaceSturdy(view, front, Direction.UP)) return;
        BlockPos exposure = front;
        if (state.getBlock() instanceof SlabBlock || state.getBlock() instanceof StairBlock) exposure = front.above();
        else if (side != Direction.UP) {
            BlockPos below = front.below();
            BlockState support = loadedState(level, below);
            if (support == null || !support.isFaceSturdy(view, below, Direction.UP)) return;
        }
        if (!rainExposed(level, exposure)) return;
        var biome = level.getBiome(owner.getBlockPos()).value();
        long amount = PROFILE.rainAmount(biome.getModifiedClimateSettings().downfall(),
            biome.getBaseTemperature(), level.isThundering());
        if (amount > 0) fillFirst(owner, side, new FluidStack(Fluids.WATER, Math.toIntExact(amount)));
    }

    static boolean rainExposed(ServerLevel level, BlockPos exposure) {
        if (!level.dimensionType().hasSkyLight() || level.isOutsideBuildHeight(exposure)) return false;
        var chunk = PumpCoverHosts.loadedChunk(level, exposure);
        // Legacy getRain reads the precipitation column, not the front biome's modern
        // altitude-adjusted RAIN/SNOW choice. getHeight returns the top occupied Y.
        return chunk != null && chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
            exposure.getX() & 15, exposure.getZ() & 15) + 1 <= exposure.getY();
    }

    static void collectWorld(ServerLevel level, BlockEntity owner, Direction side) {
        BlockPos sourcePos = owner.getBlockPos().relative(side);
        BlockState original = loadedState(level, sourcePos);
        if (original == null) return;
        // GT surface waters are known inexhaustible block identities, not arbitrary IFluidBlock/quanta.
        FluidStack surface = surfaceWater(original);
        if (!surface.isEmpty()) { fillFirst(owner, side, surface); return; }
        if (!(original.is(Blocks.WATER) || original.is(Blocks.LAVA)) || !original.getFluidState().isSource()) return;
        if (original.is(Blocks.WATER) && infiniteRiver(level, sourcePos)) {
            fillFirst(owner, side, new FluidStack(Fluids.WATER, DrainCoverProfile.SPECIAL_WATER_AMOUNT));
            return;
        }
        if (!PROFILE.ordinaryFluidDirection(side.get3DDataValue(), false, false)) return;
        NotificationPlan notifications = notificationPlan(level, owner, sourcePos, original);
        if (notifications == null) return;
        FluidStack offered = new FluidStack(original.is(Blocks.WATER) ? Fluids.WATER : Fluids.LAVA, 1000);
        // One full side path, then one full ANY path. Never combine short accepts.
        for (Direction input : new Direction[] {side, null}) {
            if (!DrainCoverHosts.active(owner, side) || !notifications.current(level, false)) return;
            try (var credit = DrainCoverHosts.openTarget(owner, side, input)) {
                if (credit == null || credit.fill(offered, true) != offered.getAmount()) continue;
                if (!DrainCoverHosts.active(owner, side) || !notifications.current(level, false)) return;
                // Known vanilla source only. Suppress neighbor/shape callbacks until credit commits.
                boolean removed;
                try {
                    removed = level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                } catch (RuntimeException failure) {
                    restoreKnownAir(level, sourcePos, original);
                    throw failure;
                }
                if (!removed) { restoreKnownAir(level, sourcePos, original); return; }
                if (!notifications.current(level, true) || !credit.commit()) {
                    // A synchronous ownership change cannot leave both a removed source and rolled-back credit.
                    restoreKnownAir(level, sourcePos, original);
                    return;
                }
            }
            // The complete known notification closure was revalidated after the quiet
            // world edit. Credit commit only writes its owned tank/mask and loaded chunk
            // dirty bit, so no external callback can invalidate it before this dispatch.
            // Replay the ORIGINAL vanilla neighbor + indirect/direct shape semantics.
            level.markAndNotifyBlock(sourcePos, PumpCoverHosts.loadedChunk(level, sourcePos),
                original, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL, 512);
            return;
        }
    }

    /** Exact baseline environment, not reflective inspection of a mutable private registry. */
    static boolean knownSourceEnvironment(java.util.Set<String> mods) {
        return mods.equals(java.util.Set.of("minecraft", "neoforge", "gt6modern"));
    }
    private static boolean knownSourceEnvironment() {
        var mods = net.neoforged.fml.ModList.get();
        return mods != null && knownSourceEnvironment(mods.getMods().stream()
            .map(info -> info.getModId()).collect(java.util.stream.Collectors.toSet()));
    }

    /** Only these exact reviewed vanilla identities have stable synchronous shape/neighbor behavior. */
    static boolean stableNotificationBlock(BlockState state) {
        return state.is(Blocks.AIR) || state.is(Blocks.CAVE_AIR) || state.is(Blocks.VOID_AIR)
            || state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE) || state.is(Blocks.DIRT)
            || state.is(Blocks.BEDROCK) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.GLASS)
            || state.is(Blocks.REDSTONE_BLOCK) || state.is(Blocks.SOUL_SOIL) || state.is(Blocks.BLUE_ICE);
    }

    /**
     * Finite native-notification closure, not a radius heuristic or arbitrary block framework.
     * Only source AIR, its optional single support-lost lily, and the current pipe can change
     * state. Their six-neighbor callbacks/shapes are inspected. Vanilla liquid callbacks
     * must be read-only except for scheduling; all interaction reads are inspected as well.
     * Unknown blocks, another pipe, mutable liquid interactions or unavailable reads refuse
     * collection BEFORE a credit or source mutation. Mod-added event/interaction code is OPEN.
     */
    static NotificationPlan notificationPlan(ServerLevel level, BlockEntity owner,
            BlockPos sourcePos, BlockState original) {
        if (!knownSourceEnvironment() || !DrainCoverHosts.current(level, owner)) return null;
        var states = new java.util.HashMap<BlockPos, BlockState>();
        states.put(sourcePos.immutable(), original);
        BlockPos lily = sourcePos.above();
        BlockState above = capture(level, states, lily);
        if (above == null) return null;
        boolean fallingLily = original.is(Blocks.WATER) && above.is(Blocks.LILY_PAD);
        if (!fallingLily) lily = null;
        if (lily != null && !lilyEventQuiescent(level, lily)) return null;
        var centers = new java.util.ArrayList<BlockPos>();
        centers.add(sourcePos); centers.add(owner.getBlockPos());
        if (lily != null) centers.add(lily);
        var liquids = new java.util.HashSet<BlockPos>();
        if (original.is(Blocks.LAVA)) liquids.add(sourcePos); // quiet rollback invokes its onPlace too
        for (BlockPos center : centers) {
            for (Direction side : Direction.values()) {
                BlockPos position = center.relative(side);
                BlockState state = capture(level, states, position);
                if (state == null) return null;
                if (position.equals(sourcePos) || position.equals(lily)) continue;
                if (position.equals(owner.getBlockPos())) {
                    if (state.getBlock() != owner.getBlockState().getBlock()) return null;
                    continue;
                }
                if (state.is(Blocks.WATER) || state.is(Blocks.LAVA)) liquids.add(position.immutable());
                else if (!stableNotificationBlock(state)) return null;
            }
        }
        for (BlockPos liquid : liquids) {
            BlockState state = states.get(liquid);
            // Water has no built-in interaction callbacks. Lava's two official callbacks
            // read below and the five possible-flow neighbors; six reads is conservative.
            if (!state.is(Blocks.LAVA)) continue;
            boolean blueIce = false;
            for (Direction side : Direction.values()) {
                BlockPos read = liquid.relative(side);
                BlockState neighbor = capture(level, states, read);
                if (neighbor == null) return null;
                if (read.equals(sourcePos) || read.equals(lily)) continue; // becomes AIR
                if (side != Direction.DOWN && neighbor.is(Blocks.WATER)) return null;
                if (side != Direction.DOWN && neighbor.is(Blocks.BLUE_ICE)) blueIce = true;
                if (!read.equals(owner.getBlockPos()) && !stableNotificationBlock(neighbor)
                        && !neighbor.is(Blocks.WATER) && !neighbor.is(Blocks.LAVA)) return null;
            }
            if (blueIce && states.get(liquid.below()).is(Blocks.SOUL_SOIL)) return null;
        }
        if (!DrainCoverHosts.current(level, owner)) return null;
        return new NotificationPlan(sourcePos.immutable(), java.util.Map.copyOf(states), lily);
    }
    /**
     * Lily destruction posts BLOCK_DESTROY after its native drop/shape work. Its listener
     * callbacks can read beyond the local block closure (vibration rays and calibrated
     * sensor redstone chains). This finite stage admits only an entirely loaded dispatcher
     * envelope with NO registered listeners, including unrelated or stale registrations.
     * Inspect actual registries, never infer absence from the current block-entity map.
     * The public registry getter may allocate an empty registry inside an already loaded
     * chunk; it cannot materialize a block entity or load a chunk. isEmpty invokes neither
     * position-source nor listener callbacks. Production collection runs in pre-work,
     * never inside registry dispatch; neighbor callbacks only request a later pre-work.
     */
    static boolean lilyEventQuiescent(ServerLevel level, BlockPos lily) {
        int radius = net.minecraft.world.level.gameevent.GameEvent.BLOCK_DESTROY.value().notificationRadius();
        int minX = net.minecraft.core.SectionPos.blockToSectionCoord(lily.getX() - radius);
        int maxX = net.minecraft.core.SectionPos.blockToSectionCoord(lily.getX() + radius);
        int minY = net.minecraft.core.SectionPos.blockToSectionCoord(lily.getY() - radius);
        int maxY = net.minecraft.core.SectionPos.blockToSectionCoord(lily.getY() + radius);
        int minZ = net.minecraft.core.SectionPos.blockToSectionCoord(lily.getZ() - radius);
        int maxZ = net.minecraft.core.SectionPos.blockToSectionCoord(lily.getZ() + radius);
        // This is exactly GameEventDispatcher.post's event-derived section envelope,
        // not a guessed extra block/chunk radius. First prove all chunks available.
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++)
            if (level.getChunkSource().getChunkNow(x, z) == null) return false;
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) return false;
            for (int y = minY; y <= maxY; y++)
                if (!chunk.getListenerRegistry(y).isEmpty()) return false;
        }
        return true;
    }

    private static BlockState capture(ServerLevel level, java.util.Map<BlockPos, BlockState> states, BlockPos pos) {
        BlockState state = loadedState(level, pos);
        if (state != null) states.put(pos.immutable(), state);
        return state;
    }
    record NotificationPlan(BlockPos source, java.util.Map<BlockPos, BlockState> states, BlockPos lily) {
        boolean current(ServerLevel level, boolean removed) {
            if (!knownSourceEnvironment() || lily != null && !lilyEventQuiescent(level, lily)) return false;
            for (var entry : states.entrySet()) {
                BlockState expected = removed && entry.getKey().equals(source) ? Blocks.AIR.defaultBlockState() : entry.getValue();
                if (!expected.equals(loadedState(level, entry.getKey()))) return false;
            }
            return true;
        }
    }

    private static void restoreKnownAir(ServerLevel level, BlockPos pos, BlockState original) {
        BlockState current = loadedState(level, pos);
        if (original.equals(current)) return;
        if (!Blocks.AIR.defaultBlockState().equals(current)
                || !level.setBlock(pos, original, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)
                || !original.equals(loadedState(level, pos)))
            throw new IllegalStateException("Drain could not restore its known source after an aborted commit");
    }

    static boolean infiniteRiver(ServerLevel level, BlockPos pos) {
        if (pos.getY() < level.getSeaLevel() - 15 || pos.getY() > level.getSeaLevel()) return false;
        var biome = level.getBiome(pos);
        return biome.is(Biomes.RIVER) || biome.is(Biomes.FROZEN_RIVER);
    }

    static FluidStack surfaceWater(BlockState state) {
        Block river = Gt6Blocks.surfaceWaterBlock(NamespacedId.parse("gt6modern:riverwater"));
        if (river != null && state.is(river)) return new FluidStack(Fluids.WATER, 16000);
        for (String id : new String[] {"gt6modern:sea_water", "gt6modern:water_dirty"}) {
            Block block = Gt6Blocks.surfaceWaterBlock(NamespacedId.parse(id));
            if (block != null && state.is(block)) return new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), 16000);
        }
        return FluidStack.EMPTY;
    }

    static int fillFirst(BlockEntity owner, Direction side, FluidStack offered) {
        for (Direction input : new Direction[] {side, null}) {
            try (var credit = DrainCoverHosts.openTarget(owner, side, input)) {
                if (credit == null) continue;
                int accepted = credit.fill(offered, false);
                if (accepted > 0) return credit.commit() ? accepted : 0;
            }
        }
        return 0;
    }

    /** Called only by the actual pipe block's server walk-over callback. */
    public static void walkOver(ServerLevel level, BlockEntity owner, Entity entity) {
        if (!DrainCoverHosts.current(level, owner) || !DrainCoverHosts.active(owner, Direction.UP)
                || !entity.isAlive() || !PROFILE.entityDue(level.getServer().getTickCount())) return;
        FluidStack offered = entityFluid(entity);
        if (!offered.isEmpty()) fillFirst(owner, Direction.UP, offered);
    }

    static FluidStack entityFluid(Entity entity) {
        String id;
        int amount;
        if (entity.getClass() == Squid.class) { id = "gt6modern:squidink"; amount = 1; }
        else if (entity.getClass() == Slime.class) { id = "gt6modern:slime"; amount = PROFILE.slimeAmount(((Slime) entity).getSize()); }
        else if (entity.getClass() == MagmaCube.class) { id = "gt6modern:blaze"; amount = PROFILE.slimeAmount(((MagmaCube) entity).getSize()); }
        else return FluidStack.EMPTY;
        return new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), amount);
    }
}
