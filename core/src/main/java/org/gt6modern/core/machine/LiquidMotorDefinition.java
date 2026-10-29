// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.fuel.FuelMapId;
import org.gt6modern.core.material.MaterialId;

/** Eight pinned Loader_MultiTileEntities diesel engines; no platform registration is performed here. */
public record LiquidMotorDefinition(int legacyId, String id, String materialId, long rate, int efficiency) {
    private static final List<LiquidMotorDefinition> ALL=List.of(
        definition(9147,"bronze",16), definition(9146,"arsenic_copper",16),
        definition(9145,"arsenic_bronze",24), definition(9148,"steel",32),
        definition(9149,"invar",64), definition(9197,"titanium",128),
        definition(9198,"tungstensteel",256), definition(9199,"iridium",512));

    public LiquidMotorDefinition {
        if (legacyId<=0 || !expectedId(legacyId).equals(id) || rate<=0 || rate>Integer.MAX_VALUE/10
                || efficiency<0 || efficiency>10000)
            throw new IllegalArgumentException("Invalid liquid motor definition");
        MaterialId.parse(materialId);
    }
    private static String expectedId(int id) { return "gt6modern:machine/energy_converter/"+id; }
    private static LiquidMotorDefinition definition(int id,String material,long rate) {
        return new LiquidMotorDefinition(id,expectedId(id),"gt6modern:"+material,rate,10000);
    }
    public static List<LiquidMotorDefinition> all() { return ALL; }
    public static Optional<LiquidMotorDefinition> byLegacyId(int id) {
        return ALL.stream().filter(value->value.legacyId==id).findFirst();
    }
    public static Optional<LiquidMotorDefinition> forEntry(MachineCatalogEntry entry) {
        if (entry==null || entry.family()!=MachineFamily.ENERGY_CONVERTER
                || !entry.legacyClass().equals("MultiTileEntityMotorLiquid")) return Optional.empty();
        return byLegacyId(entry.legacyId()).filter(d->d.id.equals(entry.id().toString())
            && d.materialId.equals(entry.materialId()) && Long.toString(d.rate).equals(entry.output())
            && d.efficiency==entry.efficiency() && "Engine".equals(entry.fuelmap())
            && "RU".equals(entry.energyEmitted()));
    }
    public long tankCapacity() { return rate*10; }
    public FuelMapId fuelMap() { return FuelMapId.ENGINE; }
}
