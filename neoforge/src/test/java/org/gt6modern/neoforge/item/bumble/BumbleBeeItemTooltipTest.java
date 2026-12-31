// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item.bumble;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.neoforge.data.StarterTranslations;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/**
 * Legacy MultiItemBumbles.addAdditionalToolTips (pinned 3703e403, L502-560) and
 * getFlowerTooltip (L351-367) on the modern bee item.
 */
class BumbleBeeItemTooltipTest {

    private static final BumbleGenes GENES = new BumbleGenes(
        0.2F, 0.8F, 250, 350, 3, 10000, 100, 2400,
        true, true, true, true, true, true);

    private static ItemStack bee(int speciesId, boolean scanned, boolean withGenes) {
        ItemStack stack = new ItemStack(Gt6BumbleItems.DRONE.get());
        stack.set(Gt6DataComponents.BUMBLE_SPECIES.get(), speciesId);
        stack.set(Gt6DataComponents.BUMBLE_SCANNED.get(), scanned);
        if (withGenes) stack.set(Gt6DataComponents.BUMBLE_GENES.get(), new BumbleGeneData(GENES));
        return stack;
    }

    private static List<Component> tooltip(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        ((BumbleBeeItem) stack.getItem()).appendHoverText(stack, Item.TooltipContext.EMPTY,
            lines, TooltipFlag.NORMAL);
        return lines;
    }

    private static TranslatableContents contents(Component line) {
        return assertInstanceOf(TranslatableContents.class, line.getContents());
    }

    @Test
    void scannedBeeShowsTheFullLegacyGeneReadout() {
        List<Component> lines = tooltip(bee(0, true, true));
        assertEquals(8, lines.size());
        assertEquals("tooltip.gt6modern.bumble.requirement", contents(lines.get(0)).getKey());
        assertEquals("tooltip.gt6modern.bumble.flower.default",
            contents((Component) contents(lines.get(0)).getArgs()[0]).getKey());
        assertEquals("tooltip.gt6modern.bumble.level", contents(lines.get(1)).getKey());
        assertArrayEquals(new Object[] {"1"}, contents(lines.get(1)).getArgs());
        assertEquals("tooltip.gt6modern.bumble.data.humidity_temp", contents(lines.get(2)).getKey());
        assertArrayEquals(new Object[] {"0.2", "0.8", "250", "350"},
            contents(lines.get(2)).getArgs());
        assertEquals("Humidity: %1$s to %2$s   Temp: %3$sK to %4$sK",
            StarterTranslations.catalog(StarterTranslations.EN_US)
                .get("tooltip.gt6modern.bumble.data.humidity_temp"));
        assertEquals("tooltip.gt6modern.bumble.data.offspring_life",
            contents(lines.get(3)).getKey());
        assertArrayEquals(new Object[] {"3", "2400"}, contents(lines.get(3)).getArgs());
        assertEquals("tooltip.gt6modern.bumble.data.efficiency", contents(lines.get(4)).getKey());
        assertArrayEquals(new Object[] {"100.00", "1.00"}, contents(lines.get(4)).getArgs());
        assertEquals("tooltip.gt6modern.bumble.time.both", contents(lines.get(5)).getKey());
        assertEquals("tooltip.gt6modern.bumble.weather.both", contents(lines.get(6)).getKey());
        assertEquals("tooltip.gt6modern.bumble.inside.both", contents(lines.get(7)).getKey());
    }

    @Test
    void unscannedBeeStopsAfterTheLevel() {
        List<Component> lines = tooltip(bee(30, false, true));
        assertEquals(3, lines.size());
        assertEquals("tooltip.gt6modern.bumble.not_scanned", contents(lines.get(2)).getKey());
        assertArrayEquals(new Object[] {"4"}, contents(lines.get(1)).getArgs());
    }

    @Test
    void missingGenePayloadShowsTheLegacyOutsiderNotice() {
        List<Component> lines = tooltip(bee(0, true, false));
        assertEquals(3, lines.size());
        assertEquals("tooltip.gt6modern.bumble.no_data", contents(lines.get(1)).getKey());
        assertEquals("tooltip.gt6modern.bumble.no_data_random", contents(lines.get(2)).getKey());
    }

    @Test
    void flowerRequirementFollowsTheLegacyFamilyTable() {
        int[] species = {100, 200, 300, 400, 500, 600, 700, 800, 900, 10000, 10100, 10300,
            20000, 20100, 20200, 20300, 10500, 0};
        String[] expected = {"water", "magical", "nether", "end", "stone", "cocoa",
            "frozen", "shroom", "desert", "clay", "rubber", "soul", "nether",
            "frozen", "end", "stone", "desert", "default"};
        for (int i = 0; i < species.length; i++) {
            assertTrue(BumbleSpeciesCatalog.exists(species[i]));
            List<Component> lines = tooltip(bee(species[i], false, false));
            assertEquals("tooltip.gt6modern.bumble.flower." + expected[i],
                contents((Component) contents(lines.get(0)).getArgs()[0]).getKey(),
                "species " + species[i]);
        }
    }

    @Test
    void percentMatchesLegacyLhPercent() {
        assertEquals("100.00", BumbleBeeItem.percent(10000));
        assertEquals("1.00", BumbleBeeItem.percent(100));
        assertEquals("2.50", BumbleBeeItem.percent(250));
        assertEquals("1.05", BumbleBeeItem.percent(105));
    }

    @Test
    void bothLocalesCarryTheBeeTooltipKeys() {
        for (String locale : new String[] {StarterTranslations.EN_US, StarterTranslations.ZH_CN}) {
            var catalog = StarterTranslations.catalog(locale);
            for (String key : new String[] {"tooltip.gt6modern.bumble.requirement",
                    "tooltip.gt6modern.bumble.flower.soul",
                    "tooltip.gt6modern.bumble.inside.neither"}) {
                assertTrue(catalog.containsKey(key), locale + " missing " + key);
            }
        }
    }
}
