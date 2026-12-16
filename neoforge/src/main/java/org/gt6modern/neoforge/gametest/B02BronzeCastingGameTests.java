// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BronzeCastingGameTests {
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final MaterialId BRONZE = MaterialId.gt6Modern("bronze");
    private static final ResourceLocation BLOCK_SOLID =
        ResourceLocation.parse(MaterialFormKeys.formItemId("block_solid").toString());

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 900)
    public void copperAndTinProducePaidCastBronze(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(3, 1, 3));
        var basinPos = new BlockPos(origin.getX(), 64, origin.getZ());
        var faucetPos = basinPos.above(2);
        var sourcePos = faucetPos.north();
        require(level.hasChunkAt(basinPos), "casting fixture chunk is not loaded");
        place(helper, basinPos, 1755); // Ceramic basin, one 9 U block.
        level.setBlockAndUpdate(basinPos.above(), Blocks.AIR.defaultBlockState());
        place(helper, faucetPos, 1700);
        place(helper, sourcePos, 1022); // Steel crucible, above bronze melting temperature.
        level.setBlockAndUpdate(sourcePos.above(2), Blocks.STONE.defaultBlockState());
        require(level.getBlockEntity(sourcePos) instanceof ToolSmelteryBlockEntity
            && level.getBlockEntity(basinPos) instanceof ToolMoldBlockEntity, "casting endpoints not registered");
        var source = (ToolSmelteryBlockEntity) level.getBlockEntity(sourcePos);
        var basin = (ToolMoldBlockEntity) level.getBlockEntity(basinPos);
        var heat = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, sourcePos, Direction.DOWN);
        require(heat != null && heat.energyType().equals(StarterEnergyTypes.HEAT), "missing lower HU capability");
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        require(thermal(helper, source).getList("contents", Tag.TAG_COMPOUND).isEmpty()
            && basin.thermalSnapshot().content().isEmpty(), "vessels must begin empty");
        var copper = drop(player, sourcePos, "copper", 9);
        var tin = drop(player, sourcePos, "tin", 3);

        helper.startSequence().thenWaitUntil(() -> {
            var state = thermal(helper, source);
            require(!copper.isAlive() && !tin.isAlive() && amount(state, "copper") == 9 * U
                && amount(state, "tin") == 3 * U && amount(state, "bronze") == 0,
                "awaiting actual solid copper and tin intake");
        }).thenExecute(() -> {
            click(player, faucetPos, Direction.EAST);
            require(basin.thermalSnapshot().content().isEmpty()
                && amount(thermal(helper, source), "copper") == 9 * U
                && amount(thermal(helper, source), "tin") == 3 * U, "cold offer improperly drained metal");
        }).thenWaitUntil(() -> {
            var state = thermal(helper, source);
            long temperature = state.getLong("temperature");
            if (amount(state, "bronze") == 12 * U) {
                require(temperature >= 1357 && amount(state, "copper") == 0 && amount(state, "tin") == 0,
                    "actual bronze did not preserve the paid 3:1 melt");
                return;
            }
            if (temperature < 1370) {
                var received = heat.receive(new EnergyPacket(StarterEnergyTypes.HEAT, temperature < 1200 ? 1000 : 400, 1),
                    false);
                require(received.acceptedPackets() == 1 && !received.overcharged(), "registered HU cap rejected heat");
            }
            require(false, "awaiting actual bronze alloy at K=" + temperature);
        }).thenExecute(() -> {
            click(player, faucetPos, Direction.EAST);
            var cast = basin.thermalSnapshot().content();
            require(cast.filter(m -> m.materialId().equals(BRONZE) && m.amount().units() == 9 * U).isPresent()
                && amount(thermal(helper, source), "bronze") == 3 * U, "faucet did not conserve 12 U -> 9 U + 3 U");
            click(player, faucetPos, Direction.EAST);
            require(amount(thermal(helper, source), "bronze") == 3 * U, "repeated faucet click spent the remainder");
        }).thenWaitUntil(() -> require(basin.thermalSnapshot().output()
            .filter(m -> m.materialId().equals(BRONZE) && m.amount().units() == 9 * U)
            .isPresent() && basin.temperatureKelvin() <= 315, "awaiting actual cool bronze cast"))
            .thenExecute(() -> {
                click(player, basinPos, Direction.UP);
                var result = player.getMainHandItem();
                require(result.getCount() == 1 && BuiltInRegistries.ITEM.getKey(result.getItem()).equals(BLOCK_SOLID)
                    && BRONZE.equals(MaterialFormStacks.material(result)), "bare-hand pickup did not yield one bronze block");
                require(basin.thermalSnapshot().output().isEmpty(), "paid cast output was not debited");
                click(player, basinPos, Direction.UP);
                require(player.getMainHandItem().getCount() == 1
                    && amount(thermal(helper, source), "bronze") == 3 * U, "duplicate cast or lost source remainder");
            }).thenSucceed();
    }

    private static ItemEntity drop(ServerPlayer player, BlockPos source, String material, int count) {
        player.setItemInHand(InteractionHand.MAIN_HAND, MaterialFormStacks.create(MaterialId.gt6Modern(material), "ingot", count));
        require(player.getMainHandItem().getCount() == count, "incorrect input stack of " + material);
        player.setPos(source.getCenter().add(0, 1, 1));
        var entity = player.drop(player.getMainHandItem().split(count), false);
        require(entity != null && player.getMainHandItem().isEmpty(), "failed paid drop of " + material);
        var mouth = source.getCenter().add(0, .4, 0);
        entity.setPos(mouth.x, mouth.y, mouth.z);
        entity.setDeltaMovement(Vec3.ZERO);
        return entity;
    }

    private static void click(ServerPlayer player, BlockPos pos, Direction side) {
        player.setPos(pos.getCenter().add(2, 0, 0));
        var point = Vec3.atCenterOf(pos).add(side.getStepX() * .5, side.getStepY() * .5, side.getStepZ() * .5);
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(point, side, pos, false));
    }

    private static void place(GameTestHelper helper, BlockPos pos, int id) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id));
        helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
    }

    private static CompoundTag thermal(GameTestHelper helper, ToolSmelteryBlockEntity source) {
        return source.saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_smeltery").getCompound("thermal");
    }

    private static long amount(CompoundTag thermal, String material) {
        return thermal.getList("contents", Tag.TAG_COMPOUND).stream()
            .map(value -> (CompoundTag) value)
            .filter(value -> value.getString("material").equals("gt6modern:" + material))
            .mapToLong(value -> value.getLong("amount")).sum();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
