// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAutomaticAnvilGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void negativeReturnStrokeInvokesTheActualAnvilCallbackAndSpendsBothMachines(GameTestHelper helper) {
        BlockPos anvilRelative = new BlockPos(3, 1, 3);
        BlockPos hammerRelative = anvilRelative.above();
        helper.setBlock(anvilRelative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")));
        helper.setBlock(hammerRelative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/autotool/15001")).defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.DOWN));
        BlockPos anvil = helper.absolutePos(anvilRelative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(anvil.getX() + 2, anvil.getY(), anvil.getZ());
        var ingot = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1);
        for (double x : new double[] {.25, .75}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ingot.copy());
            player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(anvil.getX() + x, anvil.getY() + 1, anvil.getZ() + .5),
                    Direction.UP, anvil, false));
            require(player.getMainHandItem().isEmpty(), "automatic-anvil fixture did not fill both source slots");
        }
        var energy = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(hammerRelative), Direction.UP);
        require(energy != null, "automatic hammer rear KU capability missing");
        var positive = energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 8, 1), false);
        require(positive.acceptedPackets() == 1 && !positive.overcharged() && positive.storedUnits() == 8,
            "automatic hammer did not store its source-sized positive pull stroke");
        require(energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -8, 1), false).acceptedPackets() == 1,
            "automatic hammer rejected its negative return stroke");
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            var saved = helper.getLevel().getBlockEntity(anvil).saveWithoutMetadata(helper.getLevel().registryAccess());
            long durability = saved.getCompound("gt6modern_tool_anvil").getLong("durability");
            require(durability == 990000,
                "automatic callback did not commit the anvil's source10000 work; durability=" + durability);
            ItemStack expected = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot_double", 1);
            long outputs = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(anvil).inflate(2)).stream()
                .map(ItemEntity::getItem).filter(stack -> ItemStack.isSameItemSameComponents(stack, expected))
                .mapToLong(ItemStack::getCount).sum();
            outputs += player.getInventory().items.stream()
                .filter(stack -> ItemStack.isSameItemSameComponents(stack, expected))
                .mapToLong(ItemStack::getCount).sum();
            require(outputs == 1, "automatic hammer did not route its source callback into the real anvil recipe");
        }).thenSucceed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
