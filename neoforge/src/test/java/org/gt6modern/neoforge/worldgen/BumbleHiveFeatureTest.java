// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.core.worldgen.WorldgenHives;
import org.gt6modern.core.worldgen.WorldgenHives.HiveBiomeCategory;
import org.gt6modern.core.worldgen.WorldgenHives.HiveHost;
import org.gt6modern.core.worldgen.WorldgenHives.HiveSeed;
import org.gt6modern.neoforge.item.bumble.BumbleGeneData;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Focused behavior lock for the worldgen bumblehive feature helpers (G08 S5). */
class BumbleHiveFeatureTest {

    private static final RandomGenerator FIXED = new java.util.Random(42);

    @Test
    void hostClassificationMatchesLegacyOrder() {
        assertEquals(HiveHost.MYCELIUM, BumbleHiveFeature.classifyHost(Blocks.MYCELIUM.defaultBlockState()));
        assertEquals(HiveHost.RED_SAND, BumbleHiveFeature.classifyHost(Blocks.RED_SAND.defaultBlockState()));
        assertEquals(HiveHost.RED_SAND, BumbleHiveFeature.classifyHost(Blocks.RED_SANDSTONE.defaultBlockState()));
        assertEquals(HiveHost.SAND, BumbleHiveFeature.classifyHost(Blocks.SAND.defaultBlockState()));
        assertEquals(HiveHost.SAND, BumbleHiveFeature.classifyHost(Blocks.SANDSTONE.defaultBlockState()));
        assertEquals(HiveHost.GRAVEL_OR_ROCK, BumbleHiveFeature.classifyHost(Blocks.GRAVEL.defaultBlockState()));
        assertEquals(HiveHost.GRAVEL_OR_ROCK, BumbleHiveFeature.classifyHost(Blocks.STONE.defaultBlockState(), true));
        assertEquals(HiveHost.OTHER, BumbleHiveFeature.classifyHost(Blocks.STONE.defaultBlockState(), false));
        assertEquals(HiveHost.GRASS, BumbleHiveFeature.classifyHost(Blocks.GRASS_BLOCK.defaultBlockState()));
        assertEquals(HiveHost.DIRT, BumbleHiveFeature.classifyHost(Blocks.DIRT.defaultBlockState()));
        assertEquals(HiveHost.DIRT, BumbleHiveFeature.classifyHost(Blocks.PODZOL.defaultBlockState()));
        assertEquals(HiveHost.OTHER, BumbleHiveFeature.classifyHost(Blocks.SNOW.defaultBlockState()));
    }

    @Test
    void surfaceContactsAreSolidAndNeverWoodLeavesIce() {
        assertTrue(BumbleHiveFeature.isSurfaceContact(Blocks.STONE.defaultBlockState()));
        assertTrue(BumbleHiveFeature.isSurfaceContact(Blocks.GRASS_BLOCK.defaultBlockState()));
        assertFalse(BumbleHiveFeature.isSurfaceContact(Blocks.WATER.defaultBlockState()));
        assertFalse(BumbleHiveFeature.isSurfaceContact(Blocks.OAK_LEAVES.defaultBlockState(), false, true, false));
        assertFalse(BumbleHiveFeature.isSurfaceContact(Blocks.OAK_LOG.defaultBlockState(), true, false, false));
        assertFalse(BumbleHiveFeature.isSurfaceContact(Blocks.ICE.defaultBlockState(), false, false, true));
        assertFalse(BumbleHiveFeature.isSurfaceContact(Blocks.GLASS.defaultBlockState()));
    }

    @Test
    void biomeTagClassificationCoversTheSevenOverworldCategories() {
        assertTrue(BumbleHiveFeature.biomeCategories(
                tag -> tag == BumbleHiveFeature.HIVE_SHROOM).equals(List.of(HiveBiomeCategory.SHROOM)));
        assertTrue(BumbleHiveFeature.biomeCategories(
                tag -> tag == BumbleHiveFeature.HIVE_JUNGLE).contains(HiveBiomeCategory.JUNGLE));
        assertTrue(BumbleHiveFeature.biomeCategories(
                tag -> tag == BumbleHiveFeature.HIVE_FROZEN).contains(HiveBiomeCategory.FROZEN));
        assertTrue(BumbleHiveFeature.biomeCategories(
                tag -> tag == BumbleHiveFeature.HIVE_OCEAN_BEACH).contains(HiveBiomeCategory.OCEAN_BEACH));
        assertTrue(BumbleHiveFeature.biomeCategories(
                tag -> tag == BumbleHiveFeature.HIVE_LAKE).contains(HiveBiomeCategory.LAKE));
        assertTrue(BumbleHiveFeature.biomeCategories(
                tag -> tag == BumbleHiveFeature.HIVE_MAGICAL).contains(HiveBiomeCategory.MAGICAL));
        assertTrue(BumbleHiveFeature.biomeCategories(tag -> false).isEmpty());
    }

