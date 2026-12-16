// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipeContactLifecycleGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public static void drainedPipeRetainsContactHeatThenCools(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var pipe = place(h, 26100, pos);
        fill(pipe, fluid(pipe, false));
        var cow = cow(h, pos);
        h.startSequence().thenIdle(3).thenExecute(() -> {
            require(GameTestAssertions.present(pipe.fluidPipeTemperatureReading(), "B04FluidPipeContactLifecycleGameTests.java:28: pipe.fluidPipeTemperatureReading()").value() == 373, "steam observed");
            require(pipe.fluidHandler(Direction.UP).drain(100, IFluidHandler.FluidAction.EXECUTE).getAmount() == 100, "exact drain");
            enter(cow);
        }).thenIdle(2).thenExecute(() -> {
            require(cow.getHealth() < cow.getMaxHealth(), "empty retained hot wall still damages");
            cow.moveTo(pos.getX()+2, pos.getY()+.8, pos.getZ()+.5);
        }).thenIdle(55).thenExecute(() -> {
            require(GameTestAssertions.present(pipe.fluidPipeTemperatureReading(), "B04FluidPipeContactLifecycleGameTests.java:35: pipe.fluidPipeTemperatureReading()").value() <= 320, "wall cooled below threshold");
            cow.setHealth(cow.getMaxHealth()); cow.invulnerableTime = 0;
            cow.moveTo(pos.getX()+1.6, pos.getY()+.8, pos.getZ()+.5);
            enter(cow);
        }).thenIdle(2).thenExecute(() -> {
            require(cow.getHealth() == cow.getMaxHealth(), "cooled wall causes no damage");
            require(pipe.fluidHandler(Direction.UP).getFluidInTank(0).isEmpty(), "no recreated fluid");
            cow.discard();
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1200)
    public static void physicalUnloadRebuildResetsHeatAndDisablesOldContact(GameTestHelper h) {
        var level = h.getLevel();
        var pos = new BlockPos(940008, 100, 940008);
        var cp = new ChunkPos(pos);
        var ticket = TicketType.create("b04_contact_unload", java.util.Comparator.comparingLong(ChunkPos::toLong));
        level.getChunkSource().addRegionTicket(ticket, cp, 0, cp);
        var oldChunk = level.getChunk(cp.x, cp.z);
        var pipe = place(h, 26100, pos);
        var identity = fluid(pipe, false);
        identity.set(DataComponents.CUSTOM_NAME, Component.literal("contact-preserved"));
        fill(pipe, identity);
        pipe.fluidPipeRuntime().tickServer(level, pipe);
        require(pipe.fluidPipeTemperatureReading().orElseThrow().value() == 373, "real pre-unload observation");
        var observer = cow(h, h.absolutePos(new BlockPos(2,2,2)));
        level.getChunkSource().save(true);
        level.getChunkSource().removeRegionTicket(ticket, cp, 0, cp);
        h.startSequence().thenWaitUntil(() -> {
            require(level.getChunkSource().getChunkNow(cp.x, cp.z) == null && pipe.isRemoved(), "physical eviction pending");
        }).thenExecute(() -> {
            pipe.fluidPipeRuntime().entityInside(pipe, observer);
            require(observer.getHealth() == observer.getMaxHealth(), "removed hot runtime cannot damage");
            require(level.getChunkSource().getChunkNow(cp.x, cp.z) == null, "contact never reloads chunk");
            level.getChunkSource().addRegionTicket(ticket, cp, 0, cp);
            var rebuiltChunk = level.getChunk(cp.x, cp.z);
            var rebuilt = (CatalogTransportBlockEntity) rebuiltChunk.getBlockEntities().get(pos);
            require(rebuiltChunk != oldChunk && rebuilt != pipe && rebuilt != null, "new chunk and BE identities");
            require(GameTestAssertions.present(rebuilt.fluidPipeTemperatureReading(), "B04FluidPipeContactLifecycleGameTests.java:73: rebuilt.fluidPipeTemperatureReading()").value() == 293, "D171 ephemeral temperature reset");
            var actual = rebuilt.fluidHandler(Direction.UP).getFluidInTank(0);
            require(FluidStack.isSameFluidSameComponents(actual, identity) && actual.getAmount() == 100, "saved full fluid identity conserved");
            rebuilt.fluidPipeRuntime().entityInside(rebuilt, observer);
            require(observer.getHealth() == observer.getMaxHealth(), "before observation new runtime neutral");
            rebuilt.fluidPipeRuntime().tickServer(level, rebuilt);
            rebuilt.fluidPipeRuntime().entityInside(rebuilt, observer);
            require(Math.abs(observer.getMaxHealth()-observer.getHealth()-1.46F)<.001, "rebuilt real thermal sample restores contact");
            level.removeBlock(pos, false);
            level.getChunkSource().removeRegionTicket(ticket, cp, 0, cp);
            observer.discard();
        }).thenSucceed();
    }
}
