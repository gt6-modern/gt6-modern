// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.gt6modern.core.content.CatalogFormVocabulary;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.tag.StarterMaterialFormTags;
import org.gt6modern.neoforge.transport.CatalogTransportBlockItem;

/** Finite reviewed OreDict-prefix/provider bridge; commonTag names are not guessed aliases. */
public final class FilterPrefixResolver {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final List<FormCatalogEntry> SORTED_FORMS = CONTENT.activeForms().stream()
        .sorted(Comparator.comparingInt((FormCatalogEntry form) -> form.legacyId().length()).reversed()
            .thenComparing(FormCatalogEntry::path)).toList();
    private static final Set<String> PIPE_VARIANTS = Set.of("tiny", "small", "medium", "large", "huge",
        "quadruple", "nonuple", "restrictive_tiny", "restrictive_small", "restrictive_medium",
        "restrictive_large", "restrictive_huge");
    private static final long AMBIENT_KELVIN = 293;

    private FilterPrefixResolver() { }

    public static Optional<String> association(ItemStack stack) {
        return materialAssociation(stack).map(MaterialAssociation::prefix);
    }

    public static List<String> memberships(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) return List.of();
        LinkedHashSet<String> memberships = new LinkedHashSet<>();
        var direct = association(stack);
        if ((stack.getItem() instanceof MaterialFormItem || stack.getItem() instanceof MaterialFormBlockItem)
                && direct.isEmpty()) return List.of();
        direct.ifPresent(memberships::add);
        // These tags are emitted by StarterItemTagsProvider, not a universal legacy-name bridge.
        for (FormCatalogEntry form : SORTED_FORMS) {
            if (stack.is(formTag(form.path()))) memberships.add(form.path());
        }
        for (var entry : StarterMaterialFormTags.entries()) {
            if (stack.is(entry.tag())) {
                String prefix = CatalogFormVocabulary.catalogPath(
                    entry.registration().variant().formId().value().path());
                if (validPrefix(prefix)) memberships.add(prefix);
            }
        }
        return SORTED_FORMS.stream().map(FormCatalogEntry::path).filter(memberships::contains).toList();
    }

    public static String select(String current, ItemStack stack) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) return "";
        return select(current, association(stack), memberships(stack));
    }

    // Shared by selection and focused eligibility/order tests; current is preserved if no next match exists.
    static String select(String current, Optional<String> association, List<String> memberships) {
        if (association.isPresent() && !association.orElseThrow().equals(current)) {
            return association.orElseThrow();
        }
        for (FormCatalogEntry form : SORTED_FORMS) {
            if (!form.path().equals(current) && memberships.contains(form.path())
                && !form.legacyTags().contains("UNIFICATABLE")
                && !form.legacyTags().contains("NO_PREFIX_FILTERING")) return form.path();
        }
        return current;
    }

    public static boolean validPrefix(String prefix) {
        return prefix != null && CONTENT.form(prefix).filter(FormCatalogEntry::active).isPresent();
    }

    /** Fresh count-one display snapshot, cycling only real represented providers. */
    public static ItemStack representative(String prefix, long gameTime) {
        if (!validPrefix(prefix)) return ItemStack.EMPTY;
        List<MaterialId> materials = CONTENT.variants().entrySet().stream()
            .filter(entry -> entry.getValue().contains(prefix)).map(java.util.Map.Entry::getKey).toList();
        LinkedHashSet<Item> providers = new LinkedHashSet<>();
        for (var provider : CatalogMaterialBindings.vanillaForms()) {
            if (provider.formPath().equals(prefix)) addProvider(providers, provider.itemId().toString());
        }
        for (var entry : StarterMaterialFormTags.entries()) {
            if (CatalogFormVocabulary.catalogPath(entry.registration().variant().formId().value().path())
                    .equals(prefix)) addProvider(providers, entry.registration().itemId().toString());
        }
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            if (pipePrefix(entry.kind(), entry.variant()).filter(prefix::equals).isPresent()) {
                addProvider(providers, entry.id().toString());
            }
        }
        BuiltInRegistries.ITEM.getTag(formTag(prefix)).ifPresent(tag -> tag.forEach(holder -> {
            Item item = holder.value();
            // Generic containers require a validated material component, supplied above.
            if (!(item instanceof MaterialFormItem) && !(item instanceof MaterialFormBlockItem)) providers.add(item);
        }));
        int total = materials.size() + providers.size();
        if (total == 0) return ItemStack.EMPTY;
        int selected = (int) Math.floorMod(Math.floorDiv(gameTime, 10), (long) total);
        return selected < materials.size()
            ? MaterialFormStacks.create(materials.get(selected), prefix, 1)
            : new ItemStack(new ArrayList<>(providers).get(selected - materials.size()));
    }

    /** Reads real contained fluid first, on a one-item copy; never consumes the cursor/ghost. */
    public static FluidStack fluidSample(ItemStack stack, boolean materialFallback, boolean containerOnly) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) return FluidStack.EMPTY;
        ItemStack sample = stack.copyWithCount(1);
        var contained = FluidUtil.getFluidContained(sample);
        if (contained.isPresent()) return contained.orElseThrow().copy();
        if (!materialFallback) return FluidStack.EMPTY;
        var association = materialAssociation(sample);
        if (association.isEmpty()) return FluidStack.EMPTY;
        var material = association.orElseThrow();
        FormCatalogEntry prefix = CONTENT.form(material.prefix()).orElseThrow();
        if (containerOnly && (!prefix.legacyTags().contains("IS_CONTAINER")
                || prefix.legacyTags().contains("IS_CRATE"))) return FluidStack.EMPTY;
        final org.gt6modern.core.recipe.rule.RuleMaterialProfile profile;
        try {
            profile = RuleMaterialProfiles.require(material.material());
        } catch (IllegalArgumentException unresolved) {
            return FluidStack.EMPTY;
        }
        // OreDictMaterial.fluid(293K,U,true) selects a phase, never any available molten fluid.
        if (AMBIENT_KELVIN < profile.meltingPointKelvin()) return FluidStack.EMPTY;
        FluidPhase phase = AMBIENT_KELVIN >= profile.boilingPointKelvin() ? FluidPhase.GAS : FluidPhase.LIQUID;
        var fluids = CompleteFluidCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.materialId().equals(material.material().toString()) && entry.phase() == phase)
            .toList();
        // Missing/ambiguous material bindings and plasma (threshold not exposed by the profile)
        // remain unsupported. No fluid registry-name inference, including mercury, is used.
        if (fluids.size() != 1) return FluidStack.EMPTY;
        var binding = fluids.getFirst();
        // FL.createGas/createVapour: for 0 < boiling < 300, registration temperature
        // is min(300, plasmaPoint - 1), proving that 293K is still below plasma.
        if (phase == FluidPhase.GAS && (profile.boilingPointKelvin() <= 0
                || !(binding.provenance().equals("AUTOGENERATED_GAS")
                    || binding.provenance().equals("AUTOGENERATED_VAPOUR"))
                || binding.temperatureKelvin() < AMBIENT_KELVIN)) return FluidStack.EMPTY;
        var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(binding.id().toString()));
        if (fluid == null || fluid == net.minecraft.world.level.material.Fluids.EMPTY) return FluidStack.EMPTY;
        return new FluidStack(fluid, Math.toIntExact(binding.amountPerMaterialUnitMb()));
    }

    private static Optional<MaterialAssociation> materialAssociation(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) return Optional.empty();
        String form = stack.getItem() instanceof MaterialFormItem item ? item.form().path()
            : stack.getItem() instanceof MaterialFormBlockItem item ? item.form().path() : null;
        if (form != null) {
            try {
                MaterialId material = MaterialFormStacks.material(stack);
                return CONTENT.supports(material, form)
                    ? Optional.of(new MaterialAssociation(form, material)) : Optional.empty();
            } catch (IllegalArgumentException invalidMaterial) {
                return Optional.empty();
            }
        }
        if (stack.getItem() instanceof CatalogTransportBlockItem item) {
            var entry = item.definition();
            return pipePrefix(entry.kind(), entry.variant())
                .map(prefix -> new MaterialAssociation(prefix, entry.materialId()));
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) return Optional.empty();
        for (var provider : CatalogMaterialBindings.vanillaForms()) {
            if (provider.itemId().toString().equals(id.toString())) {
                return Optional.of(new MaterialAssociation(provider.formPath(), provider.materialId()));
            }
        }
        var tagged = new LinkedHashSet<MaterialAssociation>();
        for (var entry : StarterMaterialFormTags.entries()) {
            var registration = entry.registration();
            var variant = registration.variant();
            var resolved = new MaterialAssociation(CatalogFormVocabulary.catalogPath(variant.formId().value().path()),
                CatalogMaterialBindings.catalogId(variant.materialId()));
            if (registration.itemId().equals(id)) return Optional.of(resolved);
            if (stack.is(entry.tag())) tagged.add(resolved);
        }
        // A multiply-material-tagged provider has no unambiguous material association;
        // its actual prefix memberships are still available to the fallback selector.
        return tagged.size() == 1 ? Optional.of(tagged.iterator().next()) : Optional.empty();
    }

    private static Optional<String> pipePrefix(TransportKind kind, String variant) {
        if ((kind != TransportKind.ITEM_PIPE && kind != TransportKind.FLUID_PIPE)
                || !PIPE_VARIANTS.contains(variant)) return Optional.empty();
        String prefix = "pipe_" + variant;
        return validPrefix(prefix) ? Optional.of(prefix) : Optional.empty();
    }

    private static TagKey<Item> formTag(String prefix) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("gt6modern", "forms/" + prefix));
    }

    private static void addProvider(Set<Item> items, String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (item != Items.AIR) items.add(item);
    }

    private record MaterialAssociation(String prefix, MaterialId material) { }
}
