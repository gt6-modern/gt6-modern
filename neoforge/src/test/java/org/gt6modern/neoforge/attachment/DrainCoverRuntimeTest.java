// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Unit registration/structural contracts; natural world behavior is authored in the three native files. */
class DrainCoverRuntimeTest {
    @Test void allFiniteProducedGtFluidsAlreadyHaveRealRegisteredIdentities() {
        for (String id : new String[]{"sea_water", "water_dirty", "squidink", "slime", "blaze"}) {
            var source = Gt6Fluids.source(FluidId.gt6Modern(id)).get();
            assertEquals(ResourceLocation.parse("gt6modern:" + id), BuiltInRegistries.FLUID.getKey(source));
            assertNotSame(Fluids.EMPTY, source);
        }
    }
    @Test void surfaceBlockIdentityIsExactAndRiverYieldsVanillaWater() {
        for (String id : new String[]{"riverwater", "sea_water", "water_dirty"}) {
            var block = Gt6Blocks.surfaceWaterBlock(NamespacedId.parse("gt6modern:" + id));
            assertNotNull(block);
            var offered = DrainCoverRuntime.surfaceWater(block.defaultBlockState());
            assertEquals(16000, offered.getAmount());
            assertSame(id.equals("riverwater") ? Fluids.WATER : Gt6Fluids.source(FluidId.gt6Modern(id)).get(), offered.getFluid());
        }
        assertTrue(DrainCoverRuntime.surfaceWater(Blocks.WATER.defaultBlockState()).isEmpty());
        assertTrue(DrainCoverRuntime.surfaceWater(Blocks.AIR.defaultBlockState()).isEmpty());
    }
    @Test void realCallbacksUseGlobalPhaseAndLoadedOnlyOriginalSourceCommit() throws Exception {
        String runtime = source("attachment/DrainCoverRuntime.java");
        assertTrue(runtime.contains("level.getServer().getTickCount()"));
        assertFalse(runtime.contains("getGameTime()"));
        assertFalse(runtime.contains("getCapability("));
        assertTrue(runtime.contains("PumpCoverHosts.loadedChunk(level, pos)"));
        assertTrue(runtime.contains("original.getFluidState().isSource()"));
        assertTrue(runtime.contains("notifications.current(level, false)"));
        assertTrue(runtime.contains("notifications.current(level, true)"));
        assertTrue(runtime.indexOf("credit.fill(offered, true)") < runtime.indexOf("level.setBlock(sourcePos"));
        assertTrue(runtime.indexOf("credit.commit()") < runtime.indexOf("level.markAndNotifyBlock("));
        assertTrue(runtime.contains("Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE"));
        for (String host : new String[]{"BronzeFluidPipe", "CatalogTransport"}) {
            String code = source("transport/" + host + "BlockEntity.java");
            int tick = code.indexOf("DrainCoverRuntime.tick(");
            assertTrue(tick > code.lastIndexOf("refreshAttachmentControl(level)", tick));
            assertEquals(1, code.split("DrainCoverRuntime.tick\\(", -1).length - 1);
            String block = source("transport/" + host + "Block.java");
            assertTrue(block.contains("DrainCoverRuntime.walkOver(server, owner, entity)"));
            assertTrue(block.contains("DrainCoverHosts.blockUpdated(server, owner)"));
        }
    }
    @Test void exactEntityClassesCannotMatchGlowSquidOrCompatibilitySubclasses() throws Exception {
        String code = source("attachment/DrainCoverRuntime.java");
        assertTrue(code.contains("entity.getClass() == Squid.class"));
        assertTrue(code.contains("entity.getClass() == Slime.class"));
        assertTrue(code.contains("entity.getClass() == MagmaCube.class"));
        assertFalse(code.contains("instanceof Squid"));
        assertFalse(code.contains("instanceof Slime"));
    }
    @Test void sourceDeletionRequiresTheExactReviewedModEnvironment() {
        var baseline = java.util.Set.of("minecraft", "neoforge", "gt6modern");
        assertTrue(DrainCoverRuntime.knownSourceEnvironment(baseline));
        assertFalse(DrainCoverRuntime.knownSourceEnvironment(java.util.Set.of("minecraft", "neoforge", "gt6modern", "other")));
        assertFalse(DrainCoverRuntime.knownSourceEnvironment(java.util.Set.of("minecraft", "gt6modern")));
        assertFalse(DrainCoverRuntime.knownSourceEnvironment(java.util.Set.of()));
    }
    @Test void finiteNotificationWhitelistNeverGuessesThatEverySolidIsInert() {
        for (var block : java.util.List.of(Blocks.AIR, Blocks.CAVE_AIR, Blocks.VOID_AIR, Blocks.STONE,
                Blocks.COBBLESTONE, Blocks.DIRT, Blocks.BEDROCK, Blocks.OBSIDIAN, Blocks.GLASS,
                Blocks.REDSTONE_BLOCK, Blocks.SOUL_SOIL, Blocks.BLUE_ICE))
            assertTrue(DrainCoverRuntime.stableNotificationBlock(block.defaultBlockState()));
        for (var block : java.util.List.of(Blocks.SAND, Blocks.OAK_DOOR, Blocks.REDSTONE_WIRE, Blocks.REPEATER,
                Blocks.CHEST, Blocks.LILY_PAD, Blocks.WATER, Blocks.LAVA))
            assertFalse(DrainCoverRuntime.stableNotificationBlock(block.defaultBlockState()));
    }
    @Test void rainUsesHostClimateAndLoadedColumnHeightNotFrontSnowTemperature() throws Exception {
        String runtime = source("attachment/DrainCoverRuntime.java");
        assertTrue(runtime.contains("level.getBiome(owner.getBlockPos()).value()"));
        assertTrue(runtime.contains("biome.getBaseTemperature()"));
        assertTrue(runtime.contains("dimensionType().hasSkyLight()"));
        assertTrue(runtime.contains("Heightmap.Types.MOTION_BLOCKING"));
        assertFalse(runtime.contains("isRainingAt("));
        assertFalse(runtime.contains("getPrecipitationAt("));
    }
    @Test void lilyGuardUsesActualDispatcherEnvelopeAndRegistriesWithoutInvokingListeners() throws Exception {
        String runtime = source("attachment/DrainCoverRuntime.java");
        int start = runtime.indexOf("static boolean lilyEventQuiescent(");
        int end = runtime.indexOf("private static BlockState capture(", start);
        assertTrue(start >= 0 && end > start);
        String guard = runtime.substring(start, end);
        assertTrue(guard.contains("GameEvent.BLOCK_DESTROY.value().notificationRadius()"));
        for (String coordinate : java.util.List.of("X", "Y", "Z")) {
            assertTrue(guard.contains("lily.get" + coordinate + "() - radius"));
            assertTrue(guard.contains("lily.get" + coordinate + "() + radius"));
        }
        assertTrue(guard.contains("getChunkNow(x, z)"));
        assertTrue(guard.contains("!chunk.getListenerRegistry(y).isEmpty()"));
        assertFalse(guard.contains("getBlockEntity("));
        assertFalse(guard.contains("getChunk("));
        assertFalse(guard.contains("handleGameEvent("));
        assertFalse(guard.contains("getListenerSource("));
        assertTrue(runtime.contains("lily != null && !lilyEventQuiescent(level, lily)"));
    }
    private static String source(String path) throws Exception {
        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.exists(root.resolve("AGENTS.md"))) root = root.getParent();
        assertNotNull(root);
        return Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/" + path));
    }
}
