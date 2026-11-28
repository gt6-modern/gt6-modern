// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03VanillaPlankFuelGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 500)
    public static void bronzeConsumesRealPlankAndRestoresPaidAsh(GameTestHelper helper) { run(helper, 1102); }
    @GameTest(template = TEMPLATE, timeoutTicks = 500)
    public static void brickConsumesRealPlankAndRestoresPaidAsh(GameTestHelper helper) { run(helper, 1199); }

    private static void run(GameTestHelper helper, int id) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/" + id)).get();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        var inventory = host.itemHandler(Direction.UP);
        check(inventory.insertItem(0, new ItemStack(Items.OAK_PLANKS), false).isEmpty(), "real plank not accepted");
        host.survivalSteam().ignite();
        helper.startSequence().thenWaitUntil(() -> {
            var s = host.survivalSteam().box.snapshot();
            check(s.fuelCount() == 0 && s.pendingAsh() == 1, "waiting paid plank and pending ash");
            check(s.heat() == (id == 1102 ? 5625 : 1875), "incorrect paid heat " + s.heat());
            check("gt6modern:ashes".equals(s.pendingMaterial()) && "tiny_dust".equals(s.pendingForm()), "wrong pending ash");
        }).thenExecute(() -> {
            var saved = host.saveWithoutMetadata(level.registryAccess());
            var cold = new MachineBlockEntity(pos, host.getBlockState());
            cold.loadAdditional(saved, level.registryAccess());
            check(!cold.hasUnreadableSurvivalSteamState(), "valid plank state quarantined");
            check(cold.survivalSteam().box.snapshot().equals(host.survivalSteam().box.snapshot()), "paid state changed on reload");
        }).thenWaitUntil(() -> {
            var ash = host.itemHandler(Direction.DOWN).getStackInSlot(1);
            check(ash.getCount() == 1, "waiting naturally deposited ash");
            check("gt6modern:ashes".equals(MaterialFormStacks.material(ash).toString()), "wrong ash material");
            check(((org.gt6modern.neoforge.item.MaterialFormItem) ash.getItem()).form().path().equals("dust_tiny"), "wrong ash form");
        }).thenExecute(() -> {
            var ash = host.itemHandler(Direction.DOWN).extractItem(1, 64, false);
            check(ash.getCount() == 1 && host.itemHandler(Direction.DOWN).extractItem(1, 64, false).isEmpty(), "ash duplicated");
        }).thenSucceed();
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
