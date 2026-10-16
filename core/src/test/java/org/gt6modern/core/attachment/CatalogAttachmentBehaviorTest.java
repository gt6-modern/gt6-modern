// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CatalogAttachmentBehaviorTest {
    private static final AttachmentSide SIDE = AttachmentSide.EAST;
    private static final NamespacedId ITEM = NamespacedId.parse("minecraft:iron_ingot");
    private static final NamespacedId FLUID = NamespacedId.parse("minecraft:water");
    private static final CompleteAttachmentCatalog CATALOG = CompleteAttachmentCatalog.loadDefault();

    @ParameterizedTest(name = "{0} outward={1}")
    @CsvSource({
        "CoverConveyor,     true,  false, true,  true,  true",
        "CoverConveyor,     false, true,  false, true,  true",
        "CoverRobotArm,     true,  false, true,  true,  true",
        "CoverRobotArm,     false, true,  false, true,  true",
        "CoverPump,         true,  true,  true,  false, true",
        "CoverPump,         false, true,  true,  true,  false",
        "CoverRetrieverItem,true,  false, false, true,  true",
        "CoverRetrieverItem,false, false, false, true,  true"
    })
    void moverDirectionAppliesToEveryPolicyAndResourceEntryPoint(
        String legacyClass, boolean outward, boolean insert, boolean extract,
        boolean fill, boolean drain
    ) {
        // Pinned legacy: Conveyor L89-90, RobotArm L115-116, Pump L92-93,
        // RetrieverItem L138-139. Passive interception does not read mStopped.
        AttachmentAccessPolicy expected = new AttachmentAccessPolicy(
            true, insert, extract, fill, drain
        );
        List<AttachmentCatalogEntry> variants = CATALOG.entries().stream()
            .filter(entry -> entry.legacyClass().equals(legacyClass)).toList();
        assertFalse(variants.isEmpty(), legacyClass);
        assertAll(legacyClass, variants.stream().map(entry -> () -> {
            CatalogAttachmentBehavior behavior = new CatalogAttachmentBehavior(entry);
            SideAttachment attachment = behavior.withOutward(behavior.defaultAttachment(), outward);
            assertAll(entry.id().toString(),
                () -> assertHostlessAccess(behavior, attachment, expected),
                () -> assertHostedAccess(behavior, attachment, AttachmentHostState.RUNNING, expected),
                () -> assertHostedAccess(behavior, attachment, AttachmentHostState.STOPPED, expected)
            );
        }));
    }

    @Test
    void inheritedDefaultPolicyRemainsOpenWithAndWithoutHostState() {
        AttachmentBehavior behavior = new RedstoneEmitterCoverBehavior();
        SideAttachment attachment = behavior.defaultAttachment();
        assertHostlessAccess(behavior, attachment, AttachmentAccessPolicy.ALLOW_ALL);
        assertHostedAccess(
            behavior, attachment, AttachmentHostState.RUNNING, AttachmentAccessPolicy.ALLOW_ALL
        );
        assertHostedAccess(
            behavior, attachment, AttachmentHostState.STOPPED, AttachmentAccessPolicy.ALLOW_ALL
        );
    }

    @Test
    void shutterStillCombinesResourceHelpersWithActualHostState() {
        AttachmentBehavior behavior = new ShutterCoverBehavior();
        SideAttachment normal = behavior.defaultAttachment();
        SideAttachment inverted = behavior.interact(
            SIDE, normal, AttachmentInteraction.use(8, 8, false)
        ).attachment();

        assertHostlessAccess(behavior, normal, AttachmentAccessPolicy.ALLOW_ALL);
        assertHostlessAccess(behavior, inverted, AttachmentAccessPolicy.ALLOW_ALL);
        assertHostedAccess(
            behavior, normal, AttachmentHostState.RUNNING, AttachmentAccessPolicy.ALLOW_ALL
        );
        assertHostedAccess(
            behavior, normal, AttachmentHostState.STOPPED, AttachmentAccessPolicy.BLOCK_ALL
        );
        assertHostedAccess(
            behavior, inverted, AttachmentHostState.RUNNING, AttachmentAccessPolicy.BLOCK_ALL
        );
        assertHostedAccess(
            behavior, inverted, AttachmentHostState.STOPPED, AttachmentAccessPolicy.ALLOW_ALL
        );
    }

    @Test
    void conveyorDirectionRequiresScrewdriverAndIsIncludedInVisualState() throws java.io.IOException {
        for (var source : ConveyorCoverProfileTest.sourceRows().toList()) {
            var behavior = new CatalogAttachmentBehavior(CATALOG.get(AttachmentId.parse(source.id())).orElseThrow());
            var installed = behavior.defaultAttachment();
            assertEquals("1", behavior.visualState(installed).require("outward"));
            for (boolean sneaking : List.of(false, true)) {
                var plain = behavior.interact(SIDE, installed, AttachmentInteraction.use(8, 8, sneaking));
                assertFalse(plain.handled());
                assertEquals(installed, plain.attachment());
                var wrong = behavior.interact(SIDE, installed, AttachmentInteraction.tool(
                    NamespacedId.parse("gt6modern:cutter"), 8, 8, sneaking));
                assertFalse(wrong.handled());
                assertEquals(installed, wrong.attachment());
                var changed = behavior.interact(SIDE, installed, AttachmentInteraction.tool(
                    CatalogAttachmentBehavior.SCREWDRIVER_TOOL, 8, 8, sneaking));
                assertTrue(changed.handled());
                assertFalse(behavior.outward(changed.attachment()));
                assertFalse(behavior.inverted(changed.attachment()));
                assertEquals(installed.state(), changed.attachment().state());
                assertEquals("0", behavior.visualState(changed.attachment()).require("outward"));
                assertEquals(installed, behavior.interact(SIDE, changed.attachment(), AttachmentInteraction.tool(
                    CatalogAttachmentBehavior.SCREWDRIVER_TOOL, 8, 8, sneaking)).attachment());
            }
        }
    }

    @Test
    void pumpDirectionRequiresScrewdriverAndIsIncludedInVisualState() throws java.io.IOException {
        for (String source : List.of("12020", "12021", "12022", "12023", "12024", "12025", "12026", "12027", "12028", "12029")) {
            var behavior = new CatalogAttachmentBehavior(CATALOG.get(AttachmentId.parse("gt6modern:cover_pump_" + source)).orElseThrow());
            var installed = behavior.defaultAttachment();
            assertEquals("1", behavior.visualState(installed).require("outward"));
            for (boolean sneaking : List.of(false, true)) {
                var plain = behavior.interact(SIDE, installed, AttachmentInteraction.use(8, 8, sneaking));
                assertFalse(plain.handled());
                assertEquals(installed, plain.attachment());
                var wrong = behavior.interact(SIDE, installed, AttachmentInteraction.tool(
                    NamespacedId.parse("gt6modern:cutter"), 8, 8, sneaking));
                assertFalse(wrong.handled());
                assertEquals(installed, wrong.attachment());
                var changed = behavior.interact(SIDE, installed, AttachmentInteraction.tool(
                    CatalogAttachmentBehavior.SCREWDRIVER_TOOL, 8, 8, sneaking));
                assertTrue(changed.handled());
                assertFalse(behavior.outward(changed.attachment()));
                assertFalse(behavior.inverted(changed.attachment()));
                assertEquals(installed.state(), changed.attachment().state());
                assertEquals("0", behavior.visualState(changed.attachment()).require("outward"));
                assertEquals(installed, behavior.interact(SIDE, changed.attachment(), AttachmentInteraction.tool(
                    CatalogAttachmentBehavior.SCREWDRIVER_TOOL, 8, 8, sneaking)).attachment());
            }
        }
    }

    @Test
    void conveyorToolDispatchDoesNotChangeOtherMoverFamilies() {
        for (var entry : CATALOG.entries()) {
            if (entry.kind() != AttachmentKind.ITEM_MOVER || ConveyorCoverProfile.find(entry.id()).isPresent()) continue;
            var behavior = new CatalogAttachmentBehavior(entry);
            var attachment = behavior.defaultAttachment();
            var used = behavior.interact(SIDE, attachment, AttachmentInteraction.use(8, 8, false));
            if (RobotArmCoverProfile.find(entry.id()).isPresent() || RetrieverCoverState.isRetriever(entry.id())) {
                // Exact Robot Arms and Retriever1031 require paid, host-aware tools.
                assertFalse(used.handled());
                assertEquals(attachment, used.attachment());
            } else {
                assertTrue(used.handled());
            }
            var tool = behavior.interact(SIDE, attachment, AttachmentInteraction.tool(
                CatalogAttachmentBehavior.SCREWDRIVER_TOOL, 8, 8, false));
            assertFalse(tool.handled());
            assertEquals(attachment, tool.attachment());
        }
    }

    private static void assertHostlessAccess(
        AttachmentBehavior behavior, SideAttachment attachment, AttachmentAccessPolicy expected
    ) {
        assertAll("without host state",
            () -> assertEquals(expected, behavior.accessPolicy(SIDE, attachment)),
            () -> assertEquals(expected.allowsItemInsert(),
                behavior.allowsItemInsert(SIDE, attachment, ITEM), "item insert"),
            () -> assertEquals(expected.allowsItemExtract(),
                behavior.allowsItemExtract(SIDE, attachment, ITEM), "item extract"),
            () -> assertEquals(expected.allowsFluidFill(),
                behavior.allowsFluidFill(SIDE, attachment, FLUID), "fluid fill"),
            () -> assertEquals(expected.allowsFluidDrain(),
                behavior.allowsFluidDrain(SIDE, attachment, FLUID), "fluid drain")
        );
    }

    private static void assertHostedAccess(
        AttachmentBehavior behavior, SideAttachment attachment,
        AttachmentHostState hostState, AttachmentAccessPolicy expected
    ) {
        assertAll("host stopped=" + hostState.stopped(),
            () -> assertEquals(expected, behavior.accessPolicy(SIDE, attachment, hostState)),
            () -> assertEquals(expected.allowsItemInsert(),
                behavior.allowsItemInsert(SIDE, attachment, ITEM, hostState), "item insert"),
            () -> assertEquals(expected.allowsItemExtract(),
                behavior.allowsItemExtract(SIDE, attachment, ITEM, hostState), "item extract"),
            () -> assertEquals(expected.allowsFluidFill(),
                behavior.allowsFluidFill(SIDE, attachment, FLUID, hostState), "fluid fill"),
            () -> assertEquals(expected.allowsFluidDrain(),
                behavior.allowsFluidDrain(SIDE, attachment, FLUID, hostState), "fluid drain")
        );
    }

    @Test void craftingIsPassiveAndPreservesAllOldStateUntilChisel() {
        var behavior = new CatalogAttachmentBehavior(CATALOG.get(CraftingCoverState.ID).orElseThrow());
        for (int mode = 0; mode <= 15; mode++) {
            var value = behavior.defaultAttachment()
                .withConfiguration(new AttachmentFields(java.util.Map.of("inverted", "1", "outward", "0")))
                .withState(new AttachmentFields(java.util.Map.of("signal", "+0013", "mode", "+00" + mode, "slot", "-032768")));
            var evaluation = behavior.evaluate(value, new AttachmentMetrics(0, 0, 0, 0, true, 15, 25));
            org.junit.jupiter.api.Assertions.assertSame(value, behavior.applyEvaluation(value, evaluation));
            assertFalse(behavior.interact(SIDE, value, AttachmentInteraction.use(8, 8, true)).handled());
            assertFalse(behavior.interact(SIDE, value, AttachmentInteraction.tool(new NamespacedId("gt6modern", "screwdriver"), 8, 8, false)).handled());
            assertHostlessAccess(behavior, value, AttachmentAccessPolicy.ALLOW_ALL);
            assertHostedAccess(behavior, value, AttachmentHostState.STOPPED, AttachmentAccessPolicy.ALLOW_ALL);
            assertEquals("+00" + mode, behavior.visualState(value).require("mode"));
            var changed = behavior.interact(SIDE, value, AttachmentInteraction.tool(new NamespacedId("gt6modern", "chisel"), 8, 8, false));
            assertTrue(changed.handled()); assertEquals((mode + 1) % 6, CraftingCoverState.design(changed.attachment()));
            assertEquals(value.configuration(), changed.attachment().configuration());
            assertEquals("+0013", changed.attachment().state().require("signal"));
            assertEquals("-032768", changed.attachment().state().require("slot"));
        }
    }

}
