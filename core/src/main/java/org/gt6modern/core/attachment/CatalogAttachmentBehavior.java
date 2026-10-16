// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Generic behavior shell for catalog covers; hosts invoke {@link #evaluate} each tick. */
public final class CatalogAttachmentBehavior implements AttachmentBehavior {
    private static final NamespacedId MODE_CHANGED = new NamespacedId(
        "gt6modern", "cover/catalog_mode_changed"
    );
    /** Stable tool identity for the real screwdriver used by the Redstone Machine Switch. */
    public static final NamespacedId SCREWDRIVER_TOOL = new NamespacedId(
        "gt6modern", "screwdriver"
    );
    private static final String REDSTONE_MACHINE_SWITCH_CLASS = "CoverControllerRedstone";
    private static final String COVER_SCALE_PROGRESS_CLASS = "CoverScaleProgress";
    private static final String CUTTER_TOOL = "cutter";
    private static final String MAGNIFIER_TOOL = "magnifyingglass";
    private static final String INVERTED = "inverted";
    private static final String OUTWARD = "outward";
    private static final String SIGNAL = "signal";
    private static final String MODE = "mode";
    private static final String SLOT = "slot";
    private static final String SELECTOR_SCHEMA = "selector_schema";
    private static final String BUTTON_VALUE = "button_value";
    private static final String BUTTON_DESIGN = "button_design";
    private static final java.util.Set<String> LEGACY_STATE_KEYS = java.util.Set.of(SIGNAL, MODE, SLOT);
    private static final java.util.Set<String> BUTTON_STATE_KEYS = java.util.Set.of(
        SIGNAL, MODE, SLOT, SELECTOR_SCHEMA, BUTTON_VALUE, BUTTON_DESIGN
    );
    private final AttachmentCatalogEntry definition;

    public CatalogAttachmentBehavior(AttachmentCatalogEntry definition) {
        this.definition = Objects.requireNonNull(definition, "definition");
    }

    public AttachmentCatalogEntry definition() { return definition; }
    @Override public AttachmentId id() { return definition.id(); }

    /** True only for the pinned legacy progress scale identity (CoverScaleProgress). */
    public boolean isProgressScale() {
        return definition.legacyClass().equals(COVER_SCALE_PROGRESS_CLASS);
    }

    /**
     * Raw weak proportional signal as stored by the legacy progress scale tick.
     * Parses the stored signal directly; when inverted, returns 15 - raw.
     */
    public int progressScaleWeakSignal(SideAttachment attachment) {
        SideAttachment checked = validate(attachment);
        int raw = Integer.parseInt(checked.state().require(SIGNAL));
        return inverted(checked) ? 15 - raw : raw;
    }

    /**
     * Raw strong proportional signal: weak signal when mode bit0 is set, otherwise 0.
     */
    public int progressScaleStrongSignal(SideAttachment attachment) {
        SideAttachment checked = validate(attachment);
        return strong(checked) ? progressScaleWeakSignal(checked) : 0;
    }

    @Override
    public SideAttachment defaultAttachment() {
        if (RetrieverCoverState.isRetriever(id())) return RetrieverCoverState.fresh(id());
        if (definition.legacyClass().equals("CoverSelectorButtonPanel")) {
            return new SideAttachment(
                id(), new AttachmentFields(Map.of(INVERTED, "0", OUTWARD, "1")),
                new AttachmentFields(Map.of(
                    SIGNAL, "0", MODE, "0", SLOT, "-1",
                    SELECTOR_SCHEMA, "1", BUTTON_VALUE, "0", BUTTON_DESIGN, "0"
                ))
            );
        }
        return new SideAttachment(
            id(), new AttachmentFields(Map.of(INVERTED, "0", OUTWARD, "1")),
            new AttachmentFields(Map.of(SIGNAL, "0", MODE, "0", SLOT, RobotArmCoverProfile.find(id()).isPresent() ? "0" : "-1"))
        );
    }

