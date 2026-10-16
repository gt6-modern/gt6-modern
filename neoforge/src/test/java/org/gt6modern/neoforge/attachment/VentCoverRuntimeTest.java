// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;

/** Unit admission guards and native hook structure; live collection is tested by GameTests. */
class VentCoverRuntimeTest {
    @Test void nativeAirIdentitiesResolveActualExistingFluidRegistrations() {
        for (String gas : new String[]{"air", "netherair", "enderair"}) {
            var source = Gt6Fluids.source(FluidId.gt6Modern(gas)).get();
            assertEquals(ResourceLocation.parse("gt6modern:" + gas), BuiltInRegistries.FLUID.getKey(source));
            assertFalse(new FluidStack(source, 256000).isEmpty());
        }
    }

    @Test void unattachedAndRemovedOwnedHostsCannotFillEvenThroughAny() {
        var host = VentCoverHostContractTest.machine("gt6modern:machine/basic_processing/20351");
        var gas = new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("air")).get(), 256000);
        assertTrue(VentCoverHosts.supports(host));
        for (Direction face : Direction.values()) assertEquals(0, VentCoverHosts.fill(host, face, gas));
        assertEquals(0, VentCoverHosts.fill(host, null, gas));
        host.setRemoved();
        assertEquals(0, VentCoverHosts.fill(host, null, gas));
        host.clearRemoved();
        assertEquals(0, VentCoverHosts.fill(host, null, gas));
        for (int tank = 0; tank < host.fluidHandler(null).getTanks(); tank++) {
            assertTrue(host.fluidHandler(null).getFluidInTank(tank).isEmpty());
        }
    }

    @Test void runtimeUsesGlobalPreWorkHooksAndNoWorldCapabilityDiscoveryOrLocalClock() throws Exception {
        Path root = root();
        String runtime = source(root, "attachment/VentCoverRuntime.java");
        assertTrue(runtime.contains("level.getServer().getTickCount()"));
        assertTrue(runtime.contains("host.attachments().hostState().stopped()"));
        assertTrue(runtime.contains("PumpCoverHosts.loadedChunk(level, position) == null"));
        assertTrue(runtime.contains("state.getCollisionShape(view, position).isEmpty()"));
        assertFalse(runtime.contains(".isAir()"));
        assertFalse(runtime.contains("getGameTime()"));
        assertFalse(runtime.contains("getCapability("));
        String hosts = source(root, "attachment/VentCoverHosts.java");
        assertFalse(hosts.contains("getCapability("));
        assertTrue(hosts.contains("IFluidHandler.FluidAction.EXECUTE"));
        for (String path : new String[]{"transport/BronzeFluidPipeBlockEntity.java",
                "transport/CatalogTransportBlockEntity.java", "machine/MachineBlockEntity.java"}) {
            String code = source(root, path);
            assertEquals(1, code.split("VentCoverRuntime.tick\\(", -1).length - 1, path);
        }
    }

    private static String source(Path root, String path) throws Exception {
        return Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/" + path));
    }
    private static Path root() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.exists(path.resolve("AGENTS.md"))) path = path.getParent();
        assertNotNull(path); return path;
    }
}
