// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

/**
 * Persisted formed-state of a multiblock controller.
 *
 * <p>Legacy anchor: {@code TileEntityBase10MultiBlockBase.mStructureOkay} is
 * stored via {@code NBT_STATE+".str"} and packed into the direction data bit 3
 * so the client shows the formed texture without a structure re-check. The
 * port keeps the same three facts (formed, design, mode) as a small record the
 * platform layer serializes; no 1.7.10 bit layout is reproduced.</p>
 */
public record MultiblockFormedState(boolean formed, int design, int mode) {

    public static final MultiblockFormedState UNFORMED = new MultiblockFormedState(false, 0, 0);

    public MultiblockFormedState {
        if (design < 0 || mode < 0) {
            throw new IllegalArgumentException("design/mode must be non-negative");
        }
    }

    public static MultiblockFormedState of(int design, int mode) {
        return new MultiblockFormedState(true, design, mode);
    }

    /** Compact neutral encoding; the platform layer stores it as a tag long. */
    public long packed() {
        return (formed() ? 1L : 0L) | ((long) design << 1) | ((long) mode << 33);
    }

    public static MultiblockFormedState unpack(long packed) {
        return new MultiblockFormedState((packed & 1L) != 0L,
                (int) ((packed >>> 1) & 0xFFFFFFFFL),
                (int) ((packed >>> 33) & 0x7FFFFFFFL));
    }

    public MultiblockFormedState withFormed(boolean formed) {
        return new MultiblockFormedState(formed, design, mode);
    }
}
