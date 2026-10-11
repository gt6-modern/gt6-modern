// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.RegistryNames;
import org.junit.jupiter.api.Test;

/**
 * Directly exercises {@link ItemStackWeightAdapter#weightKg(ItemStack)} over the
 * real registered fixtures and real rule/material profiles.
 */
class B04ItemStackWeightAdapterTest {

    private static final MaterialId MATERIAL_PORCELAIN = legacy("MT.Porcelain");
    private static final MaterialId MATERIAL_CERAMIC = legacy("MT.Ceramic");
    private static final MaterialId MATERIAL_ALUMINIUM = legacy("MT.Al");
    private static final MaterialId MATERIAL_SILVER = legacy("MT.Ag");
    private static final MaterialId MATERIAL_ANY_PLASTIC = MaterialId.gt6Modern("any/plastic");
    private static final MaterialId MATERIAL_ANY_RUBBER = MaterialId.gt6Modern("any/rubber");
    private static final MaterialId MATERIAL_BRASS = legacy("MT.Brass");
    private static final MaterialId MATERIAL_GUNPOWDER = legacy("MT.Gunpowder");

    private static final ResourceLocation VESSEL_CUP =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32739");
    private static final ResourceLocation VESSEL_JUG =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32740");
    private static final ResourceLocation VESSEL_THERMOS =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32737");
    private static final ResourceLocation COIN_ID =
        ResourceLocation.parse("gt6modern:machine/placeable/32700");
    private static final ResourceLocation TOOL_BUILDERWAND =
        ResourceLocation.parse("gt6modern:standalone_tool_builderwand");

    private static MaterialId legacy(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private static double weightU(MaterialId material, MaterialAmount amount) {
        return RuleMaterialProfiles.require(material).weight(amount);
    }

    private static double profileWeightU(MaterialId material, long numerator, long denominator) {
        return weightU(material, MaterialAmount.ofWholeFraction(numerator, denominator));
    }

    private static ItemStack vessel(String id) {
        return new ItemStack(registered(ResourceLocation.parse(id)));
    }

    private static Item registered(ResourceLocation id) {
        Item item = Gt6Items.catalogMachineBlockItems().get(id).get();
        assertFalse(item.equals(Items.AIR));
        return item;
    }

    // (1) empty and unknown STICK, including forged components.
    @Test
    void emptyAndUnknownStacksWeighZeroIncludingForgedComponents() {
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(ItemStack.EMPTY));

        assertEquals(0.0, ItemStackWeightAdapter.weightKg(new ItemStack(Items.STICK)));

        ItemStack forgedMaterial = new ItemStack(Items.STICK);
        forgedMaterial.set(Gt6DataComponents.MATERIAL_ID.get(), StarterMaterials.COPPER_ID.toString());
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(forgedMaterial));

