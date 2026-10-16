// SPDX-License-Identifier: AGPL-3.0-or-later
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

    @Test void retrieverResumeAndPrivateSamplePersistWhileOnlyInversionIsSynced() {
        var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var id = AttachmentId.gt6Modern("cover_retriever_item");
        var installed = org.gt6modern.core.attachment.RetrieverCoverState.capture(
            org.gt6modern.core.attachment.RetrieverCoverState.fresh(id),
            new org.gt6modern.core.machine.filter.FilterState.ItemIdentity("minecraft:stone", "variant", java.util.Map.of()),
            "unreadable raw preserved");
        component.install(AttachmentSide.NORTH, installed);
        component.install(AttachmentSide.UP, Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
        component.refreshHostState(side -> 0);
        assertTrue(component.hostState().stopped());
        component.refreshHostState(side -> 15);
        var resumed = component.attachment(AttachmentSide.NORTH).orElseThrow();
        assertEquals(1, org.gt6modern.core.attachment.RetrieverCoverState.pending(resumed));
        component.refreshHostState(side -> 0);
        assertEquals(1, org.gt6modern.core.attachment.RetrieverCoverState.pending(component.attachment(AttachmentSide.NORTH).orElseThrow()));
        var restored = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        restored.loadPersistent(component.savePersistent());
        assertEquals(component.attachment(AttachmentSide.NORTH), restored.attachment(AttachmentSide.NORTH));
        var visuals = SideAttachmentNbtCodec.readVisual(component.createVisualUpdateTag());
        assertEquals(java.util.Map.of("inverted", "0"), visuals.attachments().get(AttachmentSide.NORTH).fields().values());
        assertFalse(component.createVisualUpdateTag().toString().contains("unreadable raw"));
    }

    @Test void malformedRetrieverVisualIsRejectedBeforeEitherClientHalfChanges() {
        var server = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var id = AttachmentId.gt6Modern("cover_retriever_item");
        server.install(AttachmentSide.NORTH, org.gt6modern.core.attachment.RetrieverCoverState.fresh(id));
        var client = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        assertTrue(client.applyVisualUpdateTag(server.createVisualUpdateTag()));
        var before = client.receivedVisuals();
        CompoundTag invalid = server.createVisualUpdateTag();
        invalid.putLong("source_revision", before.sourceRevision() + 1);
        invalid.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0)
            .getCompound("visual").putString("sample_raw", "private");
        assertThrows(IllegalArgumentException.class, () -> client.applyVisualUpdateTag(invalid));
        assertEquals(before, client.receivedVisuals());
    }

    @Test void retrieverRawPacketRejectsUnknownShapesBeforeDecodeAndAllowsExplicitEmptyRemoval() {
        var server = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var client = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var id = AttachmentId.gt6Modern("cover_retriever_item");
        server.install(AttachmentSide.NORTH, org.gt6modern.core.attachment.RetrieverCoverState.fresh(id));
        CompoundTag original = server.createVisualUpdateTag(); client.applyVisualUpdateTag(original);
        java.util.List<java.util.function.Consumer<CompoundTag>> corruptions = java.util.List.of(
            tag -> tag.putString("sample_raw", "private root field"),
            tag -> tag.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).putString("sample_raw", "private entry field"),
            tag -> tag.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).put("configuration", new CompoundTag()),
            tag -> { var sides = new net.minecraft.nbt.ListTag(); sides.add(net.minecraft.nbt.StringTag.valueOf("wrong element")); tag.put("sides", sides); },
            tag -> tag.put("sides", new CompoundTag()),
            tag -> tag.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).putInt("id", 1031),
            tag -> tag.getCompound("host_state").putString("unknown", "not ignored")
        );
        for (var corrupt : corruptions) {
            CompoundTag incoming = original.copy(); incoming.putLong("source_revision", 50); corrupt.accept(incoming);
            var before = client.receivedVisuals(); var host = client.visibleHostState(true);
            assertThrows(IllegalArgumentException.class, () -> client.applyVisualUpdateTag(incoming));
            assertEquals(before, client.receivedVisuals()); assertEquals(host, client.visibleHostState(true));
        }
        server.remove(AttachmentSide.NORTH);
        assertTrue(client.applyVisualUpdateTag(server.createVisualUpdateTag()));
        assertTrue(client.receivedVisuals().attachments().isEmpty());
        server.install(AttachmentSide.NORTH, org.gt6modern.core.attachment.RetrieverCoverState.fresh(id));
        assertTrue(client.applyVisualUpdateTag(server.createVisualUpdateTag()));
        var current = client.receivedVisuals();
        assertFalse(client.applyVisualUpdateTag(original)); assertEquals(current, client.receivedVisuals());
    }

    @Test
    void pumpPipeNormalizationIsExactPersistentAndIdempotent() {
        var changes = new AtomicInteger();
        var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, changes::incrementAndGet);
        for (int meta : new int[] {12020, 12021, 12022, 12023, 12024, 12025, 12026, 12027, 12028, 12029}) {
            var id = AttachmentId.parse("gt6modern:cover_pump_" + meta);
            var behavior = (org.gt6modern.core.attachment.CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(id);
            component.install(AttachmentSide.NORTH, behavior.defaultAttachment());
            int before = changes.get();
            component.normalizePumpPipe();
            assertEquals(before + 1, changes.get());
            assertFalse(behavior.outward(component.attachment(AttachmentSide.NORTH).orElseThrow()));
            component.normalizePumpPipe();
            assertEquals(before + 1, changes.get());
            assertTrue(component.configurePump(AttachmentSide.NORTH, true));
            assertEquals(before + 1, changes.get());
            assertTrue(component.configurePump(AttachmentSide.NORTH, false));
            assertTrue(behavior.outward(component.attachment(AttachmentSide.NORTH).orElseThrow()));
            var restored = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            restored.loadPersistent(component.savePersistent());
            assertTrue(behavior.outward(restored.attachment(AttachmentSide.NORTH).orElseThrow()));
            component.remove(AttachmentSide.NORTH);
        }
    }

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

    @Test void craftingEveryOldModeAndNumericSpellingRoundTripsWithoutNormalization() {
        for (int mode = 0; mode <= 15; mode++) for (String text : new String[]{Integer.toString(mode), "+00" + mode}) {
            var value = new SideAttachment(org.gt6modern.core.attachment.CraftingCoverState.ID,
                new AttachmentFields(java.util.Map.of("inverted", "1", "outward", "0")),
                new AttachmentFields(java.util.Map.of("signal", "+0013", "mode", text, "slot", "-032768")));
            var source = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            source.install(AttachmentSide.NORTH, value);
            source.install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
            var saved = source.savePersistent();
            for (int generation = 0; generation < 2; generation++) {
                var fresh = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
                fresh.loadPersistent(saved);
                assertEquals(value, fresh.attachment(AttachmentSide.NORTH).orElseThrow());
                assertEquals(source.attachment(AttachmentSide.UP), fresh.attachment(AttachmentSide.UP));
                assertEquals(saved, fresh.savePersistent()); saved = fresh.savePersistent();
                var client = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
                assertTrue(client.applyVisualUpdateTag(fresh.createVisualUpdateTag()));
                assertEquals(text, client.receivedVisuals().attachments().get(AttachmentSide.NORTH).fields().require("mode"));
            }
        }
    }

}
