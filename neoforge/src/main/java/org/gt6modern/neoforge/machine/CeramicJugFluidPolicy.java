// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidTag;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Classifies full platform fluid identity against the inherited legacy proof predicates. */
public final class CeramicJugFluidPolicy {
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

    private CeramicJugFluidPolicy() { }

    public static Optional<CeramicJugFluid> classify(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        if (id == null) return Optional.empty();
        Optional<FluidCatalogEntry> catalog = Gt6Fluids.idOf(stack.getFluid())
            .flatMap(Gt6Fluids.catalog()::get);
        String registryName = id.getPath().toLowerCase(Locale.ROOT);
        boolean plasma = catalog.map(entry -> entry.phase() == FluidPhase.PLASMA)
            .orElseGet(() -> PLASMA_NAMES.contains(registryName));
        boolean gas = catalog.map(entry -> entry.phase() == FluidPhase.GAS)
            .orElseGet(() -> stack.getFluid().getFluidType().isLighterThanAir());
        CeramicJugFluid.Phase phase = plasma ? CeramicJugFluid.Phase.PLASMA
            : gas ? CeramicJugFluid.Phase.GAS : CeramicJugFluid.Phase.LIQUID;
        boolean acid = catalog.map(LegacyTapFluidClassification::isCatalogAcid).orElse(false)
            || LegacyTapFluidClassification.isLegacyAcidName(registryName);
        boolean power = nameMatches(catalog, registryName, POWER_CONDUCTING_NAMES);
        boolean magic = nameMatches(catalog, registryName, MAGIC_NAMES)
            || catalog.map(entry -> entry.definition().hasTag(LEGACY_MAGIC)
                || isCatalogMagic(entry)).orElse(false);
        long temperature = catalog.map(FluidCatalogEntry::temperatureKelvin)
            .orElseGet(() -> (long) stack.getFluid().getFluidType().getTemperature());
        return Optional.of(new CeramicJugFluid(
            FluidId.parse(id.toString()), stack.getAmount(), phase, acid, plasma, magic, power,
            temperature, Integer.toUnsignedString(FluidStack.hashFluidAndComponents(stack))
        ));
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
