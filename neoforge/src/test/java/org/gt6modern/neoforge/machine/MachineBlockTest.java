// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import org.gt6modern.neoforge.network.ToggleSolarPanelPayload;
import org.junit.jupiter.api.Test;

class MachineBlockTest {
    @Test
    void electricSolarClientInteractionSendsExactlyOnePayloadForTheClickedPosition() {
        BlockPos clicked = new BlockPos(12, 64, -9);
        List<ToggleSolarPanelPayload> sent = new ArrayList<>();

        assertEquals(
            InteractionResult.SUCCESS,
            MachineBlock.useSolarPanelWithoutItem(true, clicked, sent::add)
        );
        assertEquals(List.of(new ToggleSolarPanelPayload(clicked)), sent);
    }

    @Test
    void electricSolarServerInteractionDoesNotDispatchAClientPayload() {
        List<ToggleSolarPanelPayload> sent = new ArrayList<>();

        assertEquals(
            InteractionResult.CONSUME,
            MachineBlock.useSolarPanelWithoutItem(false, BlockPos.ZERO, sent::add)
        );
        assertEquals(List.of(), sent);
    }
}
