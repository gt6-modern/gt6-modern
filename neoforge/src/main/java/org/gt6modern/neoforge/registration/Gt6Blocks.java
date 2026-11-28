// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.machine.CrusherBlock;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlock;
import org.gt6modern.neoforge.machine.BarometerGasCylinderBlock;
import org.gt6modern.neoforge.machine.FluidTapBlock;
import org.gt6modern.neoforge.machine.FluidNozzleBlock;
import org.gt6modern.neoforge.machine.FluidFunnelBlock;
import org.gt6modern.neoforge.machine.FluidCapNozzleBlock;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MortarBlock;
import org.gt6modern.neoforge.machine.ToolAnvilBlock;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlock;
import org.gt6modern.neoforge.machine.ToolSmelteryBlock;
import org.gt6modern.neoforge.machine.AutoToolBlock;
import org.gt6modern.neoforge.machine.BatteryBoxBlock;
import org.gt6modern.neoforge.machine.EnergyConverterBlock;
import org.gt6modern.neoforge.machine.SteamTurbineBlock;
import org.gt6modern.neoforge.machine.EnergyConverterBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlock;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;
import org.gt6modern.neoforge.machine.MeasuringPotBlock;
import org.gt6modern.neoforge.machine.PorcelainCupBlock;
import org.gt6modern.neoforge.machine.CeramicJugBlock;
import org.gt6modern.neoforge.machine.ThermosBlock;
import org.gt6modern.neoforge.machine.BronzeDrumBlock;
import org.gt6modern.neoforge.machine.RotationalPumpBlock;
import org.gt6modern.neoforge.machine.HandCrankBlock;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlock;
import org.gt6modern.neoforge.transport.BrassItemPipeBlock;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.neoforge.block.CatalogMaterialFormBlock;
import org.gt6modern.neoforge.block.BushBlock;
import org.gt6modern.neoforge.block.SurfaceRockBlock;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlock;

