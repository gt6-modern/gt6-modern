// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Signed source definitions for Fusion L949-966; runtime carrier ownership is separate. */
public final class OtherFusionRuleDefinitions {
    public static final String LEGACY_SOURCE = OtherMassfabRuleDefinitions.LEGACY_SOURCE;
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final List<Definition> ALL = definitions();

    private OtherFusionRuleDefinitions() {}

    public static List<Definition> all() {
        return ALL;
    }

    private static List<Definition> definitions() {
        return List.of(
            row(949, 1, 730, -8192, 730,
                in(f("MT.D", FluidPhase.GAS, 2, 1)),
                out(f("MT.He_3", FluidPhase.GAS, 1, 2), f("MT.T", FluidPhase.GAS, 1, 2))),
            row(950, 1, 1130, -8192, 1130,
                in(f("MT.T", FluidPhase.GAS, 2, 1)), out(f("MT.He", FluidPhase.GAS, 1, 1))),
            row(951, 1, 1290, -8192, 1290,
                in(f("MT.He_3", FluidPhase.GAS, 2, 1)), out(f("MT.He", FluidPhase.GAS, 1, 1))),
            row(952, 1, 1890, 0, 1890,
                in(f("MT.He", FluidPhase.GAS, 2, 1)), out(f("MT.Be_8", FluidPhase.LIQUID, 1, 1))),
            row(953, 1, 3214, 0, 3214,
                in(f("MT.Be_8", FluidPhase.LIQUID, 2, 1)), out(f("MT.O", FluidPhase.GAS, 1, 1))),
            row(954, 2, 546, -8192, 8469,
                in(f("MT.H", FluidPhase.GAS, 1, 1), f("MT.B_11", FluidPhase.LIQUID, 1, 1)),
                out(f("MT.He", FluidPhase.GAS, 3, 1))),
            row(955, 2, 315, -8192, 315,
                in(f("MT.H", FluidPhase.GAS, 1, 1), f("MT.C", FluidPhase.LIQUID, 1, 1)),
                out(f("MT.C_13", FluidPhase.LIQUID, 1, 1))),
            row(956, 2, 754, -8192, 754,
                in(f("MT.H", FluidPhase.GAS, 1, 1), f("MT.C_13", FluidPhase.LIQUID, 1, 1)),
                out(f("MT.N", FluidPhase.GAS, 1, 1))),
            row(957, 2, 1404, -8192, 1404,
                in(f("MT.H", FluidPhase.GAS, 2, 1), f("MT.N", FluidPhase.GAS, 1, 1)),
                out(f("MT.He", FluidPhase.GAS, 1, 2), f("MT.C", FluidPhase.LIQUID, 1, 2),
                    f("MT.O", FluidPhase.GAS, 1, 2))),
            row(958, 2, 455, -8192, 455,
                in(f("MT.H", FluidPhase.GAS, 2, 1), f("MT.O", FluidPhase.GAS, 1, 1)),
                out(f("MT.He", FluidPhase.GAS, 1, 2), f("MT.F", FluidPhase.GAS, 1, 2),
                    f("MT.N", FluidPhase.GAS, 1, 2))),
            row(959, 2, 1760, -8192, 1760,
                in(f("MT.D", FluidPhase.GAS, 1, 1), f("MT.T", FluidPhase.GAS, 1, 1)),
                out(f("MT.He", FluidPhase.GAS, 1, 1))),
            row(960, 2, 1830, -8192, 1830,
                in(f("MT.D", FluidPhase.GAS, 1, 1), f("MT.He_3", FluidPhase.GAS, 1, 1)),
                out(f("MT.He", FluidPhase.GAS, 1, 1))),
            row(961, 2, 2640, -8192, 2640,
                in(f("MT.T", FluidPhase.GAS, 1, 1), f("MT.He_3", FluidPhase.GAS, 1, 1)),
                out(f("MT.He", FluidPhase.GAS, 3, 4), f("MT.D", FluidPhase.GAS, 1, 4))),
            row(962, 2, 3336, -8192, 3336,
                in(f("MT.D", FluidPhase.GAS, 1, 1), f("MT.Li_6", FluidPhase.LIQUID, 1, 1)),
                out(f("MT.He", FluidPhase.GAS, 3, 8), f("MT.He_3", FluidPhase.GAS, 1, 8),
                    f("MT.Li", FluidPhase.LIQUID, 1, 8), f("MT.Be_7", FluidPhase.LIQUID, 1, 8))),
            row(963, 2, 1690, -8192, 1690,
                in(f("MT.He_3", FluidPhase.GAS, 1, 1), f("MT.Li_6", FluidPhase.LIQUID, 1, 1)),
                out(f("MT.He", FluidPhase.GAS, 2, 1))),
            row(964, 2, 736, -8192, 736,
                in(f("MT.He", FluidPhase.GAS, 1, 1), f("MT.Be_8", FluidPhase.LIQUID, 1, 1)),
                out(f("MT.C", FluidPhase.LIQUID, 1, 1))),
            row(965, 2, 716, -8192, 716,
                in(f("MT.He", FluidPhase.GAS, 1, 1), f("MT.C", FluidPhase.LIQUID, 1, 1)),
                out(f("MT.O", FluidPhase.GAS, 1, 1))),
            new Definition(966, 2, 1956, -8192, 94_956L * 8192 * 16, false,
                in(f("MT.Ad", FluidPhase.LIQUID, 1, 1), f("MT.Be_7", FluidPhase.LIQUID, 1, 1)),
                out(f("MT.W", FluidPhase.LIQUID, 1, 1), f("MT.He", FluidPhase.GAS, 16, 1),
                    f("MT.He_3", FluidPhase.GAS, 24, 1), f("MT.T", FluidPhase.GAS, 24, 1)),
                List.of(form(material("MT.Vb"), "dust", 1)),
                RecipeFlags.LEGACY_DEFAULTS)
        );
    }

