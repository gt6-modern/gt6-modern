// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import org.gt6modern.neoforge.block.SurfaceRockBlock;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlock;
import org.junit.jupiter.api.Test;

class Gt6BlocksTest {
    // Derived from the ORE_FORMS material families since T127G task 4 (D089):
    // families x (stone + deepslate) host variants; since T127G task 6 (D092)
    // the small-ore catalog primaries also carry small_ host variants — no
    // hand-maintained list.
    private static final Set<String> ORE_PATHS =
        StarterOreBlockFamilies.entries().stream()
            .flatMap(family -> java.util.stream.Stream.concat(
                java.util.stream.Stream.concat(
                    java.util.stream.Stream.of(
                        family.stoneId().getPath(), family.deepslateId().getPath()
                    ),
                    family.smallOreIds().stream().map(ResourceLocation::getPath)
                ),
                // T127G-W-I2 (D100): netherrack normal carriers.
                java.util.stream.Stream.concat(
                    family.hasNetherrackOre()
                        ? java.util.stream.Stream.of(family.netherrackOreId().getPath())
                        : java.util.stream.Stream.empty(),
                    // T127G-W-END (D122; renumbers the void predeclared
                    // D103): endstone normal carriers (the endstone small
                    // carriers already ride smallOreIds).
                    family.hasEndStoneOre()
                        ? java.util.stream.Stream.of(family.endStoneOreId().getPath())
                        : java.util.stream.Stream.empty()
                )
            ))
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

    @Test
    void onlyStarterElementOreVariantsBecomeBlocks() {
        var expectedOrePaths = new java.util.TreeSet<>(ORE_PATHS);
        StarterOreBlockFamilies.entries().stream()
            .flatMap(family -> family.sedimentOreIds().stream())
            .map(ResourceLocation::getPath).forEach(expectedOrePaths::add);
        assertEquals(
            expectedOrePaths,
            Gt6Blocks.oreBlocks().keySet().stream()
                .map(ResourceLocation::getPath)
                .collect(java.util.stream.Collectors.toUnmodifiableSet())
        );
        // D100 (W-I2): +10 new-family hosts, +38 netherrack normal, +36
        // netherrack small carriers (Efrine/Niter already existed).
        // D122 (W-END): +10 family hosts (4 End materials + platinum),
        // +9 endstone small, +14 endstone normal carriers.
        // The merged reviewed slices produce 122 alternate-host families and
        // 920 total host-aware ore blocks after the three colour Jasper families;
        // P12-F02 adds eight carriers for four reviewed ORE_FORMS byproducts.
        assertEquals(expectedOrePaths.size(), Gt6Blocks.oreBlocks().size());

        // Spot anchors of every batch: T103 metals, D087 coal family, D088 W-A1,
        // D089 task 4 gems/minerals/bulk vein-role metals, D091 bedrock ores,
        // D092 small ores, D096 inline-site primaries.
        for (String anchor : new String[] {
            "copper_ore", "deepslate_tin_ore",
            "jade_ore", "deepslate_onyx_red_ore", "small_onyx_black_ore",
            "coal_ore", "deepslate_oil_shale_ore",
            "bauxite_ore", "deepslate_ilmenite_ore",
            "diamond_ore", "deepslate_thorium_ore", "ruby_ore",
            "deepslate_garnierite_ore", "silver_ore", "deepslate_rutile_ore",
            "deepslate_cassiterite_ore", "deepslate_hematite_ore",
            "small_malachite_ore", "deepslate_small_pyrite_ore",
            "small_sulfur_ore", "small_zinc_ore", "deepslate_small_bismuth_ore",
            "stannite_ore", "deepslate_kesterite_ore", "tantalite_ore",
            "deepslate_columbite_ore", "sapphire_ore",
            "efrine_ore", "deepslate_efrine_ore",
            "potassium_nitrate_ore", "deepslate_potassium_nitrate_ore",
            "brown_aventurine_ore", "deepslate_small_green_aventurine_ore",
            "netherrack_small_niter_ore", "netherrack_small_efrine_ore",
            "netherrack_small_cinnabar_ore",
            "gravel_small_copper_ore", "sand_small_copper_ore",
            "gravel_small_efrine_ore", "sand_small_endium_ore",
            "gravel_small_ferberite_ore", "sand_small_ferberite_ore",
            "red_jasper_ore", "deepslate_small_red_jasper_ore",
            "gravel_small_ocean_jasper_ore", "sand_small_rainforest_jasper_ore",
            "blue_jasper_ore", "deepslate_small_green_jasper_ore",
            "sand_small_yellow_jasper_ore",
            // T127G-W-I2 (D100): netherrack normal + duplicated bedrock slice.
            "netherrack_diamond_ore", "netherrack_chalcopyrite_ore",
            "netherrack_glowstone_ore", "netherrack_firestone_ore",
            "netherrack_small_gold_ore"
        }) {
            org.junit.jupiter.api.Assertions.assertTrue(
                ORE_PATHS.contains(anchor),
                "Missing expected ore block: " + anchor
            );
        }
        assertThrows(UnsupportedOperationException.class, Gt6Blocks.oreBlocks()::clear);
    }

