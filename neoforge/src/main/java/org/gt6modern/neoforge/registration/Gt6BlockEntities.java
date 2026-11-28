// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.neoforge.machine.CrusherBlockEntity;
import org.gt6modern.neoforge.machine.BarometerGasCylinderBlockEntity;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlockEntity;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.MeasuringPotBlockEntity;
import org.gt6modern.neoforge.machine.PorcelainCupBlockEntity;
import org.gt6modern.neoforge.machine.CeramicJugBlockEntity;
import org.gt6modern.neoforge.machine.ThermosBlockEntity;
import org.gt6modern.neoforge.machine.BronzeDrumBlockEntity;
import org.gt6modern.neoforge.machine.RotationalPumpBlockEntity;
import org.gt6modern.neoforge.machine.HandCrankBlockEntity;
import org.gt6modern.neoforge.machine.ToolAnvilBlockEntity;
import org.gt6modern.neoforge.machine.ToolAnvilBlock;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlock;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolSmelteryBlock;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.machine.AutoToolBlock;
import org.gt6modern.neoforge.machine.AutoToolBlockEntity;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.block.CatalogMaterialFormBlockEntity;
import org.gt6modern.neoforge.block.BushBlockEntity;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Deferred BlockEntity types for the first machine slice. */
public final class Gt6BlockEntities {
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlockEntity>> LONG_DISTANCE_ITEM_PIPELINE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("long_distance_item_pipeline", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlockEntity::new,
            Set.of(Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/10060")).get()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.LongDistanceFluidPipelineBlockEntity>> LONG_DISTANCE_FLUID_PIPELINE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("long_distance_fluid_pipeline", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.LongDistanceFluidPipelineBlockEntity::new,
            Set.of(Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/fluid_tank/10061")).get()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity>> CATALOG_FLUID_STORAGE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("catalog_fluid_storage", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity::new, Gt6Blocks.catalogFluidStorageBlocks(), null));

    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.block.SapBagBlockEntity>> SAP_BAG =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("sap_bag", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.block.SapBagBlockEntity::new,
            Set.of(org.gt6modern.neoforge.block.SapBagBlock.registered()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.block.TreeHoleBlockEntity>> TREE_HOLE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tree_hole", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.block.TreeHoleBlockEntity::new, Gt6Blocks.treeHoleBlocks(), null));
    public static final Supplier<BlockEntityType<StoneLayerIndicatorRockBlockEntity>>
        STONE_LAYER_INDICATOR_ROCK = Gt6Registries.BLOCK_ENTITY_TYPES.register(
            Gt6Blocks.STONE_LAYER_INDICATOR_ROCK_ID.getPath(),
            () -> new BlockEntityType<>(
                StoneLayerIndicatorRockBlockEntity::new,
                Set.of(Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get()),
                null
            )
        );
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.worldgen.BedrockOreFloorBlockEntity>>
        BEDROCK_ORE_FLOOR = Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "bedrock_ore_floor",
            () -> new BlockEntityType<>(
                org.gt6modern.neoforge.worldgen.BedrockOreFloorBlockEntity::new,
                Set.of(
                    Gt6Blocks.BEDROCK_ORE_FLOOR.get(),
                    Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get()
                ),
                null
            )
        );
    public static final Supplier<BlockEntityType<BushBlockEntity>> BUSH =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("bush", () -> new BlockEntityType<>(
            BushBlockEntity::new, Set.of(Gt6Blocks.bushBlock()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.worldgen.FluidSpringBlockEntity>> FLUID_SPRING =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("fluid_spring", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.worldgen.FluidSpringBlockEntity::new,
            Set.of(Gt6Blocks.FLUID_SPRING.get()), null));
    public static final Supplier<BlockEntityType<MeasuringPotBlockEntity>> MEASURING_POT =
        Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "measuring_pot",
            () -> new BlockEntityType<>(MeasuringPotBlockEntity::new, Gt6Blocks.measuringPotBlocks(), null)
        );
    public static final Supplier<BlockEntityType<PorcelainCupBlockEntity>> PORCELAIN_CUP =
        Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "porcelain_cup",
            () -> new BlockEntityType<>(
                PorcelainCupBlockEntity::new, Gt6Blocks.porcelainCupBlocks(), null
            )
        );
    public static final Supplier<BlockEntityType<CeramicJugBlockEntity>> CERAMIC_JUG =
        Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "ceramic_jug",
            () -> new BlockEntityType<>(
                CeramicJugBlockEntity::new, Gt6Blocks.ceramicJugBlocks(), null
            )
        );
    public static final Supplier<BlockEntityType<ThermosBlockEntity>> THERMOS =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("thermos", () -> new BlockEntityType<>(ThermosBlockEntity::new, Gt6Blocks.thermosBlocks(), null));
    public static final Supplier<BlockEntityType<BronzeDrumBlockEntity>> BRONZE_DRUM =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("bronze_drum", () -> new BlockEntityType<>(
            BronzeDrumBlockEntity::new, Gt6Blocks.bronzeDrumBlocks(), null
        ));
    public static final Supplier<BlockEntityType<BarometerGasCylinderBlockEntity>>
        BAROMETER_GAS_CYLINDER = Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "barometer_gas_cylinder",
            () -> new BlockEntityType<>(
                BarometerGasCylinderBlockEntity::new,
                Gt6Blocks.barometerGasCylinderBlocks(),
                null
            )
        );
    public static final Supplier<BlockEntityType<RotationalPumpBlockEntity>> ROTATIONAL_PUMP =
        Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "rotational_pump",
            () -> new BlockEntityType<>(
                RotationalPumpBlockEntity::new, Gt6Blocks.rotationalPumpBlocks(), null
            )
        );
    public static final Supplier<BlockEntityType<AutoToolBlockEntity>> AUTO_TOOL =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("auto_tool", () -> new BlockEntityType<>(
            AutoToolBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof AutoToolBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolCoinBlockEntity>> TOOL_COIN =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_coin", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolCoinBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolCoinBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.BatteryBoxBlockEntity>> BATTERY_BOX =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("battery_box", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.BatteryBoxBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.BatteryBoxBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.EnergyConverterBlockEntity>> ENERGY_CONVERTER =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("energy_converter", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.EnergyConverterBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.EnergyConverterBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.SteamTurbineBlockEntity>> STEAM_TURBINE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("steam_turbine", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.SteamTurbineBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.SteamTurbineBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.HotFluidGeneratorBlockEntity>> HOT_FLUID_GENERATOR =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("hot_fluid_generator", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.HotFluidGeneratorBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.HotFluidGeneratorBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.LiquidMotorBlockEntity>> LIQUID_MOTOR =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("liquid_motor", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.LiquidMotorBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.LiquidMotorBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.CustomGearboxBlockEntity>> CUSTOM_GEARBOX =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("custom_gearbox", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.CustomGearboxBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.CustomGearboxBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity>> PASSIVE_BATTERY =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("passive_battery", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.PassiveBatteryBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<ToolSmelteryBlockEntity>> TOOL_SMELTERY =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_smeltery", () -> new BlockEntityType<>(
            ToolSmelteryBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof ToolSmelteryBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolFaucetBlockEntity>> TOOL_FAUCET =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_faucet", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolFaucetBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolFaucetBlock).toList()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolMoldBlockEntity>> TOOL_MOLD =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_mold", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolMoldBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block.getClass() == org.gt6modern.neoforge.machine.ToolMoldBlock.class).toList()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolBasinBlockEntity>> TOOL_BASIN =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_basin", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolBasinBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolBasinBlock).toList()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolJuicerBlockEntity>> TOOL_JUICER =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_juicer", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolJuicerBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolJuicerBlock).toList()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolMixingBowlBlockEntity>> TOOL_MIXING_BOWL =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_mixing_bowl", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolMixingBowlBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolMixingBowlBlock).toList()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolCoinageBlockEntity>> TOOL_COINAGE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_coinage", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolCoinageBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolCoinageBlock).toList()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolSiftingBlockEntity>> TOOL_SIFTING =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_sifting", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolSiftingBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolSiftingBlock).toList()), null));
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.machine.ToolGrindstoneBlockEntity>> TOOL_GRINDSTONE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_grindstone", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.machine.ToolGrindstoneBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof org.gt6modern.neoforge.machine.ToolGrindstoneBlock).toList()), null));
    public static final Supplier<BlockEntityType<ToolCraftingTableBlockEntity>> TOOL_CRAFTING_TABLE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_crafting_table", () -> new BlockEntityType<>(
            ToolCraftingTableBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof ToolCraftingTableBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<ToolAnvilBlockEntity>> TOOL_ANVIL =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("tool_anvil", () -> new BlockEntityType<>(
            ToolAnvilBlockEntity::new,
            Set.copyOf(Gt6Blocks.machineBlocks().values().stream().map(Supplier::get)
                .filter(block -> block instanceof ToolAnvilBlock).toList()), null
        ));
    public static final Supplier<BlockEntityType<HandCrankBlockEntity>> HAND_CRANK =
        Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "hand_crank",
            () -> new BlockEntityType<>(HandCrankBlockEntity::new, Gt6Blocks.handCrankBlocks(), null)
        );
    public static final Supplier<BlockEntityType<CatalogTransportBlockEntity>>
        CATALOG_TRANSPORT = Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "catalog_transport",
            () -> new BlockEntityType<>(
                CatalogTransportBlockEntity::new,
                Set.copyOf(Gt6Blocks.catalogTransportBlocks().values().stream()
                    .map(Supplier::get).toList()),
                null
            )
        );
    public static final Supplier<BlockEntityType<CatalogMaterialFormBlockEntity>>
        CATALOG_MATERIAL_FORM = Gt6Registries.BLOCK_ENTITY_TYPES.register(
            "catalog_material_form",
            () -> new BlockEntityType<>(
                CatalogMaterialFormBlockEntity::new,
                Set.copyOf(Gt6Blocks.catalogFormBlocks().values().stream()
                    .map(Supplier::get).toList()),
                null
            )
        );
    public static final Supplier<BlockEntityType<CrusherBlockEntity>> KINETIC_CRUSHER =
        Gt6Registries.BLOCK_ENTITY_TYPES.register(
            Gt6Blocks.KINETIC_CRUSHER_ID.getPath(),
            () -> new BlockEntityType<>(
                CrusherBlockEntity::new,
                Set.of(Gt6Blocks.KINETIC_CRUSHER.get()),
                null
            )
        );
    public static final Supplier<BlockEntityType<BronzeSteamEngineBlockEntity>>
        BRONZE_STEAM_ENGINE = Gt6Registries.BLOCK_ENTITY_TYPES.register(
            Gt6Blocks.BRONZE_STEAM_ENGINE_ID.getPath(),
            () -> new BlockEntityType<>(
                BronzeSteamEngineBlockEntity::new,
                Set.of(Gt6Blocks.BRONZE_STEAM_ENGINE.get()),
                null
            )
        );
    public static final Supplier<BlockEntityType<BronzeFluidPipeBlockEntity>>
        BRONZE_FLUID_PIPE = Gt6Registries.BLOCK_ENTITY_TYPES.register(
            Gt6Blocks.BRONZE_FLUID_PIPE_ID.getPath(),
            () -> new BlockEntityType<>(
                BronzeFluidPipeBlockEntity::new,
                Set.of(Gt6Blocks.BRONZE_FLUID_PIPE.get()),
                null
            )
        );
    public static final Supplier<BlockEntityType<BrassItemPipeBlockEntity>>
        BRASS_ITEM_PIPE = Gt6Registries.BLOCK_ENTITY_TYPES.register(
            Gt6Blocks.BRASS_ITEM_PIPE_ID.getPath(),
            () -> new BlockEntityType<>(
                BrassItemPipeBlockEntity::new,
                Set.of(Gt6Blocks.BRASS_ITEM_PIPE.get()),
                null
            )
        );

    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.block.BumbleHiveBlockEntity>> BUMBLE_HIVE =
        Gt6Registries.BLOCK_ENTITY_TYPES.register("bumble_hive", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.block.BumbleHiveBlockEntity::new, Set.of(Gt6Blocks.BUMBLE_HIVE.get()), null));

    // P12-G08 S4: the dungeon loot chest (GAP-7 replacement half, D-4).
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.block.DungeonChestBlockEntity>>
        DUNGEON_CHEST = Gt6Registries.BLOCK_ENTITY_TYPES.register("dungeon_chest",
            () -> new BlockEntityType<>(
                org.gt6modern.neoforge.block.DungeonChestBlockEntity::new,
                Set.of(Gt6Blocks.DUNGEON_CHEST.get()), null));

    // P12-G08 S7: the key-locked dungeon safe (GAP-11 lock half, D-5).
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.block.DungeonSafeBlockEntity>>
        DUNGEON_SAFE = Gt6Registries.BLOCK_ENTITY_TYPES.register("dungeon_safe",
            () -> new BlockEntityType<>(
                org.gt6modern.neoforge.block.DungeonSafeBlockEntity::new,
                Set.of(Gt6Blocks.DUNGEON_SAFE.get()), null));

    // P12-G08 S4: one BE type serves both Bumbliary variants; the advanced flag comes
    // from the block instance.
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.block.BumbliaryBlockEntity>>
        BUMBLIARY = Gt6Registries.BLOCK_ENTITY_TYPES.register("bumbliary", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.block.BumbliaryBlockEntity::new,
            Set.of(Gt6Blocks.BUMBLIARY.get(), Gt6Blocks.BUMBLIARY_ADVANCED.get()), null));

    // P12-G08 S2: one BE type serves all five Bumblelyzer voltage tiers; the tier comes
    // from the block instance and only scales the accepted EU packet size.
    public static final Supplier<BlockEntityType<org.gt6modern.neoforge.block.BumblelyzerBlockEntity>>
        BUMBLELYZER = Gt6Registries.BLOCK_ENTITY_TYPES.register("bumblelyzer", () -> new BlockEntityType<>(
            org.gt6modern.neoforge.block.BumblelyzerBlockEntity::new,
            Set.copyOf(Gt6Blocks.BUMBLELYZERS.stream().map(Supplier::get).toList()), null));

    private static final Map<MachineFamily, Supplier<BlockEntityType<BlockEntity>>>
        FAMILY_TYPES = registerFamilyTypes();

    public static BlockEntityType<BlockEntity> familyType(MachineFamily family) {
        Supplier<BlockEntityType<BlockEntity>> supplier = FAMILY_TYPES.get(family);
        return supplier == null ? null : supplier.get();
    }

    private static Map<MachineFamily, Supplier<BlockEntityType<BlockEntity>>>
        registerFamilyTypes() {
        Map<MachineFamily, Supplier<BlockEntityType<BlockEntity>>> result =
            new java.util.LinkedHashMap<>();
        for (MachineFamily family : MachineFamily.values()) {
            java.util.List<net.minecraft.resources.ResourceLocation> ids =
                Gt6Blocks.machineBlockIdsByFamily().get(family);
            if (ids == null || ids.isEmpty()) continue;
            String path = "machine_" + family.name().toLowerCase(java.util.Locale.ROOT);
            Supplier<BlockEntityType<BlockEntity>> type = Gt6Registries.BLOCK_ENTITY_TYPES
                .register(path, () -> new BlockEntityType<>(
                    Gt6BlockEntities::machineFactory,
                    familyBlocks(ids),
                    null
                ));
            result.put(family, type);
        }
        return java.util.Collections.unmodifiableMap(result);
    }

    private static net.minecraft.world.level.block.entity.BlockEntity machineFactory(
        net.minecraft.core.BlockPos pos,
        net.minecraft.world.level.block.state.BlockState state
    ) {
        Block block = state.getBlock();
        // Existing generic10060 saves retain the old family BE id; the saved state selects the new host.
        if (block instanceof org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlock) {
            return new org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlockEntity(pos, state);
        }
        if (block instanceof org.gt6modern.neoforge.machine.BatteryBoxBlock) {
            return new org.gt6modern.neoforge.machine.BatteryBoxBlockEntity(pos, state);
        }
        if (block instanceof org.gt6modern.neoforge.machine.EnergyConverterBlock) {
            return new org.gt6modern.neoforge.machine.EnergyConverterBlockEntity(pos, state);
        }
        if (block instanceof org.gt6modern.neoforge.machine.HotFluidGeneratorBlock) {
            return new org.gt6modern.neoforge.machine.HotFluidGeneratorBlockEntity(pos, state);
        }
        if (block instanceof org.gt6modern.neoforge.machine.LiquidMotorBlock) {
            return new org.gt6modern.neoforge.machine.LiquidMotorBlockEntity(pos, state);
        }
        if (block instanceof org.gt6modern.neoforge.machine.SteamTurbineBlock) {
            return new org.gt6modern.neoforge.machine.SteamTurbineBlockEntity(pos, state);
        }

        if (block instanceof org.gt6modern.neoforge.machine.CustomGearboxBlock) {
            return new org.gt6modern.neoforge.machine.CustomGearboxBlockEntity(pos, state);
        }
        if (block instanceof org.gt6modern.neoforge.machine.PassiveBatteryBlock) {
            return new org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity(pos, state);
        }
        if (block instanceof org.gt6modern.neoforge.machine.CatalogHopperBlock hopperBlock) {
            return new MachineBlockEntity(pos, state, hopperBlock.machineId());
        }
        return new MachineBlockEntity(pos, state);
    }

    private static Set<Block> familyBlocks(
        java.util.List<net.minecraft.resources.ResourceLocation> ids
    ) {
        Set<Block> blocks = new java.util.LinkedHashSet<>();
        ids.forEach(id -> blocks.add(Gt6Blocks.machineBlocks().get(id).get()));
        return blocks;
    }

    private Gt6BlockEntities() {
    }

    static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6BlockEntities::onCommonSetup);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "bedrock_ore_floor"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                    BEDROCK_ORE_FLOOR.get()
                ))) {
                throw new IllegalStateException(
                    "Bedrock-ore floor BlockEntity registry mismatch"
                );
            }
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "catalog_transport"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(CATALOG_TRANSPORT.get()))) {
                throw new IllegalStateException("Catalog transport BlockEntity registry mismatch");
            }
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "catalog_material_form"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(CATALOG_MATERIAL_FORM.get()))) {
                throw new IllegalStateException("Catalog material-form BlockEntity registry mismatch");
            }
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "measuring_pot"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(MEASURING_POT.get()))) {
                throw new IllegalStateException("Measuring Pot BlockEntity registry mismatch");
            }
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "porcelain_cup"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(PORCELAIN_CUP.get()))) {
                throw new IllegalStateException("Porcelain Cup BlockEntity registry mismatch");
            }
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "ceramic_jug"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(CERAMIC_JUG.get()))) {
                throw new IllegalStateException("Ceramic Jug BlockEntity registry mismatch");
            }
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "barometer_gas_cylinder"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                    BAROMETER_GAS_CYLINDER.get()
                ))) {
                throw new IllegalStateException(
                    "Barometer Gas Cylinder BlockEntity registry mismatch"
                );
            }
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "rotational_pump"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ROTATIONAL_PUMP.get()))) {
                throw new IllegalStateException("Rotational Pump BlockEntity registry mismatch");
            }
            if (!net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "hand_crank"
                ).equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(HAND_CRANK.get()))) {
                throw new IllegalStateException("Hand Crank BlockEntity registry mismatch");
            }
            if (!Gt6Blocks.KINETIC_CRUSHER_ID.equals(
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(KINETIC_CRUSHER.get())
            )) {
                throw new IllegalStateException("Kinetic Crusher BlockEntity registry mismatch");
            }
            if (!Gt6Blocks.BRONZE_STEAM_ENGINE_ID.equals(
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(BRONZE_STEAM_ENGINE.get())
            )) {
                throw new IllegalStateException(
                    "Bronze Steam Engine BlockEntity registry mismatch"
                );
            }
            if (!Gt6Blocks.BRONZE_FLUID_PIPE_ID.equals(
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(BRONZE_FLUID_PIPE.get())
            )) {
                throw new IllegalStateException(
                    "Bronze Fluid Pipe BlockEntity registry mismatch"
                );
            }
            if (!Gt6Blocks.BRASS_ITEM_PIPE_ID.equals(
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(BRASS_ITEM_PIPE.get())
            )) {
                throw new IllegalStateException(
                    "Brass Item Pipe BlockEntity registry mismatch"
                );
            }
        });
    }
}
