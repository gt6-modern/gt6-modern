// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.gt6modern.core.attachment.covers.CoverControllerBehavior;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class B04MachineSwitchBehaviorTest {
    private static final String SWITCH_CLASS = "CoverControllerRedstone";

    /** Independent hardcoded expected insertion order, deliberately not attachment stable order. */
    private static final AttachmentSide[] INDEPENDENT_ORDER = {
        AttachmentSide.DOWN,
        AttachmentSide.UP,
        AttachmentSide.NORTH,
        AttachmentSide.SOUTH,
        AttachmentSide.WEST,
        AttachmentSide.EAST,
    };

    private static AttachmentCatalogEntry switchEntry() {
        return CompleteAttachmentCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.legacyClass().equals(SWITCH_CLASS))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing 1005 catalog entry"));
    }

    private static AttachmentRegistry registry(
        CatalogAttachmentBehavior machineSwitch,
        CoverControllerBehavior coverController
    ) {
        AttachmentRegistry registry = new AttachmentRegistry();
        if (machineSwitch != null) {
            registry.register(machineSwitch);
        }
        if (coverController != null) {
            registry.register(coverController);
        }
        return registry;
    }

    /** Toggle with the genuine screwdriver, but only when the current flag differs. */
    private static SideAttachment setInverted(
        CatalogAttachmentBehavior behavior,
        SideAttachment attachment,
        boolean desired
    ) {
        if (behavior.inverted(attachment) == desired) {
            return attachment;
        }
        AttachmentInteractionResult result = behavior.interact(
            AttachmentSide.NORTH,
            attachment,
            AttachmentInteraction.tool(
                CatalogAttachmentBehavior.SCREWDRIVER_TOOL,
                8,
                8,
                false
            )
        );
        assertTrue(result.handled());
        return result.attachment();
    }

    @Test
    void actualCatalogSwitchProducesMachinePredicatesAndNoStoppedEffect() {
        AttachmentCatalogEntry entry = switchEntry();
        CatalogAttachmentBehavior behavior = new CatalogAttachmentBehavior(entry);
        SideAttachment machineSwitch = behavior.defaultAttachment();

        assertFalse(behavior.inverted(machineSwitch));
        assertEquals(
            Optional.of(false),
            behavior.controlledMachineOn(AttachmentSide.NORTH, machineSwitch, 0)
        );
        assertEquals(
            Optional.of(true),
            behavior.controlledMachineOn(AttachmentSide.NORTH, machineSwitch, 15)
        );
        assertEquals(
            Optional.empty(),
            behavior.controlledHostStopped(AttachmentSide.NORTH, machineSwitch, 0)
        );
        assertEquals(
            Optional.empty(),
            behavior.controlledHostStopped(AttachmentSide.NORTH, machineSwitch, 15)
        );
    }

    @Test
    void screwdriverFlipsInvertedOnlyAndWrongToolsOrUseAreIgnored() {
        AttachmentCatalogEntry entry = switchEntry();
        CatalogAttachmentBehavior behavior = new CatalogAttachmentBehavior(entry);
        SideAttachment machineSwitch = behavior.defaultAttachment();
        AttachmentFields originalState = machineSwitch.state();
        boolean originalOutward = behavior.outward(machineSwitch);

        AttachmentInteractionResult wrongTool = behavior.interact(
            AttachmentSide.NORTH,
            machineSwitch,
            AttachmentInteraction.tool(new NamespacedId("gt6modern", "wrench"), 8, 8, false)
        );
        assertFalse(wrongTool.handled());
        assertEquals(machineSwitch, wrongTool.attachment());

        AttachmentInteractionResult use = behavior.interact(
            AttachmentSide.NORTH,
            machineSwitch,
            AttachmentInteraction.use(8, 8, false)
        );
        assertFalse(use.handled());
        assertEquals(machineSwitch, use.attachment());
        assertEquals(originalOutward, behavior.outward(use.attachment()));

        AttachmentInteractionResult sneakingUse = behavior.interact(
            AttachmentSide.NORTH,
            machineSwitch,
            AttachmentInteraction.use(8, 8, true)
        );
        assertFalse(sneakingUse.handled());
        assertEquals(machineSwitch, sneakingUse.attachment());

        AttachmentInteractionResult result = behavior.interact(
            AttachmentSide.NORTH,
            machineSwitch,
            AttachmentInteraction.tool(
                CatalogAttachmentBehavior.SCREWDRIVER_TOOL,
                8,
                8,
                false
            )
        );
        assertTrue(result.handled());
        SideAttachment flipped = result.attachment();
        assertTrue(behavior.inverted(flipped));
        assertEquals(originalOutward, behavior.outward(flipped));
        assertEquals(originalState, flipped.state());
        assertEquals(
            Optional.of(true),
            behavior.controlledMachineOn(AttachmentSide.NORTH, flipped, 0)
        );
        assertEquals(
            Optional.of(false),
            behavior.controlledMachineOn(AttachmentSide.NORTH, flipped, 15)
        );
    }

    @Test
    void specializedCoverControllerProducesNoMachineCommand() {
        CoverControllerBehavior coverController = new CoverControllerBehavior();
        SideAttachment controller = coverController.defaultAttachment();

        assertEquals(
            Optional.empty(),
            coverController.controlledMachineOn(AttachmentSide.NORTH, controller, 0)
        );
        assertEquals(
            Optional.empty(),
            coverController.controlledMachineOn(AttachmentSide.NORTH, controller, 15)
        );
    }

    @Test
    void machineAndCoverCommandsAreIndependentWhenInstalledTogether() {
        CatalogAttachmentBehavior machineBehavior = new CatalogAttachmentBehavior(switchEntry());
        CoverControllerBehavior coverController = new CoverControllerBehavior();
        AttachmentRegistry registry = registry(machineBehavior, coverController);
        SideAttachmentSet set = new SideAttachmentSet();
        SideAttachment machineSwitch = setInverted(
            machineBehavior, machineBehavior.defaultAttachment(), true
        );
        assertTrue(machineBehavior.inverted(machineSwitch));
        AttachmentFields machineState = machineSwitch.state();
        set.install(AttachmentSide.DOWN, machineSwitch, registry);
        set.install(AttachmentSide.UP, coverController.defaultAttachment(), registry);

        assertEquals(
            Optional.of(true),
            set.resolveMachineOn(registry, side -> side == AttachmentSide.DOWN ? 0 : 15)
        );
        assertEquals(
            Optional.of(false),
            set.resolveMachineOn(registry, side -> side == AttachmentSide.DOWN ? 15 : 0)
        );

        assertTrue(set.resolveHostState(
            registry,
            side -> side == AttachmentSide.UP ? 0 : 15
        ).stopped());
        assertFalse(set.resolveHostState(
            registry,
            side -> side == AttachmentSide.UP ? 15 : 0
        ).stopped());

        assertEquals(
            machineState,
            set.attachment(AttachmentSide.DOWN).orElseThrow().state()
        );
    }

    @Test
    void noSwitchProducesEmptyEvenWithCoverControllerInstalled() {
        CoverControllerBehavior coverController = new CoverControllerBehavior();
        AttachmentRegistry registry = registry(null, coverController);
        SideAttachmentSet set = new SideAttachmentSet();
        set.install(AttachmentSide.NORTH, coverController.defaultAttachment(), registry);

        assertEquals(Optional.empty(), set.resolveMachineOn(registry, side -> 0));
        assertEquals(Optional.empty(), set.resolveMachineOn(registry, side -> 15));
    }

    @Test
    void emptySetProducesEmptyMachineRequest() {
        AttachmentRegistry registry = new AttachmentRegistry();
        SideAttachmentSet set = new SideAttachmentSet();

        assertEquals(Optional.empty(), set.resolveMachineOn(registry, side -> 0));
        assertEquals(Optional.empty(), set.resolveMachineOn(registry, side -> 15));
    }

    @Test
    void eachAppendedSwitchIsAuthoritativeAcrossIndependentSixSideOrder() {
        CatalogAttachmentBehavior behavior = new CatalogAttachmentBehavior(switchEntry());
        AttachmentRegistry registry = registry(behavior, null);
        SideAttachmentSet set = new SideAttachmentSet();

        SideAttachment normalSwitch = setInverted(
            behavior, behavior.defaultAttachment(), false
        );
        assertFalse(behavior.inverted(normalSwitch));

        for (AttachmentSide current : INDEPENDENT_ORDER) {
            set.install(current, normalSwitch, registry);

            // Current face signal 15, all others 0 -> current requests true.
            assertEquals(
                Optional.of(true),
                set.resolveMachineOn(registry, side -> side == current ? 15 : 0),
                "current face 15 with others 0 must be authoritative; side=" + current
            );
            // Current face signal 0, all others 15 -> current requests false.
            assertEquals(
                Optional.of(false),
                set.resolveMachineOn(registry, side -> side == current ? 0 : 15),
                "current face 0 with others 15 must be authoritative; side=" + current
            );
        }
    }

    @Test
    void incomingSignalsOutsideRangeAreRejected() {
        CatalogAttachmentBehavior behavior = new CatalogAttachmentBehavior(switchEntry());
        SideAttachment machineSwitch = behavior.defaultAttachment();

        assertThrows(
            IllegalArgumentException.class,
            () -> behavior.controlledMachineOn(AttachmentSide.NORTH, machineSwitch, -1)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> behavior.controlledMachineOn(AttachmentSide.NORTH, machineSwitch, 16)
        );
    }
}
