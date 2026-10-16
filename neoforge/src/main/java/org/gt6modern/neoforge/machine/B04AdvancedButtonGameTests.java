// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04AdvancedButtonGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos REL = new BlockPos(2, 2, 2);
    private static MachineBlockEntity place(GameTestHelper h, Direction direction) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/placeable/32711"));
        require(block instanceof AdvancedButtonBlock, "32711 not dispatched to button block");
        var pos = h.absolutePos(REL);
        h.getLevel().setBlockAndUpdate(pos, block.defaultBlockState().setValue(AdvancedButtonBlock.BUTTON_FACING, direction));
        var host = (MachineBlockEntity) h.getLevel().getBlockEntity(pos);
        require(host != null && host.advancedButton() != null, "missing button runtime"); return host;
    }
    private static void tick(GameTestHelper h, MachineBlockEntity host) {
        var state = host.getBlockState();
        var ticker = ((EntityBlock) state.getBlock()).getTicker(h.getLevel(), state, org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(host.entry().family()));
        require(ticker != null, "missing production ticker"); ticker.tick(h.getLevel(), host.getBlockPos(), state, host);
    }
    private static CompoundTag save(GameTestHelper h, MachineBlockEntity host) {
        return host.saveWithoutMetadata(h.getLevel().registryAccess());
    }
    private static void require(boolean ok, String message) { if (!ok) throw new GameTestAssertException(message); }

    @GameTest(template = TEMPLATE)
    public static void sixFacingButtonPressTimerAndRawStrongQuery(GameTestHelper h) {
        for (Direction facing : Direction.values()) {
            var host = place(h, facing); var r = host.advancedButton();
            require(r.press(), "press refused");
            for (Direction query : Direction.values()) {
                require(host.getBlockState().getSignal(h.getLevel(), host.getBlockPos(), query) == 15, "weak face");
                require(host.getBlockState().getDirectSignal(h.getLevel(), host.getBlockPos(), query)
                    == (query == facing ? 15 : 0), "raw strong query must equal facing");
            }
            for (int i = 0; i < 20; i++) tick(h, host);
            require(r.weakSignal() == 15 && r.snapshot().remaining() == 0, "released before negative countdown");
            tick(h, host); require(r.weakSignal() == 0, "did not release at tick 21");
            h.getLevel().removeBlock(host.getBlockPos(), false);
        }
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void passiveButtonNeverGeneratesEnergyOrDirtiesIdleChunk(GameTestHelper h) {
        var host = place(h, Direction.UP); var chunk = h.getLevel().getChunkAt(host.getBlockPos());
        boolean unsaved = chunk.isUnsaved(); var energy = host.energyState();
        try {
            chunk.setUnsaved(false);
            for (int i = 0; i < 100; i++) tick(h, host);
            require(!chunk.isUnsaved(), "idle button dirtied chunk");
            require(energy.equals(host.energyState()) && host.lastEmittedUnits() == 0, "idle button generated energy");
            for (Direction side : Direction.values()) {
                require(host.nativeEnergyHandler(side) == null && host.itemHandler(side) == null && host.fluidHandler(side) == null,
                    "passive button exposed a resource port");
                require(!host.canInstallAttachment(org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(side)), "button accepted cover");
            }
            require(host.advancedButton().press(), "press refused"); chunk.setUnsaved(false); tick(h, host);
            require(chunk.isUnsaved(), "active persisted countdown did not dirty");
            require(energy.equals(host.energyState()) && host.lastEmittedUnits() == 0, "active button generated energy");
        } finally { if (unsaved) chunk.setUnsaved(true); }
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void timerRestoresIntoNewHostAndStaleOwnerCannotActivate(GameTestHelper h) {
        var old = place(h, Direction.WEST); old.advancedButton().press();
        for (int i = 0; i < 7; i++) tick(h, old);
        var saved = save(h, old); var expected = old.advancedButton().snapshot();
        old.onChunkUnloaded(); tick(h, old);
        require(!old.advancedButton().press() && expected.equals(old.advancedButton().snapshot()), "unloaded owner advanced");
        var pos = old.getBlockPos(); var block = old.getBlockState();
        h.getLevel().removeBlockEntity(pos);
        var restored = (MachineBlockEntity) ((EntityBlock) block.getBlock()).newBlockEntity(pos, block);
        require(restored != null, "new host missing"); restored.loadAdditional(saved, h.getLevel().registryAccess());
        h.getLevel().setBlockEntity(restored);
        require(!old.advancedButton().press(), "stale owner mutated");
        require(expected.equals(restored.advancedButton().snapshot()), "timer/config not restored");
        for (int i = 0; i < 14; i++) tick(h, restored);
        require(restored.advancedButton().weakSignal() == 0, "restored timer did not expire");
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void sourceToolModesLampAndInversionUseWorldInput(GameTestHelper h) {
        var host = place(h, Direction.UP); var r = host.advancedButton();
        require(r.tool("softhammer", false) && r.weakSignal() == 15, "output inversion");
        require(r.press() && r.weakSignal() == 0, "inverted press");
        for (int i = 0; i < 21; i++) tick(h, host);
        require(r.weakSignal() == 15, "inverted release");
        require(r.tool("monkeywrench", true) && r.snapshot().lampMode(), "lamp transition");
        require(!r.press() && r.remoteActivate(), "lamp activation contract");
        var neighbor = host.getBlockPos().east();
        h.getLevel().setBlockAndUpdate(neighbor, net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
        tick(h, host); require(r.snapshot().active() && r.weakSignal() == 0, "lamp input/output");
        h.getLevel().removeBlock(neighbor, false); tick(h, host);
        require(!r.snapshot().active() && r.weakSignal() == 0, "lamp lost input");
        require(r.tool("monkeywrench", false) && !r.snapshot().lampMode() && r.snapshot().duration() == 0,
            "lamp exits to latch");
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void blockClickAndToolEntryPointsRespectAuthorityAndWear(GameTestHelper h) {
        var host = place(h, Direction.NORTH); var pos = host.getBlockPos();
        var block = (AdvancedButtonBlock) host.getBlockState().getBlock();
        var actor = B04MechanicalSafeGameTests.player(h.getLevel(), pos);
        try {
            var hit = new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), Direction.NORTH, pos, false);
            actor.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            block.useWithoutItem(host.getBlockState(), h.getLevel(), pos, actor, hit);
            require(!host.advancedButton().snapshot().active(), "spectator pressed button");
            actor.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            actor.setPos(pos.getX() + 100, pos.getY(), pos.getZ());
            block.useWithoutItem(host.getBlockState(), h.getLevel(), pos, actor, hit);
            require(!host.advancedButton().snapshot().active(), "distant player pressed button");
            actor.setPos(pos.getCenter().add(0, 0, 2));
            require(block.useWithoutItem(host.getBlockState(), h.getLevel(), pos, actor, hit)
                == net.minecraft.world.InteractionResult.SUCCESS, "authorized click failed");
            var tool = B04MechanicalSafeGameTests.wrench("screwdriver", "steel");
            var before = tool.copy();
            require(block.useItemOn(tool, host.getBlockState(), h.getLevel(), pos, actor,
                net.minecraft.world.InteractionHand.MAIN_HAND, hit) == net.minecraft.world.ItemInteractionResult.SUCCESS,
                "screwdriver entry failed");
            require(host.advancedButton().snapshot().duration() == 21 && !net.minecraft.world.item.ItemStack.matches(before, tool),
                "tool setting or wear missing");
        } finally { B04MechanicalSafeGameTests.close(actor); }
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void realLootAndPlacementRetainSettingsAndOpaqueDataWithoutPressedTimer(GameTestHelper h) {
        var host = place(h, Direction.EAST); var pos = host.getBlockPos();
        var block = (AdvancedButtonBlock) host.getBlockState().getBlock();
        host.advancedButton().tool("screwdriver", true); host.advancedButton().tool("chisel", true);
        host.advancedButton().press();
        var drops = net.minecraft.world.level.block.Block.getDrops(host.getBlockState(), h.getLevel(), pos, host);
        require(drops.size() == 1 && drops.getFirst().is(block.asItem()), "button loot shape");
        h.getLevel().removeBlock(pos, false); var restored = place(h, Direction.DOWN);
        block.setPlacedBy(h.getLevel(), pos, restored.getBlockState(), null, drops.getFirst());
        require(!restored.advancedButton().snapshot().active() && restored.advancedButton().snapshot().remaining() == 0,
            "pressed timer survived item drop");
        require(restored.advancedButton().snapshot().duration() == 40 && restored.advancedButton().snapshot().designType() == 1,
            "settings lost in loot/placement");
        var supported = save(h, restored); var invalid = supported.copy(); invalid.getCompound("gt6modern_machine").getCompound("advanced_button").putString("unknown_paid_state", "preserve nested state");
        restored.loadAdditional(invalid, h.getLevel().registryAccess()); var raw = invalid.get("gt6modern_machine").copy();
        drops = net.minecraft.world.level.block.Block.getDrops(restored.getBlockState(), h.getLevel(), pos, restored);
        require(drops.size() == 1, "opaque button cannot be recovered as item");
        h.getLevel().removeBlock(pos, false); var opaque = place(h, Direction.UP);
        block.setPlacedBy(h.getLevel(), pos, opaque.getBlockState(), null, drops.getFirst());
        require(opaque.advancedButton().unreadable() && raw.equals(save(h, opaque).get("gt6modern_machine")),
            "opaque envelope lost in real loot/placement");
        opaque.loadAdditional(supported, h.getLevel().registryAccess());
        require(!opaque.advancedButton().unreadable(), "nested-unknown owner did not recover from supported replacement");
        h.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public static void poweredRemovalDeassertsWireAndLampBeyondStrongSupport(GameTestHelper h) {
        var host = place(h, Direction.NORTH); var level = h.getLevel(); var pos = host.getBlockPos();
        var support = pos.south(); var wire = pos.south(2); var lamp = pos.south(3);
        level.setBlockAndUpdate(support, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(wire.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        // Vanilla item placement starts from a cross; defaultBlockState is an isolated dot
        // that can receive power while intentionally emitting no horizontal signal.
        var dust = net.minecraft.world.level.block.Blocks.REDSTONE_WIRE.defaultBlockState();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            dust = dust.setValue(net.minecraft.world.level.block.RedStoneWireBlock.PROPERTY_BY_DIRECTION.get(side),
                net.minecraft.world.level.block.state.properties.RedstoneSide.SIDE);
        }
        level.setBlockAndUpdate(wire, dust);
        level.setBlockAndUpdate(lamp, net.minecraft.world.level.block.Blocks.REDSTONE_LAMP.defaultBlockState());
        require(host.advancedButton().press(), "powered-removal press refused");
        h.runAfterDelay(2, () -> {
            require(level.getBlockState(wire).getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER) > 0,
                "strong support did not power real wire");
            require(level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT),
                "strong support did not light real lamp");
            level.removeBlock(pos, false);
            require(host.isRemoved(), "old button BE not inert on removal");
            h.runAfterDelay(5, () -> {
                require(level.getBlockState(wire).getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER) == 0,
                    "wire retained stale power beyond removed button support");
                require(!level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT),
                    "lamp retained stale power beyond removed button support");
                h.succeed();
            });
        });
    }
    @GameTest(template = TEMPLATE)
    public static void opaqueFutureAndMalformedStateSurviveSaveAndRecover(GameTestHelper h) {
        var host = place(h, Direction.SOUTH); host.advancedButton().press(); var good = save(h, host);
        for (int kind = 0; kind < 4; kind++) {
            var bad = good.copy();
            if (kind == 0) bad.getCompound("gt6modern_machine").getCompound("advanced_button").putInt("schema_version", 99);
            if (kind == 1) bad.put("gt6modern_machine", IntTag.valueOf(17));
            if (kind == 2) bad.getCompound("gt6modern_machine").putString("unknown_paid_state", "preserve");
            if (kind == 3) bad.getCompound("gt6modern_machine").getCompound("advanced_button").putString("unknown_paid_state", "preserve nested state");
            var raw = bad.get("gt6modern_machine").copy(); host.loadAdditional(bad, h.getLevel().registryAccess());
            require(host.advancedButton().unreadable(), "opaque payload activated");
            require(!host.advancedButton().press() && host.advancedButton().weakSignal() == 0, "opaque control not inert");
            tick(h, host);
            require(raw.equals(save(h, host).get("gt6modern_machine")), "opaque payload changed on resave");
            require(raw.equals(host.advancedButton().portable()), "opaque payload changed on portable recovery");
            host.loadAdditional(good, h.getLevel().registryAccess());
            require(!host.advancedButton().unreadable() && host.advancedButton().snapshot().remaining() == 20, "valid replacement did not recover");
        }
        h.succeed();
    }
}
