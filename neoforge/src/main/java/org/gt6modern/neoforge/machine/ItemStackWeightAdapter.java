// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CatalogFormVocabulary;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.recipe.rule.RuleMaterialTarget;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/**
 * Resolves the physical mass, in kilograms, of a component-backed material form
 * {@link ItemStack} for machine-side weight accounting.
 *
 * <p>Resolution order:</p>
 * <ol>
 *   <li>Catalog form items ({@link MaterialFormItem} and
 *       {@link MaterialFormBlockItem}).</li>
 *   <li>{@link ToolCoinBlockItem}: weight is read from the coin component; an
 *       absent component yields {@code 0.0}. Only the coin item itself is
 *       accepted, so a forged component on an unrelated item is ignored.</li>
 *   <li>Exact registered vessel items matched by full registry ID
 *       ({@code gt6modern:machine/fluid_tank/32739} cup,
 *       {@code .../32740} jug, {@code .../32737} thermos), including their fixed
 *       material contributions.</li>
 *   <li>Tag/vanilla/starter fallback identity via
 *       {@link ItemStackRecipeAdapter#resolveMaterialIdentity(ItemStack)}.</li>
 * </ol>
 *
 * <p>Legacy {@code Loader_MultiTileEntities.java} source lines 2094, 2095
 * and 2100 are covered by these fixed branches. No liquid mass is
 * modeled and no fluid APIs or stack mutation are performed.</p>
 *
 * <p>General {@code OM.anydata} payloads, recycling composite inputs and tool
 * bridges are out of scope for this pass.</p>
 */
final class ItemStackWeightAdapter {
    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();

    private static final ResourceLocation VESSEL_CUP =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32739");
    private static final ResourceLocation VESSEL_JUG =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32740");
    private static final ResourceLocation VESSEL_THERMOS =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32737");

    private static final MaterialId MATERIAL_PORCELAIN =
        MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Porcelain").orElseThrow().id();
    private static final MaterialId MATERIAL_CERAMIC =
        MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Ceramic").orElseThrow().id();
    private static final MaterialId MATERIAL_ALUMINIUM =
        MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Al").orElseThrow().id();
    private static final MaterialId MATERIAL_SILVER =
        MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Ag").orElseThrow().id();
    private static final MaterialId MATERIAL_ANY_PLASTIC =
        MaterialId.gt6Modern("any/plastic");

    private ItemStackWeightAdapter() {
    }

    /**
     * Weight in kilograms of a single material-form stack, or {@code 0.0} when the
     * stack carries no recognizable form identity.
     */
    static double weightKg(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) return 0.0;

        if (stack.getItem() instanceof MaterialFormItem genericForm) {
            return genericFormWeight(stack, genericForm.form().path());
        }
        if (stack.getItem() instanceof MaterialFormBlockItem genericBlockForm) {
            return genericFormWeight(stack, genericBlockForm.form().path());
        }

        if (stack.getItem() instanceof ToolCoinBlockItem) {
            var coin = CoinItemStateAdapter.read(stack);
            if (coin.isEmpty()) {
                return 0;
            }
            var materialId = CatalogMaterialBindings.catalogId(coin.get().materialId());
            return RuleMaterialProfiles.require(materialId)
                    .weight(MaterialAmount.ofWholeFraction(1, 9)) * stack.getCount();
        }

        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id.equals(VESSEL_CUP)) {
            return RuleMaterialProfiles.require(MATERIAL_PORCELAIN)
                    .weight(MaterialAmount.ONE_WHOLE) * stack.getCount();
        }
        if (id.equals(VESSEL_JUG)) {
            return RuleMaterialProfiles.require(MATERIAL_CERAMIC)
                    .weight(MaterialAmount.ofWholeFraction(6, 1)) * stack.getCount();
        }
        if (id.equals(VESSEL_THERMOS)) {
            double total = RuleMaterialProfiles.require(MATERIAL_ALUMINIUM)
                    .weight(MaterialAmount.ofWholeFraction(9, 1));
            total += RuleMaterialProfiles.require(MATERIAL_ANY_PLASTIC)
                    .weight(MaterialAmount.ofWholeFraction(3, 1));
            total += RuleMaterialProfiles.require(MATERIAL_SILVER)
                    .weight(MaterialAmount.ofWholeFraction(1, 2));
            return total * stack.getCount();
        }

        var identity = ItemStackRecipeAdapter.resolveMaterialIdentity(stack);
        if (identity.isEmpty()) return 0.0;
        var variant = identity.orElseThrow();
        MaterialId material = CatalogMaterialBindings.catalogId(variant.materialId());
        String form = CatalogFormVocabulary.catalogPath(variant.formId().value().path());
        return formWeightKg(material, form, stack.getCount());
    }

    private static double genericFormWeight(ItemStack stack, String formPath) {
        final MaterialId catalogMaterial;
        try {
            catalogMaterial = MaterialFormStacks.material(stack);
        } catch (IllegalArgumentException exception) {
            return 0.0;
        }
        String catalogForm = CatalogFormVocabulary.catalogPath(formPath);
        if (!CATALOG.supports(catalogMaterial, catalogForm)) return 0.0;
        return formWeightKg(catalogMaterial, catalogForm, stack.getCount());
    }

    private static double formWeightKg(MaterialId material, String form, int count) {
        double total = RuleMaterialProfiles.require(material)
            .weight(RuleMaterialProfiles.formWeight(form));
        for (RuleMaterialTarget part : RuleMaterialProfiles.formByproducts(form)) {
            total += RuleMaterialProfiles.require(part.materialId()).weight(part.amount());
        }
        return total * count;
    }
}
