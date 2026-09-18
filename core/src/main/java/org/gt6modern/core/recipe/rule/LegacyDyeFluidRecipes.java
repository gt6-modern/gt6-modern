// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;

/** Exact always-created dye-fluid families used by the pinned legacy recipe sources. */
public final class LegacyDyeFluidRecipes {
    private static final List<String> SUFFIXES = List.of(
        "black", "red", "green", "brown", "blue", "purple", "cyan", "lightgray",
        "gray", "pink", "lime", "yellow", "lightblue", "magenta", "orange", "white"
    );

    private LegacyDyeFluidRecipes() {
    }

    public static List<Source> requiredSources(int color) {
        if (color < 0 || color >= SUFFIXES.size()) {
            throw new IllegalArgumentException("Dye color index must be between 0 and 15: " + color);
        }
        String suffix = SUFFIXES.get(color);
        ArrayList<Source> sources = new ArrayList<>(4);
        sources.add(new Source("dye.watermixed." + suffix, 144));
        sources.add(new Source("dye.flower." + suffix, 144));
        sources.add(new Source("dye.chemical." + suffix, 144));
        if (color == 0) {
            sources.add(new Source("squidink", 144));
        } else if (color == 1) {
            sources.add(new Source("binnie.juicecranberry", 250));
        } else if (color == 4) {
            sources.add(new Source("indigo", 144));
            sources.add(new Source("blueberryjuice", 250));
        }
        return List.copyOf(sources);
    }

    public static List<FluidVolume> resolveRequired(
        int color,
        long divisor,
        CompleteFluidCatalog catalog
    ) {
        Objects.requireNonNull(catalog, "catalog");
        return requiredSources(color).stream()
            .map(source -> {
                var entry = catalog.resolveLegacyName(source.legacyName())
                    .orElseThrow(() -> new IllegalStateException(
                        "Missing required legacy dye fluid: " + source.legacyName()
                    ));
                return new FluidVolume(
                    entry.id(),
                    scaleRoundUp(source.sourceAmountMb(), divisor)
                );
            })
            .toList();
    }

    public static long scaleRoundUp(long sourceAmount, long divisor) {
        if (sourceAmount <= 0) {
            throw new IllegalArgumentException("Source amount must be positive: " + sourceAmount);
        }
        if (divisor <= 0) {
            throw new IllegalArgumentException("Divisor must be positive: " + divisor);
        }
        long quotient = sourceAmount / divisor;
        return quotient + (sourceAmount % divisor == 0 ? 0 : 1);
    }

    public record Source(String legacyName, long sourceAmountMb) {
        public Source {
            if (Objects.requireNonNull(legacyName, "legacyName").isBlank()) {
                throw new IllegalArgumentException("Legacy dye-fluid name must not be blank");
            }
            if (sourceAmountMb <= 0) {
                throw new IllegalArgumentException(
                    "Legacy dye-fluid source amount must be positive: " + sourceAmountMb
                );
            }
        }
    }
}

