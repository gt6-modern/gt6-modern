package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class B04MassProgressCoverTest {

    @Test
    void refreshScaleEmitsCallbackPerChangedBatch() {
        AtomicInteger changes = new AtomicInteger();
        SideAttachmentComponent component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, changes::incrementAndGet);
        var behavior = (org.gt6modern.core.attachment.CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_scale_progress"));
        component.install(org.gt6modern.core.attachment.AttachmentSide.NORTH, behavior.defaultAttachment());
        changes.set(0);

        component.refreshProgressScale(0L, 100L);
        assertEquals(0, changes.get());
        String raw = component.attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow().state().require("signal");

        component.refreshProgressScale(1L, 100L);
        raw = component.attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow().state().require("signal");
        assertEquals("1", raw);
        assertEquals(1, changes.get());

        component.refreshProgressScale(50L, 100L);
        raw = component.attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow().state().require("signal");
        assertEquals("7", raw);
        assertEquals(2, changes.get());

        component.refreshProgressScale(50L, 100L);
        raw = component.attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow().state().require("signal");
        assertEquals("7", raw);
        assertEquals(2, changes.get());

        component.refreshProgressScale(100L, 100L);
        raw = component.attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow().state().require("signal");
        assertEquals("15", raw);
        assertEquals(3, changes.get());

        component.refreshProgressScale(1000L, 100L);
        raw = component.attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow().state().require("signal");
        assertEquals("15", raw);
        assertEquals(3, changes.get());
    }

    @Test
    void refreshScaleAppliesToAllInstalledSides() {
        AtomicInteger changes = new AtomicInteger();
        SideAttachmentComponent component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, changes::incrementAndGet);
        var behavior = (org.gt6modern.core.attachment.CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_scale_progress"));

        for (org.gt6modern.core.attachment.AttachmentSide side : org.gt6modern.core.attachment.AttachmentSide.values()) {
            component.install(side, behavior.defaultAttachment());
        }
        assertEquals(6, changes.get());
        changes.set(0);

        component.refreshProgressScale(50L, 100L);
        assertEquals(1, changes.get());

        for (org.gt6modern.core.attachment.AttachmentSide side : org.gt6modern.core.attachment.AttachmentSide.values()) {
            String raw = component.attachment(side).orElseThrow().state().require("signal");
            assertEquals("7", raw);
        }

        component.refreshProgressScale(50L, 100L);
        assertEquals(1, changes.get());

        for (org.gt6modern.core.attachment.AttachmentSide side : org.gt6modern.core.attachment.AttachmentSide.values()) {
            String raw = component.attachment(side).orElseThrow().state().require("signal");
            assertEquals("7", raw);
        }
    }
}
