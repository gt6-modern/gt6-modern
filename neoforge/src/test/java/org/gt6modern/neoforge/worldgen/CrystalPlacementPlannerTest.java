// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Differential and mutation-sensitive tests for the production planner; the oracle intentionally does not call it. */
final class CrystalPlacementPlannerTest {
    @Test void gateTrueConsumesNoFurtherDraws() {
        ScriptedRandom random = new ScriptedRandom(true);
        assertFalse(run(new Grid(), random));
        assertEquals(0, random.bounds.size());
    }

    @Test void waterlinePreincrementThresholdAndCeilingAreFailClosed() {
        Grid threshold = new Grid(); threshold.rock(0, 41, 0);
        assertFalse(run(threshold, new ScriptedRandom(false, 0, 0)));
        Grid accepted = new Grid(); accepted.rock(0, 42, 0);
        assertTrue(run(accepted, new ScriptedRandom(false, 0, 0)));
        assertTrue(accepted.crystals.containsKey(key(0, 41, 0)));
        Grid ceiling = new Grid();
        assertFalse(CrystalPlacementPlanner.place(ceiling, 0, 0, 0, 32, 7L, new ScriptedRandom(false, 0, 0)));
    }

    @Test void rejectsNetherBrickAndNonRockWithoutGrowth() {
        Grid brick = new Grid(); brick.nonRock(0, 42, 0);
        assertFalse(run(brick, new ScriptedRandom(false, 0, 0)));
        Grid nonRock = new Grid(); nonRock.nonRock(0, 42, 0);
        assertFalse(run(nonRock, new ScriptedRandom(false, 0, 0)));
    }

    @Test void seedWriteFailureConsumesNoGrowth() {
        Grid grid = new Grid(); grid.rock(0, 42, 0); grid.allowWrites = false;
        ScriptedRandom random = new ScriptedRandom(false, 0, 0);
        assertFalse(run(grid, random));
        assertEquals(List.of(16, 16), random.bounds);
    }

    @Test void traceMatchesIndependentLegacyOracleAcrossSeedsAndChunks() {
        for (long seed : List.of(-99L, 0L, 77L, 602214076000L)) for (int chunk : List.of(-2, 0, 7)) {
            Random productionRandom = new Random(Gt6NetherRacksFeature.chunkSeed(seed,
                org.gt6modern.core.registry.NamespacedId.parse("minecraft:the_nether"),
                org.gt6modern.core.registry.NamespacedId.parse("gt6modern:nether_crystals"), chunk, -chunk));
            Random oracleRandom = new Random(Gt6NetherRacksFeature.chunkSeed(seed,
                org.gt6modern.core.registry.NamespacedId.parse("minecraft:the_nether"),
                org.gt6modern.core.registry.NamespacedId.parse("gt6modern:nether_crystals"), chunk, -chunk));
            Grid actual = column(chunk * 16, -chunk * 16); Grid expected = column(chunk * 16, -chunk * 16);
            assertEquals(legacy(expected, chunk * 16, -chunk * 16, seed, oracleRandom),
                CrystalPlacementPlanner.place(actual, chunk * 16, -chunk * 16, 0, 128, seed, productionRandom));
            assertEquals(expected.crystals, actual.crystals, "seed=" + seed + " chunk=" + chunk);
        }
    }

    @Test void allFamilyVariantsAndAllSixDirectionsCountAsNeighbors() {
        for (int variant = 0; variant < 12; variant++) for (int[] d : List.of(new int[]{1,0,0},new int[]{-1,0,0},new int[]{0,1,0},new int[]{0,-1,0},new int[]{0,0,1},new int[]{0,0,-1})) {
            Grid grid = new Grid(); grid.rock(0, 42, 0); grid.crystals.put(key(2 + d[0], 40 + d[1], d[2]), variant);
            run(grid, new ScriptedRandom(false, 0, 0, 2, 0, 1, 0, 0));
            assertTrue(grid.crystals.containsKey(key(0, 41, 0)), "variant=" + variant + " crystals=" + grid.crystals);
        }
        Grid two = new Grid(); two.rock(0, 42, 0); two.crystals.put(key(3,40,0),0); two.crystals.put(key(1,40,0),1);
        assertTrue(run(two, new ScriptedRandom(false, 0, 0, 2, 0, 1, 0, 0)));
        assertEquals(3, two.crystals.size(), "seed plus pre-existing family; no growth at two-neighbor targets");
    }

