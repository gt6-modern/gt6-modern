// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.core.machine.PorcelainCupDefinition;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Resolves the porcelain cup's exact core proof filter against platform fluid identities. */
final class PorcelainCupFluidPolicy {
    private static final Set<String> POWER_CONDUCTING_NAMES = Set.of(
        "rc fusion plasma", "steam", "ic2steam", "ic2superheatedsteam", "ic2hotcoolant",
        "hotmoltensodium", "hotmoltentin", "hotheavywater", "hotsemiheavywater",
        "hottritiatedwater", "hotmoltenlicl", "hotcarbondioxide", "hothelium"
    );
    private static final Set<String> VANILLA_LIQUIDS = Set.of("minecraft:water", "minecraft:lava");

    private PorcelainCupFluidPolicy() { }

    static boolean allows(FluidStack stack) {
        if (stack == null || stack.isEmpty() || stack.getFluid() == Fluids.EMPTY) return false;
        Optional<FluidCatalogEntry> catalog = Gt6Fluids.idOf(stack.getFluid()).flatMap(Gt6Fluids.catalog()::get);
        ResourceLocation fluidId = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        if (fluidId == null) return false;
        String name = fluidId.toString().toLowerCase(Locale.ROOT);
        // LegacyTapFluidClassification and POWER_CONDUCTING_NAMES hold bare legacy
        // paths, while VANILLA_LIQUIDS holds full ids; the two bases must stay
        // separate (issue #317 — merging them into one string broke one side).
        String path = fluidId.getPath().toLowerCase(Locale.ROOT);
        // Unknown mod fluids have no reviewed legacy classification. Reject them rather than
        // assuming they are safe liquid contents; the two vanilla fluids are explicit inputs.
        if (catalog.isEmpty() && !VANILLA_LIQUIDS.contains(name)) return false;
        FluidPhase phase = catalog.map(FluidCatalogEntry::phase).orElse(FluidPhase.LIQUID);
        boolean acid = catalog.map(LegacyTapFluidClassification::isCatalogAcid).orElse(false)
            || LegacyTapFluidClassification.isLegacyAcidName(path);
        boolean power = POWER_CONDUCTING_NAMES.contains(path) || catalog.stream()
            .flatMap(entry -> entry.legacyNames().stream())
            .map(value -> value.toLowerCase(Locale.ROOT)).anyMatch(POWER_CONDUCTING_NAMES::contains);
        long temperature = catalog.map(FluidCatalogEntry::temperatureKelvin)
            .orElseGet(() -> (long) stack.getFluid().getFluidType().getTemperature());
        return PorcelainCupDefinition.PORCELAIN_CUP.allows(
            new PorcelainCupDefinition.FluidProperties(phase, power, acid,
                phase == FluidPhase.PLASMA, false, temperature)
        );
    }
}
