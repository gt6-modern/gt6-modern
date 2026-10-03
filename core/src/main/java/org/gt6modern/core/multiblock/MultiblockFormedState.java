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
 *
 * <p><b>{@link #packed()} / {@link #unpack(long)} are an accepted save format.</b> The layout is
 * fixed and pinned bit by bit by {@code MultiblockFormedStateTest}:
 * <pre>
 *   bit  0      formed
 *   bit  1..32  design   (32 bits; the constructor admits 0..2^31-1, so the top bit is spare)
 *   bit 33..63  mode     (31 bits; 0..2^31-1 is exactly 31 bits, so no admitted value is truncated)
 * </pre>
 * Both fields are non-negative by construction ({@link IllegalArgumentException} otherwise), which is
 * why those widths are sufficient: {@link Integer#MAX_VALUE} is the largest admitted value and
 * round-trips unchanged. Changing a shift or mask silently reinterprets every existing save, so it
 * needs a migration plan - it is not a free refactor.</p>
 *
 * <p><b>Two key names, deliberately distinct.</b> The platform layer persists this value through two
 * independent paths with different keys, and neither may be renamed without a migration strategy:
 * <ul>
 *   <li>{@code MultiblockControllerRuntime.save()/load()} stores the long under {@code "formed_v1"}.</li>
 *   <li>{@code MultiblockStructureRuntime.saveFormedState()/loadFormedState()} stores it under
 *   {@code "v1"}, which callers embed under {@code MultiblockStructureRuntime.TAG_FORMED_STATE}.</li>
 * </ul>
 * Both fall back to {@link #UNFORMED} when their own key is missing, and - pinned by
 * {@code FormedStateCodecParityTest} - neither path honours the other path's key.</p>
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