    @Test
    void alternateSmallOreFamiliesHaveExactCountsOrderAndPhysicalProperties() {
        var families = StarterOreBlockFamilies.entries();
        assertEquals(130, families.stream()
            .filter(StarterOreBlockFamilies.Family::hasGravelSmallOre).count());
        assertEquals(130, families.stream()
            .filter(StarterOreBlockFamilies.Family::hasSandSmallOre).count());
        assertEquals(39, families.stream()
            .filter(StarterOreBlockFamilies.Family::hasNetherrackSmallOre).count());
        assertEquals(9, families.stream()
            .filter(StarterOreBlockFamilies.Family::hasEndStoneSmallOre).count());

        StarterOreBlockFamilies.Family cooperite = families.stream()
            .filter(family -> family.material().id().value().path().equals("cooperite"))
            .findFirst().orElseThrow();
        assertEquals(List.of(
            id("gravel_small_cooperite_ore"),
            id("sand_small_cooperite_ore"),
            id("netherrack_small_cooperite_ore"),
            id("end_stone_small_cooperite_ore")
        ), cooperite.smallOreIds(), "stable host enumeration order");

        assertSmallOreProperties(
            "gravel_small_copper_ore", 0.6F, 0.8F, SoundType.GRAVEL, true
        );
        assertSmallOreProperties(
            "sand_small_copper_ore", 0.4F, 0.6F, SoundType.SAND, true
        );
        assertSmallOreProperties(
            "gravel_small_opal_ore", 0.6F, 0.8F, SoundType.GRAVEL, true
        );
        assertSmallOreProperties(
            "sand_small_amazonite_ore", 0.4F, 0.6F, SoundType.SAND, true
        );
        assertSmallOreProperties(
            "netherrack_small_niter_ore", 0.5F, 0.5F, SoundType.STONE, false
        );
        assertSmallOreProperties(
            "end_stone_small_endium_ore", 1.0F, 2.0F, SoundType.STONE, false
        );
    }