    @Test void fixedChunkSeedVectorsAreStableAndDimensionFeatureScoped() {
        long a = Gt6NetherRacksFeature.chunkSeed(1234L, org.gt6modern.core.registry.NamespacedId.parse("minecraft:the_nether"), org.gt6modern.core.registry.NamespacedId.parse("gt6modern:nether_crystals"), -3, 9);
        long b = Gt6NetherRacksFeature.chunkSeed(1234L, org.gt6modern.core.registry.NamespacedId.parse("minecraft:overworld"), org.gt6modern.core.registry.NamespacedId.parse("gt6modern:nether_crystals"), -3, 9);
        long c = Gt6NetherRacksFeature.chunkSeed(1234L, org.gt6modern.core.registry.NamespacedId.parse("minecraft:the_nether"), org.gt6modern.core.registry.NamespacedId.parse("gt6modern:nether_racks"), -3, 9);
        assertNotEquals(a, b); assertNotEquals(a, c); assertEquals(a, Gt6NetherRacksFeature.chunkSeed(1234L, org.gt6modern.core.registry.NamespacedId.parse("minecraft:the_nether"), org.gt6modern.core.registry.NamespacedId.parse("gt6modern:nether_crystals"), -3, 9));
    }

    private static boolean run(Grid grid, Random random) { return CrystalPlacementPlanner.place(grid, 0, 0, 0, 128, 9L, random); }
    private static Grid column(int x, int z) { Grid grid = new Grid(); grid.rock(x, 42, z); return grid; }
    private static String key(int x, int y, int z) { return x + ":" + y + ":" + z; }
    private static boolean legacy(Grid g, int minX, int minZ, long seed, Random r) {
        if (r.nextBoolean()) return false; int x=minX+r.nextInt(16), z=minZ+r.nextInt(16), y=31;
        while (++y < 128 && g.isAir(x,y,z)); if (y >= 128 || !g.isRockContact(x,y,z) || y-1-10 < 31) return false;
        int v = new org.gt6modern.core.worldgen.StoneLayerNoise(seed,-1).index(x/2,360,z/2,12);
        if (!g.canWrite(x,y-1,z) || !g.setCrystal(x,y-1,z,v)) return false;
        for (int i=0;i<1500;i++) { int tx=x+r.nextInt(8)-r.nextInt(8), ty=y-1-r.nextInt(12), tz=z+r.nextInt(8)-r.nextInt(8); if (ty>=0 && ty<128 && g.isAir(tx,ty,tz) && neighbors(g,tx,ty,tz)==1 && g.canWrite(tx,ty,tz)) g.setCrystal(tx,ty,tz,v); }
        return true;
    }
    private static int neighbors(Grid g,int x,int y,int z) { int n=0; for(int[] d:List.of(new int[]{1,0,0},new int[]{-1,0,0},new int[]{0,1,0},new int[]{0,-1,0},new int[]{0,0,1},new int[]{0,0,-1})) if(g.isCrystal(x+d[0],y+d[1],z+d[2]))n++; return n; }
    private static final class ScriptedRandom extends Random { final boolean gate; final int[] values; int i; final List<Integer> bounds=new ArrayList<>(); ScriptedRandom(boolean gate,int... values){this.gate=gate;this.values=values;} @Override public boolean nextBoolean(){return gate;} @Override public int nextInt(int bound){bounds.add(bound);return i<values.length ? Math.floorMod(values[i++],bound):0;} }
    private static final class Grid implements CrystalPlacementAccess { final Map<String,Integer> crystals=new HashMap<>(); final Map<String,Boolean> rock=new HashMap<>(); boolean allowWrites=true; void rock(int x,int y,int z){rock.put(key(x,y,z),true);} void nonRock(int x,int y,int z){rock.put(key(x,y,z),false);} public boolean isAir(int x,int y,int z){return !rock.containsKey(key(x,y,z))&&!crystals.containsKey(key(x,y,z));} public boolean isRockContact(int x,int y,int z){return rock.getOrDefault(key(x,y,z),false);} public boolean canWrite(int x,int y,int z){return allowWrites;} public boolean setCrystal(int x,int y,int z,int v){if(!allowWrites)return false; crystals.put(key(x,y,z),v);return true;} public boolean isCrystal(int x,int y,int z){return crystals.containsKey(key(x,y,z));} }
}
