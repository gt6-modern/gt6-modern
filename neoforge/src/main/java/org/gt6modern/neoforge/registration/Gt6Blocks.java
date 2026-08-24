// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.machine.CrusherBlock;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlock;
import org.gt6modern.neoforge.machine.MachineBlock;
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
import org.gt6modern.neoforge.block.SurfaceRockBlock;

/** Starter world blocks selected for the ore-to-metal vertical slice. */
public final class Gt6Blocks {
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
    // T127G task 9 (D096): the fluid-spring body blocks (one LiquidBlock
    // per GT-owned spring fluid; the lava spring uses the vanilla block).
    private static final Map<ResourceLocation, Supplier<Block>> FLUID_BODY_BLOCKS =
        registerFluidBodyBlocks();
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

    private Gt6Blocks() {
    }

    static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6Blocks::onCommonSetup);
    }

    public static Map<ResourceLocation, Supplier<Block>> oreBlocks() {
        return ORE_BLOCKS;
    }

    public static Map<ResourceLocation, Supplier<Block>> stoneLayerBlocks() {
        return STONE_LAYER_BLOCKS;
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
        ids.add(KINETIC_CRUSHER_ID);
        ids.add(BRONZE_STEAM_ENGINE_ID);
        ids.add(BRONZE_FLUID_PIPE_ID);
        ids.add(BRASS_ITEM_PIPE_ID);
        ids.addAll(CATALOG_STANDALONE_BLOCKS.keySet());
        ids.addAll(CATALOG_TRANSPORT_BLOCKS.keySet());
        ids.addAll(MACHINE_BLOCKS.keySet());
        ids.addAll(STONE_LAYER_BLOCKS.keySet());
        ids.sort(ResourceLocation::compareTo);
        return java.util.List.copyOf(ids);
    }

    public static Map<ResourceLocation, Supplier<Block>> machineBlocks() {
        return MACHINE_BLOCKS;
    }

    public static Map<MachineFamily, java.util.List<ResourceLocation>> machineBlockIdsByFamily() {
        Map<MachineFamily, java.util.List<ResourceLocation>> result = new LinkedHashMap<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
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

    private static Map<ResourceLocation, Supplier<Block>> registerMachineBlocks() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (MachineCatalogEntry entry : catalog.entries()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            Supplier<Block> block = Gt6Registries.BLOCKS.register(
                id.getPath(),
                () -> new MachineBlock(
                    BlockBehaviour.Properties.of()
                        .strength(
                            parseFloat(entry.hardness(), 4.0F),
                            parseFloat(entry.resistance(), 6.0F)
                        )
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
            Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
                id.getPath(),
                BlockBehaviour.Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE)
            );
            if (blocks.putIfAbsent(id, block) != null) {
                throw new IllegalStateException("Duplicate catalog standalone Block: " + id);
            }
        });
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

    private static Map<ResourceLocation, Supplier<Block>> registerOreBlocks() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            registerOreBlock(blocks, family.stoneId());
            registerOreBlock(blocks, family.deepslateId());
            // T127G task 6 (D092): legacy small ores are soft single blocks
            // (Loader_Ores.java L69: hardness/resistance 1.0 vs the normal
            // ore family's 3.0).
            if (family.hasSmallOre()) {
                registerSmallOreBlock(blocks, family.smallStoneId());
                registerSmallOreBlock(blocks, family.smallDeepslateId());
            }
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static void registerSmallOreBlock(
        Map<ResourceLocation, Supplier<Block>> blocks,
        ResourceLocation id
    ) {
        Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
            id.getPath(),
            BlockBehaviour.Properties.of()
                .strength(1.0F, 1.0F)
                .sound(SoundType.STONE)
        );
        Supplier<Block> duplicate = blocks.putIfAbsent(id, block);
        if (duplicate != null) {
            throw new IllegalStateException(
                "Duplicate starter small-ore Block registration: " + id
            );
        }
    }

    private static void registerOreBlock(
        Map<ResourceLocation, Supplier<Block>> blocks,
        ResourceLocation id
    ) {
        Supplier<Block> block = Gt6Registries.BLOCKS.registerSimpleBlock(
            id.getPath(),
            BlockBehaviour.Properties.of()
                .strength(3.0F, 3.0F)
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
        if (CATALOG_FORM_BLOCKS.size() != 119 || CATALOG_STANDALONE_BLOCKS.size() != 101) {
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
        // = 358. Stone-layer ore sites of materials outside the small-ore
        // catalog keep failing small placement and fall through (legacy
        // oreSmall surface).
        if (ORE_BLOCKS.size() != 358) {
            throw new IllegalStateException(
                "Expected 358 host-aware ore Blocks, found " + ORE_BLOCKS.size()
            );
        }
        // T127G task 7 (D093): 8 rock materials x stone/deepslate hosts.
        if (STONE_LAYER_BLOCKS.size() != 16) {
            throw new IllegalStateException(
                "Expected 16 stone-layer Blocks, found " + STONE_LAYER_BLOCKS.size()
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
    }

    private static void validateCatalogBlocks(Map<ResourceLocation, Supplier<Block>> blocks) {
        blocks.forEach((id, block) -> {
            if (!id.equals(BuiltInRegistries.BLOCK.getKey(block.get()))) {
                throw new IllegalStateException("Catalog Block registry mismatch: " + id);
            }
        });
    }
}
