// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;

/** Pinned single-block heat exchangers, Loader_MultiTileEntities709–717. */
public record HotFluidGeneratorDefinition(int legacyId, String materialId, long rate, int efficiency) {
    private static final List<HotFluidGeneratorDefinition> ALL=List.of(
        new HotFluidGeneratorDefinition(9103,"gt6modern:invar",16,10000),
        new HotFluidGeneratorDefinition(9107,"gt6modern:tungsten",128,10000),
        new HotFluidGeneratorDefinition(9108,"gt6modern:tungstensteel",128,9000),
        new HotFluidGeneratorDefinition(9109,"gt6modern:tantalum_hafnium_carbide",256,10000),
        new HotFluidGeneratorDefinition(9153,"gt6modern:invar",64,10000),
        new HotFluidGeneratorDefinition(9157,"gt6modern:tungsten",512,10000),
        new HotFluidGeneratorDefinition(9158,"gt6modern:tungstensteel",512,9000),
        new HotFluidGeneratorDefinition(9159,"gt6modern:tantalum_hafnium_carbide",1024,10000));
    public HotFluidGeneratorDefinition {
        if(legacyId<=0 || rate<=0 || rate>Integer.MAX_VALUE/20 || efficiency<0 || efficiency>10000)
            throw new IllegalArgumentException("Invalid HOT definition");
        org.gt6modern.core.material.MaterialId.parse(materialId);
    }
    public String id(){return "gt6modern:machine/burning_box_generator/"+legacyId;}
    public long inputCapacity(){return rate*10;}
    public long outputStartThreshold(){return rate*20;}
    public static List<HotFluidGeneratorDefinition> all(){return ALL;}
    public static Optional<HotFluidGeneratorDefinition> byLegacyId(int id){return ALL.stream().filter(d->d.legacyId==id).findFirst();}
    public static Optional<HotFluidGeneratorDefinition> forEntry(MachineCatalogEntry entry){
        if(entry==null || entry.family()!=MachineFamily.BURNING_BOX_GENERATOR || !entry.legacyClass().equals("MultiTileEntityGeneratorHotFluid"))return Optional.empty();
        return byLegacyId(entry.legacyId()).filter(d->d.id().equals(entry.id().toString()) && d.materialId.equals(entry.materialId())
            && Long.toString(d.rate).equals(entry.output()) && d.efficiency==entry.efficiency() && "Hot".equals(entry.fuelmap()) && "HU".equals(entry.energyEmitted()));
    }
}
