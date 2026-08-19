// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class ToggleSteamEnginePayloadTest {
    @Test
    void codecCarriesOnlyOneImmutableBlockPosition() {
        ToggleSteamEnginePayload payload = new ToggleSteamEnginePayload(
            new BlockPos(12, 64, -9)
        );
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ToggleSteamEnginePayload.STREAM_CODEC.encode(buffer, payload);
            assertEquals(Long.BYTES, buffer.readableBytes());
            assertEquals(payload, ToggleSteamEnginePayload.STREAM_CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
