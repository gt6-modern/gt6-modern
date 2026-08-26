// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.FluidSpringDefinition;
import org.gt6modern.core.worldgen.NetherLavaSprings;
import org.junit.jupiter.api.Test;

class Gt6NetherLavaSpringFeatureTest {
    @Test
    void onlyTheNetherDimensionIsAccepted() {
        assertTrue(Gt6NetherLavaSpringFeature.supportsDimension(Level.NETHER));
        assertFalse(Gt6NetherLavaSpringFeature.supportsDimension(Level.OVERWORLD));
        assertFalse(Gt6NetherLavaSpringFeature.supportsDimension(Level.END));
    }

    @Test
    void floorGateReadsOnlyTheChunkCenterAtMinimumBuildHeight() {
        FakeAccess access = new FakeAccess();
        access.bedrock = true;

        assertTrue(Gt6NetherLavaSpringFeature.hasBedrockFloor(access, 16, -32, -64));
        assertEquals("24,-64,-24", access.lastBedrockRead);
        assertEquals(1, access.bedrockReads);

        access.bedrock = false;
        assertFalse(Gt6NetherLavaSpringFeature.hasBedrockFloor(access, 16, -32, -64));
    }

    @Test
    void probabilityIsOneInOneHundredWithOneDraw() {
        FixedRandom hit = new FixedRandom(0);
        assertTrue(Gt6NetherLavaSpringFeature.passesProbability(hit, 100));
        assertEquals(1, hit.draws);
        assertEquals(100, hit.lastBound);

        FixedRandom miss = new FixedRandom(99);
        assertFalse(Gt6NetherLavaSpringFeature.passesProbability(miss, 100));
        assertEquals(1, miss.draws);
        assertEquals(100, miss.lastBound);
    }

    @Test
    void bodyAndNetherrackSealUseTheExactShrinkingFloorFootprint() {
        FakeAccess access = new FakeAccess();
        BlockState lava = Blocks.LAVA.defaultBlockState();

        assertTrue(Gt6NetherLavaSpringFeature.placeBody(
            access, 0, 15, 0, 15, 0, lava
        ));

        assertEquals(556, access.bodyWrites);
        assertEquals(812, access.sealWrites);
        assertEquals(556, access.finalBlocks.values().stream()
            .filter("lava"::equals).count());
        assertEquals(256, access.finalBlocks.values().stream()
            .filter("netherrack"::equals).count());
        assertEquals("netherrack", access.finalBlocks.get("0,1,0"));
        assertEquals("lava", access.finalBlocks.get("1,1,1"));
        assertEquals("netherrack", access.finalBlocks.get("6,7,6"));
        assertNull(access.finalBlocks.get("5,7,5"));
        assertTrue(access.finalBlocks.keySet().stream().noneMatch(key -> key.contains("deepslate")));
    }

    @Test
    void unwritableOrFailedBodyWritesReturnFalse() {
        FakeAccess unwritable = new FakeAccess();
        unwritable.writable = false;
        assertFalse(Gt6NetherLavaSpringFeature.placeBody(
            unwritable, 0, 15, 0, 15, 0, Blocks.LAVA.defaultBlockState()
        ));
        assertTrue(unwritable.finalBlocks.isEmpty());

        FakeAccess failed = new FakeAccess();
        failed.bodyWriteSucceeds = false;
        assertFalse(Gt6NetherLavaSpringFeature.placeBody(
            failed, 0, 15, 0, 15, 0, Blocks.LAVA.defaultBlockState()
        ));
    }

    @Test
    void bodyLookupAcceptsOnlyTheConfiguredVanillaLavaIdentity() {
        assertSame(
            Blocks.LAVA,
            Gt6NetherLavaSpringFeature.resolveBodyBlock(NetherLavaSprings.LAVA)
        );
        FluidSpringDefinition unknownVanilla = spring(
            NamespacedId.parse("minecraft:water")
        );
        assertNull(Gt6NetherLavaSpringFeature.resolveBodyBlock(unknownVanilla));
        FluidSpringDefinition unknownGt6 = spring(
            NamespacedId.parse("gt6modern:not_registered")
        );
        assertNull(Gt6NetherLavaSpringFeature.resolveBodyBlock(unknownGt6));
    }

    private static FluidSpringDefinition spring(NamespacedId bodyBlock) {
        FluidId lava = new FluidId("minecraft", "lava");
        return new FluidSpringDefinition(
            "fixture", 100, lava, bodyBlock, lava, 500, 1
        );
    }

    private static final class FixedRandom extends Random {
        private final int value;
        private int draws;
        private int lastBound;

        private FixedRandom(int value) {
            this.value = value;
        }

        @Override
        public int nextInt(int bound) {
            draws++;
            lastBound = bound;
            return value;
        }
    }

    private static final class FakeAccess
            implements Gt6NetherLavaSpringFeature.LavaPlacementAccess {
        private boolean bedrock;
        private boolean writable = true;
        private boolean bodyWriteSucceeds = true;
        private int bedrockReads;
        private String lastBedrockRead;
        private int sealWrites;
        private int bodyWrites;
        private final Map<String, String> finalBlocks = new HashMap<>();

        @Override
        public boolean isBedrock(int x, int y, int z) {
            bedrockReads++;
            lastBedrockRead = key(x, y, z);
            return bedrock;
        }

        @Override
        public boolean isSolid(int x, int y, int z) {
            return false;
        }

        @Override
        public boolean canWrite(int x, int y, int z) {
            return writable;
        }

        @Override
        public boolean setNetherrack(int x, int y, int z) {
            sealWrites++;
            finalBlocks.put(key(x, y, z), "netherrack");
            return true;
        }

        @Override
        public boolean setBody(int x, int y, int z, BlockState bodyState) {
            bodyWrites++;
            if (bodyWriteSucceeds) {
                finalBlocks.put(key(x, y, z), "lava");
            }
            return bodyWriteSucceeds;
        }

        private static String key(int x, int y, int z) {
            return x + "," + y + "," + z;
        }
    }
}
