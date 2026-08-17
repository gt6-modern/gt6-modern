// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.nbt.CompoundTag;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentInteractionAction;
import org.gt6modern.core.attachment.AttachmentInteractionResult;
import org.gt6modern.core.attachment.AttachmentAccessPolicy;
import org.gt6modern.core.attachment.AttachmentRegistry;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.covers.CoverControllerBehavior;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;
import org.junit.jupiter.api.Test;

class SideAttachmentComponentTest {
    private static final AttachmentId ID = AttachmentId.gt6Modern("component_test");

    @Test
    void completeStateRoundTripsButVisualTagContainsOnlyProjection() {
        AttachmentRegistry registry = registry();
        AtomicInteger changes = new AtomicInteger();
        SideAttachmentComponent original = new SideAttachmentComponent(
            registry,
            changes::incrementAndGet
        );
        original.install(AttachmentSide.NORTH, registry.require(ID).defaultAttachment());
        original.interact(AttachmentSide.NORTH, AttachmentInteraction.use(1, 1, false));

        CompoundTag persistent = original.savePersistent();
        CompoundTag visual = original.createVisualUpdateTag();
        assertTrue(persistent.toString().contains("private_token"));
        assertTrue(persistent.toString().contains("server_secret"));
        assertTrue(visual.toString().contains("display_level"));
        assertFalse(visual.toString().contains("private_token"));
        assertFalse(visual.toString().contains("server_secret"));
        assertFalse(visual.toString().contains("configuration"));

        SideAttachmentComponent restored = new SideAttachmentComponent(registry, () -> {});
        restored.loadPersistent(persistent);
        SideAttachment attachment = restored.attachment(AttachmentSide.NORTH).orElseThrow();
        assertEquals("1", attachment.state().require("display_level"));
        assertEquals("server_secret", attachment.state().require("private_token"));
        assertEquals("locked", attachment.configuration().require("mode"));
        assertEquals(2, changes.get());
    }

