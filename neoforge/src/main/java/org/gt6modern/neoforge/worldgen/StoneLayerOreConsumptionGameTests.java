// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Uses the server's real loaded material tags, with an ordinary-ore positive control. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class StoneLayerOreConsumptionGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void everyLayerCarrierEntersItsLoadedOreProcessingIngredient(GameTestHelper helper) {
        requireAccepted("gt6modern:copper_ore", "ores/copper", "ordinary ore positive control");
        for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
            requireAccepted(entry.id().toString(),
                (entry.small() ? "small_ores/" : "ores/") + entry.material().value().path(),
                "layer ore carrier");
        }
        helper.succeed();
    }

    private static void requireAccepted(String id, String tagPath, String context) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        var stack = new ItemStack(block);
        var tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", tagPath));
        if (stack.isEmpty() || !Ingredient.of(tag).test(stack)) {
            throw new GameTestAssertException(context + " " + id + " rejected by " + tag.location());
        }
    }
}
