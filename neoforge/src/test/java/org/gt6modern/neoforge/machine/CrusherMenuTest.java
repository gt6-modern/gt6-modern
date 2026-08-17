// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class CrusherMenuTest {
    private static final RecipeIndex RECIPES = new RecipeIndex(StarterProcessingRecipes.all());

    @Test
    void twoMenusShareServerStorageAndCannotAuthorProcessingProgress() {
        CrusherBlockEntity crusher = crusher();
        Inventory firstPlayer = new Inventory(null);
        Inventory secondPlayer = new Inventory(null);
        CrusherMenu first = new CrusherMenu(1, firstPlayer, crusher);
        CrusherMenu second = new CrusherMenu(2, secondPlayer, crusher);
        assertEquals(CrusherMenu.INPUT_SLOT_X, first.getSlot(CrusherMenu.INPUT_MENU_SLOT).x);
        assertEquals(CrusherMenu.INPUT_SLOT_Y, first.getSlot(CrusherMenu.INPUT_MENU_SLOT).y);
        assertEquals(CrusherMenu.OUTPUT_SLOT_X, first.getSlot(CrusherMenu.OUTPUT_MENU_SLOT).x);
        assertEquals(CrusherMenu.OUTPUT_SLOT_Y, first.getSlot(CrusherMenu.OUTPUT_MENU_SLOT).y);
        crusher.kineticEnergy().receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 16, 1),
            false
        );
        assertEquals(16, first.storedKineticUnits());
        assertEquals(16, second.storedKineticUnits());

        assertTrue(first.getSlot(CrusherMenu.INPUT_MENU_SLOT).mayPlace(new ItemStack(Items.STONE)));
        assertFalse(first.getSlot(CrusherMenu.INPUT_MENU_SLOT).mayPlace(new ItemStack(Items.DIRT)));
        assertFalse(first.getSlot(CrusherMenu.OUTPUT_MENU_SLOT).mayPlace(new ItemStack(Items.STONE)));

        first.getSlot(CrusherMenu.INPUT_MENU_SLOT).set(new ItemStack(Items.STONE));
        assertTrue(second.getSlot(CrusherMenu.INPUT_MENU_SLOT).getItem().is(Items.STONE));
        crusher.tickProcessing(RECIPES, 16);
        assertEquals(1, first.progressTicks());
        assertEquals(1, second.progressTicks());

        first.setData(0, 999);
        assertEquals(1, crusher.processingState().progressTicks());
        assertEquals(1, second.progressTicks());
    }

    @Test
    void synchronizedProgressScalingIsBounded() {
        CrusherBlockEntity crusher = crusher();
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);
        for (int tick = 0; tick < 64; tick++) {
            crusher.tickProcessing(RECIPES, 16);
        }
        CrusherMenu menu = new CrusherMenu(1, new Inventory(null), crusher);

        assertEquals(64, menu.progressTicks());
        assertEquals(128, menu.durationTicks());
        assertEquals(12, menu.scaledProgress(24));
    }

    private static CrusherBlockEntity crusher() {
        return new CrusherBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(),
            stack -> stack.is(Items.STONE)
                ? Optional.of(new MaterialFormStack(
                    StarterProcessingRecipes.COPPER_ORE.input().variant(),
                    stack.getCount()
                ))
                : Optional.empty(),
            output -> new ItemStack(Items.COBBLESTONE, Math.toIntExact(output.itemCount()))
        );
    }
}
