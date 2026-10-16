// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class RobotArmCoverBehaviorTest {
    private static final CompleteAttachmentCatalog CATALOG = CompleteAttachmentCatalog.loadDefault();

    @Test void tenLiteralRobotArmsDefaultToTargetZeroAndExport() {
        for (int meta = 12080; meta <= 12089; meta++) {
            var behavior = behavior(meta);
            var attachment = behavior.defaultAttachment();
            assertEquals("CoverRobotArm", behavior.definition().legacyClass());
            assertEquals(0, behavior.slot(attachment));
            assertTrue(behavior.outward(attachment));
            assertFalse(behavior.inverted(attachment));
            assertEquals("1", behavior.visualState(attachment).require("outward"));
            assertEquals(attachment, behavior.validate(attachment));
        }
    }

    @Test void emptyHandAndUnrelatedToolsCannotChangeDirectionOrSelectedSlot() {
        for (int meta = 12080; meta <= 12089; meta++) {
            var behavior = behavior(meta);
            var attachment = behavior.defaultAttachment();
            for (boolean sneaking : List.of(false, true)) {
                for (var interaction : List.of(
                        AttachmentInteraction.use(8, 8, sneaking),
                        AttachmentInteraction.tool(NamespacedId.parse("gt6modern:cutter"), 8, 8, sneaking))) {
                    var result = behavior.interact(AttachmentSide.EAST, attachment, interaction);
                    assertFalse(result.handled());
                    assertEquals(attachment, result.attachment());
                }
            }
        }
    }

    @Test void signedSelectionIsPreservedAtBothShortBoundaries() {
        var behavior = behavior(12080);
        for (int selection : new int[] {Short.MIN_VALUE, -144, -2, -1, 0, 1, 143, Short.MAX_VALUE}) {
            var base = behavior.defaultAttachment();
            var selected = base.withState(base.state().with("slot", Integer.toString(selection)));
            assertEquals(selection, behavior.slot(behavior.validate(selected)));
            assertEquals(selected.state(), behavior.withOutward(selected, false).state());
        }
        for (int selection : new int[] {Short.MIN_VALUE - 1, Short.MAX_VALUE + 1}) {
            var base = behavior.defaultAttachment();
            assertThrows(IllegalArgumentException.class, () -> behavior.validate(
                base.withState(base.state().with("slot", Integer.toString(selection)))));
        }
    }

    @Test void passiveDirectionPolicyIgnoresStoppedStateAndSelectedEndpoint() {
        var item = NamespacedId.parse("minecraft:diamond");
        for (int meta = 12080; meta <= 12089; meta++) {
            var behavior = behavior(meta);
            for (boolean outward : List.of(false, true)) {
                for (int selected : new int[] {-1, 0, Short.MIN_VALUE, Short.MAX_VALUE}) {
                    var base = behavior.withOutward(behavior.defaultAttachment(), outward);
                    var attachment = base.withState(base.state().with("slot", Integer.toString(selected)));
                    for (var state : List.of(AttachmentHostState.RUNNING, AttachmentHostState.STOPPED)) {
                        assertEquals(!outward, behavior.allowsItemInsert(AttachmentSide.EAST, attachment, item, state));
                        assertEquals(outward, behavior.allowsItemExtract(AttachmentSide.EAST, attachment, item, state));
                    }
                }
            }
        }
    }

    @Test void changingRobotDefaultDoesNotChangeOtherCatalogDefaults() {
        for (String id : List.of("cover_conveyor_12040", "cover_pump_12020")) {
            var behavior = new CatalogAttachmentBehavior(CATALOG.get(AttachmentId.gt6Modern(id)).orElseThrow());
            assertEquals(-1, behavior.slot(behavior.defaultAttachment()));
        }
    }

    private static CatalogAttachmentBehavior behavior(int meta) {
        return new CatalogAttachmentBehavior(CATALOG.get(
            AttachmentId.gt6Modern("cover_robot_arm_" + meta)).orElseThrow());
    }
}
