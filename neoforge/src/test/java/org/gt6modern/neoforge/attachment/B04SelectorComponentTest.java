// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentCatalogEntry;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentRegistry;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.CompleteAttachmentCatalog;
import org.gt6modern.core.attachment.SelectorAttachmentLogic;
import org.junit.jupiter.api.Test;

class B04SelectorComponentTest {

    private static final class RecordingHost implements SideAttachmentHost {
        private final SideAttachmentComponent attachments;
        private final int[] mode;
        private int setCount;
        private int getCount;

        RecordingHost(AttachmentRegistry registry) {
            this.attachments = new SideAttachmentComponent(registry, () -> {});
            this.mode = new int[] {0};
        }

        @Override
        public SideAttachmentComponent attachments() {
            return attachments;
        }

        @Override
        public boolean supportsMachineControl() {
            return true;
        }

        @Override
        public boolean supportsAttachment(AttachmentHostRequirement requirement) {
            return requirement == AttachmentHostRequirement.ANY_TICKING
                || requirement == AttachmentHostRequirement.RUNNING_STATE
                || requirement == AttachmentHostRequirement.SWITCHABLE_MODE;
        }

        @Override
        public int attachmentMode() {
            getCount++;
            return mode[0];
        }

        @Override
        public void setAttachmentMode(int value) {
            setCount++;
            mode[0] = value;
        }

        int setCount() {
            return setCount;
        }

        int getCount() {
            return getCount;
        }
    }

    private static AttachmentRegistry registry() {
        AttachmentRegistry registry = new AttachmentRegistry();
        List<AttachmentCatalogEntry> entries = CompleteAttachmentCatalog.loadDefault().entries();
        for (AttachmentCatalogEntry entry : entries) {
            CatalogAttachmentBehavior behavior = new CatalogAttachmentBehavior(entry);
            String legacy = behavior.definition().legacyClass();
            if (legacy.equals("CoverSelectorManual")) {
                registry.register(behavior);
            } else if (legacy.equals("CoverSelectorTag")) {
                registry.register(behavior);
            }
        }
        return registry;
    }

    private static AttachmentBehavior manual(AttachmentRegistry registry) {
        for (AttachmentBehavior registered : registry.behaviors().values()) {
            CatalogAttachmentBehavior behavior = (CatalogAttachmentBehavior) registered;
            if (behavior.definition().legacyClass().equals("CoverSelectorManual")) {
                return behavior;
            }
        }
        throw new IllegalStateException("ManualAttachment behavior missing");
    }

    private static AttachmentBehavior tag9(AttachmentRegistry registry) {
        for (AttachmentBehavior registered : registry.behaviors().values()) {
            CatalogAttachmentBehavior behavior = (CatalogAttachmentBehavior) registered;
            if (behavior.definition().legacyClass().equals("CoverSelectorTag")) {
                return behavior;
            }
        }
        throw new IllegalStateException("TagAttachment#9 behavior missing");
    }


    @Test
    void noCoverOrdinaryEventsPreserveExplicitMode() {
        AttachmentRegistry registry = registry();
        RecordingHost host = new RecordingHost(registry);
        host.mode[0] = 7;
        int getBefore = host.getCount();
        int setBefore = host.setCount();

        for (int i = 0; i < 3; i++) {
            host.attachments().selectorEvent(SelectorAttachmentLogic.Event.PRE_TICK, host, s -> 0);
            host.attachments().selectorEvent(SelectorAttachmentLogic.Event.POST_TICK, host, s -> 0);
            host.attachments().selectorEvent(SelectorAttachmentLogic.Event.BLOCK_UPDATE, host, s -> 0);
        }

        assertEquals(7, host.attachmentMode());
        assertEquals(getBefore + 1, host.getCount());
        assertEquals(setBefore, host.setCount());
        assertFalse(host.attachments().consumeSelectorRemoval(host));
    }

    @Test
    void actualRemovalResetsOnlyOnce() {
        AttachmentRegistry registry = registry();
        RecordingHost host = new RecordingHost(registry);
        host.mode[0] = 7;
        AttachmentBehavior manual = manual(registry);
        host.attachments().install(AttachmentSide.DOWN, manual.defaultAttachment());

        int setBeforePlaced = host.setCount();
        host.attachments().selectorPlaced(AttachmentSide.DOWN, host, s -> 0);
        assertEquals(7, host.attachmentMode());
        assertEquals(setBeforePlaced, host.setCount());

        assertTrue(host.attachments().remove(AttachmentSide.DOWN).isPresent());
        assertTrue(host.attachments().consumeSelectorRemoval(host));
        assertEquals(0, host.attachmentMode());
        assertEquals(setBeforePlaced + 1, host.setCount());

        assertFalse(host.attachments().consumeSelectorRemoval(host));
        assertFalse(host.attachments().remove(AttachmentSide.DOWN).isPresent());
        for (int i = 0; i < 3; i++) {
            host.attachments().selectorEvent(SelectorAttachmentLogic.Event.PRE_TICK, host, s -> 0);
            host.attachments().selectorEvent(SelectorAttachmentLogic.Event.POST_TICK, host, s -> 0);
            host.attachments().selectorEvent(SelectorAttachmentLogic.Event.BLOCK_UPDATE, host, s -> 0);
        }
        assertEquals(setBeforePlaced + 1, host.setCount());
    }

    @Test
    void successfulLoadClearsPendingResetAndRestoresManualOnExplicitLoadedEvent() {
        AttachmentRegistry registry = registry();
        RecordingHost host = new RecordingHost(registry);
        host.mode[0] = 7;
        AttachmentBehavior manual = manual(registry);
        host.attachments().install(AttachmentSide.DOWN, manual.defaultAttachment());
        host.attachments().selectorPlaced(AttachmentSide.DOWN, host, s -> 0);
        CompoundTag saved = host.attachments().savePersistent();

        int setAfterPlaced = host.setCount();
        host.attachments().remove(AttachmentSide.DOWN);
        host.attachments().loadPersistent(saved);

        assertFalse(host.attachments().consumeSelectorRemoval(host));
        assertEquals(7, host.attachmentMode());
        assertEquals(setAfterPlaced, host.setCount());

        host.attachments().selectorEvent(SelectorAttachmentLogic.Event.LOADED, host, s -> 0);
        assertEquals(7, host.attachmentMode());
        assertEquals(setAfterPlaced + 1, host.setCount());
    }

    @Test
    void removalWhileOtherTagSurvives() {
        AttachmentRegistry registry = registry();
        RecordingHost host = new RecordingHost(registry);
        host.mode[0] = 7;
        AttachmentBehavior manual = manual(registry);
        AttachmentBehavior tag = tag9(registry);
        host.attachments().install(AttachmentSide.DOWN, manual.defaultAttachment());
        host.attachments().install(AttachmentSide.UP, tag.defaultAttachment().withState(
            tag.defaultAttachment().state().with("mode", "9")));

        assertTrue(host.attachments().remove(AttachmentSide.DOWN).isPresent());
        assertTrue(host.attachments().consumeSelectorRemoval(host));
        assertEquals(0, host.attachmentMode());
        assertEquals(1, host.setCount());

        host.attachments().selectorEvent(SelectorAttachmentLogic.Event.PRE_TICK, host, s -> 0);
        assertEquals(9, host.attachmentMode());

        assertFalse(host.attachments().remove(AttachmentSide.DOWN).isPresent());
        assertEquals(9, host.attachmentMode());
        assertEquals(2, host.setCount());
    }
}
