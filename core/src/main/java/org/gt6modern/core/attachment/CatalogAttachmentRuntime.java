// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;
import java.util.Optional;
import java.math.BigInteger;

/** Shared exact formulas and transfer cadence for data-driven legacy cover behaviors. */
public final class CatalogAttachmentRuntime {
    private CatalogAttachmentRuntime() {
    }

    public static AttachmentEvaluation evaluate(
        AttachmentCatalogEntry entry,
        AttachmentMetrics metrics,
        boolean inverted,
        boolean outward
    ) {
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(metrics, "metrics");
        String legacyClass = entry.legacyClass();
        int signal = switch (entry.kind()) {
            case SCALE_SENSOR -> scaleSignal(entry, metrics, inverted);
            case BOOLEAN_SENSOR -> booleanSignal(entry, metrics, inverted);
            case REDSTONE -> redstoneSignal(legacyClass, metrics, inverted);
            default -> 0;
        };
        Optional<Boolean> requestedHostOn = controllerState(entry, metrics, inverted);
        AttachmentRuntimeAction action = action(entry);
        boolean active = isActive(entry, metrics, action);
        long limit = active ? transferLimit(entry, action) : 0;
        int selectedMode = selectedMode(entry, metrics);
        int sourceSlot = legacyClass.equals("CoverRobotArm") && inverted ? metrics.selectedMode() : -1;
        int targetSlot = legacyClass.equals("CoverRobotArm") && !inverted ? metrics.selectedMode() : -1;
        return new AttachmentEvaluation(
            signal,
            active,
            active ? (outward ? AttachmentTransferDirection.OUT_OF_HOST
                : AttachmentTransferDirection.INTO_HOST) : AttachmentTransferDirection.NONE,
            limit,
            active ? action : AttachmentRuntimeAction.NONE,
            requestedHostOn,
            selectedMode,
            sourceSlot,
            targetSlot
        );
    }

    /** Legacy scale formula keeps endpoints at 0/15 and uses 1..14 between them. */
    public static int proportionalSignal(long current, long maximum, boolean inverted) {
        int signal;
        if (maximum <= 0 || current <= 0) {
            signal = 0;
        } else if (current >= maximum) {
            signal = 15;
        } else {
            long missing = maximum - current;
            long band = BigInteger.valueOf(missing).multiply(BigInteger.valueOf(14))
                .divide(BigInteger.valueOf(maximum)).longValueExact();
            signal = 14 - (int) Math.clamp(band, 0, 13);
        }
        return inverted ? 15 - signal : signal;
    }

    private static int scaleSignal(
        AttachmentCatalogEntry entry,
        AttachmentMetrics metrics,
        boolean inverted
    ) {
        boolean progress = entry.legacyClass().contains("Progress");
        return proportionalSignal(
            progress ? metrics.progress() : metrics.stored(),
            progress ? metrics.maximumProgress() : metrics.capacity(),
            inverted
        );
    }

    private static int booleanSignal(
        AttachmentCatalogEntry entry,
        AttachmentMetrics metrics,
        boolean inverted
    ) {
        String name = entry.legacyClass();
        boolean value;
        if (name.contains("RunningActively")) value = metrics.runningActively();
        else if (name.contains("RunningSuccessfully")) value = metrics.runningSuccessfully();
        else if (name.contains("RunningPassively")) value = metrics.runningPassively();
        else if (name.contains("RunningPossible")) value = metrics.runningPossible();
        else value = metrics.stored() > 0;
        if (inverted) value = !value;
        return value ? 15 : 0;
    }

    private static int redstoneSignal(
        String legacyClass,
        AttachmentMetrics metrics,
        boolean inverted
    ) {
        int signal = switch (legacyClass) {
            case "CoverRedstoneTorch" -> metrics.conductedRedstoneInput() > 0 ? 0 : 15;
            case "CoverRedstoneRepeater" -> metrics.conductedRedstoneInput() <= 0 ? 0 : 15;
            case "CoverRedstoneConductorOUT" -> metrics.conductedRedstoneInput();
            default -> metrics.redstoneInput();
        };
        return inverted ? 15 - signal : signal;
    }

