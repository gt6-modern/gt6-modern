// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.bee.BumbliaryEnvironment;
import org.gt6modern.neoforge.data.StarterTranslations;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/**
 * Locks the legacy thermometer/scoop tool ids and the tooltip/message keys used by the
 * bumble blocks (MultiTileEntityBumbliary.java:88-92,299-315, MultiTileEntityBumbleHive.java:63-76).
 */
class BumbleToolInteractionsTest {

    private static Item catalogItem(String path) {
        return Gt6Items.catalogStandaloneItems().get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", path)).get();
    }

    @Test
    void thermometerAndScoopToolsAreRecognisedByTheirStandaloneIds() {
        ItemStack thermometer = new ItemStack(
            catalogItem("standalone_multi_item_random_tools_10000"));
        ItemStack scoop = new ItemStack(catalogItem("standalone_tool_scoop"));
        assertTrue(BumbleToolInteractions.isThermometer(thermometer));
        assertFalse(BumbleToolInteractions.isScoop(thermometer));
        assertTrue(BumbleToolInteractions.isScoop(scoop));
        assertFalse(BumbleToolInteractions.isThermometer(scoop));
        assertFalse(BumbleToolInteractions.isThermometer(ItemStack.EMPTY));
        assertFalse(BumbleToolInteractions.isScoop(ItemStack.EMPTY));
    }

    @Test
    void thermometerReadingStartsAtTheDefaultSample() {
        // Legacy CS.java:135 DEFAULT_ENVIRONMENT_TEMPERATURE = C + 20 = 293 K.
        assertEquals(293, BumbliaryEnvironment.DEFAULT_TEMPERATURE);
        BumbliaryBlockEntity basic = new BumbliaryBlockEntity(BlockPos.ZERO,
            Gt6Blocks.BUMBLIARY.get().defaultBlockState());
        assertEquals(BumbliaryEnvironment.DEFAULT_TEMPERATURE, basic.sampledTemperature());
        assertEquals(1.0F, basic.sampledHumidity());
    }

    @Test
    void bothLocalesCarryTheBumbleTooltipAndReadingKeys() {
        for (String locale : new String[] {StarterTranslations.EN_US, StarterTranslations.ZH_CN}) {
            var catalog = StarterTranslations.catalog(locale);
            for (String key : new String[] {"tooltip.gt6modern.bumbliary.range",
                    "tooltip.gt6modern.bumbliary.scoop",
                    "tooltip.gt6modern.bumble.thermometer",
                    "message.gt6modern.bumble.thermometer"}) {
                assertTrue(catalog.containsKey(key), locale + " missing " + key);
            }
        }
        assertEquals("Temperature: %1$sK - Humidity: %2$s",
            StarterTranslations.catalog(StarterTranslations.EN_US)
                .get("message.gt6modern.bumble.thermometer"));
    }
}
