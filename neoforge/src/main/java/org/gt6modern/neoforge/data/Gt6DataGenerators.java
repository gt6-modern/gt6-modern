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
        event.getGenerator().addProvider(
            event.includeClient(),
            new BumbleHiveAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new BumbliaryAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(event.includeClient(),
            new TreePlantAssetsProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(
            event.includeClient(),
            new NetherRackAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new StarterBlockStateProvider(
                event.getGenerator().getPackOutput(),
                event.getExistingFileHelper()
            )
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new MachineBlockAssetsProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeClient(),
            new TransportConnectionModelProvider(event.getGenerator().getPackOutput())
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
            new StarterProcessingRecipeProvider(event.getGenerator().getPackOutput())
        );
        event.getGenerator().addProvider(
            event.includeServer(),
            new StarterFluidProcessingRecipeProvider(event.getGenerator().getPackOutput())
        );
    }
}
