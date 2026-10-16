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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolMixingBowlBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMixingBowlLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos FIRST = new BlockPos(3, 1, 3);
    private static final BlockPos SECOND = new BlockPos(5, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void savedItemsAndInputFluidRestoreAtomically(GameTestHelper helper) {
        Fixture first = place(helper, FIRST);
        first.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 3));
        use(first, Direction.NORTH);
        IFluidHandler fluid = capability(first);
        require(fluid.fill(new FluidStack(Fluids.WATER, 750), IFluidHandler.FluidAction.EXECUTE) == 750,
            "mixing fixture could not seed its actual input tank");
        var saved = first.bowl.saveWithoutMetadata(helper.getLevel().registryAccess());
        Fixture restored = place(helper, SECOND);
        restored.bowl.loadWithComponents(saved, helper.getLevel().registryAccess());
        var again = restored.bowl.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_mixing_bowl");
        require(again.getList("input_tanks", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).getLong("amount_mb") == 750,
            "mixing reload discarded its source input fluid");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualPlungerTrashesOutputBeforeInputAndChargesOnlyRemovedAmount(GameTestHelper helper) {
        Fixture fixture = place(helper, FIRST);
        var saved = fixture.bowl.saveWithoutMetadata(helper.getLevel().registryAccess());
        var data = saved.getCompound("gt6modern_mixing_bowl");
        data.putInt("version", 1);
        data.put("input_tanks", tanks("minecraft:water", 500, 6));
        data.put("output_tanks", tanks("minecraft:water", 1500, 2));
        saved.put("gt6modern_mixing_bowl", data);
        fixture.bowl.loadWithComponents(saved, helper.getLevel().registryAccess());
        ItemStack plunger = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_plunger")));
        ToolItemStateAdapter.write(plunger, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100_000, 0, 0, 0, 0, "default"));
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, plunger);
        use(fixture, Direction.NORTH);
        var after = fixture.bowl.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_mixing_bowl");
        require(after.getList("output_tanks", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).getLong("amount_mb") == 500
            && after.getList("input_tanks", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).getLong("amount_mb") == 500,
            "plunger did not remove one bucket from output before touching input");
        require(ToolItemStateAdapter.read(plunger).orElseThrow().damage() == 10,
            "mixing plunger did not charge exactly its removed source work");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void nonMixerHeldTopStillProcessesStoredRecipeBeforeInsertion(GameTestHelper helper) {
        Fixture fixture = place(helper, FIRST);
        for (ItemStack input : new ItemStack[] {
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 3),
            MaterialFormStacks.create(MaterialId.gt6Modern("tin"), "dust", 1) }) {
            fixture.player.setItemInHand(InteractionHand.MAIN_HAND, input); use(fixture, Direction.UP);
        }
        ItemStack marker = new ItemStack(Items.STICK);
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, marker);
        use(fixture, Direction.UP);
        require(fixture.player.getMainHandItem().is(Items.STICK),
            "non-mixer held top was inserted before the source recipe attempt");
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(fixture, Direction.EAST);
        require(fixture.player.getInventory().items.stream().anyMatch(stack -> stack.is(
            BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_0")))),
            "non-mixer held top did not complete the stored source recipe");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void emptyInputAcceptsHeavySimpleWaterButRejectsHotLava(GameTestHelper helper) {
        Fixture fixture = place(helper, FIRST);
        IFluidHandler handler = capability(fixture);
        require(handler.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.SIMULATE) == 0,
            "empty mixing input admitted a hot non-source fluid");
        require(handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
            "empty mixing input rejected heavy simple water");
        require(handler.fill(new FluidStack(Fluids.WATER, 500), IFluidHandler.FluidAction.EXECUTE) == 500,
            "same-fluid mixing input did not bypass new-slot classification");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void filledContainerPrecedesTopItemInsertionAndEmptyContainerCanDrainInput(GameTestHelper helper) {
        Fixture fixture = place(helper, FIRST);
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        use(fixture, Direction.UP);
        require(fixture.player.getMainHandItem().is(Items.BUCKET)
            && capability(fixture).getFluidInTank(0).getAmount() == 1000,
            "filled container was inserted as an item before its fluid entered the top input");
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        use(fixture, Direction.NORTH);
        require(fixture.player.getMainHandItem().is(Items.WATER_BUCKET)
            && capability(fixture).getFluidInTank(0).isEmpty(),
            "empty hand container could not drain a source input tank after output priority");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void fakePlayerCannotMutateTheHandOnlyMixingBoundary(GameTestHelper helper) {
        Fixture fixture = place(helper, FIRST);
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
            new com.mojang.authlib.GameProfile(java.util.UUID.fromString("7fbd1a4e-63d4-4b91-a794-e53cd642354e"), "MixingFake"));
        fake.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        fake.gameMode.useItemOn(fake, helper.getLevel(), fake.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(fixture.pos).add(0, .5, 0), Direction.UP, fixture.pos, false));
        require(fake.getMainHandItem().is(Items.WATER_BUCKET) && capability(fixture).getFluidInTank(0).isEmpty(),
            "fake player bypassed the source hand-only mixing boundary");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void breakingLoadedBowlDropsItsStoredItemExactlyOnce(GameTestHelper helper) {
        Fixture fixture = place(helper, FIRST);
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 3));
        use(fixture, Direction.NORTH);
        helper.getLevel().destroyBlock(fixture.pos, true, fixture.player);
        long dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(fixture.pos).inflate(2)).stream()
            .filter(entity -> entity.getItem().is(Items.COBBLESTONE)).mapToLong(entity -> entity.getItem().getCount()).sum();
        require(dropped == 3, "breaking loaded mixing bowl lost or duplicated its stored item");
        helper.succeed();
    }

    private static net.minecraft.nbt.ListTag tanks(String id, long firstAmount, int count) {
        var result = new net.minecraft.nbt.ListTag();
        for (int index = 0; index < count; index++) {
            var tank = new net.minecraft.nbt.CompoundTag();
            if (index == 0) { tank.putString("fluid_id", id); tank.putLong("amount_mb", firstAmount); }
            result.add(tank);
        }
        return result;
    }
    private static Fixture place(GameTestHelper helper, BlockPos relative) {
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32706")));
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return new Fixture(helper, pos, player, (ToolMixingBowlBlockEntity) helper.getLevel().getBlockEntity(pos));
    }
    private static IFluidHandler capability(Fixture fixture) {
        IFluidHandler result = fixture.helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, fixture.pos, Direction.UP);
        if (result == null) throw new GameTestAssertException("mixing bowl fluid capability missing");
        return result;
    }
    private static void use(Fixture fixture, Direction side) {
        Vec3 hit = Vec3.atCenterOf(fixture.pos).add(side.getStepX() * .5, side == Direction.UP ? .5 : 0, side.getStepZ() * .5);
        fixture.player.gameMode.useItemOn(fixture.player, fixture.helper.getLevel(), fixture.player.getMainHandItem(),
            InteractionHand.MAIN_HAND, new BlockHitResult(hit, side, fixture.pos, false));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
    private record Fixture(GameTestHelper helper, BlockPos pos, net.minecraft.server.level.ServerPlayer player,
        ToolMixingBowlBlockEntity bowl) { }
}
