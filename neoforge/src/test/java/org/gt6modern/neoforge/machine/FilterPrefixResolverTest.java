// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.content.CatalogFormVocabulary;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.tag.StarterMaterialFormTags;
import org.junit.jupiter.api.Test;

class FilterPrefixResolverTest {
    @Test void everyRepresentedGenericFormResolvesWithoutStarterRegistryRestriction() {
        var catalog = CompleteContentCatalog.loadDefault();
        int tested = 0;
        for (var form : catalog.activeForms()) {
            var material = catalog.variants().entrySet().stream()
                .filter(entry -> entry.getValue().contains(form.path())).map(Map.Entry::getKey).findFirst();
            if (material.isEmpty()) continue;
            ItemStack stack = MaterialFormStacks.create(material.orElseThrow(), form.path(), 1);
            assertEquals(Optional.of(form.path()), FilterPrefixResolver.association(stack), form.path());
            assertTrue(FilterPrefixResolver.memberships(stack).contains(form.path()), form.path());
            assertEquals(form.path(), FilterPrefixResolver.select("", stack), form.path());
            tested++;
        }
        assertTrue(tested > 100, "Exercise full catalog form vocabulary rather than starter forms only");
    }

    @Test void starterAndCanonicalVanillaProvidersResolveTheirReviewedPrefix() {
        for (var provider : CatalogMaterialBindings.vanillaForms()) {
            ItemStack stack = item(provider.itemId().toString());
            assertEquals(Optional.of(provider.formPath()), FilterPrefixResolver.association(stack));
            assertTrue(FilterPrefixResolver.memberships(stack).contains(provider.formPath()));
        }
        for (var entry : StarterMaterialFormTags.entries()) {
            ItemStack stack = item(entry.registration().itemId().toString());
            assertEquals(Optional.of(CatalogFormVocabulary.catalogPath(
                entry.registration().variant().formId().value().path())), FilterPrefixResolver.association(stack));
        }
    }

