// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe.bumble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.neoforge.item.bumble.BumbleGeneData;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** ItemStack-level behavior lock for the Bumblelyzer recipe bridge. */
class BumblelyzerRecipeAdapterTest {
    private final BumblelyzerRecipeAdapter adapter = new BumblelyzerRecipeAdapter();

    private ItemStack beeStack(boolean scanned) {
        ItemStack stack = new ItemStack(Gt6BumbleItems.DRONE.get());
        stack.set(Gt6DataComponents.BUMBLE_SPECIES.get(), 610);
        stack.set(Gt6DataComponents.BUMBLE_SCANNED.get(), scanned);
        return stack;
    }

    @Test
    void unscannedBeeScansIntoSameSpeciesWithLegacyCost() {
        var analysis = adapter.analyze(beeStack(false)).orElseThrow();

        assertFalse(analysis.passThrough());
        ItemStack output = analysis.output();
        assertEquals(Gt6BumbleItems.DRONE.get(), output.getItem());
        assertEquals(610, output.get(Gt6DataComponents.BUMBLE_SPECIES.get()));
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
        assertEquals(10, analysis.honeyDropsMb());
        assertEquals(1, analysis.paperTinyPlates());
        assertEquals(64, analysis.durationTicks());
        assertEquals(16, analysis.energyUnitsPerTick());
    }

    @Test
    void scannedBeePassesThroughUnchangedWithoutConsumption() {
        ItemStack input = beeStack(true);
        var analysis = adapter.analyze(input).orElseThrow();

        assertTrue(analysis.passThrough());
        assertEquals(input.getItem(), analysis.output().getItem());
        assertEquals(1, analysis.output().getCount(), "one resolved recipe output per bee");
        assertEquals(input.getComponents(), analysis.output().getComponents());
        assertEquals(0, analysis.honeyDropsMb());
        assertEquals(0, analysis.paperTinyPlates());
        assertEquals(1, analysis.durationTicks());
    }

    @Test
    void multiBeeStackResolvesOneUnitOutputForParallelBatching() {
        ItemStack scanned = beeStack(true);
        scanned.setCount(12);
        var pass = adapter.analyze(scanned).orElseThrow();
        assertTrue(pass.passThrough());
        assertEquals(1, pass.output().getCount());

        ItemStack unscanned = beeStack(false);
        unscanned.setCount(12);
        var scan = adapter.analyze(unscanned).orElseThrow();
        assertFalse(scan.passThrough());
        assertEquals(1, scan.output().getCount());
    }

    @Test
    void genePayloadIsCarriedOntoTheScannedOutput() {
        ItemStack input = beeStack(false);
        BumbleGenes genes = new BumbleGenes(
            0.30f, 0.50f, 285, 305, 2, 100, 100, 10000, false, false, true, false, true, true);
        input.set(Gt6DataComponents.BUMBLE_GENES.get(), new BumbleGeneData(genes));

        ItemStack output = adapter.analyze(input).orElseThrow().output();

        assertEquals(input.get(Gt6DataComponents.BUMBLE_GENES.get()),
            output.get(Gt6DataComponents.BUMBLE_GENES.get()));
    }

    @Test
    void nonBeeAndSpecieslessStacksAreIgnored() {
        assertFalse(adapter.analyze(new ItemStack(Items.STONE)).isPresent());
        assertFalse(adapter.analyze(new ItemStack(Gt6BumbleItems.DRONE.get())).isPresent());
        assertFalse(adapter.analyze(ItemStack.EMPTY).isPresent());
        assertFalse(adapter.analyze(null).isPresent());
    }

    @Test
    void theUniversalManagerLookupPathReachesTheBumblelyzerAdapter() {
        // G08 review: the adapter has a production call site on the manager's
        // lookup path, mirroring the legacy RecipeMapBumblelyzer.findRecipe.
        ItemStack unscanned = beeStack(false);
        var viaManager = org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager
            .instance().findBumblelyzer(unscanned).orElseThrow();
        assertFalse(viaManager.passThrough());
        assertEquals(Boolean.TRUE, viaManager.output().get(Gt6DataComponents.BUMBLE_SCANNED.get()),
            "unscanned input must scan");
        ItemStack scanned = beeStack(true);
        var pass = org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager
            .instance().findBumblelyzer(scanned).orElseThrow();
        assertTrue(pass.passThrough());
    }
}
