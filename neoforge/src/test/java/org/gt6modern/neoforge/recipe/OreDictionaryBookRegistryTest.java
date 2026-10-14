// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryBookRegistryTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @org.junit.jupiter.api.AfterEach
    void restoreSourceBase() {
        OreDictionaryBookRegistry.publish(OreDictionaryBookRegistry.prepareSource(List.of(), OreDictionaryBookRegistry.baseEntries()));
    }

    @Test
    void sourceSnapshotStartsFromBaseAndUsesLegacyItemIdentityWithoutComponents() {
        var protectedDisc = stack("minecraft:music_disc_13", Map.of(component("test:variant"), "1"));
        var newDisc = stack("example:music_disc", Map.of(component("test:variant"), "2"));

        var prepared = OreDictionaryBookRegistry.prepareSource(
            List.of(protectedDisc, newDisc), Map.of(protectedDisc.itemId(), 7));

        assertEquals(Map.of(protectedDisc.itemId(), 7, newDisc.itemId(), 30), prepared.entries());
    }

    @Test
    void aNewPublicationDropsRemovedSourceEntriesInsteadOfAccumulatingOldReloadState() {
        var oldDisc = stack("example:old_disc", Map.of());
        var newDisc = stack("example:new_disc", Map.of());
        OreDictionaryBookRegistry.publish(OreDictionaryBookRegistry.prepareSource(
            List.of(oldDisc), Map.of()));

        var prepared = OreDictionaryBookRegistry.prepareSource(List.of(newDisc), Map.of());
        assertEquals(30, OreDictionaryBookRegistry.tier(oldDisc).orElseThrow());
        assertTrue(OreDictionaryBookRegistry.tier(newDisc).isEmpty(),
            "prepare must stay off-side until the recipe generation succeeds");

        OreDictionaryBookRegistry.publish(prepared);
        assertTrue(OreDictionaryBookRegistry.tier(oldDisc).isEmpty());
        assertEquals(30, OreDictionaryBookRegistry.tier(newDisc).orElseThrow());
    }

    @Test
    void failedRecipeGenerationDoesNotPublishItsPreparedBookSnapshot() {
        var oldDisc = stack("example:retained_disc", Map.of());
        OreDictionaryBookRegistry.publish(OreDictionaryBookRegistry.prepareSource(
            List.of(oldDisc), Map.of()));
        var malformed = new JsonObject();

        var failure = assertThrows(IllegalArgumentException.class, () -> Gt6ProcessingRecipes.reload(
            new ProcessingRecipeManager(), new FluidProcessingRecipeManager(),
            new UniversalProcessingRecipeManager(new ProcessingRecipeManager(),
                new FluidProcessingRecipeManager()), REGISTRIES,
            Map.of(), Map.of(), Map.of(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "malformed"), malformed)));
        assertTrue(failure.getMessage().startsWith(
            "Invalid universal recipe gt6modern:malformed:"));

        assertEquals(30, OreDictionaryBookRegistry.tier(oldDisc).orElseThrow());
    }

    @Test
    void serverRecordDisplayTierSurvivesClientRegistryWithoutReloadRecords() {
        var record = stack("minecraft:music_disc_13", Map.of());
        OreDictionaryBookRegistry.publish(OreDictionaryBookRegistry.prepareSource(List.of(record), OreDictionaryBookRegistry.baseEntries()));
        var server = new org.gt6modern.neoforge.machine.CatalogBookshelfRuntime(
            () -> {}, () -> {}, () -> true, (side, item) -> true, (side, item) -> true);
        server.itemHandler(null).insertItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MUSIC_DISC_13), false);
        var packet = server.saveVisual(REGISTRIES);
        assertEquals(30, packet.getIntArray("display_tiers")[0]);
        OreDictionaryBookRegistry.publish(OreDictionaryBookRegistry.prepareSource(List.of(), OreDictionaryBookRegistry.baseEntries()));
        assertTrue(OreDictionaryBookRegistry.tier(record).isEmpty());
        var client = new org.gt6modern.neoforge.machine.CatalogBookshelfRuntime(
            () -> {}, () -> {}, () -> false, (side, item) -> false, (side, item) -> false);
        client.loadVisual(packet, REGISTRIES);
        assertEquals(30, client.displayTier(0));
        assertTrue(client.stackInSlot(0).isEmpty(), "visual projection must not copy server inventory");
        assertTrue(server.stackInSlot(0).is(net.minecraft.world.item.Items.MUSIC_DISC_13));
        assertFalse(packet.contains("Items"));
        assertEquals(0, client.enchantPowerBonus());
    }

    private static RecipeItemStack stack(String id, Map<NamespacedId, String> components) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static NamespacedId component(String id) {
        return NamespacedId.parse(id);
    }
}
