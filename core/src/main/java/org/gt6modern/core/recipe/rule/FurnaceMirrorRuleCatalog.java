// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;

/** Thirty prefix listeners and explicit clay form firing, with exact target flooring. */
public final class FurnaceMirrorRuleCatalog {
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private record Prefix(String form, long amount, boolean experience) {}
    public record Rule(MaterialId inputMaterial, String inputForm, MaterialId outputMaterial,
                       String outputForm, int outputCount, long experience) {}
    private record Input(MaterialId material, String form) {}
    private static final List<String> CLAY_FORMS = List.of(
        "dust", "dust_small", "dust_tiny", "dust_div72", "plate", "plate_tiny", "plate_curved");

    private static final List<Prefix> PREFIXES = List.of(
        new Prefix("scrap_gt", U / 9, false), new Prefix("dust", U, false),
        new Prefix("dust_small", U / 4, false), new Prefix("dust_tiny", U / 9, false),
        new Prefix("dust_impure", U * 10 / 9, false), new Prefix("dust_pure", U * 11 / 9, false),
        new Prefix("dust_refined", U * 12 / 9, false), new Prefix("gem_chipped", U / 4, false),
        new Prefix("gem_flawed", U / 2, false), new Prefix("gem", U, false),
        new Prefix("gem_flawless", U * 2, false), new Prefix("gem_exquisite", U * 4, false),
        new Prefix("gem_legendary", U * 8, false), new Prefix("rock_gt", U * 9 / 4, true),
        new Prefix("raw_ore_chunk", U * 27 / 72, true), new Prefix("ore_raw", U, true),
        new Prefix("chunk", U * 2, true), new Prefix("rubble", U * 2, true),
        new Prefix("pebbles", U * 3, true), new Prefix("cluster", U * 3, true),
        new Prefix("clean_gravel", U, true), new Prefix("dirty_gravel", U, true),
        new Prefix("crystalline", U, true), new Prefix("reduced", U, true),
        new Prefix("crushed", U * 9 / 8, true), new Prefix("crushed_tiny", U * 9 / 72, true),
        new Prefix("crushed_purified", U * 10 / 8, true),
        new Prefix("crushed_purified_tiny", U * 10 / 72, true),
        new Prefix("crushed_centrifuged", U * 11 / 8, true),
        new Prefix("crushed_centrifuged_tiny", U * 11 / 72, true)
    );

    private FurnaceMirrorRuleCatalog() {}

    public static List<Rule> all() {
        var catalog = CompleteContentCatalog.loadDefault();
        Map<Input, Rule> byInput = new LinkedHashMap<>();
        for (Rule rule : listeners(catalog, RuleMaterialProfiles.all())) {
            byInput.put(new Input(rule.inputMaterial(), rule.inputForm()), rule);
        }
        // The explicit loop follows generic listener installation in the source and replaces it.
        for (Rule rule : clayFiring(catalog, RuleMaterialProfiles.members("Clay"))) {
            byInput.put(new Input(rule.inputMaterial(), rule.inputForm()), rule);
        }
        return List.copyOf(byInput.values());
    }

    /** Loader_Recipes_Furnace169–175; this loop has no FURNACE/UNUSED predicate. */
    public static List<Rule> clayFiring(CompleteContentCatalog catalog,
                                      Collection<RuleMaterialProfile> clayMembers) {
        List<Rule> result = new ArrayList<>();
        MaterialId ceramic = MaterialId.gt6Modern("ceramic");
        for (var clay : clayMembers) {
            for (String form : CLAY_FORMS) {
                if (catalog.supports(clay.materialId(), form) && catalog.supports(ceramic, form)) {
                    result.add(new Rule(clay.materialId(), form, ceramic, form, 1, 0));
                }
            }
        }
        // L176 ingot -> native brick depends on actual ore aliases, not fabricated clay ingots.
        return List.copyOf(result);
    }

    public static List<Rule> listeners(CompleteContentCatalog catalog,
                                       Map<MaterialId, RuleMaterialProfile> profiles) {
        List<Rule> rules = new ArrayList<>();
        for (Prefix prefix : PREFIXES) {
            for (RuleMaterialProfile source : profiles.values()) {
                if (!source.hasProperty("FURNACE") || source.hasProperty("UNUSED_MATERIAL")
                    || !catalog.supports(source.materialId(), prefix.form())) continue;
                RuleMaterialProfile molten = profiles.get(source.smelting().materialId());
                if (molten == null) throw new IllegalStateException("Unresolved furnace target " + source.materialId());
                long amount = scale(scale(source.smelting().amount().units(),
                    molten.solidifying().amount().units()), prefix.amount());
                MaterialId target = molten.solidifying().materialId();
                String form = ingotForm(catalog, target, amount);
                if (form == null) continue;
                long unit = switch (form) {
                    case "block_ingot" -> U * 9;
                    case "ingot" -> U;
                    case "chunk_gt" -> U / 4;
                    default -> U / 9;
                };
                int maxStack = catalog.forms().stream().filter(f -> f.path().equals(form))
                    .findFirst().orElseThrow().stackSize();
                long xp = prefix.experience() ? ceilScale(amount, source.toolQuality() + 1L) : 0;
                rules.add(new Rule(source.materialId(), prefix.form(), target, form,
                    (int) Math.min(maxStack, amount / unit), xp));
            }
        }
        return List.copyOf(rules);
    }

    private static String ingotForm(CompleteContentCatalog catalog, MaterialId material, long amount) {
        if (amount < U / 9) return null;
        if (amount >= U * 72 && catalog.supports(material, "block_ingot")) return "block_ingot";
        if (amount >= U && (amount >= U * 16 || amount % U == 0)
            && catalog.supports(material, "ingot")) return "ingot";
        if (amount >= U / 4 && (amount >= U * 8 || amount % (U / 4) <= amount % (U / 9))
            && catalog.supports(material, "chunk_gt")) return "chunk_gt";
        return catalog.supports(material, "nugget") ? "nugget" : null;
    }

    private static long scale(long first, long second) {
        return BigInteger.valueOf(first).multiply(BigInteger.valueOf(second))
            .divide(BigInteger.valueOf(U)).longValueExact();
    }

    private static long ceilScale(long amount, long multiplier) {
        return BigInteger.valueOf(amount).multiply(BigInteger.valueOf(multiplier))
            .add(BigInteger.valueOf(U - 1)).divide(BigInteger.valueOf(U)).longValueExact();
    }
}

