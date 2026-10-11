// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

import com.mojang.logging.LogUtils;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OreVeinCatalog;
import org.gt6modern.core.worldgen.OreVeinPlacement;
import org.gt6modern.core.worldgen.OreVeinPlacementPlanner;
import org.gt6modern.core.worldgen.OreVeinRegion;
import org.gt6modern.core.worldgen.SurfaceRockPlacement;
import org.gt6modern.core.worldgen.WorldgenLocation;
import org.gt6modern.core.worldgen.audit.WorldgenAuditBounds;
import org.gt6modern.core.worldgen.audit.WorldgenAuditPolicy;
import org.gt6modern.core.worldgen.audit.WorldgenDistributionAccumulator;
import org.gt6modern.core.worldgen.audit.WorldgenDistributionSnapshot;
import org.gt6modern.core.worldgen.audit.WorldgenAuditMode;
import org.gt6modern.core.worldgen.audit.WorldgenVeinIdentity;
import org.gt6modern.neoforge.worldgen.Gt6BedrockOreCatalogs;
import org.gt6modern.neoforge.worldgen.Gt6OreVeinCatalogs;
import org.gt6modern.neoforge.worldgen.WorldgenLocationAdapter;
import org.gt6modern.neoforge.block.SurfaceRockBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.slf4j.Logger;

/** Opt-in isolated-server scanner; normal game launches register no audit listener. */
public final class Gt6WorldgenAudit {
    public static final String FAILURE_FILE = "failure.txt";
    private static final Logger LOGGER = LogUtils.getLogger();

    private Gt6WorldgenAudit() {
    }

    public static void bootstrap() {
        WorldgenAuditRequest.fromEnvironment(System.getenv()).ifPresent(request -> {
            LOGGER.info(
                "GT6 worldgen audit enabled: mode={}, chunks=({}, {})-({}, {})",
                request.mode().serializedName(),
                request.minimumChunkX(),
                request.minimumChunkZ(),
                request.maximumChunkX(),
                request.maximumChunkZ()
            );
            NeoForge.EVENT_BUS.addListener(
                (ServerStartedEvent event) -> onServerStarted(event, request)
            );
        });
    }

    /**
     * GT6_REPLACEMENT-only narrow audit preparation: synchronously request
     * FEATURES for every coordinate in {@code bounds} expanded by one, in
     * ascending X (outer) then ascending Z (inner) order, before any FULL
     * request/scan runs. Each call is timed and reported individually.
     *
     * The traversal order is a fixed prepared order; this makes no claim
     * about arbitrary game exploration order.
     */
    static void prepareFeaturesInExpandedBounds(
        ServerLevel level,
        WorldgenAuditBounds bounds,
        List<WorldgenChunkTiming> preparationTimings
    ) {
        prepareFeaturesInExpandedBounds(
            bounds,
            (chunkX, chunkZ) -> {
                long started = System.nanoTime();
                level.getChunkSource().getChunk(
                    chunkX,
                    chunkZ,
                    ChunkStatus.FEATURES,
                    true
                );
                long nanos = System.nanoTime() - started;
                preparationTimings.add(new WorldgenChunkTiming(
                    chunkX,
                    chunkZ,
                    nanos,
                    0
                ));
            }
        );
    }

    /**
     * Ordered inclusive traversal of the bounds expanded by one chunk in
     * each direction. Exposed package-private as a pure callback driver so
     * the exact order can be asserted without any level or registry.
     */
    static void prepareFeaturesInExpandedBounds(
        WorldgenAuditBounds bounds,
        BiConsumer<Integer, Integer> preparationCallback
    ) {
        int minimumX = Math.addExact(bounds.minimumChunkX(), -1);
        int maximumX = Math.addExact(bounds.maximumChunkX(), 1);
        int minimumZ = Math.addExact(bounds.minimumChunkZ(), -1);
        int maximumZ = Math.addExact(bounds.maximumChunkZ(), 1);
        for (int chunkX = minimumX; chunkX <= maximumX; chunkX++) {
            for (int chunkZ = minimumZ; chunkZ <= maximumZ; chunkZ++) {
                preparationCallback.accept(chunkX, chunkZ);
            }
        }
    }

