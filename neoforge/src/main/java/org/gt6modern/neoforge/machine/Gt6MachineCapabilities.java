// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

/** Registers side-aware platform capabilities for machine BlockEntities. */
public final class Gt6MachineCapabilities {
    public static final net.neoforged.neoforge.capabilities.BlockCapability<UsbDataPort, net.minecraft.core.Direction> USB_DATA =
        net.neoforged.neoforge.capabilities.BlockCapability.createSided(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", "usb_data"), UsbDataPort.class);
    private Gt6MachineCapabilities() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6MachineCapabilities::registerCapabilities);
    }

    /**
     * P12-G03 S4 gap 5: only the bedrock mining drill (legacy 17999) exposes the
     * item/fluid/RU handlers registered for {@code MULTIBLOCK_PROCESSOR}. NeoForge
     * registers per BlockEntity type, so the family-wide registration filters on
     * this predicate and every other machine of the family — the Coke Oven first —
     * keeps its previous null handlers (D156). The predicate is entry-based so it
     * can be asserted directly.
     */
    public static boolean exposesLiquidBurningBoxFuelCapabilities(org.gt6modern.core.machine.MachineCatalogEntry entry) {
        return entry!=null&&entry.family()==org.gt6modern.core.machine.MachineFamily.BURNING_BOX_GENERATOR
            &&org.gt6modern.core.machine.LiquidBurningBox.definition(entry.legacyId())
                .map(d->entry.legacyClass().equals(d.phase()==org.gt6modern.core.fluid.FluidPhase.GAS
                    ?"MultiTileEntityGeneratorGas":"MultiTileEntityGeneratorLiquid")).orElse(false);
    }

    public static boolean exposesFluidBedBurningBoxCapabilities(org.gt6modern.core.machine.MachineCatalogEntry entry) {
        return entry!=null&&entry.family()==org.gt6modern.core.machine.MachineFamily.BURNING_BOX_GENERATOR
            &&entry.legacyClass().equals("MultiTileEntityGeneratorFluidBed")
            &&org.gt6modern.core.machine.FluidBedBurningBox.supports(entry.legacyId());
    }

    public static boolean exposesBedrockDrillCapabilities(
        org.gt6modern.core.machine.MachineCatalogEntry entry
    ) {
        return entry != null
            && entry.legacyId() == MultiblockMachineStructures.BEDROCK_DRILL_LEGACY_ID;
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.COMPUTER),
            (entity, side) -> entity instanceof MachineBlockEntity machine && machine.usbSwitch() != null
                ? machine.itemHandler(side) : null);

        event.registerBlockEntity(USB_DATA,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.COMPUTER),
            (entity, side) -> entity instanceof MachineBlockEntity machine && machine.usbSwitch() != null
                && machine.usbSwitch().live() ? machine.usbSwitch() : null);
        Gt6ControlCapabilities.register(event);
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.STORAGE_ITEM),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && (CatalogChestRuntime.handles(machine.entry())
                    || CatalogDrawerRuntime.handles(machine.entry())
                    || CatalogLockerRuntime.handles(machine.entry())
                    || machine.bookshelf() != null
                    || machine.bottleCrate() != null
                    || machine.hopper() != null
                    || machine.massStorage() != null
                    || machine.enderGarbageDump() != null
                    || machine.enderGarbageBin() != null
                    || (machine.filter() != null && machine.filter().profile().inventory()))
                ? machine.itemHandler(side) : null
        );
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.STORAGE_ITEM),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && machine.filter() != null && machine.filter().profile().fluid()
                ? machine.fluidHandler(side) : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.LONG_DISTANCE_FLUID_PIPELINE.get(), LongDistanceFluidPipelineBlockEntity::fluidHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.STORAGE_ITEM),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && (machine.enderGarbageBin() != null || machine.enderGarbageDump() != null)
                ? machine.fluidHandler(side) : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.LONG_DISTANCE_ITEM_PIPELINE.get(), LongDistanceItemPipelineBlockEntity::itemHandler);
        // P12-E08 S3: portal machines relay every sided access to the paired portal's
        // neighbour (null while unpaired, which NeoForge treats as "no capability").
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.PORTAL),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.itemHandler(side) : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.PORTAL),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.fluidHandler(side) : null);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.PORTAL),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.CATALOG_FLUID_STORAGE.get(), CatalogFluidStorageBlockEntity::fluidHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.BURNING_BOX_GENERATOR),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.itemHandler(side) : null);
        // Only exact source liquid, gas and fluidized bed burning-box identities own real fuel tanks.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.BURNING_BOX_GENERATOR),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && (exposesLiquidBurningBoxFuelCapabilities(machine.entry())
                    || exposesFluidBedBurningBoxCapabilities(machine.entry()))
                ? machine.fluidHandler(side) : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.STEAM_ENGINE),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && org.gt6modern.core.machine.CatalogSteamEngine.supports(machine.entry())
                ? machine.fluidHandler(side) : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.BOILER_TANK),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.fluidHandler(side) : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.TOOL_JUICER.get(), (juicer, side) -> juicer.fluidHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.TOOL_MIXING_BOWL.get(), ToolMixingBowlBlockEntity::fluidHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.TOOL_MOLD.get(), ToolMoldBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.TOOL_BASIN.get(), ToolMoldBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.TOOL_MOLD.get(), ToolMoldBlockEntity::fluidHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.TOOL_BASIN.get(), ToolMoldBlockEntity::fluidHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.PLACEABLE),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && machine.extender() != null
                ? machine.itemHandler(side) : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.PLACEABLE),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && machine.extender() != null
                ? machine.fluidHandler(side) : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.TOOL_MOLD.get(), ToolMoldBlockEntity::itemHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.TOOL_BASIN.get(), ToolMoldBlockEntity::itemHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.TOOL_COINAGE.get(), ToolCoinageBlockEntity::itemHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.TOOL_SMELTERY.get(), ToolSmelteryBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.AUTO_TOOL.get(), AutoToolBlockEntity::nativeEnergyHandler);
        // P12-E06 S3: the dedicated battery box BE owns its front-only emission and
        // battery-slot handlers; the family-wide registration above keeps serving the
        // remaining battery_box catalog identities (BatteryEU8 etc.).
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.BATTERY_BOX.get(), BatteryBoxBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.BATTERY_BOX.get(), BatteryBoxBlockEntity::itemHandler);
        // P12-E06 S4: the dedicated packet-to-packet converter BE owns its family
        // conversion. The family-wide registration above keeps serving the converter
        // identities still on the generic shell (liquid motor, electromagnet).
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.ENERGY_CONVERTER.get(), EnergyConverterBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.STEAM_TURBINE.get(), SteamTurbineBlockEntity::fluidHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.STEAM_TURBINE.get(), SteamTurbineBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.HOT_FLUID_GENERATOR.get(), HotFluidGeneratorBlockEntity::fluidHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.HOT_FLUID_GENERATOR.get(), HotFluidGeneratorBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.LIQUID_MOTOR.get(), LiquidMotorBlockEntity::fluidHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.LIQUID_MOTOR.get(), LiquidMotorBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.CUSTOM_GEARBOX.get(), CustomGearboxBlockEntity::nativeEnergyHandler);
        // P12-E06 S5: the dedicated passive battery BE owns the single-block battery
        // rows (BatteryEU/AdvEU/LU, Power Cells). The ZPM stays on the generic shell
        // because the modern family catalog has no QU family yet.
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.PASSIVE_BATTERY.get(), PassiveBatteryBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.TOOL_CRAFTING_TABLE.get(), ToolCraftingTableBlockEntity::nativeEnergyHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.TOOL_CRAFTING_TABLE.get(), ToolCraftingTableBlockEntity::itemHandler);
        // P12-G08 S2: the Bumblelyzer exposes the legacy side table (Loader_MultiTileEntities
        // 20541-20545): items in UP/LEFT and out DOWN/RIGHT, tank fill UP/DOWN, energy BACK.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.BUMBLELYZER.get(),
            (entity, side) -> entity.itemHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.BUMBLELYZER.get(),
            (entity, side) -> entity.fluidHandler(side));
        event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.BUMBLELYZER.get(),
            (entity, side) -> entity.energyHandler(side));
        // P12-G08 S4: Bumbliary automation (legacy MultiTileEntityBumbliary:340-343 and
        // MultiTileEntityBumbliaryAdvanced:337,341,343,344): no side accepts inserts; the
        // basic machine exposes its nine dead slots, the advanced machine its comb and
        // dead slots.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.BUMBLIARY.get(),
            (entity, side) -> entity.automationHandler());
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.KINETIC_CRUSHER.get(),
            CrusherBlockEntity::itemHandler
        );
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.itemHandler(side) : null
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.fluidHandler(side) : null
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.BRONZE_STEAM_ENGINE.get(),
            BronzeSteamEngineBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.MEASURING_POT.get(),
            MeasuringPotBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.PORCELAIN_CUP.get(),
            PorcelainCupBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.CERAMIC_JUG.get(),
            CeramicJugBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.BRONZE_DRUM.get(),
            BronzeDrumBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.BAROMETER_GAS_CYLINDER.get(),
            BarometerGasCylinderBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.ROTATIONAL_PUMP.get(),
            RotationalPumpBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.BRASS_ITEM_PIPE.get(),
            org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity::itemHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.BRONZE_FLUID_PIPE.get(),
            org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.KINETIC,
            Gt6BlockEntities.KINETIC_CRUSHER.get(),
            CrusherBlockEntity::kineticHandler
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.KINETIC_CRUSHER.get(),
            CrusherBlockEntity::nativeEnergyHandler
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.ROTATIONAL_PUMP.get(),
            RotationalPumpBlockEntity::nativeEnergyHandler
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.BURNING_BOX_GENERATOR
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.BOILER_TANK
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.STEAM_ENGINE
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.ENERGY_CONVERTER
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.BATTERY_BOX
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.CRYSTAL_CHARGER
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.LASER_CHAIN
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.GEAR_BOX
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.MULTIBLOCK_ENERGY
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.NUCLEAR_REACTOR
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                ? machine.nativeEnergyHandler(side) : null
        );
        event.setNonProxyable(Gt6EnergyCapabilities.KINETIC);
        event.setNonProxyable(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY);
        // P12-G03 S4 gap 5: the bedrock mining drill (legacy 17999) owns the RU
        // input guard, the lubricant-only tank and its single output slot. NeoForge
        // registers per BlockEntity type, so the family-wide registration filters on
        // the machine's legacy id: every other MULTIBLOCK_PROCESSOR machine (the coke
        // oven first) keeps its previous null handlers (D156).
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.MULTIBLOCK_PROCESSOR
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && exposesBedrockDrillCapabilities(machine.entry())
                ? machine.itemHandler(side) : null
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.MULTIBLOCK_PROCESSOR
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && exposesBedrockDrillCapabilities(machine.entry())
                ? machine.fluidHandler(side) : null
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.familyType(
                org.gt6modern.core.machine.MachineFamily.MULTIBLOCK_PROCESSOR
            ),
            (entity, side) -> entity instanceof MachineBlockEntity machine
                && exposesBedrockDrillCapabilities(machine.entry())
                ? machine.nativeEnergyHandler(side) : null
        );
    }
}
