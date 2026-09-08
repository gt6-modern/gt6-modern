// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.tool.ToolItemStateCodecs;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolInvalidStateCodecGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void invalidVersionReturnsCodecErrorInsteadOfEscapingException(GameTestHelper helper) {
        rejected(helper, 2, 0, 0, 0);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void negativeWearReturnsCodecErrorInsteadOfEscapingException(GameTestHelper helper) {
        rejected(helper, 1, -1, 0, 0);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void OvercapacityReturnsCodecErrorInsteadOfEscapingException(GameTestHelper helper) {
        rejected(helper, 1, 0, 101, 100);
    }
    private static void rejected(GameTestHelper helper, int version, long damage, long energy, long capacity) {
        var json = JsonParser.parseString("""
            {"version":1,"primary_material":"gt6modern:steel","secondary_material":"gt6modern:spruce",
             "maximum_durability":100000,"damage":0,"stored_energy":0,"energy_capacity":0,"voltage":0,"mode":"default"}
            """).getAsJsonObject();
        json.addProperty("version", version);
        json.addProperty("damage", damage);
        json.addProperty("stored_energy", energy);
        json.addProperty("energy_capacity", capacity);
        try {
            if (ToolItemStateCodecs.CODEC.parse(JsonOps.INSTANCE, json).error().isEmpty()) {
                throw new GameTestAssertException("invalid real tool component was accepted by the codec");
            }
        } catch (IllegalArgumentException escapedConstructor) {
            throw new GameTestAssertException("invalid real tool component escaped the codec error boundary");
        }
        helper.succeed();
    }
}