    private static void onServerStarted(
        ServerStartedEvent event,
        WorldgenAuditRequest request
    ) {
        try {
            // T127G-W-I2 (D100): the audit window dimension is
            // request-owned (overworld, the_nether or, since D122, the_end).
            ResourceKey<Level> dimensionKey;
            if (request.dimension().equals(WorldgenLocationAdapter.adapt(Level.NETHER.location()))) {
                dimensionKey = Level.NETHER;
            } else if (request.dimension().equals(WorldgenLocationAdapter.adapt(Level.END.location()))) {
                dimensionKey = Level.END;
            } else {
                dimensionKey = Level.OVERWORLD;
            }
            run(event.getServer().getLevel(dimensionKey), request);
        } catch (Throwable throwable) {
            LOGGER.error("GT6 worldgen audit failed", throwable);
            writeFailure(request.outputDirectory(), throwable);
        }
    }

    static void run(ServerLevel level, WorldgenAuditRequest request) throws Exception {
        if (level == null) {
            throw new IllegalStateException(
                "Dedicated server has no audited level for dimension "
                    + request.dimension()
            );
        }
        WorldgenAuditBounds bounds = request.bounds(
            level.getMinBuildHeight(),
            level.getMaxBuildHeight()
        );
        NamespacedId dimensionId = WorldgenLocationAdapter.adapt(
            level.dimension().location()
        );
        WorldgenDistributionAccumulator accumulator =
            new WorldgenDistributionAccumulator(
                request.mode(),
                level.getSeed(),
                dimensionId,
                request.configurationDigest(),
                bounds,
                request.yBandWidth()
            );
        Map<Block, NamespacedId> trackedBlocks = trackedBlocks();
        List<LevelChunk> generatedChunks = new ArrayList<>(bounds.chunkCount());
        List<Long> generationTimes = new ArrayList<>(bounds.chunkCount());
        List<WorldgenChunkTiming> timings = new ArrayList<>(bounds.chunkCount());
        List<WorldgenChunkTiming> preparationTimings = new ArrayList<>();
        List<SurfaceRockPlacement> surfaceRocks = new ArrayList<>();

        // Fixed-order audit-only preparation for the GT6 replacement lane.
        // Runs synchronously before any FULL request or scan.
        if (request.mode() == WorldgenAuditMode.GT6_REPLACEMENT) {
            prepareFeaturesInExpandedBounds(
                level,
                bounds,
                preparationTimings
            );
        }

        for (int chunkX = bounds.minimumChunkX(); chunkX <= bounds.maximumChunkX(); chunkX++) {
            for (int chunkZ = bounds.minimumChunkZ();
                 chunkZ <= bounds.maximumChunkZ();
                 chunkZ++) {
                long generationStarted = System.nanoTime();
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                long generationNanos = System.nanoTime() - generationStarted;
                generatedChunks.add(chunk);
                generationTimes.add(generationNanos);
            }
        }

        // A neighboring chunk may run a feature that writes across its own border.
        // Generate the complete bounded set before observing any final block state.
        for (int index = 0; index < generatedChunks.size(); index++) {
            LevelChunk chunk = generatedChunks.get(index);
            long scanStarted = System.nanoTime();
            scanChunk(
                level,
                chunk,
                bounds,
                trackedBlocks,
                accumulator,
                surfaceRocks
            );
            long scanNanos = System.nanoTime() - scanStarted;
            timings.add(new WorldgenChunkTiming(
                chunk.getPos().x,
                chunk.getPos().z,
                generationTimes.get(index),
                scanNanos
            ));
        }

        if (request.catalogId().isPresent()) {
            recordPlannedVeins(level, request, bounds, accumulator);
        }
        WorldgenDistributionSnapshot snapshot = accumulator.snapshot();
        SurfaceRockAuditReportWriter.write(request.outputDirectory(), surfaceRocks);
        List<String> violations = WorldgenAuditReportWriter.write(
            request.outputDirectory(),
            snapshot,
            timings,
            preparationTimings,
            SharedConstants.getCurrentVersion().getName(),
            ModList.get().getModContainerById(Gt6ModernCore.MOD_ID)
                .orElseThrow()
                .getModInfo()
                .getVersion()
                .toString()
        );
        if (!violations.isEmpty()) {
            throw new IllegalStateException(
                "Worldgen audit invariant failure: " + String.join(",", violations)
            );
        }
        LOGGER.info(
            "GT6 worldgen audit passed: mode={}, chunks={}, ores={}, surfaceRocks={}, digest={}",
            request.mode().serializedName(),
            bounds.chunkCount(),
            snapshot.observedOreBlocks(),
            surfaceRocks.size(),
            snapshot.deterministicDigest()
        );
    }