/** Starter world blocks selected for the ore-to-metal vertical slice. */
public final class Gt6Blocks {
    public static final Map<ResourceLocation, Supplier<Block>> LONG_DISTANCE_FLUID_SEGMENTS = registerLongDistanceFluidSegments();
    private static Map<ResourceLocation, Supplier<Block>> registerLongDistanceFluidSegments() {
        Map<ResourceLocation, Supplier<Block>> result = new LinkedHashMap<>();
        for (String material : new String[]{"stainless_steel", "tungsten", "adamantium", "draconium"}) {
            var id = ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/" + material);
            result.put(id, Gt6Registries.BLOCKS.register(id.getPath(), () ->
                new org.gt6modern.neoforge.machine.LongDistanceFluidPipelineSegmentBlock(
                    BlockBehaviour.Properties.of().strength(5.0F, 20.0F).sound(SoundType.METAL)
                        .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), material,
                    org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(
                        org.gt6modern.core.material.MaterialId.parse("gt6modern:" + material)).meltingPointKelvin())));
        }
        return Collections.unmodifiableMap(result);
    }
    public static final ResourceLocation FLUID_SPRING_INDICATOR_GRASS_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "fluid_spring_indicator_grass");
    public static final Supplier<org.gt6modern.neoforge.block.FluidSpringIndicatorGrassBlock>
        FLUID_SPRING_INDICATOR_GRASS = Gt6Registries.BLOCKS.register(
            FLUID_SPRING_INDICATOR_GRASS_ID.getPath(),
            () -> new org.gt6modern.neoforge.block.FluidSpringIndicatorGrassBlock(
                BlockBehaviour.Properties.of().strength(0.6F).sound(SoundType.GRASS)
            )
        );
    public static final ResourceLocation FLUID_SPRING_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "fluid_spring");
    public static final Supplier<org.gt6modern.neoforge.worldgen.FluidSpringBlock> FLUID_SPRING =
        Gt6Registries.BLOCKS.register(FLUID_SPRING_ID.getPath(), () ->
            new org.gt6modern.neoforge.worldgen.FluidSpringBlock(
                BlockBehaviour.Properties.of().strength(-1.0F, 3_600_000.0F)
                    .sound(SoundType.STONE).noLootTable()
            )
        );
    public static final ResourceLocation BEDROCK_ORE_FLOOR_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bedrock_ore");
    public static final ResourceLocation BEDROCK_SMALL_ORE_FLOOR_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bedrock_small_ore");
    public static final Supplier<org.gt6modern.neoforge.worldgen.BedrockOreFloorBlock>
        BEDROCK_ORE_FLOOR = registerBedrockOreFloorBlock(BEDROCK_ORE_FLOOR_ID);
    public static final Supplier<org.gt6modern.neoforge.worldgen.BedrockOreFloorBlock>
        BEDROCK_SMALL_ORE_FLOOR = registerBedrockOreFloorBlock(
            BEDROCK_SMALL_ORE_FLOOR_ID
        );
    private static final Map<ResourceLocation, Supplier<Block>> BEDROCK_ORE_FLOOR_BLOCKS =
        bedrockOreFloorBlocksInLegacyOrder();
    private static final java.util.Set<Integer> MEASURING_POT_LEGACY_IDS = java.util.Set.of(
        32738, 32743, 32744, 32077
    );
    private static final java.util.Set<Integer> BAROMETER_GAS_CYLINDER_LEGACY_IDS =
        java.util.Set.of(32055, 32056, 32057, 32078);
    private static final java.util.Set<Integer> PORCELAIN_CUP_LEGACY_IDS = java.util.Set.of(32739);
    private static final java.util.Set<Integer> CERAMIC_JUG_LEGACY_IDS = java.util.Set.of(32740);
    private static final java.util.Set<Integer> THERMOS_LEGACY_IDS = java.util.Set.of(32737);
    private static final java.util.Set<Integer> BRONZE_DRUM_LEGACY_IDS =
        java.util.Set.of(32102, 32064, 32716);
    private static final java.util.Set<Integer> ROTATIONAL_PUMP_LEGACY_IDS = java.util.Set.of(
        16001, 16002, 16003, 16004
    );
    private static final java.util.Set<Integer> HAND_CRANK_LEGACY_IDS = java.util.Set.of(32111);
    private static final java.util.Set<Integer> FLUID_TAP_LEGACY_IDS = java.util.Set.of(
        32080, 32728, 32729, 32730, 32731, 32732
    );
    private static final java.util.Set<Integer> FLUID_NOZZLE_LEGACY_IDS = java.util.Set.of(
        32079, 32746, 32747, 32748, 32749, 32750
    );
    private static final java.util.Set<Integer> FLUID_FUNNEL_LEGACY_IDS = java.util.Set.of(
        32081, 32723, 32724, 32725, 32726, 32727
    );
    private static final java.util.Set<Integer> FLUID_CAP_NOZZLE_LEGACY_IDS = java.util.Set.of(
        32058, 32059, 32060, 32061, 32062, 32082
    );
    private static final CompleteContentCatalog COMPLETE_CATALOG =
        CompleteContentCatalog.loadDefault();
    private static final CompleteTransportCatalog COMPLETE_TRANSPORT_CATALOG =
        CompleteTransportCatalog.loadDefault();
    private static final Map<ResourceLocation, Supplier<Block>> CATALOG_TRANSPORT_BLOCKS =
        registerCatalogTransportBlocks();
    private static final Map<ResourceLocation, Supplier<Block>> CATALOG_FORM_BLOCKS =
        registerCatalogFormBlocks();
    private static final Map<ResourceLocation, Supplier<Block>> CATALOG_STANDALONE_BLOCKS =
        registerCatalogStandaloneBlocks();
    private static final Map<ResourceLocation, Supplier<Block>> ORE_BLOCKS =
        registerOreBlocks();
    // T127G task 7 (D093): the Overworld stone-layer block family
    // (8 rocks x stone/deepslate hosts).
    private static final Map<ResourceLocation, Supplier<Block>> STONE_LAYER_BLOCKS =
        registerStoneLayerBlocks();
    private static final Map<ResourceLocation, Supplier<Block>> STONE_LAYER_ORE_BLOCKS =
        registerStoneLayerOreBlocks();
    // T127G task 9 (D096): the fluid-spring body blocks (one LiquidBlock
    // per GT-owned spring fluid; the lava spring uses the vanilla block).
    private static final Map<ResourceLocation, Supplier<Block>> FLUID_BODY_BLOCKS =
        registerFluidBodyBlocks();
    // T127G task 10 (D097) plus T127G-MC-TREE-GROWTH: decoration blocks:
    // prismarine pair, 3 GT sands, peat, 4 ground logs, 9 tree log/leaves
    // pairs, 9 dedicated saplings, sticks, glowtus, bush and red clay).
    private static final Map<ResourceLocation, Supplier<Block>> DECOR_BLOCKS =
        registerDecorBlocks();
    // T127G task 10 (D097): the three surface-water fluid blocks (sea
    // water, river water, dirty water) bound to the T127C fluids.
    private static final Map<ResourceLocation, Supplier<Block>> SURFACE_WATER_BLOCKS =
        registerSurfaceWaterBlocks();
    // T127G-W-F2b (D105): four clean-install colored clay-pit targets.
    private static final Map<ResourceLocation, Supplier<Block>> COLORED_CLAY_PIT_BLOCKS =
        registerColoredClayPitBlocks();
    private static final Map<ResourceLocation, Supplier<Block>> NETHER_CRYSTAL_BLOCKS =
        registerNetherCrystalBlocks();
    private static final Map<ResourceLocation, Supplier<Block>> MACHINE_BLOCKS =
        registerMachineBlocks();
    public static final ResourceLocation SURFACE_ROCK_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "surface_rock");
    public static final Supplier<SurfaceRockBlock> SURFACE_ROCK =
        Gt6Registries.BLOCKS.register(
            SURFACE_ROCK_ID.getPath(),
            () -> new SurfaceRockBlock(
                BlockBehaviour.Properties.of()
                    .strength(0.25F, 0.0F)
                    .sound(SoundType.STONE)
                    .noCollission()
                    .noOcclusion()
            )
        );
    // T127G-MC-STONE-INDICATOR-ROCKS: generic MTE-32757 successor whose
    // BlockEntity stores the exact layer/ore material payload.
    public static final ResourceLocation STONE_LAYER_INDICATOR_ROCK_ID =
        ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, "stone_layer_indicator_rock"
        );
    public static final Supplier<StoneLayerIndicatorRockBlock> STONE_LAYER_INDICATOR_ROCK =
        Gt6Registries.BLOCKS.register(
            STONE_LAYER_INDICATOR_ROCK_ID.getPath(),
            () -> new StoneLayerIndicatorRockBlock(
                BlockBehaviour.Properties.of()
                    .strength(0.25F, 0.0F)
                    .sound(SoundType.STONE)
                    .noCollission()
                    .noOcclusion()
                    .noLootTable()
            )
        );
    // T127G-W-I3b (D102): the Nether surface rack (legacy MTE 32757 lane).
    public static final ResourceLocation NETHER_ROCK_INDICATOR_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "nether_rock_indicator");
    public static final Supplier<org.gt6modern.neoforge.block.NetherRackBlock>
        NETHER_ROCK_INDICATOR =
        Gt6Registries.BLOCKS.register(
            NETHER_ROCK_INDICATOR_ID.getPath(),
            () -> new org.gt6modern.neoforge.block.NetherRackBlock(
                BlockBehaviour.Properties.of()
                    .strength(0.25F, 0.0F)
                    .sound(SoundType.STONE)
                    .noCollission()
                    .noOcclusion()
            )
        );
    public static final ResourceLocation KINETIC_CRUSHER_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "kinetic_crusher");
    public static final Supplier<CrusherBlock> KINETIC_CRUSHER =
        Gt6Registries.BLOCKS.register(
            KINETIC_CRUSHER_ID.getPath(),
            () -> new CrusherBlock(
                BlockBehaviour.Properties.of()
                    .strength(7.0F, 7.0F)
                    .sound(SoundType.METAL)
            )
        );
    public static final ResourceLocation BRONZE_STEAM_ENGINE_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bronze_steam_engine");
    public static final Supplier<BronzeSteamEngineBlock> BRONZE_STEAM_ENGINE =
        Gt6Registries.BLOCKS.register(
            BRONZE_STEAM_ENGINE_ID.getPath(),
            () -> new BronzeSteamEngineBlock(
                BlockBehaviour.Properties.of()
                    .strength(7.0F, 7.0F)
                    .sound(SoundType.METAL)
            )
        );
    public static final ResourceLocation BRONZE_FLUID_PIPE_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bronze_fluid_pipe");
    public static final Supplier<BronzeFluidPipeBlock> BRONZE_FLUID_PIPE =
        Gt6Registries.BLOCKS.register(
            BRONZE_FLUID_PIPE_ID.getPath(),
            () -> new BronzeFluidPipeBlock(
                BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
        );
    public static final ResourceLocation BRASS_ITEM_PIPE_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "brass_item_pipe");
    public static final Supplier<BrassItemPipeBlock> BRASS_ITEM_PIPE =
        Gt6Registries.BLOCKS.register(
            BRASS_ITEM_PIPE_ID.getPath(),
            () -> new BrassItemPipeBlock(
                BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
        );

    // P12-G08 S4: dungeon loot chest (GAP-7 replacement half, D-4; legacy MTE
    // 32745 lane). Trapped-parity redstone and vanilla chest open flow.
    public static final ResourceLocation DUNGEON_CHEST_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "dungeon_chest");
    public static final Supplier<org.gt6modern.neoforge.block.DungeonChestBlock> DUNGEON_CHEST =
        Gt6Registries.BLOCKS.register(
            DUNGEON_CHEST_ID.getPath(),
            () -> new org.gt6modern.neoforge.block.DungeonChestBlock(
                net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(2.5F).sound(net.minecraft.world.level.block.SoundType.WOOD)
                    .noOcclusion()
            )
        );

    // P12-G08 S8: the glowtus lane for the dungeon fish farm.
    public static net.minecraft.world.level.block.Block glowtusBlock() {
        return Gt6Registries.BLOCKS.getEntries().stream()
            .filter(holder -> holder.getId().getPath().equals("glowtus"))
            .findFirst().map(Supplier::get)
            .orElseThrow(() -> new IllegalStateException("No glowtus block registered"));
    }

    // P12-G08 S8: the coin-pile lane (legacy MTE 32700) — the catalog serves
    // the ToolCoinBlock instances; the dungeon needs one to place.
    public static net.minecraft.world.level.block.Block toolCoinBlock() {
        return machineBlocks().values().stream().map(Supplier::get)
            .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolCoinBlock)
            .findFirst().orElseThrow(() -> new IllegalStateException("No MultiTileEntityCoin block in the machine catalog"));
    }

    // P12-G08 S7: key-locked dungeon safe (GAP-11 lock half, D-5; legacy
    // MTE 3010 lane). gt.key NBT binding plus vanilla chest open flow.
    public static final ResourceLocation DUNGEON_SAFE_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "dungeon_safe");
    public static final Supplier<org.gt6modern.neoforge.block.DungeonSafeBlock> DUNGEON_SAFE =
        Gt6Registries.BLOCKS.register(
            DUNGEON_SAFE_ID.getPath(),
            () -> new org.gt6modern.neoforge.block.DungeonSafeBlock(
                net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(3.5F).sound(net.minecraft.world.level.block.SoundType.STONE)
                    .noOcclusion()
            )
        );

    // P12-G08 S3: bumble hive (legacy MTE 32755-32764 lane successor).
    public static final ResourceLocation BUMBLE_HIVE_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bumble_hive");
    public static final Supplier<org.gt6modern.neoforge.block.BumbleHiveBlock> BUMBLE_HIVE =
        Gt6Registries.BLOCKS.register(
            BUMBLE_HIVE_ID.getPath(),
            () -> new org.gt6modern.neoforge.block.BumbleHiveBlock(
                org.gt6modern.neoforge.block.BumbleHiveBlock.buildProperties()
            )
        );

    // P12-G08 S4: Bumbliary machines (legacy MTE 32741 = basic, 32007 = advanced).
    // Placeholder machine material properties; legacy painted-steel look is an asset
    // provenance follow-up.
    public static final ResourceLocation BUMBLIARY_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bumbliary");
    public static final ResourceLocation BUMBLIARY_ADVANCED_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bumbliary_advanced");
    public static final Supplier<org.gt6modern.neoforge.block.BumbliaryBlock> BUMBLIARY =
        Gt6Registries.BLOCKS.register(
            BUMBLIARY_ID.getPath(),
            () -> new org.gt6modern.neoforge.block.BumbliaryBlock(
                org.gt6modern.neoforge.block.BumbliaryBlock.buildProperties(), false)
        );
    public static final Supplier<org.gt6modern.neoforge.block.BumbliaryBlock> BUMBLIARY_ADVANCED =
        Gt6Registries.BLOCKS.register(
            BUMBLIARY_ADVANCED_ID.getPath(),
            () -> new org.gt6modern.neoforge.block.BumbliaryBlock(
                org.gt6modern.neoforge.block.BumbliaryBlock.buildProperties(), true)
        );

    // P12-G08 S2: Bumblelyzer analyzers (legacy MTE 20541-20545, NBT_INPUT 32..8192).
    // Five tier bodies share one block entity type; only tier 1 has a crafting recipe
    // (the legacy tier ingredients for circuits/cables/emitters/sensors are not ported).
    public static final java.util.List<ResourceLocation> BUMBLELYZER_IDS = java.util.stream.IntStream
        .rangeClosed(1, 5)
        .mapToObj(tier -> tier == 1
            ? ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "bumblelyzer")
            : ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID,
                "bumblelyzer_tier_" + tier))
        .toList();
    public static final java.util.List<? extends Supplier<org.gt6modern.neoforge.block.BumblelyzerBlock>>
        BUMBLELYZERS = BUMBLELYZER_IDS.stream()
            .map(id -> Gt6Registries.BLOCKS.register(id.getPath(),
                () -> new org.gt6modern.neoforge.block.BumblelyzerBlock(
                    org.gt6modern.neoforge.block.BumblelyzerBlock.buildProperties(),
                    tierOf(id))))
            .toList();

    private static int tierOf(ResourceLocation bumblelyzerId) {
        return bumblelyzerId.getPath().endsWith("_tier_2") ? 2
            : bumblelyzerId.getPath().endsWith("_tier_3") ? 3
            : bumblelyzerId.getPath().endsWith("_tier_4") ? 4
            : bumblelyzerId.getPath().endsWith("_tier_5") ? 5
            : 1;
    }

    private Gt6Blocks() {
    }

    static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6Blocks::onCommonSetup);
    }

    public static Map<ResourceLocation, Supplier<Block>> oreBlocks() {
        return ORE_BLOCKS;
    }

    /** D091 floor-block pair in legacy large-then-small registration order. */
    public static Map<ResourceLocation, Supplier<Block>> bedrockOreFloorBlocks() {
        return BEDROCK_ORE_FLOOR_BLOCKS;
    }

    public static boolean isBedrockOreFloor(Block block) {
        return block == BEDROCK_ORE_FLOOR.get()
            || block == BEDROCK_SMALL_ORE_FLOOR.get();
    }

    public static Block bedrockOreFloorBlock(boolean small) {
        return small ? BEDROCK_SMALL_ORE_FLOOR.get() : BEDROCK_ORE_FLOOR.get();
    }

    public static Map<ResourceLocation, Supplier<Block>> stoneLayerBlocks() {
        return STONE_LAYER_BLOCKS;
    }

    public static Map<ResourceLocation, Supplier<Block>> stoneLayerOreBlocks() {
        return STONE_LAYER_ORE_BLOCKS;
    }

    /**
     * T127G task 9 (D096): the fluid-spring body block of a spring fluid
     * identity, or null for non-GT identities (the vanilla lava spring
     * resolves its block through the vanilla registry instead).
     */
    public static Block fluidBodyBlock(org.gt6modern.core.registry.NamespacedId id) {
        Supplier<Block> block = FLUID_BODY_BLOCKS.get(
            ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path())
        );
        return block == null ? null : block.get();
    }

    /** The number of registered GT-owned spring body blocks (audit lock). */
    public static int fluidBodyBlockCount() {
        return FLUID_BODY_BLOCKS.size();
    }

    /**
     * Issue #39: the GT-owned spring body blocks (audit access for the
     * client resource generators; in-world rendering goes through
     * LiquidBlockRenderer, the generated blockstate/model is the palette
     * fallback).
     */
    public static Map<ResourceLocation, Supplier<Block>> fluidBodyBlocks() {
        return FLUID_BODY_BLOCKS;
    }

    /** T127G task 10 (D097): the decoration blocks (audit access). */
    public static Map<ResourceLocation, Supplier<Block>> decorBlocks() {
        return DECOR_BLOCKS;
    }

    /** T127G task 10 (D097): the surface-water fluid blocks (audit access). */
    public static Map<ResourceLocation, Supplier<Block>> surfaceWaterBlocks() {
        return SURFACE_WATER_BLOCKS;
    }

    /** T127G-W-F2b colored clay-pit target blocks, in pinned legacy order. */
    public static Map<ResourceLocation, Supplier<Block>> coloredClayPitBlocks() {
        return COLORED_CLAY_PIT_BLOCKS;
    }

    /** T127G-W-I3c (D107): stable one-block-per-legacy-meta crystal family. */
    public static Map<ResourceLocation, Supplier<Block>> netherCrystalBlocks() {
        return NETHER_CRYSTAL_BLOCKS;
    }

    /** The existing catalog drop item for each colored clay-pit block. */
    public static Map<ResourceLocation, ResourceLocation> coloredClayPitDrops() {
        Map<ResourceLocation, ResourceLocation> drops = new LinkedHashMap<>();
        org.gt6modern.core.worldgen.OverworldColoredClayPits.definitions().forEach(definition ->
            drops.put(
                ResourceLocation.fromNamespaceAndPath(
                    definition.targetBlock().namespace(),
                    definition.targetBlock().path()
                ),
                ResourceLocation.fromNamespaceAndPath(
                    definition.dropItem().namespace(),
                    definition.dropItem().path()
                )
            )
        );
        return Collections.unmodifiableMap(drops);
    }

    /** The decoration block for a core catalog id, or null. */
    public static Block decorBlock(org.gt6modern.core.registry.NamespacedId id) {
        Supplier<Block> block = DECOR_BLOCKS.get(
            ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path())
        );
        return block == null ? null : block.get();
    }

    /** The existing {@code gt6modern:bush} identity with berry behavior. */
    public static BushBlock bushBlock() {
        return (BushBlock) decorBlock(
            org.gt6modern.core.worldgen.OverworldSurfacePlants.Kind.BUSH.blockId()
        );
    }

    /** The surface-water fluid block for a core catalog id, or null. */
    public static Block surfaceWaterBlock(org.gt6modern.core.registry.NamespacedId id) {
        Supplier<Block> block = SURFACE_WATER_BLOCKS.get(
            ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path())
        );
        return block == null ? null : block.get();
    }

    public static Map<ResourceLocation, Supplier<Block>> catalogFormBlocks() {
        return CATALOG_FORM_BLOCKS;
    }

    public static Map<ResourceLocation, Supplier<Block>> catalogStandaloneBlocks() {
        return CATALOG_STANDALONE_BLOCKS;
    }

    public static Map<ResourceLocation, Supplier<Block>> catalogTransportBlocks() {
        return CATALOG_TRANSPORT_BLOCKS;
    }

    public static java.util.List<ResourceLocation> selfDroppingBlockIds() {
        java.util.List<ResourceLocation> ids = new java.util.ArrayList<>(ORE_BLOCKS.keySet());
        // G08 review: the two Bumbliary variants drop their machine body
        // (identity-preserving self-drop like the other machines).
        ids.add(BUMBLIARY_ID);
        ids.add(BUMBLIARY_ADVANCED_ID);
        ids.addAll(BUMBLELYZER_IDS);
        ids.add(KINETIC_CRUSHER_ID);
        ids.add(BRONZE_STEAM_ENGINE_ID);
        ids.add(BRONZE_FLUID_PIPE_ID);
        ids.add(BRASS_ITEM_PIPE_ID);
        ids.addAll(CATALOG_STANDALONE_BLOCKS.keySet());
        ids.addAll(CATALOG_TRANSPORT_BLOCKS.keySet());
        ids.addAll(LONG_DISTANCE_FLUID_SEGMENTS.keySet());
        ids.addAll(MACHINE_BLOCKS.keySet());
        ids.addAll(STONE_LAYER_BLOCKS.keySet());
        ids.addAll(STONE_LAYER_ORE_BLOCKS.keySet());
        ids.addAll(DECOR_BLOCKS.keySet());
        ids.sort(ResourceLocation::compareTo);
        return java.util.List.copyOf(ids);
    }

    public static Map<ResourceLocation, Supplier<Block>> machineBlocks() {
        return MACHINE_BLOCKS;
    }

    public static Map<MachineFamily, java.util.List<ResourceLocation>> machineBlockIdsByFamily() {
        Map<MachineFamily, java.util.List<ResourceLocation>> result = new LinkedHashMap<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!ownsItsCatalogShell(entry)) continue; // D188 / #496, #485 / #456
            if (entry.legacyId() == 10060 || entry.legacyId() == 10061 || isCatalogFluidStorage(entry) || isMeasuringPot(entry) || isBarometerGasCylinder(entry) || isPorcelainCup(entry)
                || isCeramicJug(entry) || isThermos(entry)
                || isBronzeDrum(entry)
                || isRotationalPump(entry)
                || isHandCrank(entry)
                || isFluidTap(entry) || isFluidNozzle(entry) || isFluidFunnel(entry)
                || isFluidCapNozzle(entry) || isTreeHole(entry) || isSapBag(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            result.computeIfAbsent(
                entry.family(), ignored -> new java.util.ArrayList<>()
            ).add(id);
        }
        Map<MachineFamily, java.util.List<ResourceLocation>> immutable = new LinkedHashMap<>();
        result.forEach((family, ids) -> immutable.put(family, java.util.List.copyOf(ids)));
        return Collections.unmodifiableMap(immutable);
    }

    /**
     * Whether a catalogue row still gets its own generic machine block.
     *
     * <p>Two independent questions, both of which must say yes:</p>
     * <ul>
     *   <li>the generated resolution and the family both say the row is delivered (#496);</li>
     *   <li>no dedicated registration already implements that legacy identity (#485 / #456).</li>
     * </ul>
     *
     * <p>The second exists because a catalogue row and a dedicated block can name the same
     * legacy machine. When they do, registering both put two placeable blocks — one inert, one
     * functional — in the creative tab under the same name, and every asset batch then had to
     * argue about which one the player actually places.</p>
     */
    public static boolean ownsItsCatalogShell(MachineCatalogEntry entry) {
        return entry.isModernRegistrationEligible() && !isOwnedByDedicatedRegistration(entry);
    }

    /**
     * The legacy identities a dedicated registration already implements.
     *
     * <p>Sixty-three rows in total, all of them entries in the machine catalogue:</p>
     * <ul>
     *   <li><b>transport family, 12 rows</b> — the transport catalogue registers
     *       {@code gt6modern:transport/<kind>/<id>} as a {@code CatalogTransportBlock} with the
     *       six connection properties, the connection-derived shape and the axle runtime;</li>
     *   <li><b>gear_box axles, 48 rows</b> — the same transport registration owns these ids as
     *       {@code ROTATIONAL_AXLE}; the 13 Custom Gearboxes are <em>not</em> in this set,
     *       because {@code CustomGearboxDefinition} replaces the block for their own row rather
     *       than adding a second one;</li>
     *   <li><b>bee blocks, 3 rows</b> — {@link org.gt6modern.neoforge.registration.Gt6Blocks}
     *       registers Bumbliary, Advanced Bumbliary and Bumble Hive directly, with their
     *       BlockEntity, menu and recipes.</li>
     * </ul>
     *
     * <p>Keyed on the catalogue's own columns rather than on id ranges, so a row that changes
     * family or class cannot silently escape the check.</p>
     */
    public static boolean isOwnedByDedicatedRegistration(MachineCatalogEntry entry) {
        if (entry.family() == MachineFamily.TRANSPORT) {
            return true;
        }
        if (entry.family() == MachineFamily.GEAR_BOX) {
            return "MultiTileEntityAxle".equals(entry.legacyClass());
        }
        if (entry.family() == MachineFamily.PLACEABLE) {
            return switch (entry.legacyClass() == null ? "" : entry.legacyClass()) {
                case "MultiTileEntityBumbleHive",
                     "MultiTileEntityBumbliary",
                     "MultiTileEntityBumbliaryAdvanced" -> true;
                default -> false;
            };
        }
        return false;
    }

    private static Map<ResourceLocation, Supplier<Block>> registerMachineBlocks() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (MachineCatalogEntry entry : catalog.entries()) {
            // D188 / #496: the terminal resolution and the family must both say "deliver".
            // A row marked DROP_PENDING / PHASE_13_COMPAT stays catalogue evidence only.
            // #485 / #456: a row whose identity is implemented by a dedicated registration
            // also stays catalogue evidence only, so one legacy id cannot become two blocks.
            if (!ownsItsCatalogShell(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            Supplier<Block> block = Gt6Registries.BLOCKS.register(
                id.getPath(),
                () -> entry.legacyId() == 10060 ? new org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlock(
                    BlockBehaviour.Properties.of().strength(parseFloat(entry.hardness(), 16.0F),
                        parseFloat(entry.resistance(), 16.0F)).sound(SoundType.METAL)
                ) : entry.legacyId() == 10061 ? new org.gt6modern.neoforge.machine.LongDistanceFluidPipelineBlock(
                    BlockBehaviour.Properties.of().strength(parseFloat(entry.hardness(), 16.0F),
                        parseFloat(entry.resistance(), 16.0F)).sound(SoundType.METAL)
                ) : isCatalogFluidStorage(entry) ? new org.gt6modern.neoforge.machine.CatalogFluidStorageBlock(
                    BlockBehaviour.Properties.of().strength(
                        entry.legacyClass().equals("MultiTileEntityCell") ? 0.5F : parseFloat(entry.hardness(), 1.0F),
                        entry.legacyClass().equals("MultiTileEntityCell") ? 6.0F : parseFloat(entry.resistance(), 6.0F)
                    ).sound(SoundType.METAL).noOcclusion(), entry
                ) : isMeasuringPot(entry) ? new MeasuringPotBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 4.0F),
                            parseFloat(entry.resistance(), 6.0F)
                        )
                        .sound(SoundType.METAL)
                        .noOcclusion(),
                    entry
                ) : isPorcelainCup(entry) ? new PorcelainCupBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 0.5F),
                            parseFloat(entry.resistance(), 6.0F)
                        )
                        .sound(SoundType.STONE)
                        .noOcclusion(),
                    entry
                ) : isCeramicJug(entry) ? new CeramicJugBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 0.5F),
                            parseFloat(entry.resistance(), 6.0F)
                        )
                        .sound(SoundType.STONE)
                        .noOcclusion(),
                    entry
                ) : isThermos(entry) ? new ThermosBlock(
                    BlockBehaviour.Properties.of().strength(0.5F, 6.0F).sound(SoundType.METAL).noOcclusion(), entry
                ) : isBronzeDrum(entry) ? new BronzeDrumBlock(
                    BlockBehaviour.Properties.of().strength(
                        parseFloat(entry.hardness(), 1.0F), parseFloat(entry.resistance(), 6.0F)
                    ).sound(SoundType.METAL), entry
                ) : isBarometerGasCylinder(entry) ? new BarometerGasCylinderBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 0.5F),
                            parseFloat(entry.resistance(), 6.0F)
                        )
                        .sound(SoundType.METAL)
                        .noOcclusion(),
                    entry
                ) : isRotationalPump(entry) ? new RotationalPumpBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 4.0F),
                            parseFloat(entry.resistance(), 6.0F)
                        )
                        .sound(SoundType.METAL),
                    entry
                ) : isHandCrank(entry) ? new HandCrankBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 1.0F),
                            parseFloat(entry.resistance(), 6.0F)
                        )
                        .sound(SoundType.METAL)
                        .noOcclusion(),
                    entry
                ) : isFluidTap(entry) ? new FluidTapBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 0.5F),
                            parseFloat(entry.resistance(), 5.0F)
                        )
                        .sound(SoundType.METAL)
                        .noOcclusion(),
                    entry
                ) : isFluidNozzle(entry) ? new FluidNozzleBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 0.5F),
                            parseFloat(entry.resistance(), 5.0F)
                        )
                        .sound(SoundType.METAL)
                        .noOcclusion(),
                    entry
                ) : isFluidFunnel(entry) ? new FluidFunnelBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 0.5F), parseFloat(entry.resistance(), 5.0F))
                        .sound(SoundType.METAL).noOcclusion(), entry
                ) : isFluidCapNozzle(entry) ? new FluidCapNozzleBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 0.5F),
                            parseFloat(entry.resistance(), 5.0F)
                        )
                        .sound(SoundType.METAL)
                        .noOcclusion(),
                    entry
                ) : isSapBag(entry) ? new org.gt6modern.neoforge.block.SapBagBlock(
                    BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.WOOL).noCollission().noOcclusion()
                ) : isTreeHole(entry) ? new org.gt6modern.neoforge.block.TreeHoleBlock(
                    BlockBehaviour.Properties.of().strength(2.0F, 5.0F).sound(SoundType.WOOD),
                    org.gt6modern.core.worldgen.TreeProductRules.Type.forLegacyId(entry.legacyId())
                ) : org.gt6modern.neoforge.machine.LegacyColoredPanelMachineBlock.handles(entry)
                    ? new org.gt6modern.neoforge.machine.LegacyColoredPanelMachineBlock(
                        BlockBehaviour.Properties.of()
                            .strength(
                                parseFloat(entry.hardness(), 4.0F),
                                parseFloat(entry.resistance(), 6.0F)
                            )
                            .sound(SoundType.METAL),
                        entry
                    ) : entry.family() == MachineFamily.AUTOTOOL ? new AutoToolBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : (entry.legacyClass().equals("MultiTileEntityBatteryBox")
                    || entry.legacyClass().equals("MultiTileEntityBatteryBoxLarge")
                    // Legacy pure texture subclasses of TileEntityBase10EnergyBatBox (S6).
                    || entry.legacyClass().equals("MultiTileEntityCrystalCharger")
                    || entry.legacyClass().equals("MultiTileEntityCrystalChargerLarge")) ? new BatteryBoxBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : org.gt6modern.core.machine.CustomGearboxDefinition.handles(entry) ? new org.gt6modern.neoforge.machine.CustomGearboxBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : org.gt6modern.core.machine.HotFluidGeneratorDefinition.forEntry(entry).isPresent() ? new org.gt6modern.neoforge.machine.HotFluidGeneratorBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : org.gt6modern.core.machine.LiquidMotorDefinition.forEntry(entry).isPresent() ? new org.gt6modern.neoforge.machine.LiquidMotorBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : entry.legacyClass().equals("MultiTileEntityTurbineSteam") ? new SteamTurbineBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : EnergyConverterBlockEntity.isPacketConverter(entry) ? new EnergyConverterBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : PassiveBatteryBlockEntity.isPassiveBattery(entry) ? new PassiveBatteryBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : (entry.legacyClass().equals("MultiTileEntityAdvancedCraftingTable")
                    || entry.legacyClass().equals("MultiTileEntityChargingCraftingTable")) ? new ToolCraftingTableBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL), entry
                ) : entry.legacyClass().equals("MultiTileEntityCoin") ? new org.gt6modern.neoforge.machine.ToolCoinBlock(
                    BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.METAL).noOcclusion()
                ) : entry.legacyClass().equals("MultiTileEntityMold") ? new org.gt6modern.neoforge.machine.ToolMoldBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL).noOcclusion()
                ) : entry.legacyClass().equals("MultiTileEntityBasin") ? new org.gt6modern.neoforge.machine.ToolBasinBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL).noOcclusion()
                ) : entry.legacyClass().equals("MultiTileEntityFaucet") ? new org.gt6modern.neoforge.machine.ToolFaucetBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL).noOcclusion()
                ) : entry.legacyClass().equals("MultiTileEntitySmeltery") ? new ToolSmelteryBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 5.0F), parseFloat(entry.resistance(), 5.0F))
                        .sound(SoundType.METAL).noOcclusion()
                ) : entry.legacyClass().equals("MultiTileEntityAnvil") ? new ToolAnvilBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 1.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.ANVIL).noOcclusion(), entry
                ) : entry.legacyClass().equals("MultiTileEntityMoldCoinage") ? new org.gt6modern.neoforge.machine.ToolCoinageBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL).noOcclusion()
                ) : entry.legacyClass().equals("MultiTileEntitySiftingTable") ? new org.gt6modern.neoforge.machine.ToolSiftingBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 1.0F), parseFloat(entry.resistance(), 5.0F))
                        .sound(SoundType.WOOD).noOcclusion()
                ) : entry.legacyClass().equals("MultiTileEntityJuicer") ? new org.gt6modern.neoforge.machine.ToolJuicerBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.METAL).noOcclusion()
                ) : (entry.legacyClass().equals("MultiTileEntityMixingBowl")
                    || entry.legacyClass().equals("MultiTileEntityMixingBowlTable"))
                    ? new org.gt6modern.neoforge.machine.ToolMixingBowlBlock(
                        BlockBehaviour.Properties.of()
                            .strength(parseFloat(entry.hardness(), 1.0F), parseFloat(entry.resistance(), 5.0F))
                            .sound(SoundType.STONE).noOcclusion(), entry
                ) : entry.legacyClass().equals("MultiTileEntityGrindStone") ? new org.gt6modern.neoforge.machine.ToolGrindstoneBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                        .sound(SoundType.STONE).noOcclusion()
                ) : entry.legacyClass().equals("MultiTileEntityMortar") ? new MortarBlock(
                    BlockBehaviour.Properties.of()
                        .strength(parseFloat(entry.hardness(), 1.0F), parseFloat(entry.resistance(), 5.0F))
                        .sound(SoundType.STONE).noOcclusion()
                ) : org.gt6modern.core.machine.storage.HopperProfile.forEntry(entry).isPresent()
                    ? new org.gt6modern.neoforge.machine.CatalogHopperBlock(
                        BlockBehaviour.Properties.of()
                            .strength(
                                parseFloat(entry.hardness(), 4.0F),
                                parseFloat(entry.resistance(), 6.0F)
                            )
                            .sound(SoundType.METAL)
                            .noOcclusion(),
                        entry
                    )
                    : org.gt6modern.neoforge.machine.CatalogMechanicalSafeRuntime.handles(entry)
                        ? new org.gt6modern.neoforge.machine.MechanicalSafeBlock(
                            BlockBehaviour.Properties.of().strength(parseFloat(entry.hardness(), 4.0F),
                                parseFloat(entry.resistance(), 6.0F)).sound(SoundType.METAL), entry)
                    : org.gt6modern.neoforge.machine.CatalogKeyLockedSafeRuntime.handles(entry)
                        ? new org.gt6modern.neoforge.machine.KeyLockedSafeBlock(
                            BlockBehaviour.Properties.of().strength(parseFloat(entry.hardness(), 4.0F),
                                parseFloat(entry.resistance(), 6.0F)).sound(SoundType.METAL), entry)
                    : org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry)
                        .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::locker).isPresent()
                        ? new org.gt6modern.neoforge.machine.CatalogLockerBlock(
                            BlockBehaviour.Properties.of().strength(parseFloat(entry.hardness(), 4.0F),
                                parseFloat(entry.resistance(), 6.0F)).sound(SoundType.METAL), entry)
                    : org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry)
                        .filter(org.gt6modern.core.machine.MaterialDrawerMassVariant::drawer).isPresent()
                        ? new org.gt6modern.neoforge.machine.CatalogDrawerBlock(
                            BlockBehaviour.Properties.of().strength(parseFloat(entry.hardness(), 4.0F),
                                parseFloat(entry.resistance(), 6.0F)).sound(SoundType.METAL), entry)
                    : org.gt6modern.neoforge.machine.AdvancedButtonRuntime.handles(entry)
                        ? new org.gt6modern.neoforge.machine.AdvancedButtonBlock(
                            BlockBehaviour.Properties.of().strength(parseFloat(entry.hardness(), 4.0F),
                                parseFloat(entry.resistance(), 6.0F)).sound(SoundType.METAL), entry)
                    : org.gt6modern.neoforge.machine.UsbSwitchRuntime.handles(entry)
                        ? new org.gt6modern.neoforge.machine.UsbSwitchBlock(
                            BlockBehaviour.Properties.of().strength(parseFloat(entry.hardness(), 4.0F),
                                parseFloat(entry.resistance(), 6.0F)).sound(SoundType.METAL), entry)
                    : new MachineBlock(
                        // The miniature portals carry a translucent animated pane; an opaque
                        // shell would cull it and the faces around it (legacy: LIGHT_OPACITY_LEAVES).
                        isMiniPortal(entry) ? BlockBehaviour.Properties.of()
                            .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                            .sound(SoundType.METAL).noOcclusion()
                            : BlockBehaviour.Properties.of()
                            .strength(parseFloat(entry.hardness(), 4.0F), parseFloat(entry.resistance(), 6.0F))
                            .sound(SoundType.METAL),
                        entry
                    )
            );
            if (blocks.putIfAbsent(id, block) != null) {
                throw new IllegalStateException("Duplicate machine Block: " + id);
            }
        }
        return Collections.unmodifiableMap(blocks);
    }

    public static boolean isCatalogFluidStorage(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.FLUID_TANK
            && (entry.legacyClass().equals("MultiTileEntityCell")
                || entry.legacyClass().startsWith("MultiTileEntityBarrel") && !isBronzeDrum(entry));
    }

    public static Set<Block> catalogFluidStorageBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (isCatalogFluidStorage(entry)) result.add(MACHINE_BLOCKS.get(ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path())).get());
        }
        return Set.copyOf(result);
    }

    public static boolean isMeasuringPot(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.FLUID_TANK
            && MEASURING_POT_LEGACY_IDS.contains(entry.legacyId());
    }

    public static boolean isTreeHole(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.PLACEABLE
            && entry.legacyId() >= 32760 && entry.legacyId() <= 32762;
    }

    public static boolean isSapBag(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.PLACEABLE && entry.legacyId() == 32736;
    }

    public static Set<Block> treeHoleBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (var type : org.gt6modern.core.worldgen.TreeProductRules.Type.values()) {
            result.add(machineBlocks().get(ResourceLocation.parse(
                "gt6modern:machine/placeable/" + type.legacyId())).get());
        }
        return result;
    }

    public static boolean isBarometerGasCylinder(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.FLUID_TANK
            && BAROMETER_GAS_CYLINDER_LEGACY_IDS.contains(entry.legacyId());
    }

    public static boolean isPorcelainCup(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.FLUID_TANK
            && PORCELAIN_CUP_LEGACY_IDS.contains(entry.legacyId());
    }

    /**
     * The nineteen miniature portals render a thin frame around an animated translucent pane,
     * so they must not be registered as opaque cubes: an opaque shell would cull the faces of
     * whatever the portal is embedded in and darken the room around it. Legacy agrees on both
     * counts - {@code MultiTileEntityMiniPortal.getLightOpacity()} returns LIGHT_OPACITY_LEAVES
     * (1) and {@code isSurfaceSolid()} returns false. The matching block-side light and
     * occlusion-shape overrides live in {@code MachineBlock}.
     */
    public static boolean isMiniPortal(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.PORTAL;
    }

    public static boolean isCeramicJug(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.FLUID_TANK
            && CERAMIC_JUG_LEGACY_IDS.contains(entry.legacyId());
    }
    public static boolean isThermos(MachineCatalogEntry entry) { return entry.family() == MachineFamily.FLUID_TANK && THERMOS_LEGACY_IDS.contains(entry.legacyId()); }
    public static boolean isBronzeDrum(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.FLUID_TANK
            && BRONZE_DRUM_LEGACY_IDS.contains(entry.legacyId());
    }

    public static boolean isRotationalPump(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.FLUID_PUMP
            && ROTATIONAL_PUMP_LEGACY_IDS.contains(entry.legacyId());
    }

    public static boolean isHandCrank(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.PLACEABLE
            && HAND_CRANK_LEGACY_IDS.contains(entry.legacyId());
    }

    public static boolean isFluidTap(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.PLACEABLE
            && FLUID_TAP_LEGACY_IDS.contains(entry.legacyId());
    }
    public static boolean isFluidFunnel(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.PLACEABLE
            && FLUID_FUNNEL_LEGACY_IDS.contains(entry.legacyId());
    }

    public static boolean isFluidCapNozzle(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.PLACEABLE
            && FLUID_CAP_NOZZLE_LEGACY_IDS.contains(entry.legacyId());
    }

    public static boolean isFluidNozzle(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.PLACEABLE
            && FLUID_NOZZLE_LEGACY_IDS.contains(entry.legacyId());
    }

    public static Set<Block> rotationalPumpBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!isRotationalPump(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            result.add(MACHINE_BLOCKS.get(id).get());
        }
        return Set.copyOf(result);
    }

    public static Set<Block> handCrankBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!isHandCrank(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            result.add(MACHINE_BLOCKS.get(id).get());
        }
        return Set.copyOf(result);
    }

    public static Set<Block> measuringPotBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (isMeasuringPot(entry)) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                    entry.id().namespace(), entry.id().path()
                );
                result.add(MACHINE_BLOCKS.get(id).get());
            }
        }
        return Set.copyOf(result);
    }

    public static Set<Block> barometerGasCylinderBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!isBarometerGasCylinder(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            result.add(MACHINE_BLOCKS.get(id).get());
        }
        return Set.copyOf(result);
    }

    public static Set<Block> porcelainCupBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!isPorcelainCup(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            result.add(MACHINE_BLOCKS.get(id).get());
        }
        return Set.copyOf(result);
    }

    public static Set<Block> ceramicJugBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!isCeramicJug(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            result.add(MACHINE_BLOCKS.get(id).get());
        }
        return Set.copyOf(result);
    }
    public static Set<Block> thermosBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!isThermos(entry)) continue;
            result.add(MACHINE_BLOCKS.get(ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            )).get());
        }
        return Set.copyOf(result);
    }
    public static Set<Block> bronzeDrumBlocks() {
        Set<Block> result = new java.util.LinkedHashSet<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (isBronzeDrum(entry)) result.add(MACHINE_BLOCKS.get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get());
        }
        return Set.copyOf(result);
    }

    private static float parseFloat(String value, float fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Map<ResourceLocation, Supplier<Block>> registerCatalogFormBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        COMPLETE_CATALOG.activeForms().stream()
            .filter(form -> form.kind() == ContentKind.BLOCK)
            .forEach(form -> {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, form.registryPath()
                );
                Supplier<Block> block = Gt6Registries.BLOCKS.register(
                    id.getPath(),
                    () -> new CatalogMaterialFormBlock(
                        BlockBehaviour.Properties.of()
                            .strength(3.0F, 6.0F)
                            .sound(SoundType.METAL)
                    )
                );
                if (blocks.putIfAbsent(id, block) != null) {
                    throw new IllegalStateException("Duplicate catalog form Block: " + id);
                }
            });
        return Collections.unmodifiableMap(blocks);
    }

    private static Supplier<org.gt6modern.neoforge.worldgen.BedrockOreFloorBlock>
            registerBedrockOreFloorBlock(ResourceLocation id) {
        return Gt6Registries.BLOCKS.register(
            id.getPath(),
            () -> new org.gt6modern.neoforge.worldgen.BedrockOreFloorBlock(
                BlockBehaviour.Properties.of()
                    // Loader_Ores.java L44-L45: hardness -1, resistance 3,600,000.
                    .strength(-1.0F, 3_600_000.0F)
                    .sound(SoundType.STONE)
                    .noLootTable()
            )
        );
    }

    private static Map<ResourceLocation, Supplier<Block>> bedrockOreFloorBlocksInLegacyOrder() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        blocks.put(BEDROCK_ORE_FLOOR_ID, castBlockSupplier(BEDROCK_ORE_FLOOR));
        blocks.put(
            BEDROCK_SMALL_ORE_FLOOR_ID,
            castBlockSupplier(BEDROCK_SMALL_ORE_FLOOR)
        );
        return Collections.unmodifiableMap(blocks);
    }

    private static Supplier<Block> castBlockSupplier(
        Supplier<? extends Block> supplier
    ) {
        return supplier::get;
    }

    private static Map<ResourceLocation, Supplier<Block>> registerCatalogTransportBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        COMPLETE_TRANSPORT_CATALOG.entries().forEach(definition -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                definition.id().namespace(), definition.id().path()
            );
            Supplier<Block> block = Gt6Registries.BLOCKS.register(
                id.getPath(),
                () -> new CatalogTransportBlock(
                    definition,
                    BlockBehaviour.Properties.of()
                        .strength(2.0F, 6.0F)
                        .sound(SoundType.METAL)
                        .noOcclusion()
                )
            );
            if (blocks.putIfAbsent(id, block) != null) {
                throw new IllegalStateException("Duplicate catalog transport Block: " + id);
            }
        });
        return Collections.unmodifiableMap(blocks);
    }

    private static Map<ResourceLocation, Supplier<Block>> registerCatalogStandaloneBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        COMPLETE_CATALOG.standaloneBlocks().forEach(entry -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, entry.registryPath()
            );
            Supplier<Block> block = id.getPath().equals("longdistpipe_01")
                ? Gt6Registries.BLOCKS.register(id.getPath(),
                    () -> new org.gt6modern.neoforge.machine.LongDistanceItemPipelineSegmentBlock(
                        BlockBehaviour.Properties.of().strength(5.0F, 20.0F).sound(SoundType.METAL)
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)))
                : org.gt6modern.neoforge.block.CatalogBaleBlock.handles(id.getPath())
                ? Gt6Registries.BLOCKS.register(id.getPath(), org.gt6modern.neoforge.block.CatalogBaleBlock::new)
                : org.gt6modern.neoforge.block.LegacyGrassVariantBlock.handles(id.getPath())
                    ? Gt6Registries.BLOCKS.register(id.getPath(), org.gt6modern.neoforge.block.LegacyGrassVariantBlock::create)
                : org.gt6modern.neoforge.block.LegacyColoredMaterialSlabBlock.handles(id.getPath())
                    ? Gt6Registries.BLOCKS.register(id.getPath(),
                        () -> org.gt6modern.neoforge.block.LegacyColoredMaterialSlabBlock.create(id.getPath()))
                : org.gt6modern.neoforge.block.LegacyColoredMaterialBlock.handles(id.getPath())
                    ? Gt6Registries.BLOCKS.register(id.getPath(),
                        () -> org.gt6modern.neoforge.block.LegacyColoredMaterialBlock.create(id.getPath()))
                : Gt6Registries.BLOCKS.registerSimpleBlock(
                    id.getPath(),
                    BlockBehaviour.Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE)
                );
            if (blocks.putIfAbsent(id, block) != null) {
                throw new IllegalStateException("Duplicate catalog standalone Block: " + id);
            }
        });
        return Collections.unmodifiableMap(blocks);
    }

    private static Map<ResourceLocation, Supplier<Block>> registerColoredClayPitBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        org.gt6modern.core.worldgen.OverworldColoredClayPits.definitions().forEach(definition -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                definition.targetBlock().namespace(),
                definition.targetBlock().path()
            );
            Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
                id.getPath(),
                BlockBehaviour.Properties.of()
                    .strength(0.5F, 0.5F)
                    .sound(SoundType.GRAVEL)
            );
            if (blocks.putIfAbsent(id, block) != null) {
                throw new IllegalStateException("Duplicate colored clay-pit Block: " + id);
            }
        });
        return Collections.unmodifiableMap(blocks);
    }

    private static Map<ResourceLocation, Supplier<Block>> registerNetherCrystalBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (String material : org.gt6modern.core.worldgen.NetherCrystalCatalog.MATERIAL_IDS) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, "nether_crystal_" + material
            );
            Supplier<Block> block = Gt6Registries.BLOCKS.register(id.getPath(), () ->
                new org.gt6modern.neoforge.block.NetherCrystalOreBlock(
                    BlockBehaviour.Properties.of().strength(0.3F, 1.5F).sound(SoundType.GLASS)
                        .requiresCorrectToolForDrops().noLootTable(), material
                )
            );
            if (blocks.putIfAbsent(id, block) != null) throw new IllegalStateException("Duplicate crystal Block: " + id);
        }
        return Collections.unmodifiableMap(blocks);
    }

    /**
     * T127G task 7 (D093) + task 9 (D096): stone-layer blocks for the
     * Overworld layer slice - vanilla-stone-tier hardness (legacy
     * BlockStones ride the vanilla {@code Material.rock} family; the exact
     * legacy multipliers stay with the future rock-dust/hammer batch).
     * Task 9's duplicate-family entries share their family's block
     * identity (legacy frequency is entry share, not block count), so the
     * registration is keyed by distinct block id.
     */
    private static Map<ResourceLocation, Supplier<Block>> registerStoneLayerBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (var definition
                : org.gt6modern.core.worldgen.OverworldStoneLayers.layers()) {
            if (!definition.stoneBlock().namespace().equals("gt6modern")) {
                continue;
            }
            registerStoneLayerBlock(
                blocks, ResourceLocation.fromNamespaceAndPath(
                    definition.stoneBlock().namespace(), definition.stoneBlock().path()
                )
            );
            registerStoneLayerBlock(
                blocks, ResourceLocation.fromNamespaceAndPath(
                    definition.deepslateBlock().namespace(),
                    definition.deepslateBlock().path()
                )
            );
            for (String prefix : java.util.List.of("cobble_", "mossy_")) {
                registerStoneLayerBlock(blocks, ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", prefix + definition.stoneBlock().path()));
            }
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static void registerStoneLayerBlock(
        Map<ResourceLocation, Supplier<Block>> blocks,
        ResourceLocation id
    ) {
        if (blocks.containsKey(id)) {
            // Duplicate-family entries (D096) share the family's block.
            return;
        }
        Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
            id.getPath(),
            BlockBehaviour.Properties.of()
                .strength(1.5F, 6.0F)
                .sound(SoundType.STONE)
        );
        blocks.put(id, block);
    }

    private static Map<ResourceLocation, Supplier<Block>> registerStoneLayerOreBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
            var id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
            var block = Gt6Registries.BLOCKS.registerSimpleBlock(id.getPath(),
                BlockBehaviour.Properties.of().strength(3.0F, 3.0F).sound(SoundType.STONE));
            blocks.put(id, block);
        }
        return Collections.unmodifiableMap(blocks);
    }

    /**
     * T127G task 9 (D096): one {@code LiquidBlock} per GT-owned spring
     * body fluid (four oils, natural gas, geothermal water), bound to the
     * T127C fluid registration. No BlockItems: the fluids are only
     * reachable through their buckets, like vanilla water/lava.
     */
    private static Map<ResourceLocation, Supplier<Block>> registerFluidBodyBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (var spring : org.gt6modern.core.worldgen.OverworldFluidSprings.springs()) {
            var fluidId = spring.bodyFluid();
            if (!"gt6modern".equals(fluidId.value().namespace())) {
                continue;
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                fluidId.value().namespace(), fluidId.value().path()
            );
            Supplier<net.neoforged.neoforge.fluids.BaseFlowingFluid> source =
                () -> (net.neoforged.neoforge.fluids.BaseFlowingFluid)
                    org.gt6modern.neoforge.fluid.Gt6Fluids.source(fluidId).get();
            Supplier<Block> block = Gt6Registries.BLOCKS.register(
                id.getPath(),
                () -> new net.minecraft.world.level.block.LiquidBlock(
                    source.get(),
                    BlockBehaviour.Properties.of()
                        .replaceable()
                        .liquid()
                        .strength(100.0F, 1000.0F)
                        .noLootTable()
                )
            );
            Supplier<Block> duplicate = blocks.putIfAbsent(id, block);
            if (duplicate != null) {
                throw new IllegalStateException(
                    "Duplicate fluid body Block registration: " + id
                );
            }
        }
        return Collections.unmodifiableMap(blocks);
    }

    /**
     * T127G task 10 (D097): the W-G/H decoration block family. The log
     * blocks are {@code RotatedPillarBlock}s so the ground-log axis cases
     * and tree trunks keep their orientation; everything else is a plain
     * block (the bush multi-tile side geometry remains deferred; berry
     * maturity/picking is supplied by {@link BushBlock}). Hardness follows
     * the legacy families:
     * logs/leaves ride the vanilla wood/leaves tiers, sands/peat the
     * shovel tiers, prismarine the stone tier.
     */
    private static Map<ResourceLocation, Supplier<Block>> registerDecorBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        // Prismarine pair (BlocksGT.PrismarineDark/PrismarineLight).
        registerSimpleDecor(blocks, "prismarine_dark",
            BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.STONE));
        registerSimpleDecor(blocks, "prismarine_light",
            BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.STONE));
        // The three GT sand variants (BlockSands.java L34-L36).
        for (var sand : org.gt6modern.core.worldgen.OverworldBlackSand.SAND_VARIANTS) {
            registerSimpleDecor(blocks, sand.path(),
                BlockBehaviour.Properties.of().strength(0.5F, 0.5F).sound(SoundType.SAND));
        }
        // Peat (BlocksGT.Diggables meta 2).
        registerSimpleDecor(blocks, "peat",
            BlockBehaviour.Properties.of().strength(0.5F, 0.5F).sound(SoundType.GRAVEL));
        // Red Clay (BlocksGT.Diggables meta 3; NetherClay replaces netherrack
        // with it at the lava-surface band, WD.java L429-L430 waterLevel 31).
        registerSimpleDecor(blocks, "red_clay",
            BlockBehaviour.Properties.of().strength(0.5F, 0.5F).sound(SoundType.GRAVEL));
        // The four ground logs (BlocksGT.Log1 metas 0-3).
        for (var variant : org.gt6modern.core.worldgen.OverworldGroundLogs.VARIANTS) {
            blocks.put(ResourceLocation.parse(variant.blockId().toString()), Gt6Registries.BLOCKS.register(
                variant.blockId().path(), () -> new org.gt6modern.neoforge.block.GroundLogBlock(
                    BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.WOOD), variant)));
        }
        // The nine tree log/leaves pairs (BlocksGT.LogA/B/C + Leaves).
        for (var species : org.gt6modern.core.worldgen.OverworldTrees.SPECIES) {
            blocks.put(ResourceLocation.parse(species.logBlock().toString()),
                Gt6Registries.BLOCKS.register(species.logBlock().path(),
                    () -> new org.gt6modern.neoforge.block.Gt6TreeLogBlock(
                        BlockBehaviour.Properties.of().strength(2.0F, 2.0F).sound(SoundType.WOOD), species)));
            registerLogDecor(blocks, org.gt6modern.neoforge.block.Gt6TreeLogBlock.beamId(species).path());
            blocks.put(ResourceLocation.fromNamespaceAndPath(
                species.leavesBlock().namespace(), species.leavesBlock().path()),
                Gt6Registries.BLOCKS.register(species.leavesBlock().path(),
                () -> new org.gt6modern.neoforge.block.Gt6LeavesBlock(
                BlockBehaviour.Properties.of().strength(0.2F, 0.2F).randomTicks()
                    .sound(SoundType.GRASS).noOcclusion().isValidSpawn(
                        (state, level, pos, entity) -> false
                    ).isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false), species)));
            Supplier<Block> sapling = Gt6Registries.BLOCKS.register(
                species.saplingBlock().path(),
                () -> new org.gt6modern.neoforge.block.Gt6SaplingBlock(
                    species,
                    BlockBehaviour.Properties.of().strength(0.0F, 0.0F)
                        .sound(SoundType.GRASS).noCollission().noOcclusion()
                        .randomTicks()
                )
            );
            ResourceLocation saplingId = ResourceLocation.fromNamespaceAndPath(
                species.saplingBlock().namespace(), species.saplingBlock().path()
            );
            if (blocks.put(saplingId, sapling) != null) {
                throw new IllegalStateException(
                    "Duplicate decor sapling Block: " + species.saplingBlock()
                );
            }
        }
        // Existing MTE32756 clean surface stick: thin shape, pickup and biome material drops.
        blocks.put(ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "sticks"),
            Gt6Registries.BLOCKS.register("sticks", () -> new org.gt6modern.neoforge.block.SurfaceStickBlock(
                BlockBehaviour.Properties.of().strength(0.25F, 0.0F).sound(SoundType.WOOD).noCollission().noOcclusion())));
        // Glowtus (16-variant property block).
        Supplier<Block> glowtus = Gt6Registries.BLOCKS.register(
            "glowtus",
            () -> new org.gt6modern.neoforge.block.GlowtusBlock(
                BlockBehaviour.Properties.of().strength(0.0F, 0.0F)
                    .sound(SoundType.GRASS).noOcclusion()
                    // BlockGlowtus.java L51-L52: no opacity, light value 15.
                    .lightLevel(state -> 15)
            )
        );
        if (blocks.put(ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, "glowtus"), glowtus) != null) {
            throw new IllegalStateException("Duplicate glowtus Block");
        }
        // Bush (MTE 32759): same existing identity, now with berry maturity/picking.
        Supplier<Block> bush = Gt6Registries.BLOCKS.register(
            "bush",
            () -> new BushBlock(
                BlockBehaviour.Properties.of().strength(0.2F, 0.2F)
                    .sound(SoundType.GRASS).noOcclusion()
            )
        );
        if (blocks.put(ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, "bush"), bush) != null) {
            throw new IllegalStateException("Duplicate bush Block");
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static void registerSimpleDecor(
        Map<ResourceLocation, Supplier<Block>> blocks, String path,
        BlockBehaviour.Properties properties
    ) {
        Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(path, properties);
        if (blocks.put(ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, path), block) != null) {
            throw new IllegalStateException("Duplicate decor Block: " + path);
        }
    }

    private static void registerLogDecor(
        Map<ResourceLocation, Supplier<Block>> blocks, String path
    ) {
        Supplier<Block> block = Gt6Registries.BLOCKS.register(
            path,
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(
                BlockBehaviour.Properties.of().strength(2.0F, 2.0F).sound(SoundType.WOOD)
            )
        );
        if (blocks.put(ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, path), block) != null) {
            throw new IllegalStateException("Duplicate decor log Block: " + path);
        }
    }

    /**
     * T127G task 10 (D097): one {@code LiquidBlock} per surface-water
     * fluid (sea water / river water / dirty water, Loader_Blocks.java
     * L135-L138), bound to the T127C fluid registration. No BlockItems,
     * like the spring body blocks.
     */
    private static Map<ResourceLocation, Supplier<Block>> registerSurfaceWaterBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (var pass : org.gt6modern.core.worldgen.OverworldSurfaceWaters.PASSES) {
            var fluidId = org.gt6modern.core.fluid.FluidId.gt6Modern(
                pass.blockId().path()
            );
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, pass.blockId().path()
            );
            Supplier<net.neoforged.neoforge.fluids.BaseFlowingFluid> source =
                () -> (net.neoforged.neoforge.fluids.BaseFlowingFluid)
                    org.gt6modern.neoforge.fluid.Gt6Fluids.source(fluidId).get();
            Supplier<Block> block = Gt6Registries.BLOCKS.register(
                id.getPath(),
                () -> new net.minecraft.world.level.block.LiquidBlock(
                    source.get(),
                    BlockBehaviour.Properties.of()
                        .replaceable()
                        .liquid()
                        .strength(100.0F, 1000.0F)
                        .noLootTable()
                )
            );
            if (blocks.put(id, block) != null) {
                throw new IllegalStateException(
                    "Duplicate surface-water Block registration: " + id
                );
            }
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static Map<ResourceLocation, Supplier<Block>> registerOreBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            registerOreBlock(blocks, family.stoneId(), 3.0F, 3.0F);
            registerOreBlock(blocks, family.deepslateId(), 3.0F, 3.0F);
            // Loader_Ores L65-66: normal sediment ores keep gravity and
            // the exact gravel/sand strength just like the small carriers.
            if (family.hasSedimentOre()) {
                registerFallingSmallOreBlock(blocks, family.gravelOreId(),
                    0.6F, 0.8F, SoundType.GRAVEL, -8_356_741);
                registerFallingSmallOreBlock(blocks, family.sandOreId(),
                    0.4F, 0.6F, SoundType.SAND, 0xDBD3A0);
            }
            // T127G task 6 (D092): legacy small ores are soft single blocks
            // (Loader_Ores.java L69: hardness/resistance 1.0 vs the normal
            // ore family's 3.0).
            if (family.hasSmallOre()) {
                registerSmallOreBlock(blocks, family.smallStoneId(), 1.0F, 1.0F);
                registerSmallOreBlock(blocks, family.smallDeepslateId(), 1.0F, 1.0F);
            }
            // WD.setSmallOre L774-L775; Loader_Ores L73-L74. These exact
            // gravel/sand carriers retain the host family's gravity, sound
            // and legacy strength while keeping D092's temporary self-drop.
            if (family.hasGravelSmallOre()) {
                registerFallingSmallOreBlock(
                    blocks,
                    family.gravelSmallId(),
                    0.6F,
                    0.8F,
                    SoundType.GRAVEL,
                    -8_356_741
                );
            }
            if (family.hasSandSmallOre()) {
                registerFallingSmallOreBlock(
                    blocks,
                    family.sandSmallId(),
                    0.4F,
                    0.6F,
                    SoundType.SAND,
                    0xDBD3A0
                );
            }
            // T127G-W-I1 (D099): exact netherrack carrier lane. These ids are
            // independent of the Overworld small-carrier eligibility and keep
            // Loader_Ores.java L71's softer 0.5/0.5 base strength.
            if (family.hasNetherrackSmallOre()) {
                registerSmallOreBlock(
                    blocks,
                    family.netherrackSmallId(),
                    0.5F,
                    0.5F
                );
            }
            // T127G-W-I2 (D100): normal netherrack-hosted ore carriers for
            // the Nether bedrock-ore catalog primaries (legacy
            // BlocksGT.oreNetherrack lane). Loader_Ores.java L63 gives the
            // dedicated Netherrack carrier the host's 0.5/0.5 strength.
            if (family.hasNetherrackOre()) {
                registerOreBlock(blocks, family.netherrackOreId(), 0.5F, 0.5F);
            }
            // T127G-W-END (D122; renumbers the void predeclared D103): the
            // legacy BlocksGT.oreSmallEndstone lane keeps Loader_Ores.java
            // L72's exact 1.0/2.0 small-ore strength.
            if (family.hasEndStoneSmallOre()) {
                registerSmallOreBlock(
                    blocks,
                    family.endStoneSmallId(),
                    1.0F,
                    2.0F
                );
            }
            // T127G-W-END (D122): normal end-stone-hosted ore carriers for
            // the End large-vein role materials (legacy BlocksGT.oreEndstone
            // lane). Vanilla end stone is 3.0/3.0, so the dedicated carrier
            // inherits the normal ore family strength.
            if (family.hasEndStoneOre()) {
                registerOreBlock(blocks, family.endStoneOreId(), 3.0F, 3.0F);
            }
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static void registerSmallOreBlock(
        Map<ResourceLocation, Supplier<Block>> blocks,
        ResourceLocation id,
        float destroyTime,
        float explosionResistance
    ) {
        Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
            id.getPath(),
            BlockBehaviour.Properties.of()
                .strength(destroyTime, explosionResistance)
                .sound(SoundType.STONE)
        );
        Supplier<Block> duplicate = blocks.putIfAbsent(id, block);
        if (duplicate != null) {
            throw new IllegalStateException(
                "Duplicate starter small-ore Block registration: " + id
            );
        }
    }

    private static void registerFallingSmallOreBlock(
        Map<ResourceLocation, Supplier<Block>> blocks,
        ResourceLocation id,
        float destroyTime,
        float explosionResistance,
        SoundType sound,
        int dustColor
    ) {
        Supplier<Block> block = Gt6Registries.BLOCKS.register(
            id.getPath(),
            () -> new ColoredFallingBlock(
                new ColorRGBA(dustColor),
                BlockBehaviour.Properties.of()
                    .strength(destroyTime, explosionResistance)
                    .sound(sound)
            )
        );
        Supplier<Block> duplicate = blocks.putIfAbsent(id, block);
        if (duplicate != null) {
            throw new IllegalStateException(
                "Duplicate falling small-ore Block registration: " + id
            );
        }
    }

    private static void registerOreBlock(
        Map<ResourceLocation, Supplier<Block>> blocks,
        ResourceLocation id,
        float destroyTime,
        float explosionResistance
    ) {
        Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
            id.getPath(),
            BlockBehaviour.Properties.of()
                .strength(destroyTime, explosionResistance)
                .sound(SoundType.STONE)
        );
        Supplier<Block> duplicate = blocks.putIfAbsent(id, block);
        if (duplicate != null) {
            throw new IllegalStateException("Duplicate starter ore Block registration: " + id);
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Gt6Blocks::validateRuntimeRegistry);
    }

    private static void validateRuntimeRegistry() {
        var expectedStandaloneBlockIds = COMPLETE_CATALOG.standaloneBlocks().stream()
            .map(entry -> ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, entry.registryPath()))
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        if (CATALOG_FORM_BLOCKS.size() != 119
                || !CATALOG_STANDALONE_BLOCKS.keySet().equals(expectedStandaloneBlockIds)) {
            throw new IllegalStateException("Incomplete catalog Block registration");
        }
        validateCatalogBlocks(CATALOG_FORM_BLOCKS);
        validateCatalogBlocks(CATALOG_STANDALONE_BLOCKS);
        if (CATALOG_TRANSPORT_BLOCKS.size() != 1_096) {
            throw new IllegalStateException("Incomplete catalog transport Block registration");
        }
        validateCatalogBlocks(CATALOG_TRANSPORT_BLOCKS);
        CATALOG_TRANSPORT_BLOCKS.forEach((id, block) -> {
            if (block.get().asItem() != Gt6Items.catalogTransportItems().get(id).get()) {
                throw new IllegalStateException("Catalog transport BlockItem mismatch: " + id);
            }
        });
        // 4 starter ores + 3 T127G coal-family ores (coal/lignite/oil_shale)
        // + 2 T127G W-A1 vein ores (bauxite/ilmenite, D088)
        // + 79 T127G task 4 vein ores (D089: 71 LargeVeinMaterials incl.
        // thorium, 7 bulk vein-role metals, rutile)
        // + 12 T127G task 5 bedrock-ore primaries (D091)
        // + 9 T127G task 6 ore families (D092: 7 SmallOreMaterials incl.
        // pyrite/sulfur, bulk zinc/bismuth extraTags) — 109 families x 2,
        // plus 57 small-ore materials x 2 host variants (37 fixed + 20
        // GEN_GEMS loop expansions incl. peridot)
        // + 8 T127G task 8 stone-layer ore primaries (D094: amethyst, topaz,
        // tanzanite, blue_topaz, mithril, diamond_pink, brown/yellow
        // limonite) — 117 families x 2 + 114 small = 348.
        // + 5 T127G task 9 inline-site primaries (D096: stannite, kesterite,
        // tantalite, columbite, sapphire) — 122 families x 2 + 114 small
        // = 358; task 11 (D098) registers nikolite (new family, +2 ore
        // +2 small) and adds the 5 already-registered GEN_GEMS primaries
        // (sapphire/topaz/blue_topaz/tanzanite/amethyst, +2 small each) —
        // 123 families x 2 + 126 small = 372. Stone-layer ore sites of
        // materials outside the small-ore catalog keep failing small
        // placement and fall through (legacy oreSmall surface).
        // D099: Efrine adds two normal host ores and the Nether catalog adds
        // exactly three netherrack small carriers: 372 + 2 + 3 = 377.
        // D100 (W-I2): five pure-Nether bedrock primaries add their host
        // pairs, the 38 Nether-bedrock material paths add normal
        // netherrack carriers and 36 more small netherrack carriers:
        // 377 + 10 + 38 + 36 = 461.
        // D122 (W-END; renumbers the void predeclared D103): the four End
        // materials add their host pairs (+8), the nine End small-ore
        // primaries add endstone small carriers (+9) and platinum gains
        // ORE_FORMS (+2): 461 + 8 + 9 + 2 + the 14 endstone normal
        // carriers = 494. The reviewed gem, stone-site, fluorite, KNO3,
        // Balas Ruby/Spinel and Aventurine-B slices bring the active SMALL_ORE
        // producer union to 127 materials (254 gravel/sand carriers) and the
        // complete host-aware ore registry to 920 blocks. P12-F02 then promotes
        // Kaolinite, Alumina, Arsenic and Aluminium Hydroxide to reviewed ore
        // byproducts with ORE_FORMS, adding two host carriers each (+8).
        var expectedOreIds = StarterOreBlockFamilies.entries().stream()
            .flatMap(family -> family.oreIds().stream())
            .collect(java.util.stream.Collectors.toSet());
        if (!ORE_BLOCKS.keySet().equals(expectedOreIds)) {
            throw new IllegalStateException(
                "Host-aware ore Blocks do not match the declared carrier families"
            );
        }
        if (BEDROCK_ORE_FLOOR_BLOCKS.size() != 2) {
            throw new IllegalStateException(
                "Expected the two legacy bedrock-ore floor Blocks"
            );
        }
        BEDROCK_ORE_FLOOR_BLOCKS.forEach((id, block) -> {
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block.get()))) {
                throw new IllegalStateException(
                    "Bedrock-ore floor Block registry mismatch: " + id
                );
            }
            if (block.get().asItem() != net.minecraft.world.item.Items.AIR) {
                throw new IllegalStateException(
                    "Bedrock-ore floor Block must not have a BlockItem: " + id
                );
            }
        });
        // T127G task 7 (D093): 8 rock materials x stone/deepslate hosts.
        long expectedStoneLayerBlocks =
            org.gt6modern.core.worldgen.OverworldStoneLayers.layers().stream()
                .flatMap(layer -> java.util.stream.Stream.of(
                    layer.stoneBlock(), layer.deepslateBlock(),
                    new org.gt6modern.core.registry.NamespacedId(layer.stoneBlock().namespace(),
                        "cobble_" + layer.stoneBlock().path()),
                    new org.gt6modern.core.registry.NamespacedId(layer.stoneBlock().namespace(),
                        "mossy_" + layer.stoneBlock().path())))
                .filter(id -> id.namespace().equals("gt6modern"))
                .distinct().count();
        if (STONE_LAYER_BLOCKS.size() != expectedStoneLayerBlocks) {
            throw new IllegalStateException(
                "Expected " + expectedStoneLayerBlocks + " stone-layer Blocks, found "
                    + STONE_LAYER_BLOCKS.size()
            );
        }
        // T127G task 9 (D096): 6 GT-owned spring body fluids (four oils,
        // natural gas, geothermal water; lava uses the vanilla block).
        if (FLUID_BODY_BLOCKS.size() != 6) {
            throw new IllegalStateException(
                "Expected 6 fluid-spring body Blocks, found "
                    + FLUID_BODY_BLOCKS.size()
            );
        }
        if (!FLUID_SPRING_INDICATOR_GRASS_ID.equals(BuiltInRegistries.BLOCK.getKey(
                FLUID_SPRING_INDICATOR_GRASS.get()))) {
            throw new IllegalStateException("Fluid spring indicator grass registry mismatch");
        }
        // T127G task 10 (D097) + W-I3a (D101) + tree growth: 41 decoration blocks
        // (prismarine 2, sands 3, peat 1, red clay 1, ground logs 4, tree
        // logs+leaves 18, saplings 9, plants 3) + 3 surface-water fluid blocks (no
        // BlockItems).
        if (DECOR_BLOCKS.size() != 50) {
            throw new IllegalStateException(
                "Expected 50 decoration Blocks, found " + DECOR_BLOCKS.size()
            );
        }
        if (SURFACE_WATER_BLOCKS.size() != 3) {
            throw new IllegalStateException(
                "Expected 3 surface-water Blocks, found "
                    + SURFACE_WATER_BLOCKS.size()
            );
        }
        if (COLORED_CLAY_PIT_BLOCKS.size() != 4) {
            throw new IllegalStateException(
                "Expected 4 colored clay-pit Blocks, found "
                    + COLORED_CLAY_PIT_BLOCKS.size()
            );
        }
        COLORED_CLAY_PIT_BLOCKS.forEach((id, block) -> {
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block.get()))) {
                throw new IllegalStateException("Colored clay-pit Block mismatch: " + id);
            }
            if (block.get().asItem() != Gt6Items.coloredClayPitBlockItems().get(id).get()) {
                throw new IllegalStateException(
                    "Colored clay-pit Block does not resolve to its BlockItem: " + id
                );
            }
        });
        DECOR_BLOCKS.forEach((id, block) -> {
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block.get()))) {
                throw new IllegalStateException(
                    "Decoration Block registry mismatch: " + id
                );
            }
            if (block.get().asItem()
                    != Gt6Items.decorBlockItems().get(id).get()) {
                throw new IllegalStateException(
                    "Decoration Block does not resolve to its BlockItem: " + id
                );
            }
        });
        SURFACE_WATER_BLOCKS.forEach((id, block) -> {
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block.get()))) {
                throw new IllegalStateException(
                    "Surface-water Block registry mismatch: " + id
                );
            }
            if (block.get().asItem() != net.minecraft.world.item.Items.AIR) {
                throw new IllegalStateException(
                    "Surface-water Block must not have a BlockItem: " + id
                );
            }
        });
        FLUID_BODY_BLOCKS.forEach((id, block) -> {
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block.get()))) {
                throw new IllegalStateException(
                    "Fluid-spring body Block registry mismatch: " + id
                );
            }
        });
        STONE_LAYER_BLOCKS.forEach((id, block) -> {
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block.get()))) {
                throw new IllegalStateException(
                    "Stone-layer Block registry mismatch: " + id
                );
            }
            if (block.get().asItem()
                    != Gt6Items.stoneLayerBlockItems().get(id).get()) {
                throw new IllegalStateException(
                    "Stone-layer Block does not resolve to its matching BlockItem: "
                        + id
                );
            }
        });
        for (Map.Entry<ResourceLocation, Supplier<Block>> entry : ORE_BLOCKS.entrySet()) {
            Block block = entry.getValue().get();
            ResourceLocation actualId = BuiltInRegistries.BLOCK.getKey(block);
            if (!entry.getKey().equals(actualId)) {
                throw new IllegalStateException(
                    "Starter Block registry mismatch; expected " + entry.getKey()
                        + " but found " + actualId
                );
            }
            if (block.asItem() != Gt6Items.oreBlockItems().get(entry.getKey()).get()) {
                throw new IllegalStateException(
                    "Starter ore Block does not resolve to its matching BlockItem: "
                        + entry.getKey()
                );
            }
        }
        if (!KINETIC_CRUSHER_ID.equals(BuiltInRegistries.BLOCK.getKey(KINETIC_CRUSHER.get()))) {
            throw new IllegalStateException("Kinetic Crusher Block registry mismatch");
        }
        if (KINETIC_CRUSHER.get().asItem() != Gt6Items.KINETIC_CRUSHER.get()) {
            throw new IllegalStateException("Kinetic Crusher BlockItem registry mismatch");
        }
        if (!BRONZE_STEAM_ENGINE_ID.equals(
            BuiltInRegistries.BLOCK.getKey(BRONZE_STEAM_ENGINE.get())
        )) {
            throw new IllegalStateException("Bronze Steam Engine Block registry mismatch");
        }
        if (BRONZE_STEAM_ENGINE.get().asItem() != Gt6Items.BRONZE_STEAM_ENGINE.get()) {
            throw new IllegalStateException("Bronze Steam Engine BlockItem registry mismatch");
        }
        if (!BRONZE_FLUID_PIPE_ID.equals(
            BuiltInRegistries.BLOCK.getKey(BRONZE_FLUID_PIPE.get())
        )) {
            throw new IllegalStateException("Bronze Fluid Pipe Block registry mismatch");
        }
        if (BRONZE_FLUID_PIPE.get().asItem() != Gt6Items.BRONZE_FLUID_PIPE.get()) {
            throw new IllegalStateException("Bronze Fluid Pipe BlockItem registry mismatch");
        }
        if (!BRASS_ITEM_PIPE_ID.equals(
            BuiltInRegistries.BLOCK.getKey(BRASS_ITEM_PIPE.get())
        )) {
            throw new IllegalStateException("Brass Item Pipe Block registry mismatch");
        }
        if (BRASS_ITEM_PIPE.get().asItem() != Gt6Items.BRASS_ITEM_PIPE.get()) {
            throw new IllegalStateException("Brass Item Pipe BlockItem registry mismatch");
        }
        if (!SURFACE_ROCK_ID.equals(
            BuiltInRegistries.BLOCK.getKey(SURFACE_ROCK.get())
        )) {
            throw new IllegalStateException("Surface Rock Block registry mismatch");
        }
        if (SURFACE_ROCK.get().asItem() != net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException("Surface Rock must not have a BlockItem");
        }
        if (!STONE_LAYER_INDICATOR_ROCK_ID.equals(
            BuiltInRegistries.BLOCK.getKey(STONE_LAYER_INDICATOR_ROCK.get())
        )) {
            throw new IllegalStateException("Stone-layer indicator Rock registry mismatch");
        }
        if (STONE_LAYER_INDICATOR_ROCK.get().asItem()
            != net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException(
                "Stone-layer indicator Rock must not have a BlockItem"
            );
        }
    }

    private static void validateCatalogBlocks(Map<ResourceLocation, Supplier<Block>> blocks) {
        blocks.forEach((id, block) -> {
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block.get()))) {
                throw new IllegalStateException("Catalog Block registry mismatch: " + id);
            }
        });
    }
}
