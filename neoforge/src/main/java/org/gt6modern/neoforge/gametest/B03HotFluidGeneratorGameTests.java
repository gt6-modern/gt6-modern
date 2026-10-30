// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;
import org.gt6modern.core.energy.*;
import org.gt6modern.core.fuel.StarterFuelMaps;
import org.gt6modern.core.machine.HotFluidGeneratorDefinition;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.machine.*;
import org.gt6modern.neoforge.registration.Gt6Items;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.*;

/** Supplied parts and fluids; no semantic fuel, energy or terminal output injection. */
@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B03HotFluidGeneratorGameTests {
    static BlockState generator(int id, Direction face) {
        return machine("burning_box_generator", id).setValue(BlockStateProperties.FACING, face);
    }
    static FluidStack lava(int amount) { return new FluidStack(Fluids.LAVA, amount); }
    static void tick(HotFluidGeneratorBlockEntity host) {
        HotFluidGeneratorBlockEntity.serverTick(host.getLevel(), host.getBlockPos(), host.getBlockState(), host);
    }
    static HotFluidGeneratorBlockEntity placePaid(GameTestHelper helper, BlockPos pos, int id) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(pos.getCenter().add(0, 0, 2));
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.STONE.defaultBlockState());
        var stack = new ItemStack(generator(id, Direction.EAST).getBlock());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        require(((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
            stack, hit(pos.east(), Direction.WEST))).consumesAction() && stack.isEmpty(), "HOT placement must pay");
        require(level.getBlockEntity(pos) instanceof HotFluidGeneratorBlockEntity, "dedicated HOT owner missing");
        return (HotFluidGeneratorBlockEntity) level.getBlockEntity(pos);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "b03_hot_fluid")
    public void allEightPaidGeneratorsUseAllElevenRealFuelRowsAndFrontByproducts(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(new BlockPos(3, 3, 3));
        var adapter = new FluidStackAdapter();
        require(StarterFuelMaps.HOT.entries().size() == 11, "reviewed HOT row count changed");
        for (var definition : HotFluidGeneratorDefinition.all()) {
            for (var recipe : StarterFuelMaps.HOT.entries()) {
                var host = placePaid(helper, pos, definition.legacyId());
                require(host.state().input() == null && host.state().energy() == 0, "empty host created free fuel");
                tick(host); require(host.state().energy() == 0, "empty tick generated heat");
                var fuel = adapter.toPlatform(recipe.inputFluid().withAmount(100));
                var port = input(level, pos, Direction.DOWN);
                require(port.isFluidValid(0, fuel) && !port.isFluidValid(1, fuel), "HOT tank validity view");
                require(port.getFluidInTank(0).isEmpty() && port.getFluidInTank(1).isEmpty(), "new tank view is nonempty");
                require(port.fill(fuel, FluidAction.EXECUTE) == 100, "actual HOT input rejected " + recipe.inputFluid().fluidId());
                require(FluidStack.isSameFluidSameComponents(port.getFluidInTank(0), fuel) && port.getFluidInTank(0).getAmount() == 100,
                    "live input tank view differs from paid fill");
                tick(host);
                long consumed = 100 - (host.state().input() == null ? 0 : host.state().input().amountMb());
                long batches = consumed / recipe.inputFluid().amountMb();
                require(consumed > 0 && host.state().energy() == batches * (recipe.absoluteFuelValue() * definition.efficiency() / 10000), "paid heat mismatch");
                var byproduct = recipe.fluidOutputs().getFirst();
                require(host.state().output() != null && host.state().output().fluidId().equals(byproduct.fluidId())
                    && host.state().output().amountMb() == batches * byproduct.amountMb(), "HOT output mass mismatch");
                var before = host.state();
                level.setBlockAndUpdate(pos.east(), machine("fluid_tank", 32102));
                tick(host);
                var delivered = input(level, pos.east(), Direction.WEST).drain(Integer.MAX_VALUE, FluidAction.SIMULATE);
                long totalConsumed = 100 - (host.state().input() == null ? 0 : host.state().input().amountMb());
                require(host.state().output() == null && delivered.getAmount() == totalConsumed / recipe.inputFluid().amountMb() * byproduct.amountMb()
                    && FluidStack.isSameFluidSameComponents(delivered, adapter.toPlatform(byproduct)), "front tank lost or duplicated byproduct");
                require(host.state().energy() >= before.energy() - Math.min(definition.rate(), before.energy()), "invalid HU debit");
                level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "b03_hot_fluid")
    public void naturallyTickedPaidGeneratorFeedsExistingBronzeBoilerAndTurbine(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var host = placePaid(helper, pos, 9159);
        level.setBlockAndUpdate(pos.above(), machine("boiler_tank", 1202));
        level.setBlockAndUpdate(pos.above(2), turbine(1512, Direction.UP));
        var consumer = (SteamTurbineBlockEntity) level.getBlockEntity(pos.above(2));
        var boiler = (MachineBlockEntity) level.getBlockEntity(pos.above());
        // 2000 lava pays 160000 HU: even calcification on every conversion retains at least
        // 8000 bp efficiency and 256000 steam, above export240000 but below explosion480000.
        require(input(level, pos.above(), Direction.NORTH).fill(new FluidStack(Fluids.WATER, 3000), FluidAction.EXECUTE) == 3000, "real boiler water input");
        require(input(level, pos, Direction.DOWN).fill(lava(2000), FluidAction.EXECUTE) == 2000, "finite lava input");
        helper.startSequence().thenWaitUntil(() -> {
            require(consumer.consumedSteam() > 0, "natural HOT HU did not reach the real steam turbine consumer");
            var saved = boiler.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam");
            require(saved.getInt("water") < 3000 && (host.state().input() == null || host.state().input().amountMb() < 2000), "unpaid water or fuel conversion");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "b03_hot_fluid")
    public void fluidTransactionsPartialRollbackAndStaleCapabilitiesConservePaidFuel(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(new BlockPos(3, 3, 3));
        var host = placePaid(helper, pos, 9103);
        for (var side : Direction.values()) {
            var port = input(level, pos, side);
            require(port != null && port.fill(lava(100), FluidAction.SIMULATE) == 100 && host.state().input() == null, "six-sided simulated HOT fill");
            require(port.getTankCapacity(0) == 160 && port.getTankCapacity(1) == Integer.MAX_VALUE, "asymmetric tank view");
        }
        var marked = lava(10); marked.set(DataComponents.CUSTOM_NAME, Component.literal("distinct lava"));
        require(input(level, pos, Direction.UP).fill(marked, FluidAction.EXECUTE) == 0, "fluid components discarded");
        try (var funnel = host.openFluidFunnelTarget(Direction.UP)) {
            require(funnel.fill(lava(100), false) == 100, "funnel fill");
            require(input(level, pos, Direction.UP).fill(lava(1), FluidAction.EXECUTE) == 0, "exclusive transaction mutated");
            require(funnel.removeExactly(lava(40)).getAmount() == 40, "partial fill rollback");
        }
        require(host.state().input().amountMb() == 60, "funnel conservation");
        require(input(level, pos, Direction.UP).drain(10, FluidAction.EXECUTE).isEmpty(), "ordinary drain exposed input");
        try (var tap = host.openFluidTapSource(Direction.UP)) {
            var removed = tap.drain(30, FluidAction.EXECUTE); require(removed.getAmount() == 30, "tap input fallback");
            tap.restoreExactly(removed.copyWithAmount(20));
        }
        require(host.state().input().amountMb() == 50, "tap partial rollback");
        require(!host.supportsMachineControl(), "HOT incorrectly advertised source motor switch");
        host.setMachineOn(false); tick(host);
        require(host.state().energy() == 80 && host.state().input().amountMb() == 49, "nonexistent switch stopped HOT");
        var output = input(level, pos, Direction.UP).drain(100, FluidAction.SIMULATE);
        require(!output.isEmpty() && input(level, pos, Direction.UP).drain(lava(1), FluidAction.EXECUTE).isEmpty(), "typed drain lost identity");
        try (var tap = host.openFluidTapSource(Direction.UP)) {
            var removed = tap.drain(100, FluidAction.EXECUTE);
            require(FluidStack.isSameFluidSameComponents(removed, output), "tap ignored output priority"); tap.restoreExactly(removed);
        }
        var cached = input(level, pos, Direction.UP);
        level.setBlockAndUpdate(pos, host.getBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        require(cached.fill(lava(1), FluidAction.EXECUTE) == 0, "rotated capability remained live");
        cached = input(level, pos, Direction.UP); level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        require(cached.fill(lava(1), FluidAction.EXECUTE) == 0, "removed capability remained live");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "b03_hot_fluid")
    public void fivePaidWrenchFacingsKeepTopHeatAndRejectForcedUp(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(new BlockPos(3, 3, 3));
        var host = placePaid(helper, pos, 9103); var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(pos.getCenter().add(2, 2, 2));
        require(host.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.FLUID)
            && host.canInstallAttachment(org.gt6modern.core.attachment.AttachmentSide.NORTH), "HOT fluid attachment host absent");
        for (Direction face : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            var wrench = tool("wrench"); require(use(level, pos, face, player, wrench).consumesAction(), "allowed wrench direction rejected");
            require(host.getBlockState().getValue(BlockStateProperties.FACING) == face, "five-facing source orientation");
            require(org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(wrench).orElseThrow().damage() > 0, "unpaid wrench");
            for (var side : Direction.values()) require(host.emitsEnergyTo(StarterEnergyTypes.HEAT, side) == (side == Direction.UP), "HU followed facing instead of world top");
            require(host.nativeEnergyHandler(Direction.UP).energyType().equals(StarterEnergyTypes.HEAT), "HOT port energy type");
            require(host.nativeEnergyHandler(Direction.UP).receive(new EnergyPacket(StarterEnergyTypes.HEAT, 1, 16), false).acceptedPackets() == 0, "synthetic input HU");
        }
        var wrench = tool("wrench"); var original = wrench.copy();
        require(!use(level, pos, Direction.UP, player, wrench).consumesAction() && ItemStack.matches(wrench, original), "UP wrench accepted or charged");
        require(input(level, pos, Direction.UP).fill(lava(30), FluidAction.EXECUTE) == 30, "tool fuel");
        var glass = tool("magnifying_glass"); require(use(level, pos, Direction.NORTH, player, glass).consumesAction(), "magnifier information");
        var plunger = tool("plunger"); require(use(level, pos, Direction.NORTH, player, plunger).consumesAction() && host.state().input() == null, "plunger input payment");
        var cover = new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        require(use(level, pos, Direction.WEST, player, cover).consumesAction() && cover.isEmpty(), "cover payment");
        require(input(level, pos, Direction.UP).fill(lava(30), FluidAction.EXECUTE) == 30, "forced UP fixture");
        tick(host); var inputBeforePlunge = host.state().input();
        require(use(level, pos, Direction.NORTH, player, tool("plunger")).consumesAction() && host.state().output() == null
            && inputBeforePlunge.equals(host.state().input()), "plunger did not prioritize used fluid");
        var before = host.state();
        player.getAbilities().mayBuild = false; var denied = tool("plunger"); var deniedBefore = denied.copy();
        require(!use(level, pos, Direction.NORTH, player, denied).consumesAction() && before.equals(host.state())
            && ItemStack.matches(denied, deniedBefore), "unauthorized player changed HOT inventory or tool");
        player.getAbilities().mayBuild = true;
        level.setBlockAndUpdate(pos, host.getBlockState().setValue(BlockStateProperties.FACING, Direction.UP)); tick(host);
        require(before.equals(host.state()) && !host.emitsEnergyTo(StarterEnergyTypes.HEAT, Direction.UP), "forced UP operated");
        var malformed = host.saveWithoutMetadata(level.registryAccess());
        malformed.getCompound("gt6modern_hot_fluid_generator").putInt("schema", 999);
        host.loadWithComponents(malformed, level.registryAccess());
        require(host.hasUnreadableState() && !host.getBlockState().getBlock().onDestroyedByPlayer(host.getBlockState(), level, pos,
            player, true, host.getBlockState().getFluidState()), "unreadable HOT destruction was permitted");
        var underside = pos.south(3); level.setBlockAndUpdate(underside, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(underside.above(), Blocks.STONE.defaultBlockState());
        var supplied = new ItemStack(generator(9103, Direction.NORTH).getBlock()); player.setItemInHand(InteractionHand.MAIN_HAND, supplied);
        require(((BlockItem) supplied.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, supplied,
            hit(underside.above(), Direction.DOWN))).consumesAction() && supplied.isEmpty(), "underside placement failed or unpaid");
        require(level.getBlockState(underside).getValue(BlockStateProperties.FACING) != Direction.UP, "underside placement exposed forbidden UP");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "b03_hot_fluid")
    public void activeContactAndSourceFireChanceUseActualBurnedHeat(GameTestHelper helper) {
        var level = helper.getLevel(); var relative = new BlockPos(4, 3, 4); var pos = helper.absolutePos(relative);
        var host = placePaid(helper, pos, 9103);
        var pig = helper.spawn(EntityType.PIG, relative.above()); float healthy = pig.getHealth();
        host.getBlockState().entityInside(level, pos, pig); require(pig.getHealth() == healthy, "idle HOT burns contact");
        require(input(level, pos, Direction.DOWN).fill(lava(100), FluidAction.EXECUTE) == 100, "hazard fuel"); tick(host);
        host.getBlockState().entityInside(level, pos, pig);
        require(Math.abs(pig.getHealth() - (healthy - 1.6F)) < .001F, "source rate/10 contact damage missing");
        var protectedPig = helper.spawn(EntityType.PIG, relative.above());
        protectedPig.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 100));
        float protectedHealth = protectedPig.getHealth(); host.getBlockState().entityInside(level, pos, protectedPig);
        require(protectedPig.getHealth() == protectedHealth, "fire resistance ignored by HOT contact");
        var suitedPig = helper.spawn(EntityType.PIG, relative.above());
        var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
            net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
        var parts = new String[]{"head", "chest", "legs", "boots"};
        for (int i = 0; i < slots.length; i++) suitedPig.setItemSlot(slots[i], new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:standalone_armor_hazmat_heat_" + parts[i]))));
        float suitedHealth = suitedPig.getHealth(); host.getBlockState().entityInside(level, pos, suitedPig);
        require(suitedPig.getHealth() == suitedHealth, "complete heat hazmat ignored by HOT contact");
        suitedPig.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
        host.getBlockState().entityInside(level, pos, suitedPig);
        require(suitedPig.getHealth() < suitedHealth, "incomplete heat hazmat blocked HOT contact");
        require(host.getBlockState().getCollisionShape(level, pos).bounds().maxY == .875, "source 7/8 collision height");
        long seed = 0; BlockPos target;
        while (true) {
            var random = RandomSource.create(seed); boolean fire = random.nextInt(10000) == 0;
            target = pos.offset(random.nextInt(5) - 2, random.nextInt(4) - 1, random.nextInt(5) - 2);
            if (fire && !target.equals(pos) && !target.east().equals(pos) && !target.equals(pos.east())
                && level.isEmptyBlock(target) && level.isEmptyBlock(target.east())) break;
            require(++seed < 1000000, "deterministic fire seed unavailable");
        }
        level.setBlockAndUpdate(target.east(), Blocks.OAK_PLANKS.defaultBlockState());
        level.random.setSeed(seed); tick(host);
        require(level.getBlockState(target).is(Blocks.FIRE), "source random fire did not ignite flammable neighbor");
        level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState()); level.setBlockAndUpdate(target.east(), Blocks.AIR.defaultBlockState());
        level.random.setSeed(seed); tick(host); require(!level.getBlockState(target).is(Blocks.FIRE), "bare air ignited without source flammability");
        helper.succeed();
    }
}
