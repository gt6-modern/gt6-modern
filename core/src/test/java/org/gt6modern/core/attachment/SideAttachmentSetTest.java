// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class SideAttachmentSetTest {
    private static final AttachmentId TEST_ID = AttachmentId.gt6Modern("test_attachment");

    @Test
    void sixSidesHaveStableNamesAndExplicitOpposites() {
        assertEquals(
            java.util.List.of("down", "up", "north", "south", "west", "east"),
            AttachmentSide.stableOrder().stream()
                .map(AttachmentSide::serializedName)
                .toList()
        );
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            assertEquals(side, side.opposite().opposite());
            assertEquals(side, AttachmentSide.parse(side.serializedName()));
        }
        assertThrows(IllegalArgumentException.class, () -> AttachmentSide.parse("front"));
    }

    @Test
    void identityConfigurationAndStateAreImmutableAndCanonical() {
        AttachmentFields fields = new AttachmentFields(Map.of("z_mode", "2", "a_mode", "1"));
        assertEquals(java.util.List.of("a_mode", "z_mode"), fields.values().keySet().stream().toList());
        assertThrows(UnsupportedOperationException.class, () -> fields.values().put("x", "1"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new AttachmentFields(Map.of("Bad Key", "1"))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new AttachmentFields(Map.of("mode", ""))
        );
        assertEquals(TEST_ID, AttachmentId.parse("gt6modern:test_attachment"));
    }

    @Test
    void oneAttachmentPerSideDispatchesOnlyItsValidatedBehavior() {
        AttachmentRegistry registry = registry(new ToggleBehavior());
        SideAttachmentSet set = new SideAttachmentSet();
        set.install(
            AttachmentSide.NORTH,
            registry.require(TEST_ID).defaultAttachment(),
            registry
        );

        assertEquals(1, set.revision());
        assertTrue(set.attachment(AttachmentSide.NORTH).isPresent());
        assertTrue(set.attachment(AttachmentSide.SOUTH).isEmpty());
        assertThrows(
            IllegalStateException.class,
            () -> set.install(
                AttachmentSide.NORTH,
                registry.require(TEST_ID).defaultAttachment(),
                registry
            )
        );

        AttachmentInteractionResult result = set.interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.use(3, 4, false),
            registry
        );
        assertTrue(result.handled());
        assertEquals("1", result.attachment().state().require("enabled"));
        assertEquals(2, set.revision());
        assertEquals(
            AttachmentAccessPolicy.BLOCK_ALL,
            set.accessPolicy(AttachmentSide.NORTH, registry)
        );
        assertEquals(
            AttachmentAccessPolicy.ALLOW_ALL,
            set.accessPolicy(AttachmentSide.SOUTH, registry)
        );
    }

    @Test
    void ignoredInteractionsAndAbsentRemovalDoNotAdvanceRevision() {
        AttachmentRegistry registry = registry(new ToggleBehavior());
        SideAttachmentSet set = new SideAttachmentSet();
        set.install(AttachmentSide.UP, registry.require(TEST_ID).defaultAttachment(), registry);
        long installedRevision = set.revision();

        AttachmentInteractionResult result = set.interact(
            AttachmentSide.UP,
            AttachmentInteraction.tool(
                new NamespacedId("gt6modern", "unrelated_tool"),
                0,
                0,
                false
            ),
            registry
        );
        assertFalse(result.handled());
        assertEquals(installedRevision, set.revision());
        assertTrue(set.remove(AttachmentSide.DOWN).isEmpty());
        assertEquals(installedRevision, set.revision());
        assertTrue(set.remove(AttachmentSide.UP).isPresent());
        assertEquals(installedRevision + 1, set.revision());
    }

    @Test
    void registryAndBehaviorResultsFailClosed() {
        AttachmentRegistry registry = registry(new ToggleBehavior());
        assertThrows(IllegalArgumentException.class, () -> registry.register(new ToggleBehavior()));
        assertThrows(
            IllegalArgumentException.class,
            () -> new SideAttachmentSet().install(
                AttachmentSide.EAST,
                SideAttachment.emptyState(AttachmentId.gt6Modern("missing")),
                registry
            )
        );
        assertThrows(NullPointerException.class, () -> AttachmentInteraction.tool(
            null,
            0,
            0,
            false
        ));
        assertThrows(
            IllegalArgumentException.class,
            () -> AttachmentInteraction.use(16, 0, false)
        );
    }

    @Test
    void completeSnapshotAndMinimalVisualProjectionStaySeparate() {
        AttachmentRegistry registry = registry(new ToggleBehavior());
        SideAttachmentSet original = new SideAttachmentSet();
        original.install(
            AttachmentSide.WEST,
            registry.require(TEST_ID).defaultAttachment(),
            registry
        );
        SideAttachmentSetSnapshot persisted = original.snapshot();
        SideAttachmentVisualSnapshot visual = original.visualSnapshot(registry);

        assertEquals("strict", persisted.attachments().get(AttachmentSide.WEST)
            .configuration().require("mode"));
        assertEquals(
            Map.of("enabled", "0"),
            visual.attachments().get(AttachmentSide.WEST).fields().values()
        );
        assertFalse(visual.attachments().get(AttachmentSide.WEST).fields().values()
            .containsKey("mode"));

        SideAttachmentSet restored = new SideAttachmentSet();
        assertTrue(restored.restore(persisted, registry));
        assertEquals(original.attachments(), restored.attachments());
        long revision = restored.revision();
        assertFalse(restored.restore(persisted, registry));
        assertEquals(revision, restored.revision());
        assertThrows(
            IllegalArgumentException.class,
            () -> restored.restore(
                new SideAttachmentSetSnapshot(2, persisted.attachments()),
                registry
            )
        );
    }

    private static AttachmentRegistry registry(AttachmentBehavior behavior) {
        AttachmentRegistry registry = new AttachmentRegistry();
        registry.register(behavior);
        return registry;
    }

    private static final class ToggleBehavior implements AttachmentBehavior {
        @Override
        public AttachmentId id() {
            return TEST_ID;
        }

        @Override
        public SideAttachment defaultAttachment() {
            return new SideAttachment(
                TEST_ID,
                AttachmentFields.of("mode", "strict"),
                AttachmentFields.of("enabled", "0")
            );
        }

        @Override
        public SideAttachment validate(SideAttachment attachment) {
            if (!TEST_ID.equals(attachment.id())) {
                throw new IllegalArgumentException("Wrong test attachment ID");
            }
            if (!"strict".equals(attachment.configuration().require("mode"))) {
                throw new IllegalArgumentException("Wrong test configuration");
            }
            String enabled = attachment.state().require("enabled");
            if (!enabled.equals("0") && !enabled.equals("1")) {
                throw new IllegalArgumentException("Wrong test state");
            }
            return attachment;
        }

        @Override
        public AttachmentInteractionResult interact(
            AttachmentSide side,
            SideAttachment attachment,
            AttachmentInteraction interaction
        ) {
            if (interaction.action() != AttachmentInteractionAction.USE) {
                return AttachmentInteractionResult.ignored(attachment);
            }
            String next = attachment.state().require("enabled").equals("0") ? "1" : "0";
            return AttachmentInteractionResult.handled(
                attachment.withState(attachment.state().with("enabled", next))
            );
        }

        @Override
        public AttachmentAccessPolicy accessPolicy(
            AttachmentSide side,
            SideAttachment attachment
        ) {
            return attachment.state().require("enabled").equals("1")
                ? AttachmentAccessPolicy.BLOCK_ALL
                : AttachmentAccessPolicy.ALLOW_ALL;
        }

        @Override
        public AttachmentFields visualState(SideAttachment attachment) {
            return AttachmentFields.of("enabled", attachment.state().require("enabled"));
        }
    }
}
