// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item.bumble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.random.RandomGenerator;
import org.gt6modern.core.bee.BumbleGenes;
import org.junit.jupiter.api.Test;

class BumbleGeneDataTest {
    private static final BumbleGenes SAMPLE = new BumbleGenes(
        0.35F, 0.65F, 285, 315, 2, 500, 1000, 1200, true, false, true, false, true, false);

    @Test
    void jsonCodecRoundTripsGenesWithSchemaVersion() {
        BumbleGeneData data = new BumbleGeneData(SAMPLE);
        var json = BumbleGeneData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        assertEquals(1, json.getAsJsonObject().get("schema").getAsInt());
        assertEquals(data, BumbleGeneData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void jsonCodecRejectsUnknownSchemaVersions() {
        var json = BumbleGeneData.CODEC.encodeStart(JsonOps.INSTANCE, new BumbleGeneData(SAMPLE))
            .getOrThrow();
        json.getAsJsonObject().addProperty("schema", 2);
        assertTrue(BumbleGeneData.CODEC.parse(JsonOps.INSTANCE, json).isError());
    }

    @Test
    void persistedValuesClampThroughCoreInvariants() {
        var json = BumbleGeneData.CODEC.encodeStart(JsonOps.INSTANCE, new BumbleGeneData(SAMPLE))
            .getOrThrow();
        json.getAsJsonObject().addProperty("offspring", 999999);
        BumbleGeneData parsed = BumbleGeneData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(64, parsed.genes().offspring());
    }

    @Test
    void streamCodecRoundTrips() {
        BumbleGeneData data = new BumbleGeneData(SAMPLE);
        net.minecraft.network.FriendlyByteBuf buffer =
            new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        BumbleGeneData.STREAM_CODEC.encode(buffer, data);
        assertEquals(data, BumbleGeneData.STREAM_CODEC.decode(buffer));
    }

    @Test
    void invalidGenesPayloadFailsDecode() {
        var json = com.google.gson.JsonParser.parseString("{\"schema\":1}");
        assertTrue(BumbleGeneData.CODEC.parse(JsonOps.INSTANCE, json).isError());
    }
}