    @Override
    public SideAttachment validate(SideAttachment attachment) {
        if (RetrieverCoverState.isRetriever(id())) return RetrieverCoverState.validate(attachment);
        if (!id().equals(attachment.id()) || attachment.configuration().values().size() != 2) {
            throw new IllegalArgumentException("Invalid catalog attachment state: " + id());
        }
        boolean button = definition.legacyClass().equals("CoverSelectorButtonPanel");
        int stateSize = attachment.state().values().size();
        if (button) {
            if (stateSize == 3) {
                // legacy old3 state: exactly the three legacy keys, no new schema fields.
                if (!attachment.state().values().keySet().equals(LEGACY_STATE_KEYS)) {
                    throw new IllegalArgumentException("Invalid catalog attachment state: " + id());
                }
            } else if (stateSize == 6) {
                if (!attachment.state().values().keySet().equals(BUTTON_STATE_KEYS)) {
                    throw new IllegalArgumentException("Invalid catalog attachment state: " + id());
                }
                requireExactInt(attachment, SELECTOR_SCHEMA, 1, 1);
                requireExactInt(attachment, BUTTON_VALUE, 0, 10);
                requireExactInt(attachment, BUTTON_DESIGN, 0, 7);
            } else {
                throw new IllegalArgumentException("Invalid catalog attachment state: " + id());
            }
        } else if (stateSize != 3) {
            throw new IllegalArgumentException("Invalid catalog attachment state: " + id());
        }
        binary(attachment.configuration().require(INVERTED));
        binary(attachment.configuration().require(OUTWARD));
        int signal = Integer.parseInt(attachment.state().require(SIGNAL));
        if (signal < 0 || signal > 15) throw new IllegalArgumentException("Invalid cover signal");
        int mode = Integer.parseInt(attachment.state().require(MODE));
        int slot = Integer.parseInt(attachment.state().require(SLOT));
        if (mode < 0 || mode > 15 || slot < -32_768 || slot > 32_767) {
            throw new IllegalArgumentException("Invalid catalog cover mode/slot");
        }
        return attachment;
    }

    private static void requireExactInt(SideAttachment attachment, String key, int min, int max) {
        int value = Integer.parseInt(attachment.state().require(key));
        if (value < min || value > max) {
            throw new IllegalArgumentException("Invalid catalog cover field " + key + ": " + value);
        }
    }

    public AttachmentEvaluation evaluate(SideAttachment attachment, AttachmentMetrics metrics) {
        validate(attachment);
        if (isProgressScale()) {
            return CatalogAttachmentRuntime.evaluate(
                definition, metrics.withSelectedMode(mode(attachment)), false, outward(attachment)
            );
        }
        return CatalogAttachmentRuntime.evaluate(
            definition, metrics.withSelectedMode(mode(attachment)),
            binary(attachment.configuration().require(INVERTED)),
            binary(attachment.configuration().require(OUTWARD))
        );
    }

    public int mode(SideAttachment attachment) {
        return Integer.parseInt(validate(attachment).state().require(MODE));
    }

    public int slot(SideAttachment attachment) {
        return Integer.parseInt(validate(attachment).state().require(SLOT));
    }

    public SideAttachment withOutward(SideAttachment attachment, boolean outward) {
        return validate(attachment).withConfiguration(
            attachment.configuration().with(OUTWARD, outward ? "1" : "0")
        );
    }

    /** True when mode bit0 is set (strong output) for the progress scale, false otherwise. */
    public boolean strong(SideAttachment attachment) {
        return (mode(attachment) & 0b1) != 0;
    }

    public boolean inverted(SideAttachment attachment) {
        return binary(validate(attachment).configuration().require(INVERTED));
    }

    public boolean outward(SideAttachment attachment) {
        return binary(validate(attachment).configuration().require(OUTWARD));
    }

