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
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Thermos policy mirrors the catalog and legacy-name classification used by the jug. */
final class ThermosFluidPolicy {
    private static final Set<String> POWER_NAMES = Set.of(
        "steam", "ic2steam", "ic2superheatedsteam", "ic2hotcoolant", "hotmoltensodium",
        "hotmoltentin", "hotheavywater", "hotsemiheavywater", "hottritiatedwater",
        "hotmoltenlicl", "hotcarbondioxide", "hothelium", "rc fusion plasma"
    );
    private static final Set<String> PLASMA_NAMES = Set.of(
        "heliumplasma", "nitrogenplasma", "rc fusion plasma"
    );

    private ThermosFluidPolicy() { }

    static Optional<CeramicJugFluid> classify(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        if (id == null) return Optional.empty();
        Optional<FluidCatalogEntry> catalog = Gt6Fluids.idOf(stack.getFluid()).flatMap(Gt6Fluids.catalog()::get);
        String path = id.getPath().toLowerCase(Locale.ROOT);
        boolean plasma = catalog.map(entry -> entry.phase() == FluidPhase.PLASMA).orElseGet(() -> PLASMA_NAMES.contains(path));
        boolean gas = catalog.map(entry -> entry.phase() == FluidPhase.GAS).orElseGet(() -> stack.getFluid().getFluidType().isLighterThanAir());
        CeramicJugFluid.Phase phase = plasma ? CeramicJugFluid.Phase.PLASMA : gas ? CeramicJugFluid.Phase.GAS : CeramicJugFluid.Phase.LIQUID;
        boolean acid = catalog.map(LegacyTapFluidClassification::isCatalogAcid).orElse(false)
            || LegacyTapFluidClassification.isLegacyAcidName(path);
        boolean power = POWER_NAMES.contains(path) || catalog.stream()
            .flatMap(entry -> entry.legacyNames().stream())
            .map(name -> name.toLowerCase(Locale.ROOT)).anyMatch(POWER_NAMES::contains);
        long temperature = catalog.map(FluidCatalogEntry::temperatureKelvin)
            .orElseGet(() -> (long) stack.getFluid().getFluidType().getTemperature());
        return Optional.of(new CeramicJugFluid(
            FluidId.parse(id.toString()), stack.getAmount(), phase, acid, plasma, false, power,
            temperature, Integer.toUnsignedString(FluidStack.hashFluidAndComponents(stack))
        ));
    }
}