    private static void scanChunk(
        ServerLevel level,
        LevelChunk chunk,
        WorldgenAuditBounds bounds,
        Map<Block, NamespacedId> trackedBlocks,
        WorldgenDistributionAccumulator accumulator,
        List<SurfaceRockPlacement> surfaceRocks
    ) {
        int minimumX = chunk.getPos().getMinBlockX();
        int minimumZ = chunk.getPos().getMinBlockZ();
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int y = bounds.minimumBuildY(); y < bounds.maximumBuildYExclusive(); y++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                for (int localX = 0; localX < 16; localX++) {
                    int x = minimumX + localX;
                    int z = minimumZ + localZ;
                    target.set(x, y, z);
                    BlockState state = chunk.getBlockState(target);
                    if (state.getBlock() == Gt6Blocks.SURFACE_ROCK.get()) {
                        surfaceRocks.add(new SurfaceRockPlacement(
                            x,
                            y,
                            z,
                            SurfaceRockBlock.variant(state).payload()
                        ));
                    }
                    NamespacedId blockId = trackedBlocks.get(state.getBlock());
                    if (blockId == null) {
                        continue;
                    }
                    ResourceLocation biomeId = level.getBiome(target)
                        .unwrapKey()
                        .orElseThrow(() -> new IllegalStateException(
                            "Worldgen audit encountered an unregistered biome"
                        ))
                        .location();
                    accumulator.recordOre(
                        x,
                        y,
                        z,
                        blockId,
                        WorldgenLocationAdapter.adapt(biomeId)
                    );
                }
            }
        }
    }

    private static Map<Block, NamespacedId> trackedBlocks() {
        Map<Block, NamespacedId> blocks = new IdentityHashMap<>();
        for (NamespacedId id : WorldgenAuditPolicy.ALL_TRACKED_ORES) {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
                id.namespace(),
                id.path()
            );
            if (BuiltInRegistries.BLOCK.containsKey(location)) {
                blocks.put(BuiltInRegistries.BLOCK.get(location), id);
            }
        }
        return Map.copyOf(blocks);
    }

    private static void recordPlannedVeins(
        ServerLevel level,
        WorldgenAuditRequest request,
        WorldgenAuditBounds bounds,
        WorldgenDistributionAccumulator accumulator
    ) {
        ResourceLocation catalogLocation = request.catalogId().orElseThrow();
        Optional<OreVeinCatalog> plannedCatalog = resolvePlannedVeinCatalog(
            catalogLocation
        );
        if (plannedCatalog.isEmpty()) {
            // Bedrock-ore placement is already measured by the bounded block scan.
            // Unlike large veins, it has no region identity to add to the report.
            return;
        }
        OreVeinCatalog catalog = plannedCatalog.orElseThrow();
        int maximumSize = catalog.definitions().stream()
            .map(definition -> definition.horizontalSizeBlocks())
            .max(Comparator.naturalOrder())
            .orElseThrow();
        TreeSet<OreVeinRegion> regions = new TreeSet<>();
        for (int chunkX = bounds.minimumChunkX(); chunkX <= bounds.maximumChunkX(); chunkX++) {
            for (int chunkZ = bounds.minimumChunkZ();
                 chunkZ <= bounds.maximumChunkZ();
                 chunkZ++) {
                regions.addAll(OreVeinRegion.candidatesIntersectingChunk(
                    chunkX,
                    chunkZ,
                    maximumSize,
                    request.gridSpacingChunks()
                ));
            }
        }

        NamespacedId dimensionId = WorldgenLocationAdapter.adapt(
            level.dimension().location()
        );
        NamespacedId catalogId = WorldgenLocationAdapter.adapt(catalogLocation);
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos localBiomeSample = new BlockPos(
            bounds.minimumChunkX() * 16 + 8,
            level.getSeaLevel(),
            bounds.minimumChunkZ() * 16 + 8
        );
        WorldgenLocation location = WorldgenLocationAdapter.from(level, localBiomeSample);
        for (OreVeinRegion region : regions) {
            Optional<OreVeinPlacement> planned = OreVeinPlacementPlanner.plan(
                level.getSeed(),
                dimensionId,
                catalogId,
                region,
                catalog,
                location,
                request.gridSpacingChunks(),
                spawn.getX(),
                spawn.getZ()
            );
            planned.filter(placement -> intersectsBounds(placement, bounds)).ifPresent(
                placement -> accumulator.recordVein(new WorldgenVeinIdentity(
                    region.x(),
                    region.z(),
                    placement.definition().id(),
                    placement.identitySeed()
                ))
            );
        }
    }

    /**
     * Resolves the configured runtime catalog and returns it only when the
     * large-vein planner has region identities to record. Bedrock catalogs are
     * still validated fail-closed, but their placed blocks are the audit datum.
     */
    static Optional<OreVeinCatalog> resolvePlannedVeinCatalog(
        ResourceLocation catalogLocation
    ) {
        Optional<OreVeinCatalog> oreVeinCatalog = Gt6OreVeinCatalogs.find(
            catalogLocation
        );
        if (oreVeinCatalog.isPresent()) {
            if (!oreVeinCatalog.orElseThrow().isBiomeAgnostic()) {
                throw new IllegalStateException(
                    "Worldgen audit cannot safely evaluate biome-scoped catalogs yet"
                );
            }
            return oreVeinCatalog;
        }
        var bedrockOreCatalog = Gt6BedrockOreCatalogs.find(catalogLocation)
            .orElseThrow(() -> new IllegalStateException(
                "Worldgen audit catalog is not registered: " + catalogLocation
            ));
        if (!bedrockOreCatalog.isBiomeAgnostic()) {
            throw new IllegalStateException(
                "Worldgen audit cannot safely evaluate biome-scoped catalogs yet"
            );
        }
        return Optional.empty();
    }

    private static boolean intersectsBounds(
        OreVeinPlacement placement,
        WorldgenAuditBounds bounds
    ) {
        int minimumX = Math.multiplyExact(bounds.minimumChunkX(), 16);
        int minimumZ = Math.multiplyExact(bounds.minimumChunkZ(), 16);
        int maximumX = Math.addExact(
            Math.multiplyExact(Math.addExact(bounds.maximumChunkX(), 1), 16),
            -1
        );
        int maximumZ = Math.addExact(
            Math.multiplyExact(Math.addExact(bounds.maximumChunkZ(), 1), 16),
            -1
        );
        return placement.minimumX() <= maximumX
            && placement.maximumX() >= minimumX
            && placement.minimumZ() <= maximumZ
            && placement.maximumZ() >= minimumZ;
    }

    private static void writeFailure(Path outputDirectory, Throwable throwable) {
        try {
            Files.createDirectories(outputDirectory);
            StringWriter stack = new StringWriter();
            throwable.printStackTrace(new PrintWriter(stack));
            Files.writeString(
                outputDirectory.resolve(FAILURE_FILE),
                stack.toString(),
                StandardCharsets.UTF_8
            );
        } catch (Exception writeFailure) {
            LOGGER.error("Could not write GT6 worldgen audit failure report", writeFailure);
        }
    }
}
