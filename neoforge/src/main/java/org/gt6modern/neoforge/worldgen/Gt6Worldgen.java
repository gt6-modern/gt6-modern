// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.gt6modern.core.Gt6ModernCore;

/** Deferred registration for GT6 Modern world-generation feature types. */
public final class Gt6Worldgen {
    public static final DeferredRegister<Feature<?>> FEATURES =
        DeferredRegister.create(Registries.FEATURE, Gt6ModernCore.MOD_ID);
    public static final DeferredHolder<Feature<?>, Gt6LargeOreVeinFeature> LARGE_ORE_VEIN =
        FEATURES.register("large_ore_vein", Gt6LargeOreVeinFeature::new);
    public static final DeferredHolder<Feature<?>, VanillaNoiseVeinCleanupFeature>
        VANILLA_NOISE_VEIN_CLEANUP = FEATURES.register(
            "vanilla_noise_vein_cleanup",
            VanillaNoiseVeinCleanupFeature::new
        );
    // T127G task 5 (D091): legacy WorldgenOresBedrock GEN_FLOOR Overworld slice.
    public static final DeferredHolder<Feature<?>, Gt6BedrockOreFeature>
        BEDROCK_ORE = FEATURES.register("bedrock_ore", Gt6BedrockOreFeature::new);
    // T127G task 6 (D092) + W-I1 (D099): legacy WorldgenOresSmall
    // Overworld and exact-netherrack Nether catalogs share this adapter.
    public static final DeferredHolder<Feature<?>, Gt6SmallOreFeature>
        SMALL_ORE = FEATURES.register("small_ore", Gt6SmallOreFeature::new);
    // T127G task 7 (D093): legacy WorldgenStoneLayers Overworld slice
    // ("MUST BE FIRST" in legacy; the biome modifier id sorts it ahead of the
    // other underground-ores GT features).
    public static final DeferredHolder<Feature<?>, Gt6StoneLayerFeature>
        STONE_LAYER = FEATURES.register("stone_layer", Gt6StoneLayerFeature::new);
    // T127G task 9 (D096): legacy WorldgenFluidSpring Overworld slice
    // ("has to be after Bedrock Ores"; the biome modifier id
    // add_overworld_fluid_springs sorts between the bedrock-ore and
    // small-ore modifiers, matching the legacy registration order).
    public static final DeferredHolder<Feature<?>, Gt6FluidSpringFeature>
        FLUID_SPRING = FEATURES.register("fluid_spring", Gt6FluidSpringFeature::new);
    // T127G task 10 (D097): the W-G/H decoration features. The three
    // surface-water passes share one feature (the kind rides the
    // configuration); the biome modifier ids add_overworld_ocean_water /
    // add_overworld_river_water / add_overworld_swamp_water sort in the
    // legacy registration order (ocean < river < swamp).
    public static final DeferredHolder<Feature<?>, Gt6SurfaceWaterFeature>
        SURFACE_WATER = FEATURES.register("surface_water", Gt6SurfaceWaterFeature::new);
    public static final DeferredHolder<Feature<?>, Gt6DeepOceanPylonFeature>
        DEEP_OCEAN_PYLON = FEATURES.register(
            "deep_ocean_pylon", Gt6DeepOceanPylonFeature::new
        );
    public static final DeferredHolder<Feature<?>, Gt6BlackSandFeature>
        BLACK_SAND = FEATURES.register("black_sand", Gt6BlackSandFeature::new);
    public static final DeferredHolder<Feature<?>, Gt6TurfFeature>
        TURF = FEATURES.register("turf", Gt6TurfFeature::new);
    public static final DeferredHolder<Feature<?>, Gt6GroundLogFeature>
        GROUND_LOG = FEATURES.register("ground_log", Gt6GroundLogFeature::new);
    public static final DeferredHolder<Feature<?>, Gt6TreeFeature>
        GT6_TREE = FEATURES.register("gt6_tree", Gt6TreeFeature::new);
    public static final DeferredHolder<Feature<?>, Gt6SurfacePlantFeature>
        SURFACE_PLANT = FEATURES.register(
            "surface_plant", Gt6SurfacePlantFeature::new
        );

    public static final DeferredHolder<Feature<?>, VanillaClayPitFeature> VANILLA_CLAY_PIT =
        FEATURES.register("vanilla_clay_pit", VanillaClayPitFeature::new);
    public static final DeferredHolder<Feature<?>, OverworldSurfaceRockFeature>
        OVERWORLD_SURFACE_ROCKS = FEATURES.register(
            "overworld_surface_rocks",
            OverworldSurfaceRockFeature::new
        );
    // T127G-W-I3a (D101): the Nether decoration slice. nether_clay_red and
    // nether_netherquartz are per-column passes over the lava-surface band
    // and the dual noise bands; nether_lava_spring is the single L797
    // Nether spring (netherrack wall sealing, D100).
    public static final DeferredHolder<Feature<?>, Gt6NetherClayFeature>
        NETHER_CLAY = FEATURES.register("nether_clay_red", Gt6NetherClayFeature::new);
    public static final DeferredHolder<Feature<?>, Gt6NetherQuartzFeature>
        NETHER_QUARTZ = FEATURES.register(
            "nether_netherquartz", Gt6NetherQuartzFeature::new
        );
    public static final DeferredHolder<Feature<?>, Gt6NetherLavaSpringFeature>
        NETHER_LAVA_SPRING = FEATURES.register(
            "nether_lava_spring", Gt6NetherLavaSpringFeature::new
        );
    // T127G-W-I3b (D102): the Nether surface rack (legacy WorldgenRacks,
    // Loader_Worldgen.java L619).
    public static final DeferredHolder<Feature<?>, Gt6NetherRacksFeature>
        NETHER_RACKS = FEATURES.register("nether_rocks", Gt6NetherRacksFeature::new);
    public static final DeferredHolder<Feature<?>, Gt6NetherCrystalsFeature>
        NETHER_CRYSTALS = FEATURES.register("nether_crystals", Gt6NetherCrystalsFeature::new);
    // P12-G08 S5: legacy WorldgenHives — one wild bumblehive attempt per chunk
    // (Overworld cave + surface passes, Nether netherrack pockets, 1/3 End chunks).
    public static final DeferredHolder<Feature<?>, BumbleHiveFeature>
        BUMBLE_HIVES = FEATURES.register("bumble_hives", BumbleHiveFeature::new);

    // P12-G08 S7: legacy WorldgenDungeonGT — the DungeonGT skeleton with the
    // three representative rooms and the key-locked barracks safes (D-3/D-5).
    public static final DeferredHolder<Feature<?>, org.gt6modern.neoforge.worldgen.dungeon.Gt6DungeonFeature>
        DUNGEON_GT = FEATURES.register("dungeon_gt",
            org.gt6modern.neoforge.worldgen.dungeon.Gt6DungeonFeature::new);

    private Gt6Worldgen() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        FEATURES.register(modEventBus);
    }
}
