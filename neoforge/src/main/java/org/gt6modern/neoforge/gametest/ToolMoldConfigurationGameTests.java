// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldConfigurationGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void monkeyWrenchConfigurationSurvivesReloadAndSoftHammerKeepsCarvedShape(GameTestHelper helper) {
        var mold = place(helper, 1055);
        use(helper, mold, "chisel", .2, .2);
        use(helper, mold, "monkey_wrench", .1, .5); // west edge selects WEST, not top-center redstone.
        use(helper, mold, "monkey_wrench", .5, .5);
        var saved = mold.saveWithoutMetadata(helper.getLevel().registryAccess());
        var restored = new ToolMoldBlockEntity(mold.getBlockPos(), mold.getBlockState());
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.getLevel().removeBlockEntity(mold.getBlockPos());
        helper.getLevel().setBlockEntity(restored);
        var configuration = restored.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("ToolMold");
        require(configuration.getInt("AutoDirections") == 16 && configuration.getBoolean("UseRedstone")
            && restored.shapeMask() == 1, "monkey-wrench WEST/redstone configuration was not persisted with carved shape");
        use(helper, restored, "softhammer", .5, .5);
        var reset = restored.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("ToolMold");
        require(reset.getInt("AutoDirections") == 0 && !reset.getBoolean("UseRedstone") && restored.shapeMask() == 1,
            "soft hammer did not clear only auto/redstone configuration");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void clientUpdateTagCarriesTheSameActualShapeAndThermalState(GameTestHelper helper) {
        var mold = place(helper, 1055);
        use(helper, mold, "chisel", .2, .2);
        var clientCopy = new ToolMoldBlockEntity(mold.getBlockPos(), mold.getBlockState());
        clientCopy.loadWithComponents(mold.getUpdateTag(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        require(clientCopy.shapeMask() == 1 && clientCopy.thermalSnapshot().equals(mold.thermalSnapshot())
            && mold.getUpdatePacket() != null, "client update packet/tag discarded authoritative shape or thermal state");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void invalidReloadDoesNotPartiallyOverwriteExistingCarvedShape(GameTestHelper helper) {
        var mold = place(helper, 1055);
        use(helper, mold, "chisel", .2, .2);
        var snapshot = mold.thermalSnapshot();
        var bad = mold.saveWithoutMetadata(helper.getLevel().registryAccess());
        bad.getCompound("ToolMold").putInt("Shape", 16);
        bad.getCompound("ToolMold").putLong("Kelvin", -1);
        try { mold.loadWithComponents(bad, helper.getLevel().registryAccess()); }
        catch (IllegalArgumentException invalidSave) { /* State rejection must remain atomic. */ }
        require(mold.shapeMask() == 1 && mold.thermalSnapshot().equals(snapshot),
            "invalid persisted temperature partially overwrote the existing shape/state");
        helper.succeed();
    }
    private static ToolMoldBlockEntity place(GameTestHelper helper, int id) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id)).get().defaultBlockState());
        return (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }
    private static void use(GameTestHelper helper, ToolMoldBlockEntity mold, String name, double x, double z) {
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        var held = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + name)));
        ToolItemStateAdapter.write(held, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(mold.getBlockPos()).add(x, .1875, z), Direction.UP, mold.getBlockPos(), false);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, hit);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
