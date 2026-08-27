// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;
import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.machine.MachineCatalog;import org.gt6modern.core.machine.MachineCatalogEntry;import org.gt6modern.neoforge.machine.ThermosBlock;import org.junit.jupiter.api.Test;
class ThermosRegistrationTest {
 @Test void thermosIsDedicatedCatalogBlock(){MachineCatalogEntry e=MachineCatalog.loadDefault().entries().stream().filter(x->x.legacyId()==32737).findFirst().orElseThrow();assertTrue(Gt6Blocks.isThermos(e));assertEquals("gt6modern:machine/fluid_tank/32737",e.id().toString());assertInstanceOf(ThermosBlock.class,Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(e.id().namespace(),e.id().path())).get());assertEquals(1,Gt6Blocks.thermosBlocks().size());}
}