    private static Definition row(int line, int selector, long duration, long euPerTick,
            long specialDuration, List<FluidVolume> inputs, List<FluidVolume> outputs) {
        return new Definition(line, selector, duration, euPerTick,
            specialDuration * 8192 * 16, false, inputs, outputs, List.of(), RecipeFlags.LEGACY_DEFAULTS);
    }

    private static List<FluidVolume> in(FluidVolume... values) { return List.of(values); }
    private static List<FluidVolume> out(FluidVolume... values) { return List.of(values); }

    private static FluidVolume f(String symbol, FluidPhase phase, long numerator, long denominator) {
        FluidCatalogEntry fluid = materialFluid(symbol, phase);
        long amount = Math.multiplyExact(fluid.amountPerMaterialUnitMb(), numerator) / denominator;
        if (amount <= 0) throw new IllegalStateException("Source fluid amount rounded to zero: " + symbol);
        return new FluidVolume(fluid.id(), amount);
    }

    private static MaterialId material(String symbol) {
        return MATERIALS.resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private static RecipeItemStack form(MaterialId material, String legacyForm, long count) {
        String modern = CONTENT.forms().stream().filter(value -> value.legacyId().equals(legacyForm))
            .findFirst().orElseThrow(() -> new IllegalStateException("Unknown source form " + legacyForm)).path();
        return CatalogRecipeFormResolver.resolve(material, modern, count).orElseThrow(() ->
            new IllegalStateException("Unavailable Fusion output " + material + "/" + modern));
    }

    private static FluidCatalogEntry materialFluid(String symbol, FluidPhase phase) {
        MaterialId material = material(symbol);
        return FLUIDS.entries().stream().filter(value -> value.materialId().equals(material.toString())
            && value.phase() == phase).findFirst().orElseThrow(() ->
                new IllegalStateException("Missing source fluid " + material + "/" + phase));
    }

    public record Definition(int sourceLine, int selector, long durationTicks,
        long legacyEuPerTick, long specialValue, boolean optimize,
        List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs,
        List<RecipeItemStack> itemOutputs, RecipeFlags flags) {
        public Definition {
            if (sourceLine < 1 || selector < 0 || durationTicks <= 0 || legacyEuPerTick > 0
                    || specialValue < 0) throw new IllegalArgumentException("Invalid Fusion source definition");
            fluidInputs = List.copyOf(fluidInputs);
            fluidOutputs = List.copyOf(fluidOutputs);
            itemOutputs = List.copyOf(itemOutputs);
            Objects.requireNonNull(flags, "flags");
        }
    }
}

