// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Legacy {@code TOOL_thermometer} / {@code TOOL_scoop} interactions shared by the bumble
 * machines and hives (pinned legacy 3703e403: MultiTileEntityBumbliary.java:299-315,
 * MultiTileEntityBumbliaryAdvanced.java:299-315, MultiTileEntityBumbleHive.java:68-76).
 */
final class BumbleToolInteractions {
    /** Legacy {@code TOOL_thermometer}: the random-tools thermometer item. */
    static final String THERMOMETER_ID =
        "gt6modern:standalone_multi_item_random_tools_10000";
    /** Legacy {@code TOOL_scoop}: the standalone scoop tool. */
    static final String SCOOP_ID = "gt6modern:standalone_tool_scoop";

    private BumbleToolInteractions() {
    }

    static boolean isThermometer(ItemStack stack) {
        return stack != null && !stack.isEmpty()
            && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(THERMOMETER_ID);
    }

    static boolean isScoop(ItemStack stack) {
        return stack != null && !stack.isEmpty()
            && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(SCOOP_ID);
    }

    /** Legacy chat readout: {@code "Temperature: <mTemperature>K - Humidity: <mHumidity>"}. */
    static void sendThermometerReading(Player player, long kelvin, float humidity) {
        player.displayClientMessage(Component.translatable("message.gt6modern.bumble.thermometer",
            Long.toString(kelvin), Float.toString(humidity)), false);
    }
}
