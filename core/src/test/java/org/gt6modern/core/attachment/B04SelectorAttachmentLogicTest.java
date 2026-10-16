// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class B04SelectorAttachmentLogicTest {
    private static final CompleteAttachmentCatalog CATALOG = CompleteAttachmentCatalog.loadDefault();
    private static final NamespacedId SCREWDRIVER =
        NamespacedId.parse("gt6modern:screwdriver");
    private static final NamespacedId CHISEL =
        NamespacedId.parse("gt6modern:chisel");

    private static List<AttachmentCatalogEntry> entries(String legacyClass) {
        List<AttachmentCatalogEntry> all = CATALOG.entries().stream()
            .filter(entry -> entry.legacyClass().equals(legacyClass)).toList();
        assertFalse(all.isEmpty(), "no real catalog entries for " + legacyClass);
        return all;
    }

    private static AttachmentCatalogEntry entry(String legacyClass) {
        return entries(legacyClass).get(0);
    }

    private static CatalogAttachmentBehavior behavior(AttachmentCatalogEntry definition) {
        return new CatalogAttachmentBehavior(definition);
    }

    private static SideAttachment button(
        AttachmentCatalogEntry definition, int value, int design, int mode
    ) {
        CatalogAttachmentBehavior behavior = behavior(definition);
        SideAttachment base = behavior.defaultAttachment();
        AttachmentFields state = base.state()
            .with("button_value", Integer.toString(value))
            .with("button_design", Integer.toString(design))
            .with("mode", Integer.toString(mode));
        return base.withState(state);
    }

    private static SideAttachment plain(
        AttachmentCatalogEntry definition, int mode
    ) {
        CatalogAttachmentBehavior behavior = behavior(definition);
        SideAttachment base = behavior.defaultAttachment();
        return base.withState(
            base.state().with("mode", Integer.toString(mode))
        );
    }

    private static SelectorAttachmentLogic.Result event(
        AttachmentCatalogEntry definition,
        SideAttachment attachment,
        SelectorAttachmentLogic.Event event,
        int hostMode,
        int signal,
        boolean stopped
    ) {
        return SelectorAttachmentLogic.onEvent(
            definition, attachment, event, hostMode, signal, stopped
        );
    }

    private static SelectorAttachmentLogic.Result interact(
        AttachmentCatalogEntry definition,
        SideAttachment attachment,
        AttachmentInteraction interaction,
        int hostMode,
        boolean stopped
    ) {
        return SelectorAttachmentLogic.interact(
            definition, attachment, interaction, hostMode, stopped
        );
    }

    private static void validate(AttachmentCatalogEntry definition, SideAttachment attachment) {
        behavior(definition).validate(attachment);
    }

    private static AttachmentAccessPolicy expectedPolicy(AttachmentCatalogEntry definition) {
        if (PressureValveCoverProfile.find(definition.id()).isPresent() || DrainCoverProfile.find(definition.id()).isPresent()) return AttachmentAccessPolicy.ALLOW_ALL;
        if (definition.id().equals(AttachmentId.gt6Modern("cover_vent"))) {
            return AttachmentAccessPolicy.ALLOW_ALL;
        }
        if ("CoverRetrieverItem".equals(definition.legacyClass())) {
            return new AttachmentAccessPolicy(true, false, false, true, true);
        }
        if ("CoverPressureValve".equals(definition.legacyClass())
                || definition.kind() == AttachmentKind.LOGISTICS_BUS
                || definition.kind() == AttachmentKind.LOGISTICS_DISPLAY) {
            return new AttachmentAccessPolicy(false, true, true, true, true);
        }
        if (definition.kind() == AttachmentKind.ITEM_MOVER) {
            return new AttachmentAccessPolicy(true, false, true, true, true);
        }
        if (definition.kind() == AttachmentKind.FLUID_MOVER) {
            return new AttachmentAccessPolicy(true, true, true, false, true);
        }
        return AttachmentAccessPolicy.ALLOW_ALL;
    }

    // ---- Tag ----

    @ParameterizedTest(name = "tag {0} parameter {1} signal {2}")
    @CsvSource({
        "CoverSelectorTag,  0,  0",
        "CoverSelectorTag,  1,  1",
        "CoverSelectorTag,  2,  2",
        "CoverSelectorTag,  3,  3",
        "CoverSelectorTag,  4,  4",
        "CoverSelectorTag,  5,  5",
        "CoverSelectorTag,  6,  6",
        "CoverSelectorTag,  7,  7",
        "CoverSelectorTag,  8,  8",
        "CoverSelectorTag,  9,  9",
        "CoverSelectorTag, 10, 10",
        "CoverSelectorTag, 11, 11",
        "CoverSelectorTag, 12, 12",
        "CoverSelectorTag, 13, 13",
        "CoverSelectorTag, 14, 14",
        "CoverSelectorTag, 15, 15"
    })
    void tagPlacedLoadPreAlwaysCommandFixedParameterEvenWhenStopped(
        String legacyClass, int parameter, int signal
    ) {
        boolean matched = false;
        for (AttachmentCatalogEntry definition : entries(legacyClass)) {
            matched = true;
            for (boolean stopped : new boolean[] {false, true}) {
                for (SelectorAttachmentLogic.Event e : new SelectorAttachmentLogic.Event[] {
                    SelectorAttachmentLogic.Event.PLACED,
                    SelectorAttachmentLogic.Event.LOADED,
                    SelectorAttachmentLogic.Event.PRE_TICK
                }) {
                    SelectorAttachmentLogic.Result r = event(
                        definition, plain(definition, parameter), e, (parameter + 3) & 15, 15 - signal, stopped
                    );
                    assertTrue(r.handled());
                    assertEquals(OptionalInt.of(parameter), r.requestedMode());
                    validate(definition, r.attachment());
                }
            }
        }
        assertTrue(matched, "no real CoverSelectorTag behavior for configuration " + parameter);
    }

    @Test
    void tagIrrelevantPhasesDoNotCommand() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorTag")) {
            for (SelectorAttachmentLogic.Event e : new SelectorAttachmentLogic.Event[] {
                SelectorAttachmentLogic.Event.BLOCK_UPDATE,
                SelectorAttachmentLogic.Event.POST_TICK
            }) {
                SelectorAttachmentLogic.Result r = event(
                    definition, plain(definition, 5), e, 5, 5, false
                );
                assertFalse(r.handled());
                assertEquals(OptionalInt.empty(), r.requestedMode());
                validate(definition, r.attachment());
            }
        }
    }

    // ---- Redstone ----

    @Test
    void redstonePlacedAndUpdateSynchronizeVisualAndIncomingOnlyWhenRunning() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorRedstone")) {
            for (SelectorAttachmentLogic.Event e : new SelectorAttachmentLogic.Event[] {
                SelectorAttachmentLogic.Event.PLACED,
                SelectorAttachmentLogic.Event.BLOCK_UPDATE
            }) {
                SideAttachment running = plain(definition, 0);
                SelectorAttachmentLogic.Result rr = event(definition, running, e, 0, 7, false);
                assertTrue(rr.handled());
                assertEquals(OptionalInt.of(7), rr.requestedMode());
                assertEquals(7, behavior(definition).mode(rr.attachment()));

                SideAttachment stopped = plain(definition, 0);
                SelectorAttachmentLogic.Result rs = event(definition, stopped, e, 0, 7, true);
                assertFalse(rs.handled());
                assertEquals(OptionalInt.empty(), rs.requestedMode());
                assertEquals(0, behavior(definition).mode(rs.attachment()));
                assertEquals(0, behavior(definition).mode(stopped));
                validate(definition, rs.attachment());
            }
        }
    }

    @Test
    void redstoneLoadedCommandsIncomingWithoutChangingVisualEvenWhenStopped() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorRedstone")) {
            for (boolean stopped : new boolean[] {false, true}) {
                SideAttachment attachment = plain(definition, 4);
                SelectorAttachmentLogic.Result r = event(
                    definition, attachment, SelectorAttachmentLogic.Event.LOADED, 0, 9, stopped
                );
                assertTrue(r.handled());
                assertEquals(OptionalInt.of(9), r.requestedMode());
                assertEquals(4, behavior(definition).mode(r.attachment()));
                validate(definition, r.attachment());
            }
        }
    }

    @Test
    void redstonePreAndPostTickDoNotCommand() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorRedstone")) {
            for (SelectorAttachmentLogic.Event e : new SelectorAttachmentLogic.Event[] {
                SelectorAttachmentLogic.Event.PRE_TICK,
                SelectorAttachmentLogic.Event.POST_TICK
            }) {
                SelectorAttachmentLogic.Result r = event(
                    definition, plain(definition, 2), e, 2, 3, false
                );
                assertFalse(r.handled());
                assertEquals(OptionalInt.empty(), r.requestedMode());
                validate(definition, r.attachment());
            }
        }
    }

    // ---- Manual ----

    @Test
    void manualPlacedSynchronizesHostModeWithoutHostWrite() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorManual")) {
            SideAttachment attachment = plain(definition, 1);
            SelectorAttachmentLogic.Result r = event(
                definition, attachment, SelectorAttachmentLogic.Event.PLACED, 11, 0, false
            );
            assertTrue(r.handled());
            assertEquals(OptionalInt.empty(), r.requestedMode());
            assertEquals(11, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
        }
    }

    @Test
    void manualLoadedRequestsSavedMode() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorManual")) {
            SideAttachment attachment = plain(definition, 6);
            SelectorAttachmentLogic.Result r = event(
                definition, attachment, SelectorAttachmentLogic.Event.LOADED, 0, 0, false
            );
            assertTrue(r.handled());
            assertEquals(OptionalInt.of(6), r.requestedMode());
            validate(definition, r.attachment());
        }
    }

    @Test
    void manualBlockUpdateStoppedIsUnchanged() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorManual")) {
            SideAttachment attachment = plain(definition, 6);
            SelectorAttachmentLogic.Result r = event(
                definition, attachment, SelectorAttachmentLogic.Event.BLOCK_UPDATE, 3, 0, true
            );
            assertFalse(r.handled());
            assertEquals(OptionalInt.empty(), r.requestedMode());
            assertEquals(6, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
        }
    }

    @ParameterizedTest(name = "manual click u={0} v={1} start={2} next={3}")
    @CsvSource({
        "2,  2,  3,  2",
        "3,  2,  0, 15",
        "14, 2, 15,  0",
        "14, 2,  5,  6"
    })
    void manualClicksMinusPlusWrap(int faceU, int faceV, int start, int next) {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorManual")) {
            SideAttachment attachment = plain(definition, start);
            AttachmentInteraction interaction = AttachmentInteraction.use(
                faceU, faceV, false
            );
            SelectorAttachmentLogic.Result r = interact(
                definition, attachment, interaction, start, false
            );
            assertTrue(r.handled());
            assertEquals(OptionalInt.of(next), r.requestedMode());
            assertEquals(next, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
        }
    }

    @ParameterizedTest(name = "manual bit u={0} start={1} next={2}")
    @CsvSource({
        "3,  0,  8",
        "3,  8,  0",
        "6,  0,  4",
        "6,  4,  0",
        "9,  0,  2",
        "9,  2,  0",
        "12, 0,  1",
        "12, 1,  0"
    })
    void manualClicksBitMask(int faceU, int start, int next) {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorManual")) {
            SideAttachment attachment = plain(definition, start);
            AttachmentInteraction interaction = AttachmentInteraction.use(
                faceU, 10, false
            );
            SelectorAttachmentLogic.Result r = interact(
                definition, attachment, interaction, start, false
            );
            assertTrue(r.handled());
            assertEquals(OptionalInt.of(next), r.requestedMode());
            assertEquals(next, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
        }
    }

    @Test
    void manualOutsideClicksAreIgnored() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorManual")) {
            SideAttachment attachment = plain(definition, 4);
            AttachmentInteraction interaction = AttachmentInteraction.use(
                8, 8, false
            );
            SelectorAttachmentLogic.Result r = interact(
                definition, attachment, interaction, 4, false
            );
            assertFalse(r.handled());
            assertEquals(OptionalInt.empty(), r.requestedMode());
            assertEquals(4, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
        }
    }

    @Test
    void manualClicksAreIgnoredWhenStopped() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorManual")) {
            SideAttachment attachment = plain(definition, 4);
            AttachmentInteraction interaction = AttachmentInteraction.use(
                14, 2, false
            );
            SelectorAttachmentLogic.Result r = interact(
                definition, attachment, interaction, 4, true
            );
            assertFalse(r.handled());
            assertEquals(OptionalInt.empty(), r.requestedMode());
            assertEquals(4, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
        }
    }

    // ---- Button ----

    @Test
    void buttonDisabledClickCell15YieldsMode15Value0AndPostTicksDoNotReset() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            SideAttachment attachment = button(definition, 0, 0, 15);
            AttachmentInteraction interaction = AttachmentInteraction.use(
                15, 15, false
            );
            SelectorAttachmentLogic.Result r = interact(
                definition, attachment, interaction, 0, false
            );
            assertTrue(r.handled());
            assertEquals(OptionalInt.of(15), r.requestedMode());
            assertEquals(0, SelectorAttachmentLogic.buttonValue(r.attachment()));
            assertEquals(15, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
            for (int i = 0; i < 10; i++) {
                SelectorAttachmentLogic.Result post = event(
                    definition, r.attachment(), SelectorAttachmentLogic.Event.POST_TICK,
                    15, 0, false
                );
                assertEquals(0, SelectorAttachmentLogic.buttonValue(post.attachment()));
                assertEquals(15, behavior(definition).mode(post.attachment()));
                assertEquals(OptionalInt.empty(), post.requestedMode());
            }
        }
    }

    @Test
    void buttonScrewdriverTogglesValueOneThenZero() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            SideAttachment attachment = button(definition, 0, 0, 0);
            AttachmentInteraction interaction = AttachmentInteraction.tool(
                SCREWDRIVER, 0, 0, false
            );
            SelectorAttachmentLogic.Result enabled = interact(
                definition, attachment, interaction, 0, false
            );
            assertEquals(1, SelectorAttachmentLogic.buttonValue(enabled.attachment()));
            assertEquals(0, enabled.attachment().state().values().getOrDefault(
                "button_design", "0")
                .equals("0") ? 0 : 1);
            validate(definition, enabled.attachment());
            SelectorAttachmentLogic.Result disabled = interact(
                definition, enabled.attachment(), interaction, 0, true
            );
            assertEquals(0, SelectorAttachmentLogic.buttonValue(disabled.attachment()));
            validate(definition, disabled.attachment());
        }
    }

    @Test
    void buttonEnabledClickSets10ThenEightPostTicksValue2AndNinthRequests0ExactlyOnce() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            SideAttachment attachment = button(definition, 1, 0, 15);
            AttachmentInteraction interaction = AttachmentInteraction.use(
                15, 15, false
            );
            SelectorAttachmentLogic.Result clicked = interact(
                definition, attachment, interaction, 0, false
            );
            assertTrue(clicked.handled());
            assertEquals(10, SelectorAttachmentLogic.buttonValue(clicked.attachment()));
            assertEquals(15, behavior(definition).mode(clicked.attachment()));
            validate(definition, clicked.attachment());

            SideAttachment current = clicked.attachment();
            for (int i = 0; i < 8; i++) {
                SelectorAttachmentLogic.Result post = event(
                    definition, current, SelectorAttachmentLogic.Event.POST_TICK,
                    15, 0, false
                );
                assertTrue(post.handled());
                assertEquals(OptionalInt.empty(), post.requestedMode());
                current = post.attachment();
                validate(definition, current);
            }
            assertEquals(2, SelectorAttachmentLogic.buttonValue(current));

            SelectorAttachmentLogic.Result ninth = event(
                definition, current, SelectorAttachmentLogic.Event.POST_TICK, 15, 0, false
            );
            assertEquals(OptionalInt.of(0), ninth.requestedMode());
            assertEquals(1, SelectorAttachmentLogic.buttonValue(ninth.attachment()));
            assertEquals(0, behavior(definition).mode(ninth.attachment()));
            validate(definition, ninth.attachment());

            SelectorAttachmentLogic.Result next = event(
                definition, ninth.attachment(), SelectorAttachmentLogic.Event.POST_TICK,
                15, 0, false
            );
            assertEquals(OptionalInt.empty(), next.requestedMode());
            assertEquals(1, SelectorAttachmentLogic.buttonValue(next.attachment()));
        }
    }

    @Test
    void buttonStoppedDoesNotAdvance() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            SideAttachment attachment = button(definition, 5, 0, 4);
            SelectorAttachmentLogic.Result r = event(
                definition, attachment, SelectorAttachmentLogic.Event.POST_TICK, 4, 0, true
            );
            assertFalse(r.handled());
            assertEquals(5, SelectorAttachmentLogic.buttonValue(r.attachment()));
            assertEquals(4, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
        }
    }

    @ParameterizedTest(name = "chisel design {0} -> {1}")
    @CsvSource({
        "0, 1", "1, 2", "2, 3", "3, 4",
        "4, 5", "5, 6", "6, 7", "7, 0"
    })
    void buttonChiselCyclesDesignIndependently(int start, int next) {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            SideAttachment attachment = button(definition, 3, start, 9);
            AttachmentInteraction interaction = AttachmentInteraction.tool(
                CHISEL, 0, 0, false
            );
            SelectorAttachmentLogic.Result r = interact(
                definition, attachment, interaction, 9, false
            );
            assertTrue(r.handled());
            assertEquals(next, SelectorAttachmentLogic.buttonDesign(r.attachment()));
            assertEquals(3, SelectorAttachmentLogic.buttonValue(r.attachment()));
            assertEquals(9, behavior(definition).mode(r.attachment()));
            validate(definition, r.attachment());
            SelectorAttachmentLogic.Result stopped = interact(
                definition, r.attachment(), interaction, 9, true
            );
            assertEquals((next + 1) % 8, SelectorAttachmentLogic.buttonDesign(
                stopped.attachment()
            ));
            validate(definition, stopped.attachment());
        }
    }

    @Test
    void buttonLegacyThreeFieldStateValidatesAndReadsDefaultsZero() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            CatalogAttachmentBehavior behavior = behavior(definition);
            SideAttachment legacy = new SideAttachment(
                definition.id(),
                new AttachmentFields(Map.of("inverted", "0", "outward", "1")),
                new AttachmentFields(Map.of("signal", "0", "mode", "3", "slot", "-1"))
            );
            validate(definition, legacy);
            assertEquals(0, SelectorAttachmentLogic.buttonValue(legacy));
            assertEquals(0, SelectorAttachmentLogic.buttonDesign(legacy));
            assertEquals(3, behavior.mode(legacy));
        }
    }

    @Test
    void buttonLegacyThreeFieldClickAndToolMigrateToNewSixSchema() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            SideAttachment legacy = new SideAttachment(
                definition.id(),
                new AttachmentFields(Map.of("inverted", "0", "outward", "1")),
                new AttachmentFields(Map.of("signal", "0", "mode", "0", "slot", "-1"))
            );
            AttachmentInteraction click = AttachmentInteraction.use(
                0, 0, false
            );
            SelectorAttachmentLogic.Result clicked = interact(
                definition, legacy, click, 0, false
            );
            assertTrue(clicked.handled());
            assertEquals(6, clicked.attachment().state().values().size());
            assertEquals("1", clicked.attachment().state().require("selector_schema"));
            assertEquals(0, SelectorAttachmentLogic.buttonValue(clicked.attachment()));
            assertEquals(0, SelectorAttachmentLogic.buttonDesign(clicked.attachment()));
            validate(definition, clicked.attachment());

            AttachmentInteraction tool = AttachmentInteraction.tool(
                CHISEL, 0, 0, false
            );
            SelectorAttachmentLogic.Result chiselled = interact(
                definition, legacy, tool, 0, false
            );
            assertTrue(chiselled.handled());
            assertEquals(6, chiselled.attachment().state().values().size());
            assertEquals("1", chiselled.attachment().state().require("selector_schema"));
            assertEquals(1, SelectorAttachmentLogic.buttonDesign(chiselled.attachment()));
            validate(definition, chiselled.attachment());
        }
    }

    @Test
    void buttonMalformedStatesAreRejected() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            CatalogAttachmentBehavior behavior = behavior(definition);
            AttachmentFields config = new AttachmentFields(Map.of("inverted", "0", "outward", "1"));

            SideAttachment partial = new SideAttachment(
                definition.id(), config,
                new AttachmentFields(Map.of(
                    "signal", "0", "mode", "0", "slot", "-1", "selector_schema", "1"
                ))
            );
            assertThrows(IllegalArgumentException.class, () -> behavior.validate(partial));

            SideAttachment unknownSchema = new SideAttachment(
                definition.id(), config,
                new AttachmentFields(Map.of(
                    "signal", "0", "mode", "0", "slot", "-1",
                    "selector_schema", "2", "button_value", "0", "button_design", "0"
                ))
            );
            assertThrows(IllegalArgumentException.class, () -> behavior.validate(unknownSchema));

            SideAttachment newField = new SideAttachment(
                definition.id(), config,
                new AttachmentFields(Map.of(
                    "signal", "0", "mode", "0", "slot", "-1",
                    "selector_schema", "1", "button_value", "0", "button_extra", "0"
                ))
            );
            assertThrows(IllegalArgumentException.class, () -> behavior.validate(newField));

            SideAttachment valueEleven = new SideAttachment(
                definition.id(), config,
                new AttachmentFields(Map.of(
                    "signal", "0", "mode", "0", "slot", "-1",
                    "selector_schema", "1", "button_value", "11", "button_design", "0"
                ))
            );
            assertThrows(IllegalArgumentException.class, () -> behavior.validate(valueEleven));

            SideAttachment designEight = new SideAttachment(
                definition.id(), config,
                new AttachmentFields(Map.of(
                    "signal", "0", "mode", "0", "slot", "-1",
                    "selector_schema", "1", "button_value", "0", "button_design", "8"
                ))
            );
            assertThrows(IllegalArgumentException.class, () -> behavior.validate(designEight));
        }
    }

    @Test
    void legacyButtonMigrationLeavesInputUnchanged() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            SideAttachment legacy = new SideAttachment(
                definition.id(),
                new AttachmentFields(Map.of("inverted", "0", "outward", "1")),
                new AttachmentFields(Map.of("signal", "0", "mode", "0", "slot", "-1"))
            );
            AttachmentInteraction interaction = AttachmentInteraction.use(
                0, 0, false
            );
            SelectorAttachmentLogic.Result r = interact(
                definition, legacy, interaction, 0, false
            );
            assertEquals(3, legacy.state().values().size());
            assertEquals(6, r.attachment().state().values().size());
        }
    }

    // ---- Non-selector covers ----

    @Test
    void exactVentPreservesTransparentPolicyOnEveryFace() {
        AttachmentCatalogEntry definition = CATALOG.get(AttachmentId.gt6Modern("cover_vent")).orElseThrow();
        assertEquals("CoverVent", definition.legacyClass());
        CatalogAttachmentBehavior behavior = behavior(definition);
        assertEquals(AttachmentAccessPolicy.ALLOW_ALL, expectedPolicy(definition));
        for (boolean outward : new boolean[]{false, true}) {
            SideAttachment attachment = behavior.withOutward(behavior.defaultAttachment(), outward);
            for (AttachmentSide side : AttachmentSide.values()) {
                assertEquals(AttachmentAccessPolicy.ALLOW_ALL, behavior.accessPolicy(side, attachment));
            }
        }
    }

    @Test
    void otherCatalogCoversPreserveThreeFieldsAndDefaultPolicy() {
        int checked = 0;
        for (AttachmentCatalogEntry definition : CATALOG.entries()) {
            if (SelectorAttachmentLogic.supports(definition)) continue;
            CatalogAttachmentBehavior behavior = behavior(definition);
            SideAttachment attachment = behavior.defaultAttachment();
            assertEquals(RetrieverCoverState.isRetriever(definition.id()) ? 5 : 3,
                attachment.state().values().size(), definition.id().toString());
            validate(definition, attachment);
            AttachmentAccessPolicy expected = expectedPolicy(definition);
            assertEquals(
                expected,
                behavior.accessPolicy(AttachmentSide.EAST, attachment),
                definition.id().toString()
            );
            checked++;
        }
        assertTrue(checked > 0);
    }

    // ---- Immutability ----

    @Test
    void resultsDoNotMutateInputs() {
        for (AttachmentCatalogEntry definition : entries("CoverSelectorManual")) {
            SideAttachment attachment = plain(definition, 4);
            AttachmentFields before = attachment.state();
            SelectorAttachmentLogic.Result r = event(
                definition, attachment, SelectorAttachmentLogic.Event.PLACED, 11, 0, false
            );
            assertEquals(before, attachment.state());
            assertEquals(4, behavior(definition).mode(attachment));
            assertNotEquals(attachment.state(), r.attachment().state());
        }
        for (AttachmentCatalogEntry definition : entries("CoverSelectorButtonPanel")) {
            SideAttachment attachment = button(definition, 3, 2, 5);
            AttachmentFields before = attachment.state();
            AttachmentInteraction interaction = AttachmentInteraction.tool(
                CHISEL, 0, 0, false
            );
            SelectorAttachmentLogic.Result r = interact(
                definition, attachment, interaction, 5, false
            );
            assertEquals(before, attachment.state());
            assertEquals(3, SelectorAttachmentLogic.buttonValue(attachment));
            assertEquals(2, SelectorAttachmentLogic.buttonDesign(attachment));
            assertNotEquals(attachment.state(), r.attachment().state());
        }
    }
}
