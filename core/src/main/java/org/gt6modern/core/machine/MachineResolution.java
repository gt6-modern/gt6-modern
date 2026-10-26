// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/**
 * Terminal disposition of a generated machine catalogue row.
 *
 * <p>The catalogue generator writes a free-form {@code resolution} string per row
 * ({@link MachineCatalogEntry#resolution()}). Until now nothing read it, so a row could be
 * marked "do not port" and still be registered as a placeable block — that was the #496
 * root cause. This enum is the single place where those strings become a decision the
 * registration and datagen paths actually consume.</p>
 *
 * <p>Unknown values are deliberately <em>not</em> treated as "fine to register": see
 * {@link #of(String)}. A new generator vocabulary has to be classified here on purpose,
 * otherwise registration fails closed.</p>
 */
public enum MachineResolution {
    /** Delivered as a modern machine: registered, given a BlockEntity, given assets. */
    MIGRATED(true),

    /** Represented by a modern subsystem rather than a concrete block identity. */
    MODERN_REPLACEMENT(false),

    /** Superseded by another catalogue row; not registered under this identity. */
    CANONICAL_ALIAS(false),

    /**
     * A legacy external-mod compatibility row that GT6-M deliberately does not port
     * (D188): BuildCraft {@code ILaserTarget}, CoFH Redstone Flux. The catalogue row stays
     * as migration evidence and keeps its historical art, but no block, item, BlockEntity
     * or generated resource may exist for it.
     */
    DROP_PENDING(false),

    /** Deliberately omitted, recorded against a decision. Not registered. */
    INTENTIONAL_DROP(false),

    /**
     * Historical generator vocabulary for the same terminal "not ported" case as
     * {@link #DROP_PENDING}. Kept so ledgers written before the rename still parse; both
     * values are non-registering.
     *
     * <p><strong>This is a terminal refusal, not a TODO.</strong> The name reads like "we
     * will do compatibility in Phase 13", which is the opposite of what it means. B12
     * compatibility is a separate future effort targeting the MC 1.21 ecosystem and has
     * nothing to do with the 1.7.10 external-mod surface this value describes. The
     * generator emits {@link #DROP_PENDING} for new rows; this spelling survives only so
     * older ledgers keep parsing. Renaming it outright is tracked as follow-up work in
     * #497, because the value appears in committed migration artifacts.</p>
     */
    PHASE_13_COMPAT(false);

    private final boolean modernRegistrationEligible;

    MachineResolution(boolean modernRegistrationEligible) {
        this.modernRegistrationEligible = modernRegistrationEligible;
    }

    /**
     * Whether a row with this disposition is delivered as a modern machine block.
     *
     * <p>This is the single predicate the block/item registration paths and the asset
     * datagen consume. It is intentionally independent of
     * {@link MachineFamily#isModernRegistrationEligible()}: the family answers "what kind
     * of machine is this", the resolution answers "did we decide to deliver it". Both must
     * agree for a row to be registered, and a mismatch is a defect in the generator.
     */
    public boolean isModernRegistrationEligible() {
        return modernRegistrationEligible;
    }

    /**
     * Parses a generated {@code resolution} string.
     *
     * <p>Fails closed: a blank or unrecognised value throws instead of defaulting to
     * {@link #MIGRATED}. The catalogue is generated, so an unknown token means the
     * generator grew a vocabulary this build does not understand — guessing would repeat
     * the #496 failure in the other direction.
     *
     * @throws IllegalArgumentException when the value is blank or unknown
     */
    public static MachineResolution of(String resolution) {
        if (resolution == null || resolution.isBlank()) {
            throw new IllegalArgumentException(
                "Machine catalogue row has no resolution; refusing to guess a disposition");
        }
        try {
            return valueOf(resolution);
        } catch (IllegalArgumentException unknown) {
            throw new IllegalArgumentException(
                "Unknown machine catalogue resolution '" + resolution
                    + "'; classify it in MachineResolution instead of assuming it is deliverable",
                unknown);
        }
    }
}
