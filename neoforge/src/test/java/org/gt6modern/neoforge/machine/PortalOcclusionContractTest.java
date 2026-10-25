// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * Finding A from issue #455: the nineteen miniature portals render a translucent animated pane,
 * but they were registered through the generic {@link MachineBlock} branch, which never called
 * {@code noOcclusion()} and let {@code getLightBlock} fall through to the opaque default. The
 * result was a block that looked translucent while still behaving as a full opaque cube: it
 * culled the faces of whatever it was embedded in and darkened the room around it.
 *
 * <p>The pinned source is unambiguous on both counts —
 * {@code MultiTileEntityMiniPortal.getLightOpacity()} returns {@code LIGHT_OPACITY_LEAVES}
 * (1, not 0 and not the default 15), and {@code isSurfaceSolid()} returns {@code false}.
 * These assertions lock the modern reproduction of both.
 */
class PortalOcclusionContractTest {

    @Test
    void everyPortalRowIsRegisteredNonOccludingAndAttenuatesLightByOne() {
        int checked = 0;
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (entry.family() != MachineFamily.PORTAL) continue;
            var id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
            var registered = Gt6Blocks.machineBlocks().get(id);
            assertNotNull(registered, "portal row is registered: " + id);

            var block = registered.get();
            assertTrue(block instanceof MachineBlock, "portal uses the shared machine shell: " + id);
            var state = block.defaultBlockState();

            // The shell must not be an opaque cube, or the plan's translucent pane culls neighbours.
            assertFalse(state.canOcclude(), "portal must not occlude neighbours: " + id);

            // LIGHT_OPACITY_LEAVES == 1: one step of attenuation, not sealed (15) and not clear (0).
            assertEquals(1, ((MachineBlock) block).getLightBlock(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO),
                "portal must attenuate light by one step: " + id);

            checked++;
        }
        assertEquals(19, checked, "the nineteen miniature portal rows");
    }

    @Test
    void thePortalPredicateCoversExactlyTheCatalogPortalFamily() {
        int viaPredicate = 0;
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!Gt6Blocks.isMiniPortal(entry)) continue;
            assertEquals(MachineFamily.PORTAL, entry.family(),
                "isMiniPortal must not claim a non-portal row: " + entry.id());
            viaPredicate++;
        }
        assertEquals(19, viaPredicate, "isMiniPortal agrees with the catalogue PORTAL family");
    }

    @Test
    void everyPortalRowComesFromAMiniPortalSubclass() {
        // Nineteen rows, each its own pinned MultiTileEntityMiniPortal* subclass (Aether,
        // Alfheim, Aroma, Atum, Betweenlands, four CW2 caves, CandyCraft, DeepDark, End,
        // EndOfTime, Enviromine, Erebus, Nether, Tropics, Twilight).
        var found = new java.util.TreeSet<String>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (entry.family() != MachineFamily.PORTAL) continue;
            assertTrue(entry.legacyClass().startsWith("MultiTileEntityMiniPortal"),
                "portal row must come from a MiniPortal subclass: " + entry.id());
            found.add(entry.legacyClass());
        }
        assertEquals(19, found.size(),
            "the nineteen portal rows are nineteen distinct source subclasses");
    }

    @Test
    void aNonPortalMachineStillOccludes() {
        // Guard against over-reach: the predicate is on the PORTAL family only, so an ordinary
        // machine must keep its opaque cube behaviour.
        MachineCatalogEntry ordinary = MachineCatalog.loadDefault().entries().stream()
            .filter(e -> e.family() != MachineFamily.PORTAL)
            .filter(e -> e.family().isModernRegistrationEligible())
            .filter(e -> !Gt6Blocks.isCatalogFluidStorage(e))
            .findFirst().orElseThrow();
        var id = ResourceLocation.fromNamespaceAndPath(ordinary.id().namespace(), ordinary.id().path());
        var block = Gt6Blocks.machineBlocks().get(id).get();
        assertTrue(block.defaultBlockState().canOcclude(),
            "a non-portal machine must stay an occluding cube: " + id);
    }
}
