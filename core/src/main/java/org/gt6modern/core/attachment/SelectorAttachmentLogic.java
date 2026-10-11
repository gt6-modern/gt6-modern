// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;
import java.util.OptionalInt;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Pure source behavior for the four B04 selector covers. Holds no authoritative host state;
 * host mode is passed in and requested host changes are returned as {@link Result#requestedMode()}.
 */
public final class SelectorAttachmentLogic {
    public enum Event { PLACED, LOADED, BLOCK_UPDATE, PRE_TICK, POST_TICK }

    public record Result(SideAttachment attachment, OptionalInt requestedMode, boolean handled) {
        public Result {
            Objects.requireNonNull(attachment, "attachment");
            Objects.requireNonNull(requestedMode, "requestedMode");
        }
    }

    private static final String CLASS_REDSTONE = "CoverSelectorRedstone";
    private static final String CLASS_TAG = "CoverSelectorTag";
    private static final String CLASS_MANUAL = "CoverSelectorManual";
    private static final String CLASS_BUTTON = "CoverSelectorButtonPanel";

    private static final String SIGNAL = "signal";
    private static final String MODE = "mode";
    private static final String SLOT = "slot";
    private static final String SELECTOR_SCHEMA = "selector_schema";
    private static final String BUTTON_VALUE = "button_value";
    private static final String BUTTON_DESIGN = "button_design";
    private static final NamespacedId CHISEL_TOOL = new NamespacedId("gt6modern", "chisel");

    private SelectorAttachmentLogic() {}

    public static boolean supports(AttachmentCatalogEntry definition) {
        Objects.requireNonNull(definition, "definition");
        String legacy = definition.legacyClass();
        return legacy.equals(CLASS_REDSTONE)
            || legacy.equals(CLASS_TAG)
            || legacy.equals(CLASS_MANUAL)
            || legacy.equals(CLASS_BUTTON);
    }

    public static Result onEvent(
        AttachmentCatalogEntry definition,
        SideAttachment attachment,
        Event event,
        int hostMode,
        int incomingSignal,
        boolean stopped
    ) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(attachment, "attachment");
        Objects.requireNonNull(event, "event");
        requireSupport(definition);
        requireHostMode(hostMode);
        requireSignal(incomingSignal);
        if (!attachment.id().equals(definition.id())) {
            throw new IllegalArgumentException("Attachment does not match definition: " + definition.id());
        }
        String legacy = definition.legacyClass();
        switch (legacy) {
            case CLASS_REDSTONE:
                return redstoneEvent(attachment, event, incomingSignal, stopped);
            case CLASS_TAG:
                return tagEvent(definition, attachment, event, stopped);
            case CLASS_MANUAL:
                return visualSelectorEvent(attachment, event, hostMode, stopped);
            case CLASS_BUTTON:
                return buttonEvent(attachment, event, hostMode, stopped);
            default:
                throw new IllegalArgumentException("Unsupported selector: " + legacy);
        }
    }

    public static Result interact(
        AttachmentCatalogEntry definition,
        SideAttachment attachment,
        AttachmentInteraction interaction,
        int hostMode,
        boolean stopped
    ) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(attachment, "attachment");
        Objects.requireNonNull(interaction, "interaction");
        requireSupport(definition);
        requireHostMode(hostMode);
        if (!attachment.id().equals(definition.id())) {
            throw new IllegalArgumentException("Attachment does not match definition: " + definition.id());
        }
        String legacy = definition.legacyClass();
        if (legacy.equals(CLASS_MANUAL)) {
            return manualInteract(attachment, interaction, stopped);
        }
        if (legacy.equals(CLASS_BUTTON)) {
            return buttonInteract(attachment, interaction, stopped);
        }
        return new Result(attachment, OptionalInt.empty(), false);
    }

    public static int buttonValue(SideAttachment attachment) {
        AttachmentFields state = requireState(attachment);
        if (!state.values().containsKey(BUTTON_VALUE)) {
            return 0;
        }
        return Integer.parseInt(state.require(BUTTON_VALUE));
    }

    public static int buttonDesign(SideAttachment attachment) {
        AttachmentFields state = requireState(attachment);
        if (!state.values().containsKey(BUTTON_DESIGN)) {
            return 0;
        }
        return Integer.parseInt(state.require(BUTTON_DESIGN));
    }

    // ---- per-class source phases ----

    private static Result redstoneEvent(SideAttachment attachment, Event event, int incomingSignal, boolean stopped) {
        switch (event) {
            case PLACED:
                // onCoverPlaced: set own visual mode and host mode from incoming only when not stopped.
                if (stopped) return noCommand(attachment);
                return command(withStoredMode(attachment, incomingSignal), incomingSignal);
            case LOADED:
                // onCoverLoaded: always set host mode from incoming; leave stored visual alone.
                return command(attachment, incomingSignal);
            case BLOCK_UPDATE:
                // onBlockUpdate: set own visual mode and host mode from incoming only when not stopped.
                if (stopped) return noCommand(attachment);
                return command(withStoredMode(attachment, incomingSignal), incomingSignal);
            default:
                return noCommand(attachment);
        }
    }

    private static Result tagEvent(AttachmentCatalogEntry definition, SideAttachment attachment, Event event, boolean stopped) {
        int tagMode = selectionMode(attachment, definition);
        switch (event) {
            case PLACED:
                // onCoverPlaced: set host mode to fixed tag parameter regardless of stopped.
                return command(attachment, tagMode);
            case LOADED:
                // onCoverLoaded: set host mode to fixed tag parameter regardless of stopped.
                return command(attachment, tagMode);
            case PRE_TICK:
                // onTickPre (server side): set host mode to fixed tag parameter regardless of stopped.
                return command(attachment, tagMode);
            default:
                return noCommand(attachment);
        }
    }

    private static Result visualSelectorEvent(SideAttachment attachment, Event event, int hostMode, boolean stopped) {
        switch (event) {
            case PLACED:
                // onCoverPlaced: synchronize own visual mode from host, no host command.
                return syncStoredMode(attachment, hostMode);
            case LOADED:
                // onCoverLoaded: request the saved visual mode (must equal own mode).
                return storedModeCommand(attachment);
            case BLOCK_UPDATE:
                // onBlockUpdate: synchronize own visual mode from host when not stopped.
                if (stopped) return noCommand(attachment);
                return syncStoredMode(attachment, hostMode);
            default:
                return noCommand(attachment);
        }
    }

    private static Result buttonEvent(SideAttachment attachment, Event event, int hostMode, boolean stopped) {
        switch (event) {
            case PLACED:
                // onCoverPlaced: synchronize own visual mode from host, no host command.
                return syncStoredMode(attachment, hostMode);
            case LOADED:
                // onCoverLoaded: request the saved visual mode.
                return storedModeCommand(attachment);
            case BLOCK_UPDATE:
                // onBlockUpdate: synchronize own visual mode from host when not stopped.
                if (stopped) return noCommand(attachment);
                return syncStoredMode(attachment, hostMode);
            case POST_TICK:
                return buttonPostTick(attachment, hostMode, stopped);
            default:
                return noCommand(attachment);
        }
    }

    private static Result buttonPostTick(SideAttachment attachment, int hostMode, boolean stopped) {
        if (stopped) return noCommand(attachment);
        int value = buttonValue(attachment);
        // visual reflects current host (or reset 0) with no host command in the no-value branch.
        if (value > 1) {
            int next = value - 1;
            SideAttachment updated = withButtonValue(attachment, next);
            if (next == 1) {
                // newly reaches 1: request reset 0; visual reflects reset 0.
                SideAttachment visual = withStoredMode(updated, 0);
                return command(visual, 0);
            }
            return new Result(visualize(updated, hostMode), OptionalInt.empty(), true);
        }
        return new Result(visualize(attachment, hostMode), OptionalInt.empty(), true);
    }

    private static Result manualInteract(SideAttachment attachment, AttachmentInteraction interaction, boolean stopped) {
        if (stopped) return noCommand(attachment);
        if (interaction.action() != AttachmentInteractionAction.USE) return noCommand(attachment);
        int current = storedMode(attachment);
        int next = clickedMode(current, interaction.faceU(), interaction.faceV());
        if (next == current) return noCommand(attachment);
        // own visual mode drives; host command requests the same value.
        return command(withStoredMode(attachment, next), next);
    }

    private static Result buttonInteract(SideAttachment attachment, AttachmentInteraction interaction, boolean stopped) {
        if (interaction.action() == AttachmentInteractionAction.TOOL) {
            // tool paths are independent of stopped.
            if (interaction.toolId().orElseThrow().equals(CatalogAttachmentBehavior.SCREWDRIVER_TOOL)) {
                int value = buttonValue(attachment) > 0 ? 0 : 1;
                return new Result(
                    withButtonValue(attachment, value), OptionalInt.empty(), true
                );
            }
            if (interaction.toolId().orElseThrow().equals(CHISEL_TOOL)) {
                SideAttachment state = migrateButtonState(attachment);
                int design = (buttonDesign(state) + 1) % 8;
                return new Result(
                    withButtonDesign(state, design), OptionalInt.empty(), true
                );
            }
            return noCommand(attachment);
        }
        if (interaction.action() != AttachmentInteractionAction.USE) return noCommand(attachment);
        if (stopped) return noCommand(attachment);
        int next = Math.clamp(
            interaction.faceU() / 4 + (interaction.faceV() / 4) * 4, 0, 15
        );
        int value = buttonValue(attachment) > 0 ? 10 : 0;
        SideAttachment pressed = withButtonValue(attachment, value);
        return command(withStoredMode(pressed, next), next);
    }

    // ---- helpers ----

    private static Result command(SideAttachment attachment, int requestedMode) {
        return new Result(attachment, OptionalInt.of(requestedMode), true);
    }

    private static Result noCommand(SideAttachment attachment) {
        return new Result(attachment, OptionalInt.empty(), false);
    }

    private static Result storedModeCommand(SideAttachment attachment) {
        return command(attachment, storedMode(attachment));
    }

    private static Result syncStoredMode(SideAttachment attachment, int hostMode) {
        return new Result(withStoredMode(attachment, hostMode), OptionalInt.empty(), true);
    }

    private static SideAttachment visualize(SideAttachment attachment, int hostMode) {
        return withStoredMode(attachment, hostMode);
    }

    private static int selectionMode(SideAttachment attachment, AttachmentCatalogEntry definition) {
        // Fixed configuration comes from the installed IntegratedCircuit component.
        // Legacy behavior-only/default saves carry mode 0 and remain compatible.
        return storedMode(attachment);
    }

    private static int storedMode(SideAttachment attachment) {
        return Integer.parseInt(requireState(attachment).require(MODE));
    }

    private static SideAttachment withStoredMode(SideAttachment attachment, int mode) {
        return attachment.withState(requireState(attachment).with(MODE, Integer.toString(mode)));
    }

    private static SideAttachment withButtonValue(SideAttachment attachment, int value) {
        AttachmentFields state = requireState(attachment);
        if (!state.values().containsKey(BUTTON_VALUE)
                || !state.values().containsKey(SELECTOR_SCHEMA)
                || !state.values().containsKey(BUTTON_DESIGN)) {
            state = migrateButtonState(state);
        }
        return attachment.withState(state.with(BUTTON_VALUE, Integer.toString(value)));
    }

    private static SideAttachment withButtonDesign(SideAttachment attachment, int design) {
        AttachmentFields state = requireState(attachment);
        if (!state.values().containsKey(BUTTON_VALUE)
                || !state.values().containsKey(SELECTOR_SCHEMA)
                || !state.values().containsKey(BUTTON_DESIGN)) {
            state = migrateButtonState(state);
        }
        return attachment.withState(state.with(BUTTON_DESIGN, Integer.toString(design)));
    }

    private static SideAttachment migrateButtonState(SideAttachment attachment) {
        return attachment.withState(migrateButtonState(requireState(attachment)));
    }

    private static AttachmentFields migrateButtonState(AttachmentFields state) {
        AttachmentFields result = state;
        if (!result.values().containsKey(SELECTOR_SCHEMA)) {
            result = result.with(SELECTOR_SCHEMA, "1");
        }
        if (!result.values().containsKey(BUTTON_VALUE)) {
            result = result.with(BUTTON_VALUE, "0");
        }
        if (!result.values().containsKey(BUTTON_DESIGN)) {
            result = result.with(BUTTON_DESIGN, "0");
        }
        return result;
    }

    private static AttachmentFields requireState(SideAttachment attachment) {
        Objects.requireNonNull(attachment, "attachment");
        return attachment.state();
    }

    private static void requireSupport(AttachmentCatalogEntry definition) {
        if (!supports(definition)) {
            throw new IllegalArgumentException("Not a B04 selector cover: " + definition.legacyClass());
        }
    }

    private static void requireHostMode(int hostMode) {
        if (hostMode < 0 || hostMode > 15) {
            throw new IllegalArgumentException("Host mode must be within 0..15: " + hostMode);
        }
    }

    private static void requireSignal(int incomingSignal) {
        if (incomingSignal < 0 || incomingSignal > 15) {
            throw new IllegalArgumentException("Incoming signal must be within 0..15: " + incomingSignal);
        }
    }

    private static int clickedMode(int current, int faceU, int faceV) {
        if (faceV >= 1 && faceV <= 4) {
            if (faceU >= 1 && faceU <= 4) return current == 0 ? 15 : current - 1;
            if (faceU >= 12 && faceU <= 15) return current == 15 ? 0 : current + 1;
        }
        if (faceV >= 9 && faceV <= 12 && faceU >= 2 && faceU <= 14) {
            int bit = faceU <= 5 ? 8 : faceU <= 8 ? 4 : faceU <= 11 ? 2 : 1;
            return current ^ bit;
        }
        return current;
    }
}
