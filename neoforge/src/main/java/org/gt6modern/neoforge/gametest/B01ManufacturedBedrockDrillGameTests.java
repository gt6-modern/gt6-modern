// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.multiblock.BedrockDrillDeposit;
import org.gt6modern.core.multiblock.BedrockDrillRunState;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.BedrockDrillRuntime;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import static org.gt6modern.neoforge.gametest.B02AdvancedManufacturingGameTests.*;

/** One connected manufacturing-to-natural-deposit scenario. All endpoint stacks are acquired. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B01ManufacturedBedrockDrillGameTests {
    static final BlockPos CONTROLLER = new BlockPos(1188, -59, 1029);
    static final BlockPos CHEST = CONTROLLER.above();
    static final String CONTROLLER_ITEM = "gt6modern:machine/multiblock_processor/17999";
    static final String HEAD_ITEM = "gt6modern:machine/multiblock_part/18103";
    static final String WALL_ITEM = "gt6modern:machine/multiblock_part/18026";

    @GameTest(template = TEMPLATE, timeoutTicks = 22000, manualOnly = true)
    public void manufacturedTowerMinesNaturalBedrockWithoutDuplicateOutput(GameTestHelper helper) {
        manufactureAndPlace(helper, machine -> {
            var level = helper.getLevel();
            var output = level.getCapability(Capabilities.ItemHandler.BLOCK, CHEST, Direction.DOWN);
            check(output != null, "chest capability missing");
            for (int slot = 0; slot < output.getSlots(); slot++) output.insertItem(slot, new ItemStack(Items.STONE, 64), false);
            ItemStack[] extracted = {ItemStack.EMPTY};
            charge(level, 8, true);
            helper.startSequence().thenWaitUntil(() -> check(!machine.bedrockDrill().outputStack().isEmpty(), "waiting actual natural-bedrock extraction"))
                .thenExecute(() -> {
                    extracted[0] = machine.bedrockDrill().outputStack().copy();
                    validateOutput(level, extracted[0]);
                    check(machine.bedrockDrill().state().energy() == 0 && machine.bedrockDrill().state().lubricant() == 0, "drill resource conservation");
                }).thenIdle(20).thenExecute(() -> {
                    check(machine.bedrockDrill().outputStack().getCount() == 1, "blocked output lost or duplicated product");
                    for (int slot = 0; slot < output.getSlots(); slot++) output.extractItem(slot, 64, false);
                }).thenWaitUntil(() -> check(countOutput(level) == 1 && machine.bedrockDrill().outputStack().isEmpty(), "waiting automatic upward output"))
                .thenIdle(20).thenExecute(() -> {
                    check(outputIdentity(level, extracted[0]), "upward output changed the actual extracted material/components");
                    check(countOutput(level) == 1 && machine.bedrockDrill().state().energy() == 0 && machine.bedrockDrill().state().lubricant() == 0, "unpaid second run duplicated output");
                    force(level, false);
                }).thenSucceed();
        });
    }

    static void manufactureAndPlace(GameTestHelper helper, Consumer<MachineBlockEntity> done) {
        check(helper.getLevel().getSeed() == 602214076000L, "requires ordinary natural world seed602214076000, not a flat GameTest world");
        manufacture(helper, factory -> {
            ItemStack controller = factory.craft("b01/bedrock_drill_controller", List.of(
                factory.take(tech(30502), 1), factory.take(tech(12045), 1), factory.take(tech(30502), 1),
                factory.take(tech(30306), 1), factory.take(factory.material("titanium", "casing_machine_dense", 1), 1), factory.take(tech(30306), 1),
                factory.take(factory.material("tungstensteel", "gear_gt", 1), 1), factory.take(factory.material("tungstensteel", "tool_head_drill", 1), 1),
                factory.take(factory.material("tungstensteel", "gear_gt", 1), 1)), item(CONTROLLER_ITEM));
            var heads = new java.util.ArrayList<ItemStack>();
            for (int i = 0; i < 9; i++) heads.add(factory.craft("b01/bedrock_drill_head", List.of(
                new ItemStack(Items.DIAMOND), factory.take(factory.material("tungstensteel", "tool_head_drill", 1), 1), new ItemStack(Items.DIAMOND),
                factory.take(factory.material("tungstensteel", "gear_gt", 1), 1), factory.take(factory.material("tungstensteel", "casing_machine_dense", 1), 1), factory.take(factory.material("tungstensteel", "gear_gt", 1), 1),
                new ItemStack(Items.DIAMOND), factory.take(factory.material("tungstensteel", "tool_head_drill", 1), 1), new ItemStack(Items.DIAMOND)), item(HEAD_ITEM)));
            var level = helper.getLevel();
            force(level, true);
            var samples = BedrockDrillRuntime.worldSamples(level, CONTROLLER);
            var deposit = BedrockDrillDeposit.evaluate(CONTROLLER.getY() - level.getMinBuildHeight(), samples);
            check(deposit.valid() && deposit.materials().contains(MaterialId.gt6Modern("powellite")), "natural deposit missing/changed");
            check(!level.getBlockState(CONTROLLER).is(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(CONTROLLER_ITEM))), "requires fresh disposable natural world");
            // Clear construction volume only. Never replace, seed or alter the natural floor at y-64.
            for (int y = -4; y <= 1; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                level.setBlockAndUpdate(CONTROLLER.offset(x, y, z), Blocks.AIR.defaultBlockState());
            int head = 0;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) place(factory, CONTROLLER.offset(x, -4, z), heads.get(head++));
            for (int y = -3; y <= 0; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                if (y != 0 || x != 0 || z != 0) place(factory, CONTROLLER.offset(x, y, z), factory.take(item(WALL_ITEM), 1));
            place(factory, CONTROLLER, controller);
            check(BedrockDrillRuntime.worldSamples(level, CONTROLLER).equals(samples), "construction altered natural floor");
            check(factory.count(item(WALL_ITEM)) == 0, "not all35manufactured walls placed");
            check(factory.count(factory.material("tungstensteel", "gear_gt", 1)) == 0, "not all20manufactured gears consumed");
            level.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
            factory.table.player().setPos(helper.absolutePos(new BlockPos(3, 1, 3)).getCenter());
            factory.close();
            helper.startSequence().thenWaitUntil(() -> {
                var machine = machine(level);
                check(machine.observedServerTicks() >= 5 && machine.multiblockFormedState().formed() && machine.bedrockDrill() != null, "waiting manufactured tower to form on real ticker");
            }).thenExecute(() -> done.accept(machine(level)));
        });
    }

    private static void place(Factory factory, BlockPos pos, ItemStack stack) {
        var player = factory.table.player();
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ() + 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        check(stack.getItem() instanceof BlockItem, "manufactured endpoint is not a block item");
        var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, .5, 0), Direction.UP, pos.below(), false);
        check(((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction(), "survival placement rejected at " + pos);
        check(stack.isEmpty(), "survival placement did not consume manufactured block");
    }

    static MachineBlockEntity machine(ServerLevel level) {
        check(level.getBlockEntity(CONTROLLER) instanceof MachineBlockEntity, "manufactured drill missing");
        return (MachineBlockEntity) level.getBlockEntity(CONTROLLER);
    }
    static void force(ServerLevel level, boolean forced) { var chunk = new ChunkPos(CONTROLLER); level.setChunkForced(chunk.x, chunk.z, forced); }
    static void charge(ServerLevel level, int packets, boolean lubricant) {
        var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, CONTROLLER, Direction.UP);
        check(energy != null && energy.receive(new EnergyPacket(energy.energyType(), BedrockDrillRuntime.MAX_PACKET_SIZE, packets), false).acceptedPackets() == packets, "source RU supply rejected");
        if (lubricant) {
            var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, CONTROLLER, Direction.UP);
            check(tank != null && tank.fill(new FluidStack(BuiltInRegistries.FLUID.get(BedrockDrillRuntime.LUBRICANT), BedrockDrillRunState.LUBRICANT_PER_RUN), IFluidHandler.FluidAction.EXECUTE) == BedrockDrillRunState.LUBRICANT_PER_RUN, "lubricant supply rejected");
        }
    }
    static void validateOutput(ServerLevel level, ItemStack stack) {
        check(stack.getCount() == 1, "one paid run must create exactly one item");
        if (stack.is(Items.COBBLESTONE) || stack.is(Items.COBBLED_DEEPSLATE)) return; // Source stone branch.
        String form = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        MaterialId material = org.gt6modern.neoforge.item.MaterialFormStacks.material(stack);
        if (form.equals("gt6modern:form_dust")) {
            check(MaterialId.gt6Modern("bedrock").equals(material), "unexpected bedrock-dust material");
            return;
        }
        check(form.equals("gt6modern:form_ore"), "natural drill produced a non-source output form: " + form);
        var deposit = BedrockDrillDeposit.evaluate(CONTROLLER.getY() - level.getMinBuildHeight(), BedrockDrillRuntime.worldSamples(level, CONTROLLER));
        var allowed = new java.util.HashSet<>(deposit.materials());
        for (var profile : org.gt6modern.core.recipe.ore.generated.GeneratedReviewedOreProcessingProfiles.all())
            if (deposit.materials().contains(profile.materialId())) allowed.addAll(profile.byproducts());
        check(allowed.contains(material), "ore material is neither natural deposit nor its reviewed byproduct: " + material);
    }
    private static boolean outputIdentity(ServerLevel level, ItemStack expected) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, CHEST, Direction.DOWN);
        for (int slot = 0; slot < handler.getSlots(); slot++)
            if (ItemStack.matches(handler.getStackInSlot(slot), expected)) return true;
        return false;
    }
    static int countOutput(ServerLevel level) {
        var output = level.getCapability(Capabilities.ItemHandler.BLOCK, CHEST, Direction.DOWN);
        check(output != null, "chest output unavailable");
        int count = 0;
        for (int slot = 0; slot < output.getSlots(); slot++) {
            ItemStack stack = output.getStackInSlot(slot);
            if (!stack.isEmpty()) validateOutput(level, stack);
            count += stack.getCount();
        }
        return count;
    }
}
