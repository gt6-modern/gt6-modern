// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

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
}
