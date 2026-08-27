// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Platform classifier for Base08's liquidproof, magicproof Thermos policy. */
final class ThermosFluidPolicy {
    private ThermosFluidPolicy() { }
    static Optional<CeramicJugFluid> classify(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid()); if (id == null) return Optional.empty();
        Optional<FluidCatalogEntry> entry = Gt6Fluids.idOf(stack.getFluid()).flatMap(Gt6Fluids.catalog()::get);
        String name = id.toString().toLowerCase(java.util.Locale.ROOT);
        FluidPhase phase = entry.map(FluidCatalogEntry::phase).orElse(stack.getFluid().getFluidType().isLighterThanAir() ? FluidPhase.GAS : FluidPhase.LIQUID);
        boolean plasma = phase == FluidPhase.PLASMA;
        boolean acid = entry.map(LegacyTapFluidClassification::isCatalogAcid).orElse(false) || LegacyTapFluidClassification.isLegacyAcidName(name);
        boolean power = name.equals("steam") || name.equals("ic2steam") || name.equals("ic2superheatedsteam") || name.equals("ic2hotcoolant") || name.equals("rc fusion plasma");
        long temperature = entry.map(FluidCatalogEntry::temperatureKelvin).orElse((long) stack.getFluid().getFluidType().getTemperature());
        return Optional.of(new CeramicJugFluid(FluidId.parse(id.toString()), stack.getAmount(), phase == FluidPhase.GAS ? CeramicJugFluid.Phase.GAS : plasma ? CeramicJugFluid.Phase.PLASMA : CeramicJugFluid.Phase.LIQUID, acid, plasma, false, power, temperature, Integer.toUnsignedString(FluidStack.hashFluidAndComponents(stack))));
    }
}
