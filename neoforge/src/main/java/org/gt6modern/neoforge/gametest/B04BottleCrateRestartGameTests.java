// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.gt6modern.neoforge.gametest.B04BottleCrateGameTests.*;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.BottleCrateState;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/** Explicit two-process gates, never scanned into the default GameTest suite. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04BottleCrateRestartGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos BASE = new BlockPos(13572, 100, 13572);
    private static final BlockPos MARKER = BASE.north(3);
    private static final BlockPos PORTABLE = BASE.east(8);

    @SubscribeEvent
    public static void registerBottleCrateRestartTests(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.bottleCrateRestartTests")) event.register(B04BottleCrateRestartGameTests.class);
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 200)
    public static void prepareBottleCratesAndPortableCarrierForSeparateProcessRestart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        force(level, true);
        // A synchronous getChunk is not enough: new item entities are hidden until
        // the forced ticket has made the entity section accessible/ticking.
        helper.startSequence().thenWaitUntil(() -> require(
            level.areEntitiesLoaded(ChunkPos.asLong(BASE)) && level.isPositionEntityTicking(BASE),
            "waiting for the far restart chunk's entity tracking")).thenExecute(() -> {
            require(level.isEmptyBlock(MARKER) && level.isEmptyBlock(PORTABLE), "restart marker/carrier position occupied");
            String run = UUID.randomUUID().toString();
            for (var wood : BottleCrateState.WOODS) {
                BlockPos pos = BASE.east(wood.index());
                require(level.isEmptyBlock(pos), "restart crate position occupied");
                level.setBlockAndUpdate(pos, block(wood.machineId()).setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
                var host = (MachineBlockEntity) level.getBlockEntity(pos);
                for (int slot = 0; slot < 9; slot++) host.bottleCrate().setItem(slot, sample(run, slot));
            }
            level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
            CompoundTag data = new CompoundTag();
            data.putString("process", PROCESS); data.putString("run", run);
            ItemStack marker = new ItemStack(Items.PAPER);
            marker.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            Container chest = (Container) level.getBlockEntity(MARKER);
            chest.setItem(0, marker);
            level.setBlockAndUpdate(PORTABLE, block(BottleCrateState.WOODS.getFirst().machineId()));
            var host = (MachineBlockEntity) level.getBlockEntity(PORTABLE);
            for (int slot = 0; slot < 9; slot++) host.bottleCrate().setItem(slot, sample(run, slot));
            require(level.destroyBlock(PORTABLE, true), "portable source destruction failed");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(PORTABLE).inflate(1.4));
            require(drops.size() == 1 && drops.getFirst().getItem().getMaxStackSize() == 1, "portable native drop missing");
            chest.setItem(1, drops.getFirst().getItem().copy());
            drops.getFirst().discard();
            force(level, false);
            com.mojang.logging.LogUtils.getLogger().info(
                "B04_BOTTLE_RESTART_PREPARED process={} run={} worldCrates=6 portableCarriers=1; save-all flush then stop required", PROCESS, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 220)
    public static void verifyBottleCratesAndPortableCarrierAfterSeparateProcessRestart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        force(level, true);
        // A synchronous getChunk is not enough: new item entities are hidden until
        // the forced ticket has made the entity section accessible/ticking.
        helper.startSequence().thenWaitUntil(() -> require(
            level.areEntitiesLoaded(ChunkPos.asLong(BASE)) && level.isPositionEntityTicking(BASE),
            "waiting for the far restart chunk's entity tracking")).thenExecute(() -> {
            require(level.getBlockEntity(MARKER) instanceof Container, "persisted marker absent");
            Container chest = (Container) level.getBlockEntity(MARKER);
            CustomData custom = chest.getItem(0).get(DataComponents.CUSTOM_DATA);
            require(custom != null, "persisted marker content absent");
            CompoundTag data = custom.copyTag();
            String run = data.getString("run"), previous = data.getString("process");
            require(!run.isEmpty() && !previous.isEmpty() && !PROCESS.equals(previous), "restart verification requires a different process");
            for (var wood : BottleCrateState.WOODS) {
                BlockPos pos = BASE.east(wood.index());
                require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "persisted crate missing " + wood.name());
                var host = (MachineBlockEntity) level.getBlockEntity(pos);
                require(host.entry().id().toString().equals(wood.machineId())
                    && host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == Direction.EAST, "crate identity/facing not restored");
                verifySlots(host, run);
            }
            try (Fixture f = new Fixture(helper)) {
                f.actor.setPos(Vec3.atCenterOf(PORTABLE).add(0, 0, 2));
                f.set(PORTABLE.below(), Blocks.STONE.defaultBlockState());
                ItemStack carrier = chest.removeItemNoUpdate(1);
                require(carrier.getCount() == 1 && carrier.getMaxStackSize() == 1, "portable item/components did not persist");
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, carrier);
                require(click(f.actor, PORTABLE.below(), Direction.UP, new Vec3(.5, 1, .5)).consumesAction(), "persisted portable carrier placement failed");
                require(f.actor.getMainHandItem().isEmpty(), "persisted carrier not consumed on placement");
                var restored = (MachineBlockEntity) level.getBlockEntity(PORTABLE);
                verifySlots(restored, run);
                restored.bottleCrate().clearContent();
                level.setBlockAndUpdate(PORTABLE, Blocks.AIR.defaultBlockState());
            }
            for (var wood : BottleCrateState.WOODS) {
                BlockPos pos = BASE.east(wood.index());
                var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
                require(handler != null, "restored capability missing");
                for (int slot = 0; slot < 9; slot++) {
                    require(ItemStack.matches(sample(run, slot), handler.extractItem(slot, 64, false)), "restored capability extraction mismatch");
                    require(handler.extractItem(slot, 64, false).isEmpty(), "restored extraction duplicated content");
                }
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            chest.clearContent();
            level.setBlockAndUpdate(MARKER, Blocks.AIR.defaultBlockState());
            force(level, false);
            com.mojang.logging.LogUtils.getLogger().info(
                "B04_BOTTLE_RESTART_VERIFIED process={} previousProcess={} run={} worldCrates=6 portableCarriers=1 restoredSlots=63", PROCESS, previous, run);
        }).thenSucceed();
    }

    private static ItemStack sample(String run, int slot) {
        if (slot != 8) return named(slot + 2, run + ":slot:" + slot);
        ItemStack potion = new ItemStack(Items.POTION);
        potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.LONG_NIGHT_VISION));
        CompoundTag data = new CompoundTag();
        data.putString("run", run); data.putInt("slot", slot);
        potion.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return potion;
    }
    private static void verifySlots(MachineBlockEntity host, String run) {
        require(host != null && host.bottleCrate() != null, "restored Bottle Crate runtime missing");
        for (int slot = 0; slot < 9; slot++) require(ItemStack.matches(sample(run, slot), host.bottleCrate().getItem(slot)), "slot components/count changed " + slot);
    }
    private static void force(ServerLevel level, boolean force) { level.setChunkForced(BASE.getX() >> 4, BASE.getZ() >> 4, force); }
}