    @Test void allActualPipeVariantsAndTwoRecipeTargetsHaveReviewedCanonicalPrefix() {
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            ItemStack stack = item(entry.id().toString());
            if (entry.kind() == TransportKind.ITEM_PIPE || entry.kind() == TransportKind.FLUID_PIPE) {
                assertEquals(Optional.of("pipe_" + entry.variant()), FilterPrefixResolver.association(stack));
                assertTrue(FilterPrefixResolver.memberships(stack).contains("pipe_" + entry.variant()));
            } else {
                assertTrue(FilterPrefixResolver.association(stack).isEmpty(), entry.id().toString());
            }
        }
        assertEquals("pipe_medium", FilterPrefixResolver.select("", item("gt6modern:transport/item_pipe/25102")));
        assertEquals("pipe_medium", FilterPrefixResolver.select("", item("gt6modern:transport/fluid_pipe/26262")));
        var restrictive = CompleteTransportCatalog.loadDefault().entries(TransportKind.ITEM_PIPE).stream()
            .filter(entry -> entry.variant().equals("restrictive_medium")).findFirst().orElseThrow();
        assertEquals("pipe_restrictive_medium", FilterPrefixResolver.select("", item(restrictive.id().toString())));
    }

    @Test void directUnificatableAssociationWinsThenOnlyFirstDifferentEligibleMembershipIsSelected() {
        ItemStack copper = form("copper", "ingot");
        assertEquals("ingot", FilterPrefixResolver.select("", copper));
        assertEquals("ingot", FilterPrefixResolver.select("ingot", copper));
        assertEquals("", FilterPrefixResolver.select("ingot", ItemStack.EMPTY));
        // Direct association is not subject to the fallback-only UNIFICATABLE exclusion.
        assertEquals("ingot", FilterPrefixResolver.select("pipe", Optional.of("ingot"), List.of("ingot", "bottle")));
        assertEquals("compressed_cobblestone", FilterPrefixResolver.select("ingot", Optional.of("ingot"),
            List.of("pipe", "bottle", "ingot", "crafting", "compressed_cobblestone")));
        assertEquals("bottle", FilterPrefixResolver.select("compressed_cobblestone", Optional.empty(),
            List.of("pipe", "bottle", "ingot", "crafting", "compressed_cobblestone")));
        assertEquals("pipe", FilterPrefixResolver.select("pipe", Optional.empty(), List.of("ingot", "crafting", "pipe")));
    }

    @Test void liveReviewedTagsProvideMembershipWithoutGuessingStandaloneCommonTagNames() {
        var entry = StarterMaterialFormTags.entries().stream()
            .filter(tag -> tag.registration().variant().formId().value().path().equals("ingot"))
            .findFirst().orElseThrow();
        withTags(Map.of(entry.tag(), List.of(Items.STICK), formTag("bottle"), List.of(Items.STICK),
                formTag("compressed_cobblestone"), List.of(Items.STICK)), () -> {
            ItemStack provider = new ItemStack(Items.STICK);
            assertEquals(Optional.of("ingot"), FilterPrefixResolver.association(provider));
            assertEquals("ingot", FilterPrefixResolver.select("", provider));
            assertEquals("compressed_cobblestone", FilterPrefixResolver.select("ingot", provider));
            assertTrue(FilterPrefixResolver.memberships(provider).containsAll(List.of("bottle", "ingot")));
        });
        ItemStack standalone = item("gt6modern:standalone_multi_item_technological_1000");
        assertTrue(FilterPrefixResolver.association(standalone).isEmpty());
        assertTrue(FilterPrefixResolver.memberships(standalone).isEmpty());
        assertEquals("", FilterPrefixResolver.select("", standalone));
    }

    @Test void invalidGenericMetadataCannotMatchItsBroadRegistryTag() {
        ItemStack generic = form("copper", "plate_curved");
        generic.remove(Gt6DataComponents.MATERIAL_ID.get());
        withTags(Map.of(formTag("plate_curved"), List.of(generic.getItem())), () -> {
            assertTrue(FilterPrefixResolver.association(generic).isEmpty());
            assertTrue(FilterPrefixResolver.memberships(generic).isEmpty());
            assertEquals("", FilterPrefixResolver.select("", generic));
        });
        assertFalse(FilterPrefixResolver.validPrefix("pipeMedium"));
        assertFalse(FilterPrefixResolver.validPrefix("not_a_prefix"));
        assertFalse(FilterPrefixResolver.validPrefix(""));
    }

    @Test void displayCyclesFreshOneCountRepresentativesAndCanUseActualPipeProviders() {
        for (String prefix : List.of("plate_curved", "pipe_medium", "ingot")) {
            ItemStack first = FilterPrefixResolver.representative(prefix, 0);
            assertEquals(1, first.getCount());
            assertTrue(FilterPrefixResolver.memberships(first).contains(prefix));
            first.set(DataComponents.CUSTOM_NAME, Component.literal("must not leak"));
            ItemStack fresh = FilterPrefixResolver.representative(prefix, 0);
            assertFalse(fresh.has(DataComponents.CUSTOM_NAME));
            ItemStack next = FilterPrefixResolver.representative(prefix, 10);
            assertEquals(1, next.getCount());
            assertTrue(FilterPrefixResolver.memberships(next).contains(prefix));
            assertFalse(ItemStack.isSameItemSameComponents(fresh, next), prefix);
        }
        assertTrue(FilterPrefixResolver.representative("not_a_prefix", 0).isEmpty());
    }

    @Test void realContainerAlwaysWinsAndSamplingCopiesCountAndFullFluidComponents() {
        ItemStack cell = item("gt6modern:machine/fluid_tank/32611");
        FluidStack water = new FluidStack(Fluids.WATER, 500);
        water.set(DataComponents.CUSTOM_NAME, Component.literal("sample identity"));
        assertEquals(500, FluidUtil.getFluidHandler(cell).orElseThrow().fill(water, IFluidHandler.FluidAction.EXECUTE));
        cell.setCount(12);
        ItemStack before = cell.copy();
        for (boolean fallback : List.of(false, true)) {
            for (boolean containerOnly : List.of(false, true)) {
                FluidStack sampled = FilterPrefixResolver.fluidSample(cell, fallback, containerOnly);
                assertEquals(500, sampled.getAmount());
                assertTrue(FluidStack.isSameFluidSameComponents(water, sampled));
                sampled.setAmount(1);
                assertEquals(500, FilterPrefixResolver.fluidSample(cell, fallback, containerOnly).getAmount());
                assertEquals(12, cell.getCount());
                assertTrue(ItemStack.isSameItemSameComponents(before, cell));
            }
        }
        assertSame(Gt6Fluids.MOLTEN_COPPER.get(), FilterPrefixResolver.fluidSample(
            item("gt6modern:molten_copper_bucket"), true, true).getFluid());
    }

    @Test void ambientFallbackUsesMaterialPhaseAndRealBindingWithHeldShiftAndContainerGates() {
        ItemStack oxygen = form("oxygen", "chemtube");
        var oxygenId = CompleteFluidCatalog.loadDefault().resolveLegacyName("oxygen").orElseThrow().id();
        assertSame(Gt6Fluids.source(oxygenId).get(), FilterPrefixResolver.fluidSample(oxygen, true, false).getFluid());
        assertSame(Gt6Fluids.source(oxygenId).get(), FilterPrefixResolver.fluidSample(oxygen, true, true).getFluid());
        assertTrue(FilterPrefixResolver.fluidSample(oxygen, false, false).isEmpty(), "Shift-copy allows actual containers only");
        // The reviewed catalog also represents this non-container material form.
        ItemStack ambientMaterial = form("air", "plant_gt_fiber");
        var air = CompleteFluidCatalog.loadDefault().resolveLegacyName("air").orElseThrow().id();
        assertSame(Gt6Fluids.source(air).get(), FilterPrefixResolver.fluidSample(ambientMaterial, true, false).getFluid());
        assertTrue(FilterPrefixResolver.fluidSample(ambientMaterial, true, true).isEmpty(),
            "Item-right-click material conversion requires IS_CONTAINER");
        assertTrue(FilterPrefixResolver.fluidSample(ambientMaterial, false, false).isEmpty());
        assertTrue(FilterPrefixResolver.fluidSample(form("copper", "ingot"), true, false).isEmpty(),
            "A copper ingot must not select molten copper at 293K");
        assertTrue(FilterPrefixResolver.fluidSample(form("mercury", "chemtube"), true, false).isEmpty(),
            "Missing material binding must not be inferred from a fluid name");
        assertTrue(FilterPrefixResolver.fluidSample(form("mercury", "crate_gt_ingot"), true, true).isEmpty(),
            "IS_CRATE is not an item-right-click fluid source");
        assertTrue(FilterPrefixResolver.fluidSample(form("copper", "plate"), true, true).isEmpty());
        assertTrue(FilterPrefixResolver.fluidSample(new ItemStack(Items.STICK), true, false).isEmpty());
        assertTrue(FilterPrefixResolver.fluidSample(ItemStack.EMPTY, true, false).isEmpty());
    }

    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }
    private static ItemStack item(String id) {
        ItemStack result = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        assertFalse(result.isEmpty(), id);
        return result;
    }
    private static TagKey<Item> formTag(String prefix) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("gt6modern", "forms/" + prefix));
    }
    private static void withTags(Map<TagKey<Item>, List<Item>> additions, Runnable test) {
        Map<TagKey<Item>, List<Holder<Item>>> before = new HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> before.put(pair.getFirst(), pair.getSecond().stream().toList()));
        Map<TagKey<Item>, List<Holder<Item>>> bound = new HashMap<>(before);
        additions.forEach((tag, items) -> bound.put(tag, items.stream().map(BuiltInRegistries.ITEM::wrapAsHolder).toList()));
        try {
            BuiltInRegistries.ITEM.bindTags(bound);
            test.run();
        } finally {
            BuiltInRegistries.ITEM.bindTags(before);
        }
    }
}
