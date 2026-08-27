// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidTag;
import org.gt6modern.core.machine.BarometerGasCylinderDefinition;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Resolves the legacy fluid proof predicates against registered NeoForge fluids. */
final class BarometerGasCylinderFluidPolicy {
    private static final Set<String> POWER_CONDUCTING_NAMES = Set.of(
        "rc fusion plasma", "steam", "ic2steam", "ic2superheatedsteam", "ic2hotcoolant",
        "hotmoltensodium", "hotmoltentin", "hotheavywater", "hotsemiheavywater",
        "hottritiatedwater", "hotmoltenlicl", "hotcarbondioxide", "hothelium"
    );
    private static final Set<String> MAGIC_NAMES = Set.of(
        "fluxgoo", "fluxgas", "fluiddeath", "fluidpure", "liquidessence",
        "xpjuice", "xp", "mobessence", "endergoo", "holywater", "rainbowsap",
        "pyrotheum", "cryotheum", "petrotheum", "aerotheum"
    );
    private static final Set<String> PLASMA_NAMES = Set.of(
        "heliumplasma", "nitrogenplasma", "rc fusion plasma"
    );
    private static final FluidTag LEGACY_MAGIC = FluidTag.gt6Modern("legacy/magic");
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();

    private BarometerGasCylinderFluidPolicy() {
    }

    static boolean allows(BarometerGasCylinderDefinition cylinder, FluidStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Optional<FluidCatalogEntry> catalog = catalogEntry(stack);
        String registryName = registryName(stack);
        boolean plasma = catalog.map(entry -> entry.phase() == FluidPhase.PLASMA)
            .orElseGet(() -> PLASMA_NAMES.contains(registryName));
        boolean gas = catalog.map(entry -> entry.phase() == FluidPhase.GAS)
            .orElseGet(() -> stack.getFluid().getFluidType().isLighterThanAir());
        boolean powerConducting = nameMatches(catalog, registryName, POWER_CONDUCTING_NAMES);
        boolean acid = catalog.map(LegacyTapFluidClassification::isCatalogAcid).orElse(false)
            || LegacyTapFluidClassification.isLegacyAcidName(registryName);
        boolean magic = nameMatches(catalog, registryName, MAGIC_NAMES)
            || catalog.map(entry -> entry.definition().hasTag(LEGACY_MAGIC)
                || isCatalogMagic(entry)).orElse(false);
        long temperature = catalog.map(FluidCatalogEntry::temperatureKelvin)
            .orElseGet(() -> (long) stack.getFluid().getFluidType().getTemperature());
        return cylinder.allows(new BarometerGasCylinderDefinition.FluidProperties(
            gas, powerConducting, acid, plasma, magic, temperature
        ));
    }

    private static Optional<FluidCatalogEntry> catalogEntry(FluidStack stack) {
        return Gt6Fluids.idOf(stack.getFluid()).flatMap(Gt6Fluids.catalog()::get);
    }

    private static String registryName(FluidStack stack) {
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return id == null ? "" : id.getPath().toLowerCase(Locale.ROOT);
    }

    private static boolean nameMatches(
        Optional<FluidCatalogEntry> catalog, String registryName, Set<String> names
    ) {
        return names.contains(registryName) || catalog.stream()
            .flatMap(entry -> entry.legacyNames().stream())
            .map(name -> name.toLowerCase(Locale.ROOT))
            .anyMatch(names::contains);
    }

    private static boolean isCatalogMagic(FluidCatalogEntry fluid) {
        if (fluid.materialId().isBlank()) return false;
        try {
            return MATERIALS.get(MaterialId.parse(fluid.materialId()))
                .map(material -> material.factoryArgumentExpressions().stream()
                    .anyMatch(argument -> argument.contains("MAGICAL"))
                    || material.propertyCallExpressions().stream()
                        .anyMatch(call -> call.contains("MAGICAL")))
                .orElse(false);
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }
}
