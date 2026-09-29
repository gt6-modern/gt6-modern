// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * P12-F03: prerequisite chemistry materials (calcium family + silica) consumed
 * or produced by the reviewed chemical-fluid recipe slices. All metadata is
 * transcribed from the pinned MT.java entries cited per constant.
 *
 * <p>Thermal values and tag sets are locked to the pinned legacy source
 * (gregapi/data/MT.java @ 3703e403): the {@code alkaline} factory is
 * {@code metal} + {@code ALKALINE_EARTH_METAL, MOLTEN} (modeled as
 * {@code METAL + MOLTEN}, same rule as the salt-family alkali metals), the
 * {@code oredustdcmp} factory puts the dust forms plus {@code DECOMPOSABLE}
 * with no {@code MORTAR} unless the legacy entry carries the explicit
 * {@code MORTAR} flag. Form capability is deliberately restricted to
 * {@code DUST_FORMS} per the reviewed registration plan.
 */
public final class CalciumSilicaMaterials {
    // MT.java L408: Ca = alkaline( 200, "Calcium", "Ca", 20, 20, 1115, 1757,
    // 1.54, SET_METALLIC, 255, 245, 245, UUM, FUSION); alkaline puts METAL +
    // MOLTEN.
    public static final Material CALCIUM = Material.element(
        MaterialId.gt6Modern("calcium"),
        new ElementStats("Ca", 20, 20),
        new ThermalProperties(1115, 1757),
        new RgbaColor(255, 245, 245, 255),
        Set.of(MaterialTags.METAL, MaterialTags.DUST_FORMS, MaterialTags.MOLTEN)
    );

    // MT.java L1056: SiO2 = oredustdcmp( 8000, "Silicon Dioxide", SET_QUARTZ,
    // 200, 200, 200, 255, BRITTLE, QUARTZ, CRYSTALLISABLE, FURNACE,
    // UNRECYCLABLE).heat(1986, 3220); the oredustdcmp chain puts the dust
    // forms + DECOMPOSABLE with no MORTAR; no MELTING flag, so no MOLTEN.
    public static final Material SILICON_DIOXIDE = Material.simple(
        MaterialId.gt6Modern("silicon_dioxide"),
        new ThermalProperties(1986, 3220),
        new RgbaColor(200, 200, 200, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE)
    );

    // MT.java L1108: CaCO3 = oredustdcmp( 9107, "Calcite", SET_DULL,
    // 250, 230, 220, 255, MELTING, MOLTEN, INGOTS, MORTAR, "Valerite",
    // "Aragonite", "Flux").heat(1612, 3000); the explicit MORTAR flag makes it
    // grindable and MELTING/MOLTEN add the molten state; legacy INGOTS stay
    // out per the dust-only plan. Modern id uses the chemical name
    // calcium_carbonate (same policy as manganese_dioxide vs "Pyrolusite");
    // the legacy "Calcite" oreDictionary identity stays in the T120 catalog.
    public static final Material CALCIUM_CARBONATE = Material.simple(
        MaterialId.gt6Modern("calcium_carbonate"),
        new ThermalProperties(1612, 3000),
        new RgbaColor(250, 230, 220, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE, MaterialTags.MOLTEN)
    );

    private CalciumSilicaMaterials() {
    }

    public static List<Material> values() {
        return List.of(CALCIUM, SILICON_DIOXIDE, CALCIUM_CARBONATE);
    }
}