    @Override
    public AttachmentInteractionResult interact(
        AttachmentSide side,
        SideAttachment attachment,
        AttachmentInteraction interaction
    ) {
        validate(attachment);
        if (CraftingCoverState.isCrafting(id())) {
            if (interaction.action() == AttachmentInteractionAction.TOOL
                    && interaction.toolId().orElseThrow().equals(new NamespacedId("gt6modern", "chisel"))) {
                return AttachmentInteractionResult.handled(CraftingCoverState.cycle(attachment), MODE_CHANGED);
            }
            // Menus and paid removal are authoritative platform interactions, never a tick action.
            return AttachmentInteractionResult.ignored(attachment);
        }
        if (VentCoverProfile.find(id()).isPresent() || PressureValveCoverProfile.find(id()).isPresent() || DrainCoverProfile.find(id()).isPresent()) return AttachmentInteractionResult.ignored(attachment);
        // Robot Arm tools require host-specific pipe/slot validation and paid platform handling.
        if (RobotArmCoverProfile.find(id()).isPresent() || RetrieverCoverState.isRetriever(id())) return AttachmentInteractionResult.ignored(attachment);
        if (ConveyorCoverProfile.find(id()).isPresent() || PumpCoverProfile.find(id()).isPresent()) {
            if (interaction.action() == AttachmentInteractionAction.TOOL
                    && interaction.toolId().orElseThrow().equals(SCREWDRIVER_TOOL)) {
                // Host-specific item-pipe locking and payment are platform responsibilities.
                return AttachmentInteractionResult.handled(
                    withOutward(attachment, !outward(attachment)), MODE_CHANGED
                );
            }
            return AttachmentInteractionResult.ignored(attachment);
        }
        if (definition.legacyClass().equals(REDSTONE_MACHINE_SWITCH_CLASS)) {
            if (interaction.action() == AttachmentInteractionAction.TOOL
                    && interaction.toolId().orElseThrow().equals(SCREWDRIVER_TOOL)) {
                boolean next = !binary(attachment.configuration().require(INVERTED));
                return AttachmentInteractionResult.handled(
                    attachment.withConfiguration(attachment.configuration().with(
                        INVERTED, next ? "1" : "0"
                    )),
                    MODE_CHANGED
                );
            }
            return AttachmentInteractionResult.ignored(attachment);
        }
        if (isProgressScale()) {
            return interactProgressScale(attachment, interaction);
        }
        if (SelectorAttachmentLogic.supports(definition)) {
            // Core compatibility path: host mode is the current stored mode and stopped is false.
            // The platform component supplies real host mode/stopped by calling the utility directly.
            SelectorAttachmentLogic.Result result = SelectorAttachmentLogic.interact(
                definition, attachment, interaction, mode(attachment), false
            );
            if (!result.handled()) {
                return AttachmentInteractionResult.ignored(result.attachment());
            }
            return AttachmentInteractionResult.handled(result.attachment(), MODE_CHANGED);
        }
        if (interaction.action() != AttachmentInteractionAction.USE) {
            return AttachmentInteractionResult.ignored(attachment);
        }
        String field = interaction.sneaking() ? INVERTED : OUTWARD;
        boolean next = !binary(attachment.configuration().require(field));
        return AttachmentInteractionResult.handled(
            attachment.withConfiguration(attachment.configuration().with(
                field, next ? "1" : "0"
            )),
            MODE_CHANGED
        );
    }

    private AttachmentInteractionResult interactProgressScale(
        SideAttachment attachment,
        AttachmentInteraction interaction
    ) {
        if (interaction.action() != AttachmentInteractionAction.TOOL) {
            return AttachmentInteractionResult.ignored(attachment);
        }
        NamespacedId tool = interaction.toolId().orElseThrow();
        if (tool.equals(new NamespacedId("gt6modern", CUTTER_TOOL))) {
            int mode = mode(attachment) ^ 0b1;
            return AttachmentInteractionResult.handled(
                withMode(attachment, mode), MODE_CHANGED
            );
        }
        if (tool.equals(SCREWDRIVER_TOOL)) {
            boolean next = !binary(attachment.configuration().require(INVERTED));
            return AttachmentInteractionResult.handled(
                attachment.withConfiguration(attachment.configuration().with(
                    INVERTED, next ? "1" : "0"
                )),
                MODE_CHANGED
            );
        }
        if (tool.equals(new NamespacedId("gt6modern", MAGNIFIER_TOOL))) {
            return AttachmentInteractionResult.handled(attachment, MODE_CHANGED);
        }
        return AttachmentInteractionResult.ignored(attachment);
    }

