// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

final class MassStorageForms {
    static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();

    private MassStorageForms() {}

    record Form(MaterialId material, String family, long units) {}

    static Optional<Form> describe(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        for (var entry : stack.getComponentsPatch().entrySet()) {
            if (entry.getKey() != Gt6DataComponents.MATERIAL_ID.get()) return Optional.empty();
        }
        var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        try {
            if ("gt6modern".equals(itemId.getNamespace())
                && MaterialFormKeys.isFormPath(itemId.getPath())) {
                var form = CATALOG.form(MaterialFormKeys.formPathOf(itemId.getPath()))
                    .orElseThrow(() -> new IllegalArgumentException("unknown form"));
                var material = MaterialFormStacks.material(stack);
                if (!CATALOG.supports(material, form.path()))
                    throw new IllegalArgumentException("unsupported");
                var f = family(form);
                var u = units(form);
                if (f == null || u <= 0) return Optional.empty();
                return Optional.of(new Form(material, f, u));
            }
            if (!stack.getComponentsPatch().isEmpty()) return Optional.empty();
            for (var provider : CatalogMaterialBindings.vanillaForms()) {
                if (provider.itemId().toString().equals(itemId.toString())) {
                    var form = CATALOG.form(provider.formPath())
                        .orElseThrow(() -> new IllegalArgumentException("unknown form"));
                    var f = family(form);
                    var u = units(form);
                    if (f == null || u <= 0) return Optional.empty();
                    return Optional.of(new Form(provider.materialId(), f, u));
                }
            }
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    static boolean compatible(ItemStack target, ItemStack input) {
        var a = describe(target);
        var b = describe(input);
        return a.isPresent() && b.isPresent()
            && a.get().material().equals(b.get().material())
            && a.get().family().equals(b.get().family())
            && a.get().units() > 0 && b.get().units() > 0;
    }

    private static String family(FormCatalogEntry form) {
        var tags = form.legacyTags();
        if (tags.contains("DUST_BASED")) return "dust";
        if (tags.contains("INGOT_BASED")) return "ingot";
        if (tags.contains("WIRE_BASED")) return "wire";
        var id = form.legacyId();
        return switch (id) {
            case "gem", "blockGem" -> "gem";
            case "plate", "blockPlate" -> "plate";
            case "plateGem", "blockPlateGem" -> "plateGem";
            case "crushed", "crushedTiny" -> "crushed";
            case "crushedPurified", "crushedPurifiedTiny" -> "crushedPurified";
            case "crushedCentrifuged", "crushedCentrifugedTiny" -> "crushedCentrifuged";
            case "oreRaw", "blockRaw" -> "raw";
            default -> null;
        };
    }

    private static long units(FormCatalogEntry form) {
        var path = form.path();
        if ("oreRaw".equals(form.legacyId())) return MaterialAmount.UNITS_PER_WHOLE;
        if ("blockRaw".equals(form.legacyId())) return 9L * MaterialAmount.UNITS_PER_WHOLE;
        return RuleMaterialProfiles.formAmount(path).units();
    }
    record Candidate(ItemStack stack, long units) {}

    static java.util.List<Candidate> partialCandidates(ItemStack template) {
        var source = describe(template);
        if (source.isEmpty()) return java.util.List.of();
        var src = source.get();
        var result = new java.util.ArrayList<Candidate>();
        for (var form : CATALOG.forms()) {
            if (!form.active()) continue;
            var f = family(form);
            if (f == null || !f.equals(src.family())) continue;
            var u = units(form);
            if (u <= 0) continue;
            try {
                var provider = CatalogMaterialBindings.vanillaItem(src.material(), form.path());
                if (provider.isEmpty() && !CATALOG.supports(src.material(), form.path())) continue;
                var id = provider.orElse(MaterialFormKeys.formItemId(form.path()));
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(
                    net.minecraft.resources.ResourceLocation.parse(id.toString()));
                if (item.isEmpty() || item.get() == net.minecraft.world.item.Items.AIR) continue;
                ItemStack stack = provider.isPresent()
                    ? new ItemStack(item.get(), 1)
                    : MaterialFormStacks.create(src.material(), form.path(), 1);
                result.add(new Candidate(stack, u));
            } catch (IllegalArgumentException e) {
                // unsupported candidate only
            }
        }
        result.sort(java.util.Comparator.comparingLong(Candidate::units).reversed());
        return java.util.List.copyOf(result);
    }

}
