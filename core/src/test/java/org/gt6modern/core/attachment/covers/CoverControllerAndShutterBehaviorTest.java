// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.gt6modern.core.attachment.AttachmentAccessPolicy;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentRegistry;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.SideAttachmentSet;
import org.junit.jupiter.api.Test;

class CoverControllerAndShutterBehaviorTest {
    @Test
    void controllerPreservesLegacyInputTruthTableAndToggle() {
        CoverControllerBehavior behavior = new CoverControllerBehavior();
        SideAttachment controller = behavior.defaultAttachment();

        assertEquals(CoverControllerMode.INPUT_ON, behavior.mode(controller));
        assertTrue(behavior.controlledHostStopped(
            AttachmentSide.NORTH,
            controller,
            0
        ).orElseThrow());
        assertFalse(behavior.controlledHostStopped(
            AttachmentSide.NORTH,
            controller,
            15
        ).orElseThrow());

        controller = behavior.interact(
            AttachmentSide.NORTH,
            controller,
            AttachmentInteraction.use(8, 8, false)
        ).attachment();
        assertEquals(CoverControllerMode.INPUT_OFF, behavior.mode(controller));
        assertFalse(behavior.controlledHostStopped(
            AttachmentSide.NORTH,
            controller,
            0
        ).orElseThrow());
        assertTrue(behavior.controlledHostStopped(
            AttachmentSide.NORTH,
            controller,
            1
        ).orElseThrow());
        assertEquals(
            Map.of("mode", "input_off"),
            behavior.visualState(controller).values()
        );
    }

    @Test
    void stableSideOrderMakesLastLegacyControllerAuthoritative() {
        CoverControllerBehavior controller = new CoverControllerBehavior();
        AttachmentRegistry registry = new AttachmentRegistry();
        registry.register(controller);
        SideAttachmentSet set = new SideAttachmentSet();
        set.install(
            AttachmentSide.DOWN,
            controller.defaultAttachment(),
            registry
        );
        set.install(
            AttachmentSide.EAST,
            controller.defaultAttachment(),
            registry
        );

        assertFalse(set.resolveHostState(
            registry,
            side -> side == AttachmentSide.EAST ? 15 : 0
        ).stopped());
        assertTrue(set.resolveHostState(
            registry,
            side -> side == AttachmentSide.DOWN ? 15 : 0
        ).stopped());
    }

    @Test
    void shutterBlocksEveryOperationInNormalAndInvertedStates() {
        ShutterCoverBehavior behavior = new ShutterCoverBehavior();
        SideAttachment shutter = behavior.defaultAttachment();

        assertEquals(
            AttachmentAccessPolicy.ALLOW_ALL,
            behavior.accessPolicy(
                AttachmentSide.EAST,
                shutter,
                AttachmentHostState.RUNNING
            )
        );
        assertEquals(
            AttachmentAccessPolicy.BLOCK_ALL,
            behavior.accessPolicy(
                AttachmentSide.EAST,
                shutter,
                AttachmentHostState.STOPPED
            )
        );

        shutter = behavior.interact(
            AttachmentSide.EAST,
            shutter,
            AttachmentInteraction.use(8, 8, false)
        ).attachment();
        assertEquals(ShutterMode.INVERTED, behavior.mode(shutter));
        assertEquals(
            AttachmentAccessPolicy.BLOCK_ALL,
            behavior.accessPolicy(
                AttachmentSide.EAST,
                shutter,
                AttachmentHostState.RUNNING
            )
        );
        assertEquals(
            AttachmentAccessPolicy.ALLOW_ALL,
            behavior.accessPolicy(
                AttachmentSide.EAST,
                shutter,
                AttachmentHostState.STOPPED
            )
        );
    }

    @Test
    void malformedControllerAndShutterStateFailClosed() {
        CoverControllerBehavior controller = new CoverControllerBehavior();
        ShutterCoverBehavior shutter = new ShutterCoverBehavior();
        assertThrows(
            IllegalArgumentException.class,
            () -> controller.validate(new SideAttachment(
                CoverControllerBehavior.ID,
                AttachmentFields.empty(),
                AttachmentFields.of("mode", "invalid")
            ))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> controller.controlledHostStopped(
                AttachmentSide.UP,
                controller.defaultAttachment(),
                16
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> shutter.validate(new SideAttachment(
                ShutterCoverBehavior.ID,
                AttachmentFields.of("extra", "1"),
                AttachmentFields.of("mode", "normal")
            ))
        );
    }
}