    private SideAttachment withMode(SideAttachment attachment, int mode) {
        return attachment.withState(attachment.state().with(MODE, Integer.toString(mode)));
    }

    public SideAttachment applyEvaluation(SideAttachment attachment, AttachmentEvaluation evaluation) {
        validate(attachment);
        if (CraftingCoverState.isCrafting(id())) return attachment;
        AttachmentFields state = attachment.state()
            .with(SIGNAL, Integer.toString(evaluation.redstoneSignal()))
            .with(MODE, Integer.toString(evaluation.selectedMode()));
        return attachment.withState(state);
    }

    @Override
    public AttachmentAccessPolicy accessPolicy(
        AttachmentSide side,
        SideAttachment attachment
    ) {
        validate(attachment);
        if (VentCoverProfile.find(id()).isPresent() || PressureValveCoverProfile.find(id()).isPresent() || DrainCoverProfile.find(id()).isPresent()) return AttachmentAccessPolicy.ALLOW_ALL;
        boolean outward = outward(attachment);
        if (definition.legacyClass().equals("CoverRetrieverItem")) {
            return new AttachmentAccessPolicy(true, false, false, true, true);
        }
        if (definition.legacyClass().equals("CoverPressureValve")
                || definition.kind() == AttachmentKind.LOGISTICS_BUS
                || definition.kind() == AttachmentKind.LOGISTICS_DISPLAY) {
            return new AttachmentAccessPolicy(false, true, true, true, true);
        }
        if (definition.kind() == AttachmentKind.ITEM_MOVER) {
            return new AttachmentAccessPolicy(
                true, !outward, outward, true, true
            );
        }
        if (definition.kind() == AttachmentKind.FLUID_MOVER) {
            return new AttachmentAccessPolicy(
                true, true, true, !outward, outward
            );
        }
        return AttachmentAccessPolicy.ALLOW_ALL;
    }

    @Override
    public Optional<Boolean> controlledMachineOn(
        AttachmentSide side,
        SideAttachment attachment,
        int incomingSignal
    ) {
        validate(attachment);
        if (!definition.legacyClass().equals(REDSTONE_MACHINE_SWITCH_CLASS)) {
            return Optional.empty();
        }
        if (incomingSignal < 0 || incomingSignal > 15) {
            throw new IllegalArgumentException(
                "Incoming Redstone Machine Switch signal outside 0..15: " + incomingSignal
            );
        }
        boolean inverted = binary(attachment.configuration().require(INVERTED));
        return Optional.of((incomingSignal > 0) != inverted);
    }

    @Override
    public AttachmentFields visualState(SideAttachment attachment) {
        SideAttachment checked = validate(attachment);
        if (RetrieverCoverState.isRetriever(id())) return AttachmentFields.of("inverted", checked.configuration().require(INVERTED));
        if (ConveyorCoverProfile.find(id()).isPresent() || PumpCoverProfile.find(id()).isPresent()
                || RobotArmCoverProfile.find(id()).isPresent()) {
            return new AttachmentFields(Map.of(OUTWARD, checked.configuration().require(OUTWARD)));
        }
        if (definition.legacyClass().equals("CoverSelectorButtonPanel")) {
            String design = checked.state().values().containsKey(BUTTON_DESIGN)
                ? checked.state().require(BUTTON_DESIGN) : "0";
            return new AttachmentFields(Map.of(
                SIGNAL, checked.state().require(SIGNAL),
                MODE, checked.state().require(MODE),
                BUTTON_DESIGN, design
            ));
        }
        if (isProgressScale()) {
            return new AttachmentFields(Map.of(
                SIGNAL, checked.state().require(SIGNAL),
                MODE, checked.state().require(MODE),
                INVERTED, checked.configuration().require(INVERTED)
            ));
        }
        return new AttachmentFields(Map.of(
            SIGNAL, checked.state().require(SIGNAL),
            MODE, checked.state().require(MODE)
        ));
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

    private static boolean binary(String value) {
        if (value.equals("0")) return false;
        if (value.equals("1")) return true;
        throw new IllegalArgumentException("Cover boolean must be 0 or 1: " + value);
    }
}
