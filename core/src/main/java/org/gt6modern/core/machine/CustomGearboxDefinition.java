// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;

/** Thirteen true custom gearboxes, not the axle shells sharing their catalog family. */
public record CustomGearboxDefinition(int legacyId, String id, String materialId,
                                      int mediumAxleId, long maximumSpeed) {
    // Loader_MultiTileEntities.kinetic and CS.VMAX at the pinned 3703e403 source.
    private static final List<CustomGearboxDefinition> ALL = List.of(
        definition(24779, "brass", 24771, 64),
        definition(24789, "arsenic_copper", 24781, 64),
        definition(24799, "arsenic_bronze", 24791, 64),
        definition(24809, "wood_treated", 24801, 16),
        definition(24819, "bronze", 24811, 64),
        definition(24829, "steel", 24821, 256),
        definition(24839, "titanium", 24831, 1_024),
        definition(24849, "tungstensteel", 24841, 4_096),
        definition(24859, "iridium", 24851, 16_384),
        definition(24869, "titanium_iridium", 24861, 65_536),
        definition(24879, "trinitanium", 24871, 262_144),
        definition(24889, "trinaquadalloy", 24881, 1_048_576),
        definition(24899, "adamantium", 24891, 4_194_304)
    );

    public CustomGearboxDefinition {
        if (legacyId <= 0 || mediumAxleId <= 0 || id == null || materialId == null
                || maximumSpeed <= 0 || maximumSpeed > Long.MAX_VALUE / 16)
            throw new IllegalArgumentException("Invalid custom gearbox definition");
        MaterialId.parse(materialId);
    }

    private static CustomGearboxDefinition definition(int id, String material, int axle, long speed) {
        return new CustomGearboxDefinition(id, "gt6modern:machine/gear_box/" + id,
            "gt6modern:" + material, axle, speed);
    }

    public static List<CustomGearboxDefinition> all() { return ALL; }
    public static Optional<CustomGearboxDefinition> byLegacyId(int id) {
        return ALL.stream().filter(definition -> definition.legacyId == id).findFirst();
    }
    public static Optional<CustomGearboxDefinition> forEntry(MachineCatalogEntry entry) {
        if (entry == null || !entry.legacyClass().equals("MultiTileEntityGearBox")) return Optional.empty();
        return byLegacyId(entry.legacyId()).filter(definition -> definition.id.equals(entry.id().toString()));
    }
    public static boolean handles(MachineCatalogEntry entry) { return forEntry(entry).isPresent(); }
    public MaterialId material() { return MaterialId.parse(materialId); }
    /** Tachometer's source rating is sixteen packets, not the medium axle's bandwidth. */
    public long maximumUnits() { return maximumSpeed * 16; }
}
