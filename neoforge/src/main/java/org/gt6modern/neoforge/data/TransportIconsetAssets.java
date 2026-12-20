// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;

/**
 * The #456 transport iconsets: which imported PXL texture draws a catalog transport entry and
 * which material colour tints its faces.
 *
 * <p>Legacy selects these textures by connector class and tints each one with the tile entity's
 * material colour ({@code BlockTextureDefault.get(Textures.BlockIcons.AXLE, mRGBa)} and friends).
 * The catalog keeps the same distinction in {@code TransportCatalogEntry.kind()}; the
 * insulated redstone wires additionally carry the {@code INSULATED} flag. Everything else stays
 * on the neutral {@code minecraft:block/iron_block} placeholder this package used before the
 * art was imported.</p>
 */
public final class TransportIconsetAssets {
    private TransportIconsetAssets() {
    }

    /**
     * One iconset shell family: the model-key stem, the texture its faces draw, and the
     * untinted line overlay layered on top (legacy's {@code BlockTextureMulti(base, overlay)}).
     */
    public record Art(String key, String texture, String overlay) {
        public Art(String key, String texture) {
            this(key, texture, null);
        }
    }

    /** Tint index meaning "this entry has no iconset and must not be tinted". */
    public static final int NO_TINT = -1;

    /** Un-named catalog material ({@code gt6modern:null}) stays neutral white, like legacy's unnamed material. */
    public static final int NEUTRAL_TINT = 0xFFFFFFFF;

    /**
     * Legacy's unpainted insulation colour: {@code UT.Code.getRGBInt(96, 64, 64)} in
     * {@code MultiTileEntityWireRedstoneInsulated.getTextureSide}. Painting is not modelled.
     */
    public static final int INSULATION_TINT = 0xFF604040;

    private static final String ICONSETS = "gt6modern:block/transport/iconsets/";
    private static final String INSULATED = "INSULATED";

    /**
     * The iconset a transport entry draws with, or {@code null} when the kind has no imported
     * iconset and keeps the neutral placeholder.
     */
    public static Art artOf(TransportCatalogEntry definition) {
        Objects.requireNonNull(definition, "definition");
        return switch (definition.kind()) {
            case ROTATIONAL_AXLE -> new Art("axle", ICONSETS + "axle");
            case LASER_WIRE -> new Art("fiber_wire", ICONSETS + "fiber_wire",
                ICONSETS + "fiber_wire_overlay");
            case LOGISTICS_WIRE -> new Art("logistics_wire", ICONSETS + "logistics_wire",
                ICONSETS + "logistics_wire_overlay");
            case REDSTONE_WIRE -> definition.flags().contains(INSULATED)
                ? new Art("insulation_full", ICONSETS + "insulation_full")
                : new Art("wire", "gt6modern:block/material_family/wire");
            default -> null;
        };
    }

    /**
     * The ARGB tint for an iconset shell: the entry's material colour, white when the catalog
     * names no material, or {@link #NO_TINT} when the entry has no iconset at all.
     */
    public static int tintOf(TransportCatalogEntry definition) {
        if (artOf(definition) == null) {
            return NO_TINT;
        }
        if (definition.kind() == TransportKind.REDSTONE_WIRE && definition.flags().contains(INSULATED)) {
            return INSULATION_TINT;
        }
        MaterialId material = definition.materialId();
        if (material == null || material.value().path().equals("null")) {
            return NEUTRAL_TINT;
        }
        return CompleteMaterialAppearance.display(material).argb();
    }
}