        ItemStack forgedCoin = new ItemStack(Items.STICK);
        CoinItemState state = new CoinItemState(1, StarterMaterials.COPPER_ID, true,
            Collections.nCopies(16, 0), Collections.nCopies(16, 0));
        CoinItemStateAdapter.write(forgedCoin, state);
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(forgedCoin));
    }

    // (2) generic copper plate and block_ingot.
    @Test
    void genericCopperPlateAndBlockIngotWeighViaTheirProfiles() {
        ItemStack plate = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "plate", 1);
        assertFalse(plate.isEmpty());
        assertInstanceOf(MaterialFormItem.class, plate.getItem());
        assertEquals(
            profileWeightU(StarterMaterials.COPPER_ID, 1, 1),
            ItemStackWeightAdapter.weightKg(plate)
        );

        ItemStack blockIngot = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "block_ingot", 1);
        assertFalse(blockIngot.isEmpty());
        assertInstanceOf(MaterialFormBlockItem.class, blockIngot.getItem());
        assertEquals(
            profileWeightU(StarterMaterials.COPPER_ID, 9, 1),
            ItemStackWeightAdapter.weightKg(blockIngot)
        );
    }

    // (3) byproduct-bearing forms: cable_gt01 and bullet_gt_small, with count scaling.
    @Test
    void cableAndBulletSumMainAndByproductsInOrderThenScaleByCount() {
        MaterialId annealedCopper = legacy("MT.AnnealedCopper");

        ItemStack cable = MaterialFormStacks.create(annealedCopper, "cable_gt01", 2);
        assertFalse(cable.isEmpty());
        double expectedCable = (
            profileWeightU(annealedCopper, 1, 2)
                + profileWeightU(MATERIAL_ANY_RUBBER, 1, 1)
        ) * 2;
        assertEquals(expectedCable, ItemStackWeightAdapter.weightKg(cable));

        ItemStack bullet = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "bullet_gt_small", 3);
        assertFalse(bullet.isEmpty());
        double expectedBullet = (
            profileWeightU(StarterMaterials.COPPER_ID, 1, 9)
                + profileWeightU(MATERIAL_BRASS, 1, 9)
                + profileWeightU(MATERIAL_GUNPOWDER, 1, 9)
        ) * 3;
        assertEquals(expectedBullet, ItemStackWeightAdapter.weightKg(bullet));
    }

    // (4) ore_raw uses its physical weight, not its unavailable material amount.
    @Test
    void rawOreWeighsTwoUnitsPerItemIndependentOfFormAmount() {
        MaterialId chalcopyrite = legacy("MT.OREMATS.Chalcopyrite");
        java.util.List<org.gt6modern.core.recipe.rule.RuleMaterialTarget> byproducts = RuleMaterialProfiles.formByproducts("ore_raw");
        assertTrue(byproducts.isEmpty());

        ItemStack oreRaw = MaterialFormStacks.create(chalcopyrite, "ore_raw", 1);
        assertFalse(oreRaw.isEmpty());

        double expectedPerItem = profileWeightU(chalcopyrite, 2, 1);
        assertEquals(expectedPerItem, ItemStackWeightAdapter.weightKg(oreRaw));

        ItemStack doubled = MaterialFormStacks.create(chalcopyrite, "ore_raw", 2);
        assertEquals(expectedPerItem * 2, ItemStackWeightAdapter.weightKg(doubled));
    }

    // (5) fail-closed generic identities and non-silent invalid coin material.
    @Test
    void malformedAndUnsupportedGenericFormsWeighZero() {
        ItemStack valid = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "plate", 1);
        assertFalse(valid.isEmpty());

        ItemStack missing = new ItemStack(valid.getItem());
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(missing));

        ItemStack malformed = new ItemStack(valid.getItem());
        malformed.set(Gt6DataComponents.MATERIAL_ID.get(), "not a material id");
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(malformed));

        ItemStack unsupported = new ItemStack(valid.getItem());
        unsupported.set(Gt6DataComponents.MATERIAL_ID.get(), MaterialId.gt6Modern("water").toString());
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(unsupported));
    }

    @Test
    void invalidKnownCoinMaterialThrowsInsteadOfBeingSilentlySuppressed() {
        Item coin = registered(COIN_ID);

        ItemStack stack = new ItemStack(coin);
        CoinItemState state = new CoinItemState(1, MaterialId.gt6Modern("unknown_weight_fixture"), true,
            Collections.nCopies(16, 0), Collections.nCopies(16, 0));
        CoinItemStateAdapter.write(stack, state);

        assertThrows(IllegalArgumentException.class, () -> ItemStackWeightAdapter.weightKg(stack));
    }

    // (6) vanilla ingots (1U each) and starter alias small-dust fallback (U/4).
    @Test
    void vanillaIngotsWeighOneUnitAndStarterAliasSmallDustWeighsQuarterUnit() {
        ItemStack ironIngot = new ItemStack(Items.IRON_INGOT, 1);
        assertEquals(
            profileWeightU(StarterMaterials.IRON_ID, 1, 1),
            ItemStackWeightAdapter.weightKg(ironIngot)
        );

        ItemStack goldIngot = new ItemStack(Items.GOLD_INGOT, 1);
        assertEquals(
            profileWeightU(legacy("MT.Au"), 1, 1),
            ItemStackWeightAdapter.weightKg(goldIngot)
        );

        var smallDustVariant = new MaterialFormVariant(StarterMaterials.COPPER, StarterMaterialForms.SMALL_DUST);
        Item starterSmallDust = Gt6Items.materialFormItems()
            .get(RegistryNames.materialFormItem(smallDustVariant)).get();
        ItemStack starterStack = new ItemStack(starterSmallDust, 2);
        double starterExpected = profileWeightU(StarterMaterials.COPPER_ID, 1, 4) * 2;
        assertEquals(starterExpected, ItemStackWeightAdapter.weightKg(starterStack));

        ItemStack genericSmallDust = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "small_dust", 2);
        assertEquals(starterExpected, ItemStackWeightAdapter.weightKg(genericSmallDust));
    }

    // (7) real coin item with a valid component.
    @Test
    void realCoinWithValidComponentWeighsOneNinthPerItem() {
        Item coin = registered(COIN_ID);

        ItemStack coinStack = new ItemStack(coin, 4);
        CoinItemState state = new CoinItemState(1, StarterMaterials.COPPER_ID, true,
            Collections.nCopies(16, 0), Collections.nCopies(16, 0));
        CoinItemStateAdapter.write(coinStack, state);

        assertEquals(
            profileWeightU(StarterMaterials.COPPER_ID, 1, 9) * 4,
            ItemStackWeightAdapter.weightKg(coinStack)
        );

        ItemStack noState = new ItemStack(coin, 4);
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(noState));

        ItemStack forgedCoinComponent = new ItemStack(Items.STICK, 4);
        CoinItemStateAdapter.write(forgedCoinComponent, state);
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(forgedCoinComponent));
    }

    // (8) registered vessels and read-only invariance.
    @Test
    void registeredVesselsWeighTheirFixedMaterialContributions() {
        assertEquals(
            profileWeightU(MATERIAL_PORCELAIN, 1, 1),
            ItemStackWeightAdapter.weightKg(vessel(VESSEL_CUP.toString()))
        );
        assertEquals(
            profileWeightU(MATERIAL_CERAMIC, 6, 1),
            ItemStackWeightAdapter.weightKg(vessel(VESSEL_JUG.toString()))
        );

        double thermosPerItem = profileWeightU(MATERIAL_ALUMINIUM, 9, 1)
            + profileWeightU(MATERIAL_ANY_PLASTIC, 3, 1)
            + profileWeightU(MATERIAL_SILVER, 1, 2);
        ItemStack thermos = new ItemStack(registered(VESSEL_THERMOS), 2);
        assertEquals(thermosPerItem * 2, ItemStackWeightAdapter.weightKg(thermos));
    }

    @Test
    void filledVesselsKeepTheirMassAndMeasurementIsReadOnly() {
        for (ResourceLocation id : List.of(VESSEL_CUP, VESSEL_JUG, VESSEL_THERMOS)) {
            ItemStack emptyVessel = new ItemStack(registered(id), 1);
            double emptyMass = ItemStackWeightAdapter.weightKg(emptyVessel);

            ItemStack filledVessel = new ItemStack(registered(id), 1);
            filledVessel.set(
                Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),
                SimpleFluidContent.copyOf(new FluidStack(Fluids.WATER, 250))
            );
            ItemStack before = filledVessel.copy();
            double filledMass = ItemStackWeightAdapter.weightKg(filledVessel);
            assertEquals(emptyMass, filledMass);
            assertTrue(ItemStack.matches(before, filledVessel));
        }
    }

    @Test
    void measurementDoesNotMutateFormsCoinsOrVessels() {
        ItemStack plate = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "plate", 3);
        ItemStack plateBefore = plate.copy();
        ItemStackWeightAdapter.weightKg(plate);
        assertTrue(ItemStack.matches(plateBefore, plate));

        Item coin = registered(COIN_ID);
        ItemStack coinStack = new ItemStack(coin, 2);
        CoinItemState state = new CoinItemState(1, StarterMaterials.COPPER_ID, true,
            Collections.nCopies(16, 0), Collections.nCopies(16, 0));
        CoinItemStateAdapter.write(coinStack, state);
        ItemStack coinBefore = coinStack.copy();
        ItemStackWeightAdapter.weightKg(coinStack);
        assertTrue(ItemStack.matches(coinBefore, coinStack));

        ItemStack vessel = new ItemStack(registered(VESSEL_THERMOS), 1);
        vessel.set(
            Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),
            SimpleFluidContent.copyOf(new FluidStack(Fluids.WATER, 1000))
        );
        ItemStack vesselBefore = vessel.copy();
        ItemStackWeightAdapter.weightKg(vessel);
        assertTrue(ItemStack.matches(vesselBefore, vessel));
    }

    // (9) explicit unsupported tool fixture stays zero.
    @Test
    void unsupportedToolBuilderWandHasNoCompositionBridgeAndWeighsZero() {
        Item wand = Gt6Items.catalogStandaloneItems().get(TOOL_BUILDERWAND).get();
        assertFalse(wand.equals(Items.AIR));

        assertEquals(0.0, ItemStackWeightAdapter.weightKg(new ItemStack(wand, 1)));
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(new ItemStack(wand, 5)));
    }
}