    @Test
    void caveHostsFollowLegacyWdStoneIncludingGtStoneLayers() {
        assertTrue(BumbleHiveFeature.isCaveHost(Blocks.STONE.defaultBlockState()));
        assertTrue(BumbleHiveFeature.isCaveHost(Blocks.OBSIDIAN.defaultBlockState()));
        assertFalse(BumbleHiveFeature.isCaveHost(Blocks.GRANITE.defaultBlockState()),
            "legacy stoneToNormalOres only contains vanilla stone meta 0");
        assertFalse(BumbleHiveFeature.isCaveHost(Blocks.DIRT.defaultBlockState()));
        var layers = org.gt6modern.neoforge.registration.Gt6Blocks.stoneLayerBlocks();
        assertTrue(BumbleHiveFeature.isCaveHost(layers.get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "granite")).get().defaultBlockState()),
            "legacy BlocksGT.stones are WD.stone hosts");
        assertFalse(BumbleHiveFeature.isCaveHost(layers.get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "cobble_granite")).get()
            .defaultBlockState()), "cobble variants are not BlocksGT.stones members");
        assertFalse(BumbleHiveFeature.isCaveHost(layers.get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "mossy_granite")).get()
            .defaultBlockState()), "mossy variants are not BlocksGT.stones members");
        assertFalse(BumbleHiveFeature.isCaveHost(layers.get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "deepslate_granite")).get()
            .defaultBlockState()), "deepslate variants are not BlocksGT.stones members");
        assertTrue(BumbleHiveFeature.isCaveHost(BuiltInRegistries.BLOCK.get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "prismarine_light"))
            .defaultBlockState()), "BlocksGT.PrismarineLight is a BlocksGT.stones member");
    }

    @Test
    void dayNightGenesSplitByDimensionLikeLegacyPlaceHive() {
        var desert = BumbleHiveFeature.dayNightGenes(true, true, true);
        assertFalse(desert.dayActive());
        assertTrue(desert.nightActive());
        var plains = BumbleHiveFeature.dayNightGenes(true, false, false);
        assertTrue(plains.dayActive());
        assertFalse(plains.nightActive());
        var nether = BumbleHiveFeature.dayNightGenes(false, false, true);
        assertFalse(nether.dayActive(),
            "non-Overworld uses the world clock, not the biome hotDry split");
        assertTrue(nether.nightActive());
        var end = BumbleHiveFeature.dayNightGenes(false, true, false);
        assertTrue(end.dayActive());
        assertFalse(end.nightActive());
        // Distinguishing inputs: a non-Overworld dimension must use worldDaytime, not hotDry.
        var nonOverworldDayHotDry = BumbleHiveFeature.dayNightGenes(false, true, true);
        assertTrue(nonOverworldDayHotDry.dayActive());
        assertFalse(nonOverworldDayHotDry.nightActive());
        var nonOverworldNightTemperate = BumbleHiveFeature.dayNightGenes(false, false, false);
        assertFalse(nonOverworldNightTemperate.dayActive());
        assertTrue(nonOverworldNightTemperate.nightActive());
    }

    @Test
    void worldDaytimeFollowsSkyDarkenBoundaryLikeLegacyIsDaytime() {
        // Legacy skylightSubtracted < 4: Overworld daytime, End sky darken 0 (day), Nether 11 (night).
        assertTrue(BumbleHiveFeature.worldDaytime(0));
        assertTrue(BumbleHiveFeature.worldDaytime(3));
        assertFalse(BumbleHiveFeature.worldDaytime(4));
        assertFalse(BumbleHiveFeature.worldDaytime(11));
    }

    @Test
    void skyExposedFollowsLegacyPrecipitationHeightWindow() {
        // Legacy placeHive: !hasNoSky && getPrecipitationHeight(x,z) <= y + 5.
        assertTrue(BumbleHiveFeature.skyExposed(true, 65, 65));
        assertTrue(BumbleHiveFeature.skyExposed(true, 70, 65),
            "four blocks of cover (height y+5) still count as open sky");
        assertTrue(BumbleHiveFeature.skyExposed(true, 64, 65));
        assertFalse(BumbleHiveFeature.skyExposed(true, 71, 65),
            "five blocks of cover (height y+6) must count as sheltered");
        assertFalse(BumbleHiveFeature.skyExposed(false, 65, 65),
            "a no-sky dimension never exposes the hive to the sky");
        assertFalse(BumbleHiveFeature.skyExposed(false, 0, 65));
    }

    @BeforeAll
    static void bindWaterFluidTag() {
        // The unit-test registry has no datapack tag binding (same pattern as
        // Gt6StoneLayerFeatureTest): bind the vanilla water fluid tag members.
        Map<TagKey<Fluid>, List<Holder<Fluid>>> tags = new java.util.HashMap<>();
        tags.put(FluidTags.WATER, List.of(
            BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER),
            BuiltInRegistries.FLUID.wrapAsHolder(Fluids.FLOWING_WATER)));
        BuiltInRegistries.FLUID.bindTags(tags);
    }

    @AfterAll
    static void unbindWaterFluidTag() {
        BuiltInRegistries.FLUID.bindTags(Map.of());
    }

    @Test
    void waterHostDetectionMatchesLegacyWater() {
        // FluidTags.WATER gate covers still and flowing water ({@code BlockWaterlike}).
        assertTrue(BumbleHiveFeature.isWaterHost(Blocks.WATER.defaultBlockState()));
        assertTrue(BumbleHiveFeature.isWaterHost(Blocks.WATER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 2)),
                "flowing water hosts the light-blue hive like legacy");
        assertFalse(BumbleHiveFeature.isWaterHost(Blocks.LAVA.defaultBlockState()));
        assertFalse(BumbleHiveFeature.isWaterHost(Blocks.SAND.defaultBlockState()));
        assertFalse(BumbleHiveFeature.isWaterHost(Blocks.STONE.defaultBlockState()));
    }

    @Test
    void stockedBeesCarrySpeciesGenesAndCombLikeLegacyPlaceHive() {
        BumbleGenes genes = BumbleGenes.generate(300, 0.5F, true, true, false, FIXED);
        HiveSeed seed = new HiveSeed(0x00FF00, 600);

        ItemStack princess = BumbleHiveFeature.beeStack(BumbleMeta.PRINCESS, seed.speciesId(), 1, genes);
        ItemStack drones = BumbleHiveFeature.beeStack(BumbleMeta.DRONE, seed.speciesId(),
            Math.max(1, genes.offspring()), genes);

        assertEquals(Gt6BumbleItems.PRINCESS.get(), princess.getItem());
        assertEquals(Gt6BumbleItems.DRONE.get(), drones.getItem());
        assertEquals(600, (int) princess.get(Gt6DataComponents.BUMBLE_SPECIES.get()));
        assertEquals(600, (int) drones.get(Gt6DataComponents.BUMBLE_SPECIES.get()));
        assertEquals(Boolean.FALSE, princess.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
        assertEquals(genes,
            princess.get(Gt6DataComponents.BUMBLE_GENES.get()).genes());
        assertTrue(genes.offspring() >= 1 && genes.offspring() <= 4);
        assertEquals(Math.max(1, genes.offspring()), drones.getCount());
        ItemStack comb = new ItemStack(
            Gt6BumbleCombs.item(seed.comb()), WorldgenHives.combCount(genes.workforce()));
        assertEquals(Gt6BumbleCombs.item(seed.comb()), comb.getItem());
        assertTrue(comb.getCount() >= 1);
        assertTrue(BumbleSpeciesCatalog.exists(seed.speciesId()));
    }

    @Test
    void generatedGenesStayWithinLegacyBounds() {
        for (int i = 0; i < 32; i++) {
            BumbleGenes genes = BumbleGenes.generate(295, 0.7F, true, true, false, FIXED);
            assertTrue(genes.offspring() >= 1 && genes.offspring() <= 4);
            assertTrue(genes.workforce() >= 1 && genes.workforce() <= 10000);
            assertTrue(genes.aggressiveness() >= 100 && genes.aggressiveness() <= 10000);
            assertTrue(genes.lifespan() >= 1200 && genes.lifespan() <= 144000);
        }
    }

}
