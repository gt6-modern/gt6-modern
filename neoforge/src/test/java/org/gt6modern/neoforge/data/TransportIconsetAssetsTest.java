// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.junit.jupiter.api.Test;

/** #456: which catalog transport entries draw an imported iconset, and with what tint. */
class TransportIconsetAssetsTest {
    private static TransportCatalogEntry entry(int legacyId) {
        return CompleteTransportCatalog.loadDefault().byLegacyId(legacyId).orElseThrow();
    }

    @Test
    void axleEntriesDrawTheAxleIconsetTintedByTheirMaterial() {
        TransportCatalogEntry brass = entry(24770);
        TransportIconsetAssets.Art art = TransportIconsetAssets.artOf(brass);
        assertNotNull(art);
        assertEquals("axle", art.key());
        assertEquals("gt6modern:block/transport/iconsets/axle", art.texture());
        int expected = CompleteMaterialAppearance.display(brass.materialId()).argb();
        assertEquals(expected, TransportIconsetAssets.tintOf(brass));
        assertNotEquals(TransportIconsetAssets.NEUTRAL_TINT, expected,
            "a named material - brass - must bring its own colour");
    }

    @Test
    void laserAndLogisticsWiresUseTheirOwnIconsetsAndStayNeutral() {
        TransportCatalogEntry laser = entry(24900);
        TransportCatalogEntry logistics = entry(24901);
        assertEquals("gt6modern:block/transport/iconsets/fiber_wire",
            TransportIconsetAssets.artOf(laser).texture());
        assertEquals("gt6modern:block/transport/iconsets/logistics_wire",
            TransportIconsetAssets.artOf(logistics).texture());
        assertEquals("gt6modern:block/transport/iconsets/fiber_wire_overlay",
            TransportIconsetAssets.artOf(laser).overlay(),
            "legacy layers fiber_wire OVERLAY untinted over the tinted base");
        assertEquals("gt6modern:block/transport/iconsets/logistics_wire_overlay",
            TransportIconsetAssets.artOf(logistics).overlay(),
            "legacy layers logistics_wire OVERLAY untinted over the tinted base");
        assertEquals(TransportIconsetAssets.NEUTRAL_TINT, TransportIconsetAssets.tintOf(laser),
            "gt6modern:null has no appearance and stays white");
        assertEquals(TransportIconsetAssets.NEUTRAL_TINT, TransportIconsetAssets.tintOf(logistics));
    }

    @Test
    void redstoneWireSplitsIntoBareWireAndInsulated() {
        TransportCatalogEntry bare = entry(27000);
        TransportCatalogEntry insulated = entry(27006);
        assertEquals("wire", TransportIconsetAssets.artOf(bare).key());
        assertEquals("gt6modern:block/material_family/wire",
            TransportIconsetAssets.artOf(bare).texture());
        assertEquals(CompleteMaterialAppearance.display(bare.materialId()).argb(),
            TransportIconsetAssets.tintOf(bare));
        assertEquals("insulation_full", TransportIconsetAssets.artOf(insulated).key());
        assertEquals("gt6modern:block/transport/iconsets/insulation_full",
            TransportIconsetAssets.artOf(insulated).texture());
        assertEquals(TransportIconsetAssets.INSULATION_TINT, TransportIconsetAssets.tintOf(insulated),
            "legacy's unpainted insulation is the fixed (96, 64, 64) colour");
    }

    @Test
    void noArtEntryFallsBackToTheMagentaUnknownAppearance() {
        int checked = 0;
        for (TransportCatalogEntry entry : CompleteTransportCatalog.loadDefault().entries()) {
            if (TransportIconsetAssets.artOf(entry) == null) continue;
            assertNotEquals(0xFFFF00FF, TransportIconsetAssets.tintOf(entry),
                "art entry has an unregistered material: " + entry.id());
            checked++;
        }
        assertEquals(60, checked, "52 axles + laser + logistics + six redstone wires");
    }

    @Test
    void kindsWithoutIconsetsKeepThePlaceholder() {
        TransportCatalogEntry cable = entry(28066);
        assertNull(TransportIconsetAssets.artOf(cable));
        assertEquals(TransportIconsetAssets.NO_TINT, TransportIconsetAssets.tintOf(cable));
    }
}
