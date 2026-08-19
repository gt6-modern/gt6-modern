// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.RgbaColor;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.DomainRegistry;

/** Exact small fluid catalog needed by steam condensate and the first molten alloy recipe. */
public final class StarterFluidDefinitions {
    public static final FluidDefinition WATER = definition(
        StarterFluids.WATER,
        FluidPhase.LIQUID,
        300,
        new RgbaColor(63, 118, 228, 255),
        Set.of(FluidTags.WATER),
        Set.of("water")
    );
    public static final FluidDefinition STEAM = definition(
        StarterFluids.STEAM,
        FluidPhase.GAS,
        373,
        new RgbaColor(230, 230, 230, 255),
        Set.of(FluidTags.STEAM),
        Set.of("steam")
    );
    public static final FluidDefinition DISTILLED_WATER = definition(
        StarterFluids.DISTILLED_WATER,
        FluidPhase.LIQUID,
        300,
        new RgbaColor(110, 110, 255, 255),
        Set.of(FluidTags.WATER, FluidTags.DISTILLED),
        Set.of("ic2distilledwater")
    );
    public static final FluidDefinition MOLTEN_COPPER = molten(
        StarterFluids.MOLTEN_COPPER,
        StarterMaterials.COPPER.thermalProperties().meltingPointKelvin(),
        StarterMaterials.COPPER.solidColor(),
        "molten.copper"
    );
    public static final FluidDefinition MOLTEN_TIN = molten(
        StarterFluids.MOLTEN_TIN,
        StarterMaterials.TIN.thermalProperties().meltingPointKelvin(),
        StarterMaterials.TIN.solidColor(),
        "molten.tin"
    );
    public static final FluidDefinition MOLTEN_BRONZE = molten(
        StarterFluids.MOLTEN_BRONZE,
        StarterMaterials.BRONZE.thermalProperties().meltingPointKelvin(),
        StarterMaterials.BRONZE.solidColor(),
        "molten.bronze"
    );

    private StarterFluidDefinitions() {
    }

    public static List<FluidDefinition> all() {
        return createRegistry().values();
    }

    public static DomainRegistry<FluidId, FluidDefinition> createRegistry() {
        DomainRegistry<FluidId, FluidDefinition> registry =
            new DomainRegistry<>(FluidDefinition::id);
        registry.register(WATER);
        registry.register(STEAM);
        registry.register(DISTILLED_WATER);
        registry.register(MOLTEN_COPPER);
        registry.register(MOLTEN_TIN);
        registry.register(MOLTEN_BRONZE);
        return registry;
    }

    private static FluidDefinition molten(
        FluidId id,
        long temperatureKelvin,
        RgbaColor color,
        String legacyName
    ) {
        return definition(
            id,
            FluidPhase.LIQUID,
            temperatureKelvin,
            color,
            Set.of(FluidTags.MOLTEN, FluidTags.METAL),
            Set.of(legacyName)
        );
    }

    private static FluidDefinition definition(
        FluidId id,
        FluidPhase phase,
        long temperatureKelvin,
        RgbaColor color,
        Set<FluidTag> tags,
        Set<String> legacyNames
    ) {
        return new FluidDefinition(id, phase, temperatureKelvin, color, tags, legacyNames);
    }
}
