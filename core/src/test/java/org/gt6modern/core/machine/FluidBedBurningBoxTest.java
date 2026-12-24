// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.content.CatalogFormVocabulary;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fuel.StarterFuelMaps;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FluidBedBurningBoxTest {
    private static final NamespacedId CHARCOAL=NamespacedId.parse("gt6modern:charcoal");
    private static final FluidId CALCITE=FluidId.parse("gt6modern:molten_calcite");
    private static FluidVolume calcite(long amount){return new FluidVolume(CALCITE,amount);}

    @Test void allReviewedPairsPayExactlyOnceAndRetainCorrectAsh() {
        assertEquals(37,StarterFuelMaps.FLUID_BED.entries().size());
        var catalog=CompleteContentCatalog.loadDefault();
        for(var row:StarterFuelMaps.FLUID_BED.entries()) {
            var box=new FluidBedBurningBox(9002);
            // Source map keys MT.PetCoke as pet_coke; catalog material 8390 is petroleum_coke.
            MaterialId input=row.inputMaterial().equals(NamespacedId.parse("gt6modern:pet_coke"))
                ? MaterialId.gt6Modern("petroleum_coke"):new MaterialId(row.inputMaterial());
            assertTrue(catalog.supports(CatalogMaterialBindings.catalogId(input),
                CatalogFormVocabulary.catalogPath(row.inputForm())), "missing physical input "+row.inputMaterial()+"/"+row.inputForm());
            for(var yield:row.itemOutputs()){
                String form=CatalogFormVocabulary.catalogPath(yield.form());
                assertTrue(catalog.supports(CatalogMaterialBindings.catalogId(new MaterialId(yield.material())),form));
                assertEquals(64,catalog.form(form).orElseThrow().stackSize());
            }
            assertTrue(box.canInsert(row.inputMaterial(),row.inputForm()));
            assertEquals(1,box.insert(row.inputMaterial(),row.inputForm(),1,false));
            assertEquals(row.inputFluid().amountMb(),box.fill(row.inputFluid(),false));
            box.ignite();
            var tick=box.tick(true);
            assertEquals(1,tick.paidItems());
            assertEquals(row.inputFluid().amountMb(),tick.paidFluid());
            assertEquals(row.absoluteFuelValue()*7500/10000,tick.paidHeat());
            assertEquals(tick.paidHeat(),box.snapshot().heat());
            assertNull(box.snapshot().fuel());
            assertNull(box.snapshot().fluid());
            var yield=row.itemOutputs().isEmpty()?null:row.itemOutputs().getFirst();
            assertEquals(yield==null?null:new FluidBedBurningBox.Stack(yield.material(),yield.form(),Math.toIntExact(yield.count())),box.snapshot().pending());
            assertEquals(0,box.tick(true).paidItems());
        }
    }

    @Test void coldPartialAndClosedMouthDoNotPayOrEmit() {
        var box=new FluidBedBurningBox(9002);
        assertEquals(0,box.insert(CHARCOAL,"plate",1,false));
        assertEquals(0,box.fill(new FluidVolume(FluidId.parse("minecraft:water"),72),false));
        assertEquals(1,box.insert(CHARCOAL,"dust",1,false));
        assertEquals(71,box.fill(calcite(71),false));
        var partial=box.snapshot();
        assertEquals(0,box.tick(true).offeredHeat());
        box.ignite();assertEquals(0,box.tick(true).paidItems());assertEquals(partial,box.snapshot());
        assertEquals(1,box.fill(calcite(1),false));
        var full=box.snapshot();
        box.ignite();assertEquals(0,box.tick(false).paidItems());assertEquals(full,box.snapshot());
        box.ignite();assertEquals(90000,box.tick(true).paidHeat());
        assertEquals(96,box.tick(true).offeredHeat());
        box.extinguish();assertEquals(0,box.tick(true).offeredHeat());
        assertEquals(89904,box.snapshot().heat());
    }

    @Test void tankAndSlotSimulationColdDrainTapAndRestore() {
        var box=new FluidBedBurningBox(9059);
        assertEquals(4096,box.definition().capacity());
        assertEquals(4096,box.fill(calcite(5000),true));
        assertNull(box.snapshot().fluid());
        assertEquals(4096,box.fill(calcite(5000),false));
        assertEquals(64,box.insert(CHARCOAL,"tiny_dust",80,true));
        assertNull(box.snapshot().fuel());
        assertEquals(2,box.insert(CHARCOAL,"tiny_dust",2,false));
        assertEquals(0,box.insert(CHARCOAL,"dust",1,false));
        assertEquals(1,box.extractFuel(1,true).count());
        box.ignite();
        assertNull(box.extractFuel(1,false));
        assertTrue(box.drain(1,false,false).isEmpty());
        assertEquals(1,box.drain(1,true,false).orElseThrow().amountMb());
        assertEquals(13333,box.tick(true).paidHeat());
        var saved=box.snapshot();
        var restored=new FluidBedBurningBox(9059);restored.restore(saved);
        assertEquals(saved,restored.snapshot());
        assertThrows(IllegalArgumentException.class,()->new FluidBedBurningBox(9002).restore(saved));
        assertThrows(IllegalArgumentException.class,()->box.restore(new FluidBedBurningBox.Snapshot(
            1,9059,null,null,null,null,Long.MAX_VALUE,true)));
        assertEquals(4096,restored.tick(true).offeredHeat());
        assertEquals(648,new FluidBedBurningBox(9002).definition().capacity());
    }

    @Test void pendingAshCannotBeLostOrDoublePaidWhenOutputFull() {
        var box=new FluidBedBurningBox(9059);
        var ash=new FluidBedBurningBox.Stack(NamespacedId.parse("gt6modern:ashes"),"dust_div72",64);
        var pending=ash.withCount(1);
        var fuel=new FluidBedBurningBox.Stack(CHARCOAL,"tiny_dust",2);
        box.restore(new FluidBedBurningBox.Snapshot(1,9059,fuel,calcite(16),ash,pending,4096,true));
        var tick=box.tick(true);
        assertEquals(4096,tick.offeredHeat());
        assertEquals(0,tick.paidItems());
        assertEquals(pending,box.snapshot().pending());
        assertEquals(fuel,box.snapshot().fuel());
        assertEquals(64,box.extractAsh(64,true).count());
        assertEquals(64,box.extractAsh(64,false).count());
        box.ignite();assertEquals(1,box.tick(true).paidItems());
        assertEquals(1,box.extractAsh(64,false).count());
        assertNull(box.extractAsh(64,false));
        assertEquals(pending,box.snapshot().pending());
    }
}
