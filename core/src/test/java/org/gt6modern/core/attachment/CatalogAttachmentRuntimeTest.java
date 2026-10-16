// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class CatalogAttachmentRuntimeTest {
    @Test
    void scaleFormulaPreservesLegacyEndpointsAndMiddleBands() {
        assertEquals(0, CatalogAttachmentRuntime.proportionalSignal(0, 100, false));
        assertEquals(15, CatalogAttachmentRuntime.proportionalSignal(100, 100, false));
        assertEquals(7, CatalogAttachmentRuntime.proportionalSignal(50, 100, false));
        assertEquals(8, CatalogAttachmentRuntime.proportionalSignal(50, 100, true));
    }

    @Test
    void moverUsesLegacyOncePerSecondPhaseAndConfiguredDirection() {
        AttachmentCatalogEntry pump = CompleteAttachmentCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.legacyClass().equals("CoverPump") && entry.parameterValue() == 250)
            .findFirst().orElseThrow();
        AttachmentMetrics active = new AttachmentMetrics(0, 1_000, 0, 0, true, 0, 25);
        AttachmentEvaluation evaluation = CatalogAttachmentRuntime.evaluate(
            pump, active, false, true
        );
        assertTrue(evaluation.activeThisTick());
        assertEquals(AttachmentTransferDirection.OUT_OF_HOST, evaluation.direction());
        assertEquals(250, evaluation.transferLimit());
        assertEquals(AttachmentRuntimeAction.TRANSFER_FLUID, evaluation.action());

        assertFalse(CatalogAttachmentRuntime.evaluate(
            pump, new AttachmentMetrics(0, 1_000, 0, 0, true, 0, 26), false, true
        ).activeThisTick());
        assertFalse(CatalogAttachmentRuntime.evaluate(
            pump, new AttachmentMetrics(0, 1_000, 0, 0, false, 0, 25), false, true
        ).activeThisTick());
    }

    @Test
    void conveyorsUseTheirOwnTimingAndControllersPreserveLegacyPredicates() {
        CompleteAttachmentCatalog catalog = CompleteAttachmentCatalog.loadDefault();
        AttachmentCatalogEntry conveyor = catalog.entries().stream()
            .filter(entry -> entry.legacyClass().equals("CoverConveyor")
                && entry.parameterValue() == 8)
            .findFirst().orElseThrow();
        AttachmentMetrics metrics = new AttachmentMetrics(
            0, 1, 0, 1, true, 15, 24,
            false, true, true, false, true, 3, 0, false, false
        );
        AttachmentEvaluation moved = CatalogAttachmentRuntime.evaluate(
            conveyor, metrics, false, true
        );
        assertTrue(moved.activeThisTick());
        assertEquals(64, moved.transferLimit());
        assertEquals(AttachmentRuntimeAction.TRANSFER_ITEM, moved.action());

        AttachmentCatalogEntry autoRedstone = catalog.entries().stream()
            .filter(entry -> entry.legacyClass().equals("CoverControllerAutoRedstone"))
            .findFirst().orElseThrow();
        assertEquals(Optional.of(true), CatalogAttachmentRuntime.evaluate(
            autoRedstone, metrics, false, false
        ).requestedHostOn());
        assertEquals(Optional.of(false), CatalogAttachmentRuntime.evaluate(
            autoRedstone,
            new AttachmentMetrics(
                0, 1, 0, 1, true, 0, 24,
                true, false, true, true, true, 0, 0, false, false
            ),
            false,
            false
        ).requestedHostOn());
    }

    @Test
    void everyConcreteLegacyClassHasAnExplicitRuntimeOrPassiveRole() {
        CompleteAttachmentCatalog catalog = CompleteAttachmentCatalog.loadDefault();
        AttachmentMetrics metrics = new AttachmentMetrics(
            1, 1, 1, 1, true, 7, 365,
            true, true, true, true, true, 6, 9, true, true
        );
        catalog.entries().forEach(entry -> {
            AttachmentEvaluation result = CatalogAttachmentRuntime.evaluate(
                entry, metrics, false, true
            );
            assertTrue(result.redstoneSignal() >= 0 && result.redstoneSignal() <= 15);
            assertTrue(result.selectedMode() >= 0 && result.selectedMode() <= 15);
        });
    }

    @Test void craftingNeverRequestsATickMenuTransferOrHostControl() {
        var entry = CompleteAttachmentCatalog.loadDefault().get(CraftingCoverState.ID).orElseThrow();
        for (boolean running : new boolean[]{false, true}) for (int mode = 0; mode <= 15; mode++) {
            var result = CatalogAttachmentRuntime.evaluate(entry,
                new AttachmentMetrics(9, 10, 2, 3, running, 15, 360).withSelectedMode(mode), true, false);
            assertFalse(result.activeThisTick()); assertEquals(AttachmentRuntimeAction.NONE, result.action());
            assertEquals(AttachmentTransferDirection.NONE, result.direction());
            assertEquals(0, result.transferLimit()); assertTrue(result.requestedHostOn().isEmpty());
        }
    }

}