    @Test
    void clientRejectsConflictingOrOldVisualRevisions() {
        AttachmentRegistry registry = registry();
        SideAttachmentComponent server = new SideAttachmentComponent(registry, () -> {});
        server.install(AttachmentSide.UP, registry.require(ID).defaultAttachment());
        CompoundTag first = server.createVisualUpdateTag();
        server.interact(AttachmentSide.UP, AttachmentInteraction.use(0, 0, false));
        CompoundTag second = server.createVisualUpdateTag();

        SideAttachmentComponent client = new SideAttachmentComponent(registry, () -> {});
        assertTrue(client.applyVisualUpdateTag(first));
        assertTrue(client.applyVisualUpdateTag(second));
        assertFalse(client.applyVisualUpdateTag(first));
        assertEquals(
            "1",
            client.receivedVisuals().attachments().get(AttachmentSide.UP)
                .fields().require("display_level")
        );

        CompoundTag conflicting = second.copy();
        conflicting.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND)
            .getCompound(0)
            .getCompound("visual")
            .putString("display_level", "9");
        assertThrows(
            IllegalArgumentException.class,
            () -> client.applyVisualUpdateTag(conflicting)
        );
    }

    @Test
    void malformedFutureDuplicateAndUnknownStateFailClosed() {
        AttachmentRegistry registry = registry();
        SideAttachmentComponent component = new SideAttachmentComponent(registry, () -> {});
        CompoundTag future = new CompoundTag();
        future.putInt("schema_version", 2);
        future.put("sides", new net.minecraft.nbt.ListTag());
        assertThrows(IllegalArgumentException.class, () -> component.loadPersistent(future));

        CompoundTag duplicate = SideAttachmentNbtCodec.writePersistent(
            new org.gt6modern.core.attachment.SideAttachmentSetSnapshot(
                1,
                java.util.Map.of(
                    AttachmentSide.DOWN,
                    registry.require(ID).defaultAttachment()
                )
            )
        );
        duplicate.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND)
            .add(duplicate.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND)
                .getCompound(0).copy());
        assertThrows(IllegalArgumentException.class, () -> component.loadPersistent(duplicate));

        CompoundTag unknown = SideAttachmentNbtCodec.writePersistent(
            new org.gt6modern.core.attachment.SideAttachmentSetSnapshot(
                1,
                java.util.Map.of(
                    AttachmentSide.EAST,
                    SideAttachment.emptyState(AttachmentId.gt6Modern("unknown"))
                )
            )
        );
        assertThrows(IllegalArgumentException.class, () -> component.loadPersistent(unknown));
    }

    @Test
    void hostStoppedStatePersistsAndSynchronizesIndependentlyFromCoverRevision() {
        AttachmentRegistry registry = new AttachmentRegistry();
        CoverControllerBehavior controller = new CoverControllerBehavior();
        ShutterCoverBehavior shutter = new ShutterCoverBehavior();
        registry.register(controller);
        registry.register(shutter);
        SideAttachmentComponent server = new SideAttachmentComponent(registry, () -> {});
        server.install(AttachmentSide.NORTH, controller.defaultAttachment());
        server.install(AttachmentSide.EAST, shutter.defaultAttachment());

        assertTrue(server.refreshHostState(side -> 0));
        assertTrue(server.hostState().stopped());
        assertEquals(AttachmentAccessPolicy.BLOCK_ALL, server.accessPolicy(AttachmentSide.EAST));
        CompoundTag stoppedVisual = server.createVisualUpdateTag();
        assertTrue(stoppedVisual.toString().contains("host_state"));
        assertTrue(stoppedVisual.getCompound("host_state").getBoolean("stopped"));

        SideAttachmentComponent restored = new SideAttachmentComponent(registry, () -> {});
        restored.loadPersistent(server.savePersistent());
        assertTrue(restored.hostState().stopped());
        assertEquals(AttachmentAccessPolicy.BLOCK_ALL, restored.accessPolicy(AttachmentSide.EAST));

        SideAttachmentComponent client = new SideAttachmentComponent(registry, () -> {});
        assertTrue(client.applyVisualUpdateTag(stoppedVisual));
        assertTrue(client.visibleHostState(true).stopped());

        server.interact(AttachmentSide.EAST, AttachmentInteraction.use(0, 0, false));
        CompoundTag newVisualOldHost = server.createVisualUpdateTag();
        assertTrue(server.refreshHostState(side -> 15));
        CompoundTag runningVisual = server.createVisualUpdateTag();
        CompoundTag staleVisualNewHost = stoppedVisual.copy();
        staleVisualNewHost.put(
            "host_state",
            runningVisual.getCompound("host_state").copy()
        );
        assertTrue(client.applyVisualUpdateTag(staleVisualNewHost));
        assertFalse(client.visibleHostState(true).stopped());
        assertTrue(client.applyVisualUpdateTag(newVisualOldHost));
        assertEquals(
            "inverted",
            client.receivedVisuals().attachments().get(AttachmentSide.EAST)
                .fields().require("mode")
        );
        assertFalse(client.applyVisualUpdateTag(stoppedVisual));
        assertFalse(client.visibleHostState(true).stopped());
    }

    @Test
    void malformedHostStateEnvelopeFailsClosed() {
        AttachmentRegistry registry = registry();
        SideAttachmentComponent component = new SideAttachmentComponent(registry, () -> {});
        component.install(AttachmentSide.UP, registry.require(ID).defaultAttachment());
        CompoundTag malformed = component.savePersistent();
        malformed.getCompound("host_state").remove("stopped");
        assertThrows(IllegalArgumentException.class, () -> component.loadPersistent(malformed));
    }

    private static AttachmentRegistry registry() {
        AttachmentRegistry registry = new AttachmentRegistry();
        registry.register(new TestBehavior());
        return registry;
    }

    private static final class TestBehavior implements AttachmentBehavior {
        @Override
        public AttachmentId id() {
            return ID;
        }

        @Override
        public SideAttachment defaultAttachment() {
            return new SideAttachment(
                ID,
                AttachmentFields.of("mode", "locked"),
                new AttachmentFields(java.util.Map.of(
                    "display_level", "0",
                    "private_token", "server_secret"
                ))
            );
        }

        @Override
        public SideAttachment validate(SideAttachment attachment) {
            if (!ID.equals(attachment.id())) {
                throw new IllegalArgumentException("Wrong component test identity");
            }
            int level = Integer.parseInt(attachment.state().require("display_level"));
            if (level < 0 || level > 15) {
                throw new IllegalArgumentException("Invalid display level");
            }
            attachment.state().require("private_token");
            attachment.configuration().require("mode");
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
            int current = Integer.parseInt(attachment.state().require("display_level"));
            return AttachmentInteractionResult.handled(attachment.withState(
                attachment.state().with("display_level", Integer.toString((current + 1) % 16))
            ));
        }

        @Override
        public AttachmentFields visualState(SideAttachment attachment) {
            return AttachmentFields.of(
                "display_level",
                attachment.state().require("display_level")
            );
        }
    }
}
