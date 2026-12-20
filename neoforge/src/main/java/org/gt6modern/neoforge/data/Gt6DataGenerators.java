// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Central registration point for GT6 Modern data providers. */
public final class Gt6DataGenerators {
    private Gt6DataGenerators() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6DataGenerators::gatherData);
    }

    private static void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeClient() || event.includeServer(),
            new BasaltBrickDataProvider(event.getGenerator().getPackOutput()));
        // #483: the dungeon safe was registered with no resources at all; this emits its
        // 24-state blockstate, dedicated-sheet chest models and self-drop loot table.
        event.getGenerator().addProvider(event.includeClient() || event.includeServer(),
            new DungeonSafeAssetsProvider(event.getGenerator().getPackOutput()));
        // #849: the dungeon chest's hand-written blockstate pointed at minecraft:block/chest
        // (no elements) and the block never opted into RenderShape.MODEL, so it drew nothing.
        event.getGenerator().addProvider(event.includeClient() || event.includeServer(),
            new DungeonChestAssetsProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(
            event.includeClient(),
            new StarterLanguageProvider(
                event.getGenerator().getPackOutput(),
                StarterTranslations.EN_US
            )
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new StarterLanguageProvider(
                event.getGenerator().getPackOutput(),
                StarterTranslations.ZH_CN
            )
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new LocalizationCoverageProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new StaticMaterialModelProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new FormIconAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new FluidContainerIconProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new FormOreHostModelProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new MachineStateModelProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new SurfaceRockAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(event.includeClient(),
            new TreePlantAssetsProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(
            event.includeClient(),
            new NetherRackAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new BumbleHiveAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new BumbliaryAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new StarterBlockStateProvider(
                event.getGenerator().getPackOutput(),
                event.getExistingFileHelper()
            )
        );
        java.util.Map<net.minecraft.resources.ResourceLocation,
            java.util.function.Supplier<net.minecraft.world.level.block.Block>> coloredBlocks =
            new java.util.LinkedHashMap<>();
        org.gt6modern.neoforge.registration.Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> {
            if (org.gt6modern.neoforge.block.LegacyColoredMaterialBlock.handles(id.getPath())
                || org.gt6modern.neoforge.block.LegacyColoredMaterialSlabBlock.handles(id.getPath())) {
                coloredBlocks.put(id, block);
            }
        });
        event.getGenerator().addProvider(
            event.includeClient(),
            new LegacyColoredMaterialAssetProvider(
                event.getGenerator().getPackOutput(), event.getExistingFileHelper(), coloredBlocks)
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new LegacyGrassVariantAssetProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new MachineBlockAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new TransportConnectionModelProvider(event.getGenerator().getPackOutput())
        );
        // #566: the 1,096 catalog transport blocks get a multipart blockstate from the same
        // geometry their collision box uses, so what is drawn is what is collided with.
        event.getGenerator().addProvider(
            event.includeClient(),
            new TransportShellAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new StarterItemModelProvider(
                event.getGenerator().getPackOutput(),
                event.getExistingFileHelper()
            )
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new StarterItemTagsProvider(
                event.getGenerator().getPackOutput(),
                event.getLookupProvider(),
                event.getExistingFileHelper()
            )
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new CatalogBlockTagsProvider(
                event.getGenerator().getPackOutput(),
                event.getLookupProvider(),
                event.getExistingFileHelper()
            )
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new StarterFluidTagsProvider(
                event.getGenerator().getPackOutput(),
                event.getLookupProvider(),
                event.getExistingFileHelper()
            )
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new StarterSelfDropLootProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new Gt6DungeonLootProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new StarterProcessingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new StarterFluidProcessingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new FurnaceMirrorRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new VanillaRecipeOverrideProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new WoodNativeRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new FormingCraftingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new BeeMachineCraftingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new B01WorldResourceRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(event.includeServer(),
            new B02ToolManufacturingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new B02AdvancedManufacturingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new B03SteamTurbineRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new B03CustomGearboxRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new ConveyorCoverCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new PumpCoverCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new DrainCoverCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new CraftingCoverCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new VentCoverCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new PressureValveCoverCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new B04CoverCircuitTagProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new RobotArmCoverCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new RetrieverCoverCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new EnderGarbageBinCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new MechanicalSafeCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new KeyLockedSafeCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new MaterialStorageCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new ChestLockerCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new DrawerMassCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new HopperCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new ItemBarrelBoxCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(
            event.includeServer(),
            new FluidPipelineCraftingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new ItemPipelineCraftingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new FluidPipeBundleCraftingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(event.includeServer(),
            new FilterBlockCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new UsbSwitchCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new TachometerCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new SensorCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
            new BottleCrateCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(
            event.includeServer(),
            new StorageInserterCraftingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(event.includeServer(),
            new UniversalExtenderCraftingRecipeProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(
            event.includeServer(),
            new BookshelfCraftingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new ReviewedUniversalProcessingRecipeProvider(
                event.getGenerator().getPackOutput(),
                event.getLookupProvider()
            )
        );
    }
}
