// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class ProgressScaleAttachmentTest {

    private static final CompleteAttachmentCatalog CATALOG =
            CompleteAttachmentCatalog.loadDefault();
    private static final NamespacedId SCREWDRIVER =
            NamespacedId.parse("gt6modern:screwdriver");
    private static final NamespacedId CUTTER =
            NamespacedId.parse("gt6modern:cutter");
    private static final NamespacedId MAGNIFIER =
            NamespacedId.parse("gt6modern:magnifyingglass");
    private static final NamespacedId WRENCH =
            NamespacedId.parse("gt6modern:wrench");
    private static final NamespacedId FOREIGN_CUTTER =
            NamespacedId.parse("foreignmod:cutter");
    private static final NamespacedId FOREIGN_SCREWDRIVER =
            NamespacedId.parse("foreignmod:screwdriver");
    private static final NamespacedId FOREIGN_MAGNIFIER =
            NamespacedId.parse("foreignmod:magnifyingglass");

    private static CatalogAttachmentBehavior progressBehavior() {
        List<AttachmentCatalogEntry> entries = CATALOG.entries().stream()
                .filter(entry -> entry.legacyClass().equals("CoverScaleProgress"))
                .toList();
        assertFalse(entries.isEmpty(), "missing CoverScaleProgress catalog entry");
        return new CatalogAttachmentBehavior(entries.get(0));
    }

    private static AttachmentMetrics metrics(long progress, long maximum, boolean running) {
        return new AttachmentMetrics(
                0, 0, progress, maximum, running, 0, 0,
                running, running, running, false, running, 0, 0, false, false
        );
    }

    @Test
    void progressScaleIdentityExposed() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        assertTrue(behavior.isProgressScale());
        CatalogAttachmentBehavior other = new CatalogAttachmentBehavior(
                CATALOG.entries().stream()
                        .filter(entry -> entry.legacyClass().equals("CoverConveyor"))
                        .findFirst().orElseThrow()
        );
        assertFalse(other.isProgressScale());
    }

    @Test
    void rawWeakAndStrongSignalsAreExhaustive() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        for (int raw = 0; raw <= 15; raw++) {
            for (int inv = 0; inv <= 1; inv++) {
                for (int strongBit = 0; strongBit <= 1; strongBit++) {
                    SideAttachment base = setInverted(
                            setMode(behavior.defaultAttachment(), 0x8 | strongBit), inv == 1);
                    SideAttachment attachment = setSignal(base, raw);
                    int expectedWeak = inv == 1 ? 15 - raw : raw;
                    int expectedStrong = strongBit == 1 ? expectedWeak : 0;
                    assertEquals(expectedWeak, behavior.progressScaleWeakSignal(attachment),
                            "weak raw=" + raw + " inv=" + inv + " strong=" + strongBit);
                    assertEquals(expectedStrong, behavior.progressScaleStrongSignal(attachment),
                            "strong raw=" + raw + " inv=" + inv + " strong=" + strongBit);
                }
            }
        }
    }

    @Test
    void cutterTogglesStrongBitAndPreservesOtherBits() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = withMode(behavior.defaultAttachment(), behavior, 5);
        SideAttachment cut = behavior.interact(
                AttachmentSide.EAST, attachment, AttachmentInteraction.tool(CUTTER, 8, 8, false)
        ).attachment();
        assertEquals(4, behavior.mode(cut));
        assertFalse(behavior.strong(cut));
        SideAttachment cutAgain = behavior.interact(
                AttachmentSide.EAST, cut, AttachmentInteraction.tool(CUTTER, 8, 8, false)
        ).attachment();
        assertEquals(5, behavior.mode(cutAgain));
        assertTrue(behavior.strong(cutAgain));
    }

    @Test
    void cutterPreservesHigherModeBitsOutwardAndSlot() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = behavior.defaultAttachment();
        attachment = setSlot(attachment, 1234);
        attachment = setMode(attachment, 0b1110);
        attachment = behavior.withOutward(attachment, false);
        assertFalse(behavior.outward(attachment));
        SideAttachment cut = behavior.interact(
                AttachmentSide.EAST, attachment, AttachmentInteraction.tool(CUTTER, 8, 8, false)
        ).attachment();
        assertEquals(0b1111, behavior.mode(cut));
        assertEquals(1234, behavior.slot(cut));
        assertFalse(behavior.outward(cut));
    }

    @Test
    void screwdriverTogglesInvertedWithoutTouchingMode() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = withMode(behavior.defaultAttachment(), behavior, 5);
        assertFalse(behavior.inverted(attachment));
        SideAttachment toggled = behavior.interact(
                AttachmentSide.EAST, attachment,
                AttachmentInteraction.tool(SCREWDRIVER, 8, 8, false)
        ).attachment();
        assertTrue(behavior.inverted(toggled));
        assertEquals(5, behavior.mode(toggled));
        SideAttachment back = behavior.interact(
                AttachmentSide.EAST, toggled,
                AttachmentInteraction.tool(SCREWDRIVER, 8, 8, false)
        ).attachment();
        assertFalse(behavior.inverted(back));
        assertEquals(5, behavior.mode(back));
    }

    @Test
    void screwdriverPreservesOutwardAndSlot() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = behavior.defaultAttachment();
        attachment = setSlot(attachment, -7);
        attachment = behavior.withOutward(attachment, false);
        SideAttachment toggled = behavior.interact(
                AttachmentSide.EAST, attachment,
                AttachmentInteraction.tool(SCREWDRIVER, 8, 8, false)
        ).attachment();
        assertTrue(behavior.inverted(toggled));
        assertFalse(behavior.outward(toggled));
        assertEquals(-7, behavior.slot(toggled));
    }

    @Test
    void magnifierIsHandledAndUnchanged() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = setMode(setSignal(behavior.defaultAttachment(), 9), 0x8);
        AttachmentInteractionResult result = behavior.interact(
                AttachmentSide.EAST, attachment,
                AttachmentInteraction.tool(MAGNIFIER, 8, 8, false)
        );
        assertTrue(result.handled());
        assertEquals(attachment, result.attachment());
    }

    @Test
    void foreignNamespaceToolsAreIgnored() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = behavior.defaultAttachment();
        for (NamespacedId foreign : List.of(
                FOREIGN_CUTTER, FOREIGN_SCREWDRIVER, FOREIGN_MAGNIFIER)) {
            AttachmentInteractionResult result = behavior.interact(
                    AttachmentSide.EAST, attachment,
                    AttachmentInteraction.tool(foreign, 8, 8, false)
            );
            assertFalse(result.handled(), "foreign tool must be ignored: " + foreign);
            assertEquals(attachment, result.attachment(),
                    "foreign tool must not mutate: " + foreign);
        }
    }

    @Test
    void ordinaryUseIsIgnored() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = behavior.defaultAttachment();
        AttachmentInteractionResult result = behavior.interact(
                AttachmentSide.EAST, attachment, AttachmentInteraction.use(8, 8, false)
        );
        assertFalse(result.handled());
        assertEquals(attachment, result.attachment());
    }

    @Test
    void unknownToolIsIgnored() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = behavior.defaultAttachment();
        AttachmentInteractionResult result = behavior.interact(
                AttachmentSide.EAST, attachment,
                AttachmentInteraction.tool(WRENCH, 8, 8, false)
        );
        assertFalse(result.handled());
        assertEquals(attachment, result.attachment());
    }

    @Test
    void evaluateReusesRuntimeAndStoresRawSignal() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = withMode(behavior.defaultAttachment(), behavior, 3);
        AttachmentMetrics metrics = metrics(10, 10, true);
        AttachmentEvaluation evaluation = behavior.evaluate(attachment, metrics);
        // Runtime evaluates with inverted=false, so raw signal is the un-inverted proportional value.
        assertEquals(CatalogAttachmentRuntime.proportionalSignal(10, 10, false),
                evaluation.redstoneSignal());
        // selectedMode is echoed through evaluation and preserved by applyEvaluation (strong bit).
        assertEquals(3, evaluation.selectedMode());
        SideAttachment applied = behavior.applyEvaluation(attachment, evaluation);
        assertEquals(3, behavior.mode(applied));
        assertEquals(Integer.toString(evaluation.redstoneSignal()),
                applied.state().require("signal"));
    }

    @Test
    void repeatedTicksPreserveStrongInvertedOutwardAndSlot() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = behavior.defaultAttachment();
        attachment = setSlot(attachment, 321);
        attachment = behavior.withOutward(attachment, false);
        attachment = behavior.interact(
                AttachmentSide.EAST, attachment,
                AttachmentInteraction.tool(SCREWDRIVER, 8, 8, false)
        ).attachment();
        attachment = withMode(attachment, behavior, 0x9);
        assertTrue(behavior.inverted(attachment));
        assertTrue(behavior.strong(attachment));
        assertFalse(behavior.outward(attachment));
        long[] maxima = {0L, 1L, 50L, 99L, 100L};
        int[] expectedRaw = {0, 1, 7, 14, 15};
        for (int i = 0; i < maxima.length; i++) {
            AttachmentEvaluation evaluation = behavior.evaluate(
                    attachment, metrics(maxima[i], 100, true)
            );
            attachment = behavior.applyEvaluation(attachment, evaluation);
            assertEquals(expectedRaw[i],
                    Integer.parseInt(attachment.state().require("signal")),
                    "stored raw at endpoint " + maxima[i]);
            int expectedWeak = 15 - expectedRaw[i];
            assertEquals(expectedWeak, behavior.progressScaleWeakSignal(attachment),
                    "weak output at endpoint " + maxima[i]);
            assertEquals(expectedWeak, behavior.progressScaleStrongSignal(attachment),
                    "strong output at endpoint " + maxima[i]);
            assertEquals(0x9, behavior.mode(attachment),
                    "mode preserved at endpoint " + maxima[i]);
            assertTrue(behavior.inverted(attachment),
                    "inverted preserved at endpoint " + maxima[i]);
            assertTrue(behavior.strong(attachment),
                    "strong preserved at endpoint " + maxima[i]);
            assertFalse(behavior.outward(attachment),
                    "outward preserved at endpoint " + maxima[i]);
            assertEquals(321, behavior.slot(attachment),
                    "slot preserved at endpoint " + maxima[i]);
        }
    }

    @Test
    void runtimeEndpointsAndOverflowHelperUnchanged() {
        assertEquals(0, CatalogAttachmentRuntime.proportionalSignal(0, 100, false));
        assertEquals(15, CatalogAttachmentRuntime.proportionalSignal(100, 100, false));
        assertEquals(15, CatalogAttachmentRuntime.proportionalSignal(0, 100, true));
        assertEquals(0, CatalogAttachmentRuntime.proportionalSignal(100, 100, true));
        // Overflow beyond max saturates at 15 without extra math.
        assertEquals(15, CatalogAttachmentRuntime.proportionalSignal(200, 100, false));
    }

    @Test
    void visualStateIncludesRawSignalModeAndInvertedOnly() {
        CatalogAttachmentBehavior behavior = progressBehavior();
        SideAttachment attachment = withMode(behavior.defaultAttachment(), behavior, 7);
        AttachmentFields visual = behavior.visualState(attachment);
        assertEquals(3, visual.values().size());
        assertTrue(visual.values().containsKey("signal"));
        assertTrue(visual.values().containsKey("mode"));
        assertTrue(visual.values().containsKey("inverted"));
    }

    @Test
    void unrelatedGenericBehaviorUnchanged() {
        CatalogAttachmentBehavior behavior = new CatalogAttachmentBehavior(
                CATALOG.entries().stream()
                        .filter(entry -> entry.legacyClass().equals("CoverRedstoneConductorIN"))
                        .findFirst().orElseThrow()
        );
        SideAttachment attachment = behavior.defaultAttachment();
        AttachmentInteractionResult result = behavior.interact(
                AttachmentSide.EAST, attachment, AttachmentInteraction.use(8, 8, true)
        );
        assertTrue(result.handled());
        assertTrue(behavior.inverted(result.attachment()));
    }

    private static SideAttachment withMode(
            SideAttachment attachment, CatalogAttachmentBehavior behavior, int mode
    ) {
        return setMode(attachment, mode);
    }

    private static SideAttachment setMode(SideAttachment attachment, int mode) {
        return attachment.withState(
                attachment.state().with("mode", Integer.toString(mode))
        );
    }

    private static SideAttachment setSignal(SideAttachment attachment, int signal) {
        return attachment.withState(
                attachment.state().with("signal", Integer.toString(signal))
        );
    }

    private static SideAttachment setSlot(SideAttachment attachment, int slot) {
        return attachment.withState(
                attachment.state().with("slot", Integer.toString(slot))
        );
    }

    private static SideAttachment setInverted(SideAttachment attachment, boolean inverted) {
        return attachment.withConfiguration(
                attachment.configuration().with("inverted", inverted ? "1" : "0")
        );
    }
}
