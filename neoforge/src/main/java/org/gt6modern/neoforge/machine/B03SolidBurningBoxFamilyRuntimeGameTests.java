// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Registered world fixtures; acquisition requires a separate paid workbench gate. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SolidBurningBoxFamilyRuntimeGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id, int rate, int efficiency) {}
    private record Host(Source source, BlockPos pos, MachineBlockEntity box, MachineBlockEntity consumer) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void metalSolidFamilyOrdinaryLow(GameTestHelper helper) {
        run(helper, List.of(new Source(1100,16,5000), new Source(1101,20,4500), new Source(1102,24,7500),
            new Source(1103,16,10000), new Source(1104,32,7000), new Source(1105,112,8500)));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void metalSolidFamilyOrdinaryHigh(GameTestHelper helper) {
        run(helper, List.of(new Source(1106,96,8500), new Source(1107,128,10000), new Source(1108,128,9000),
            new Source(1109,256,10000), new Source(1110,96,9000), new Source(1111,24,8000),
            new Source(1112,28,9000), new Source(1199,16,2500)));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void metalSolidFamilyDenseLow(GameTestHelper helper) {
        run(helper, List.of(new Source(1150,64,5000), new Source(1151,80,4500), new Source(1152,96,7500),
            new Source(1153,64,10000), new Source(1154,128,7000), new Source(1155,448,8500)));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void metalSolidFamilyDenseHigh(GameTestHelper helper) {
        run(helper, List.of(new Source(1156,384,8500), new Source(1157,512,10000), new Source(1158,512,9000),
            new Source(1159,1024,10000), new Source(1160,384,9000), new Source(1161,96,8000),
            new Source(1162,112,9000)));
    }

    private static void run(GameTestHelper helper, List<Source> sources) {
        var level = helper.getLevel();
        var worker = helper.makeMockPlayer(GameType.SURVIVAL);
        var hosts = new ArrayList<Host>();
        for (int i = 0; i < sources.size(); i++) {
            var source = sources.get(i);
            var pos = helper.absolutePos(new BlockPos(1 + 2 * (i % 3), 1, 1 + 2 * (i / 3)));
            var state = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(
                "gt6modern:machine/burning_box_generator/" + source.id())).get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
            level.setBlockAndUpdate(pos, state);
            level.setBlockAndUpdate(pos.north(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.above(), Gt6Blocks.machineBlocks().get(ResourceLocation.parse(
                "gt6modern:machine/boiler_tank/1202")).get().defaultBlockState());
            var box = (MachineBlockEntity) level.getBlockEntity(pos);
            var consumer = (MachineBlockEntity) level.getBlockEntity(pos.above());
            require(box != null && box.survivalSteam() != null && box.survivalSteam().box != null
                && consumer != null && consumer.survivalSteam() != null, "missing registered paid runtime " + source.id());
            for (var side : Direction.values()) {
                var items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                require((items != null) == (side != Direction.NORTH), "incorrect fuel side " + source.id() + " " + side);
                require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) == null,
                    "solid generator exposes external energy input " + source.id());
            }
            hosts.add(new Host(source, pos, box, consumer));
        }
        long[] before = new long[hosts.size()];
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            for (int i = 0; i < hosts.size(); i++) {
                var host = hosts.get(i);
                int id = host.source().id();
                var runtime = host.box().survivalSteam();
                require(host.consumer().survivalSteam().boiler.snapshot().heat() == 0
                    && runtime.box.snapshot().heat() == 0 && !runtime.box.snapshot().burning(),
                    "unpaid empty registered fixture supplied heat " + id);
                var block = (MachineBlock) host.box().getBlockState().getBlock();
                var wrongHit = new BlockHitResult(host.pos().getCenter(), Direction.EAST, host.pos(), false);
                worker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL));
                block.useItemOn(worker.getMainHandItem(), host.box().getBlockState(), level, host.pos(),
                    worker, InteractionHand.MAIN_HAND, wrongHit);
                require(worker.getMainHandItem().getCount() == 1 && runtime.box.snapshot().fuelCount() == 0,
                    "wrong physical activation side took payment " + id);
                var front = new BlockHitResult(host.pos().getCenter(), Direction.NORTH, host.pos(), false);
                block.useItemOn(worker.getMainHandItem(), host.box().getBlockState(), level, host.pos(),
                    worker, InteractionHand.MAIN_HAND, front);
                require(worker.getMainHandItem().isEmpty() && runtime.box.snapshot().fuelCount() == 1,
                    "real coal was not paid exactly once " + id);
                worker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
                block.useItemOn(worker.getMainHandItem(), host.box().getBlockState(), level, host.pos(),
                    worker, InteractionHand.MAIN_HAND, front);
                require(runtime.box.snapshot().burning(), "real ignition failed " + id);
                before[i] = host.box().observedServerTicks();
            }
        }).thenIdle(12).thenExecute(() -> {
            for (int i = 0; i < hosts.size(); i++) {
                var host = hosts.get(i);
                var source = host.source();
                var box = host.box().survivalSteam().box;
                var snapshot = box.snapshot();
                long elapsed = host.box().observedServerTicks() - before[i];
                long supplied = host.consumer().survivalSteam().boiler.snapshot().heat();
                long paidHeat = 40000L * source.efficiency() / 10000;
                require(elapsed >= 10 && supplied > 0 && supplied == source.rate() * (elapsed - 1)
                    && snapshot.fuelCount() == 0 && snapshot.heat() + supplied == paidHeat,
                    "actual paid heat conservation/rate mismatch " + source.id() + " elapsed=" + elapsed
                    + " paid=" + paidHeat + " remaining=" + snapshot.heat() + " supplied=" + supplied);
                var saved = host.box().saveWithoutMetadata(level.registryAccess());
                level.removeBlockEntity(host.pos());
                var restored = new MachineBlockEntity(host.pos(), host.box().getBlockState());
                restored.loadAdditional(saved, level.registryAccess());
                level.setBlockEntity(restored);
                require(!restored.hasUnreadableSurvivalSteamState() && restored.survivalSteam().box.snapshot().equals(snapshot),
                    "paid native state changed during NBT reconstruction " + source.id());
                System.out.println("B03_SOLID_FAMILY_RUNTIME id=" + source.id() + " placement=REGISTERED_FIXTURE"
                    + " emptyBefore=0 coalPaid=1 ticks=" + elapsed + " rate=" + source.rate()
                    + " efficiency=" + source.efficiency() + " potential=" + paidHeat
                    + " supplied=" + supplied + " retained=" + snapshot.heat() + " restored=true result=PASS");
            }
        }).thenSucceed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