    private static Optional<Boolean> controllerState(
        AttachmentCatalogEntry entry,
        AttachmentMetrics metrics,
        boolean inverted
    ) {
        if (entry.kind() != AttachmentKind.CONTROLLER) return Optional.empty();
        boolean state = switch (entry.legacyClass()) {
            case "CoverControllerAuto" -> metrics.runningPossible() || metrics.runningActively();
            case "CoverControllerAutoRedstone" ->
                (metrics.runningActively() && !metrics.runningSuccessfully())
                    || ((metrics.redstoneInput() > 0) != inverted);
            case "CoverControllerAutoTimer" -> metrics.runningActively()
                || Math.floorMod(metrics.worldTime(), Math.max(11, entry.parameterValue()))
                    >= Math.max(11, entry.parameterValue()) - 10;
            case "CoverControllerDisplay" -> metrics.switchedOn();
            case "CoverControllerRedstone" -> (metrics.redstoneInput() > 0) != inverted;
            default -> (metrics.redstoneInput() > 0) != inverted;
        };
        return Optional.of(state);
    }

    private static AttachmentRuntimeAction action(AttachmentCatalogEntry entry) {
        if (PressureValveCoverProfile.find(entry.id()).isPresent() || DrainCoverProfile.find(entry.id()).isPresent()
                || CraftingCoverState.isCrafting(entry.id())) return AttachmentRuntimeAction.NONE;
        return switch (entry.legacyClass()) {
            case "CoverPump" -> AttachmentRuntimeAction.TRANSFER_FLUID;
            case "CoverConveyor", "CoverRobotArm" -> AttachmentRuntimeAction.TRANSFER_ITEM;
            case "CoverRetrieverItem" -> AttachmentRuntimeAction.RETRIEVE_ITEM;
            case "CoverPressureValve" -> AttachmentRuntimeAction.RELEASE_PRESSURE;
            case "CoverVent" -> AttachmentRuntimeAction.COLLECT_AIR;
            case "CoverDrain" -> AttachmentRuntimeAction.DRAIN_WORLD_FLUID;
            case "CoverRedstoneConductorOUT" -> AttachmentRuntimeAction.FORWARD_REDSTONE;
            default -> entry.kind() == AttachmentKind.LOGISTICS_BUS
                || entry.kind() == AttachmentKind.LOGISTICS_DISPLAY
                    ? AttachmentRuntimeAction.LOGISTICS : AttachmentRuntimeAction.NONE;
        };
    }

    private static boolean isActive(
        AttachmentCatalogEntry entry,
        AttachmentMetrics metrics,
        AttachmentRuntimeAction action
    ) {
        if (action == AttachmentRuntimeAction.NONE) return false;
        if (!metrics.running() && action != AttachmentRuntimeAction.FORWARD_REDSTONE
                && action != AttachmentRuntimeAction.OPEN_CRAFTING) return false;
        return switch (action) {
            case TRANSFER_FLUID -> Math.floorMod(metrics.worldTime(), 20) == 5;
            case TRANSFER_ITEM -> Math.floorMod(
                metrics.worldTime(), Math.max(1, entry.parameterValue())
            ) == 0;
            case RETRIEVE_ITEM -> Math.floorMod(metrics.worldTime(), 20) == 15;
            case RELEASE_PRESSURE -> metrics.capacity() > 0 && metrics.stored() >= metrics.capacity()
                && metrics.worldTime() > 2;
            case COLLECT_AIR -> metrics.exposedToAir()
                && Math.floorMod(metrics.worldTime(), 360) == 30;
            case DRAIN_WORLD_FLUID -> Math.floorMod(metrics.worldTime(), 20) == 5
                || (metrics.raining() && Math.floorMod(metrics.worldTime(), 100) == 10);
            default -> true;
        };
    }

    private static long transferLimit(
        AttachmentCatalogEntry entry,
        AttachmentRuntimeAction action
    ) {
        return switch (action) {
            case TRANSFER_FLUID -> Math.max(1, entry.parameterValue());
            case TRANSFER_ITEM, RETRIEVE_ITEM -> 64;
            case COLLECT_AIR -> 256_000;
            case DRAIN_WORLD_FLUID -> 16_000;
            default -> 0;
        };
    }

    private static int selectedMode(AttachmentCatalogEntry entry, AttachmentMetrics metrics) {
        return switch (entry.legacyClass()) {
            case "CoverSelectorRedstone" -> metrics.redstoneInput();
            case "CoverSelectorTag" -> metrics.selectedMode();
            case "CoverSelectorManual", "CoverSelectorButtonPanel" -> metrics.selectedMode();
            default -> metrics.selectedMode();
        };
    }
}
