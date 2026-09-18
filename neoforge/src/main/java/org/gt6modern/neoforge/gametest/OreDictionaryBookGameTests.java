// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.recipe.OreDictionaryBookRegistry;

/** Actual source-side publication of the legacy record book-tier callback. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionaryBookGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceMusicDiscRegistrationPublishesTierThirty(GameTestHelper helper) {
        if (!new ItemStack(Items.MUSIC_DISC_13).has(DataComponents.JUKEBOX_PLAYABLE)) {
            throw new GameTestAssertException(
                "music_disc_13 did not carry the live jukebox-playable source component");
        }
        int tier = OreDictionaryBookRegistry.tier(
            new ItemStack(Items.MUSIC_DISC_13)).orElseThrow(() ->
                new GameTestAssertException("music_disc_13 source registration was not published"));
        if (tier != 30) {
            throw new GameTestAssertException("music_disc_13 source tier changed: " + tier);
        }
        helper.succeed();
    }
}