    @Test
    void everyStarterOreBlockHasAnExplosionSafeSelfDropTable() throws Exception {
        for (String path : ORE_PATHS) {
            String resource = "data/gt6modern/loot_table/blocks/" + path + ".json";
            try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
                if (input == null) {
                    throw new AssertionError("Missing loot table: " + resource);
                }
                String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                org.junit.jupiter.api.Assertions.assertTrue(
                    json.contains("\"name\": \"gt6modern:" + path + "\"")
                );
                org.junit.jupiter.api.Assertions.assertTrue(
                    json.contains("\"condition\": \"minecraft:survives_explosion\"")
                );
            }
        }
    }

    @Test
    void everyNetherrackCarrierUsesTheLegacyHostStrength() {
        Set<ResourceLocation> normalNetherrack = StarterOreBlockFamilies.entries().stream()
            .filter(StarterOreBlockFamilies.Family::hasNetherrackOre)
            .map(StarterOreBlockFamilies.Family::netherrackOreId)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        Set<ResourceLocation> smallNetherrack = StarterOreBlockFamilies.entries().stream()
            .filter(StarterOreBlockFamilies.Family::hasNetherrackSmallOre)
            .map(StarterOreBlockFamilies.Family::netherrackSmallId)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

        assertEquals(38, normalNetherrack.size());
        assertEquals(39, smallNetherrack.size());
        java.util.stream.Stream.concat(
            normalNetherrack.stream(), smallNetherrack.stream()
        ).forEach(id -> {
            var block = Gt6Blocks.oreBlocks().get(id).get();
            assertEquals(0.5F, block.defaultDestroyTime(), id.toString());
            assertEquals(0.5F, block.getExplosionResistance(), id.toString());
        });
    }

    @Test
    void stoneAndDeepslateCarrierSentinelsKeepTheirSeparateStrengths() {
        for (String path : new String[] {
            "small_copper_ore", "deepslate_small_copper_ore"
        }) {
            var block = Gt6Blocks.oreBlocks().get(id(path)).get();
            assertEquals(1.0F, block.defaultDestroyTime(), path);
            assertEquals(1.0F, block.getExplosionResistance(), path);
        }
        // T127G-W-D3: sulfur/lignite are layer identities with Granite as
        // their host; they must not create fictitious stone-layer blocks.
        assertFalse(Gt6Blocks.stoneLayerBlocks().containsKey(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "sulfur")
        ));
        assertFalse(Gt6Blocks.stoneLayerBlocks().containsKey(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "lignite")
        ));
        assertFalse(Gt6Blocks.stoneLayerBlocks().containsKey(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "potassium_nitrate")
        ));
        for (String path : new String[] {
            "copper_ore", "deepslate_copper_ore"
        }) {
            var block = Gt6Blocks.oreBlocks().get(id(path)).get();
            assertEquals(3.0F, block.defaultDestroyTime(), path);
            assertEquals(3.0F, block.getExplosionResistance(), path);
        }
    }

    @Test
    void redClayUsesTheLegacyDiggableStrengthNotVanillaClayStrength() {
        var redClay = Gt6Blocks.decorBlock(
            org.gt6modern.core.registry.NamespacedId.parse("gt6modern:red_clay")
        );
        assertEquals(0.5F, redClay.defaultDestroyTime());
        assertEquals(0.5F, redClay.getExplosionResistance());
        assertEquals(0.6F, net.minecraft.world.level.block.Blocks.CLAY.defaultDestroyTime());
        assertEquals(0.6F, net.minecraft.world.level.block.Blocks.CLAY.getExplosionResistance());
    }

    @Test
    void catalogTransportSentinelHasMultipartShellAndItemModel() throws Exception {
        // #566: the sentinel's blockstate is a multipart over the shared shell models for its
        // diameter, so what is drawn matches the collision box. The per-id full cube that used to
        // live at models/block/transport/electric_cable/28066.json is gone.
        assertResourceContains(
            "assets/gt6modern/blockstates/transport/electric_cable/28066.json",
            "\"multipart\""
        );
        assertResourceContains(
            "assets/gt6modern/blockstates/transport/electric_cable/28066.json",
            "\"model\": \"gt6modern:block/transport/_shell/4_center\""
        );
        assertResourceContains(
            "assets/gt6modern/models/block/transport/_shell/4_center.json",
            "\"all\": \"minecraft:block/iron_block\""
        );
        assertResourceContains(
            "assets/gt6modern/models/item/transport/electric_cable/28066.json",
            "\"parent\": \"gt6modern:block/transport/_shell/4_center\""
        );
        assertResourceContains(
            "data/gt6modern/loot_table/blocks/transport/electric_cable/28066.json",
            "\"name\": \"gt6modern:transport/electric_cable/28066\""
        );
    }

    @Test
    void kineticCrusherHasAStableWorldIdentity() {
        assertEquals("kinetic_crusher", Gt6Blocks.KINETIC_CRUSHER_ID.getPath());
        assertEquals("bronze_steam_engine", Gt6Blocks.BRONZE_STEAM_ENGINE_ID.getPath());
        assertEquals("bronze_fluid_pipe", Gt6Blocks.BRONZE_FLUID_PIPE_ID.getPath());
        assertEquals("brass_item_pipe", Gt6Blocks.BRASS_ITEM_PIPE_ID.getPath());
        assertEquals("surface_rock", Gt6Blocks.SURFACE_ROCK_ID.getPath());
        assertEquals(
            "stone_layer_indicator_rock",
            Gt6Blocks.STONE_LAYER_INDICATOR_ROCK_ID.getPath()
        );
        assertInstanceOf(SurfaceRockBlock.class, Gt6Blocks.SURFACE_ROCK.get());
        assertInstanceOf(
            StoneLayerIndicatorRockBlock.class,
            Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get()
        );
        assertSame(Items.AIR, Gt6Blocks.SURFACE_ROCK.get().asItem());
        assertSame(Items.AIR, Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get().asItem());
        // The 40 review-fix gravel/sand carriers are self-dropping, raising
        // the alt-host total from 148 to 188; T127G-MC-TREE-GROWTH adds nine
        // dedicated tree saplings on top (3_339 + 9).
        // P12-F02 adds eight self-dropping ore carriers for its four
        // newly reviewed ORE_FORMS byproducts.
        // P12-G02 adds sediment gravel/sand carriers, so the self-dropping set
        // is asserted against the live registrations instead of a stale
        // hard-coded total after the rebase onto main.
        assertTrue(Gt6Blocks.selfDroppingBlockIds().containsAll(Gt6Blocks.oreBlocks().keySet()));

        for (String species : new String[] {"rubber", "maple", "willow", "bluemahoe", "hazel",
                "cinnamon", "coconut", "rainbowood", "bluespruce"}) {
            assertTrue(Gt6Blocks.selfDroppingBlockIds().contains(
                ResourceLocation.parse("gt6modern:" + species + "_beam")), species);
        }
        assertFalse(Gt6Blocks.selfDroppingBlockIds().contains(Gt6Blocks.SURFACE_ROCK_ID));
        assertFalse(Gt6Blocks.selfDroppingBlockIds().contains(
            Gt6Blocks.STONE_LAYER_INDICATOR_ROCK_ID
        ));
        // T127G task 9 (D096): the fluid-spring body blocks are registered
        // without BlockItems and do not self-drop (LiquidBlock family).
        assertEquals(6, Gt6Blocks.fluidBodyBlockCount());
        // T127G task 7 (D093): the Overworld stone-layer family.
        assertEquals(15 * 4, Gt6Blocks.stoneLayerBlocks().size());
        assertEquals(5160, Gt6Blocks.stoneLayerOreBlocks().size());
        for (String path : new String[] {
            "basalt", "deepslate_basalt", "andesite", "marble", "limestone",
            "granite_black", "granite_red", "granite", "diorite",
            "deepslate_granite"
        }) {
            org.junit.jupiter.api.Assertions.assertTrue(
                Gt6Blocks.stoneLayerBlocks().containsKey(
                    ResourceLocation.fromNamespaceAndPath("gt6modern", path)
                ),
                "Missing stone layer block: " + path
            );
        }
        assertEquals(119, Gt6Blocks.catalogFormBlocks().size());
        // F05 adds four wood slabs; the reviewed world-material family adds
        // asphalt, CFoam, reinforced-concrete, concrete and two glass slabs.
        assertEquals(101 + 4 + 6, Gt6Blocks.catalogStandaloneBlocks().size());
        assertEquals(1_096, Gt6Blocks.catalogTransportBlocks().size());
        assertEquals(
            "transport/electric_cable/28066",
            Gt6Blocks.catalogTransportBlocks().keySet().stream()
                .filter(id -> id.getPath().endsWith("/28066"))
                .findFirst().orElseThrow().getPath()
        );
        assertThrows(
            UnsupportedOperationException.class,
            () -> Gt6Blocks.selfDroppingBlockIds().clear()
        );
        assertThrows(
            UnsupportedOperationException.class,
            Gt6Blocks.catalogTransportBlocks()::clear
        );
    }

    @Test
    void everySelfDroppingBlockHasABlockItem() {
        // Issue #598 item 3: StarterSelfDropLootProvider writes a self-drop loot entry whose
        // item name is gt6modern:<block path>, which only resolves when the block has a
        // same-id BlockItem. That is currently a hand-kept convention (e.g. SURFACE_ROCK is
        // kept out of the set); assert it so a no-BlockItem id added later fails here instead
        // of shipping a loot table that the datapack loader rejects.
        for (ResourceLocation id : Gt6Blocks.selfDroppingBlockIds()) {
            var item = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id).asItem();
            assertTrue(item != Items.AIR, "self-dropping block without a BlockItem: " + id);
            assertEquals(
                id,
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item),
                "self-dropping block's BlockItem is registered under a different id: " + id
            );
        }
    }

    private void assertResourceContains(String resource, String expected) throws Exception {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
            if (input == null) {
                throw new AssertionError("Missing generated resource: " + resource);
            }
            String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            org.junit.jupiter.api.Assertions.assertTrue(
                json.contains(expected),
                () -> resource + " does not contain " + expected
            );
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", path);
    }

    private static void assertSmallOreProperties(
        String path,
        float destroyTime,
        float explosionResistance,
        SoundType sound,
        boolean falling
    ) {
        var block = Gt6Blocks.oreBlocks().get(id(path)).get();
        assertEquals(destroyTime, block.defaultDestroyTime(), path);
        assertEquals(explosionResistance, block.getExplosionResistance(), path);
        assertSame(sound, block.defaultBlockState().getSoundType(), path);
        assertEquals(falling, block instanceof net.minecraft.world.level.block.FallingBlock, path);
    }
}
