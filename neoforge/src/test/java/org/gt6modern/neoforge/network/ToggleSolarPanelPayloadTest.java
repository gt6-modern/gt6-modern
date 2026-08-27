// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class ToggleSolarPanelPayloadTest {
    @Test
    void codecCarriesOnlyOneImmutableBlockPosition() {
        ToggleSolarPanelPayload payload = new ToggleSolarPanelPayload(new BlockPos(12, 64, -9));
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ToggleSolarPanelPayload.STREAM_CODEC.encode(buffer, payload);
            assertEquals(Long.BYTES, buffer.readableBytes());
            assertEquals(payload, ToggleSolarPanelPayload.STREAM_CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test
    void solarPayloadIsInTheProductionPlayToServerRegistrationPlan() {
        assertTrue(Gt6Network.registeredPlayToServerPayloadTypes().contains(ToggleSolarPanelPayload.TYPE));
    }
}
