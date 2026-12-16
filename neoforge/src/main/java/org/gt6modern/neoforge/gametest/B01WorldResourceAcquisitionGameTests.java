// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalRecipeMatch;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B01WorldResourceAcquisitionGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos TABLE = new BlockPos(3, 1, 3);

    private static final ResourceLocation PROSPECTOR =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "b01/prospector");
    private static final ResourceLocation DRILL_CONTROLLER =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "b01/bedrock_drill_controller");
    private static final ResourceLocation DRILL_HEAD =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "b01/bedrock_drill_head");

    // ---- Prospector ---------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void prospectorNativeRecipeMatchesAndAssembles(GameTestHelper helper) {
        CraftingRecipe recipe = craftingRecipe(helper, PROSPECTOR);

        ItemStack hammerHead = materialStack("iron", "tool_head_hammer");
        CraftingInput match = CraftingInput.of(3, 3, List.of(
            hammerHead, new ItemStack(Items.STICK), ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
        require(recipe.matches(match, helper.getLevel()),
            "prospector recipe did not match iron hammer head + stick");

        ItemStack steelHead = materialStack("steel", "tool_head_hammer");
        CraftingInput reject = CraftingInput.of(3, 3, List.of(
            steelHead, new ItemStack(Items.STICK), ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
        require(!recipe.matches(reject, helper.getLevel()),
            "prospector recipe wrongly matched a non-iron hammer head");

        ItemStack assembled = recipe.assemble(match, helper.getLevel().registryAccess());
        require(assembled.is(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "prospector"))),
            "prospector assemble did not return the registered prospector item");
        require(assembled.getCount() == 1, "prospector assemble count was not 1");
        var damage = assembled.get(net.minecraft.core.component.DataComponents.DAMAGE);
        require(damage == null || damage == 0,
            "freshly assembled prospector carried non-zero damage");
        require(assembled.getMaxDamage() == 256,
            "prospector max damage was not exactly 256");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void prospectorCraftingConsumesInputsAndRepeatedClickCannotDuplicate(GameTestHelper helper) {
        Fixture fixture = place(helper);
        ToolCraftingTableMenu menu = open(fixture);

        fixture.table.inventory().setStackInSlot(21, materialStack("iron", "tool_head_hammer"));
        fixture.table.inventory().setStackInSlot(22, new ItemStack(Items.STICK));
        menu.broadcastChanges();
        var prospectorItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:prospector"));
        for (int i = 0; i < menu.matchingResultCount() && !menu.getSlot(33).getItem().is(prospectorItem); i++)
            require(menu.clickMenuButton(fixture.player, menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)),
                "explicit Prospector selection rejected");
        clickOutput(menu, fixture.player);

        require(fixture.table.inventory().getStackInSlot(21).isEmpty()
                && fixture.table.inventory().getStackInSlot(22).isEmpty(),
            "prospector craft did not consume both source grid inputs");
        require(menu.getCarried().is(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "prospector")))
                && menu.getCarried().getCount() == 1,
            "prospector craft cursor was not exactly one crafted output");

        ItemStack acquired = menu.getCarried().copy();
        menu.setCarried(ItemStack.EMPTY);
        clickOutput(menu, fixture.player);
        require(menu.getCarried().isEmpty(),
            "emptied prospector grid produced a second free crafting output");

        var player = fixture.player;
        player.setItemInHand(InteractionHand.MAIN_HAND, acquired);
        int before = acquired.getDamageValue();

        BlockPos stoneRel = new BlockPos(4, 1, 3);
        helper.setBlock(stoneRel, Blocks.STONE.defaultBlockState());
        BlockPos stoneAbs = helper.absolutePos(stoneRel);
        var level = helper.getLevel();
        var hit = new BlockHitResult(Vec3.atCenterOf(stoneAbs), Direction.UP, stoneAbs, false);
        player.setGameMode(GameType.SURVIVAL);

        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));

        ItemStack after = player.getItemInHand(InteractionHand.MAIN_HAND);
        require(after.getDamageValue() == before + 10,
            "prospector did not consume exactly 10 durability on stone use");
        require(acquired.getMaxDamage() == 256,
            "freshly assembled prospector max damage was not exactly 256");
        helper.succeed();
    }

    // ---- Bedrock drill controller -------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void bedrockDrillControllerNativeRecipeMatchesRealBindings(GameTestHelper helper) {
        CraftingRecipe recipe = craftingRecipe(helper, DRILL_CONTROLLER);

        CraftingInput match = CraftingInput.of(3, 3, List.of(
            tech(30502), tech(12045), tech(30502),
            circuit6(helper), materialStack("titanium", "casing_machine_dense"), circuit6(helper),
            materialStack("tungstensteel", "gear_gt"),
            materialStack("tungstensteel", "tool_head_drill"),
            materialStack("tungstensteel", "gear_gt")));
        require(recipe.matches(match, helper.getLevel()),
            "controller recipe did not match the source PYP/CMC/GIG layout with real bindings");

        ItemStack assembled = recipe.assemble(match, helper.getLevel().registryAccess());
        require(assembled.is(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "machine/multiblock_processor/17999"))),
            "controller assemble did not return the registered controller item");
        require(assembled.getCount() == 1, "controller assemble count was not 1");

        List<ItemStack> cloned = new java.util.ArrayList<>(match.items());

        List<ItemStack> wrongCircuit = new java.util.ArrayList<>(cloned);
        wrongCircuit.set(3, tech(30305));
        wrongCircuit.set(5, tech(30305));
        require(!recipe.matches(CraftingInput.of(3, 3, wrongCircuit), helper.getLevel()),
            "controller recipe wrongly accepted a tier-5 circuit");

        List<ItemStack> missingP = new java.util.ArrayList<>(cloned);
        missingP.set(0, ItemStack.EMPTY);
        require(!recipe.matches(CraftingInput.of(3, 3, missingP), helper.getLevel()),
            "controller recipe wrongly accepted a missing P binding");

        List<ItemStack> wrongCasing = new java.util.ArrayList<>(cloned);
        wrongCasing.set(4, materialStack("steel", "casing_machine_dense"));
        require(!recipe.matches(CraftingInput.of(3, 3, wrongCasing), helper.getLevel()),
            "controller recipe wrongly accepted a non-titanium dense casing");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void circuitTagsExposeOnlyTheReviewedHierarchy(GameTestHelper helper) {
        var items = helper.getLevel().registryAccess().registryOrThrow(Registries.ITEM);
        TagKey<net.minecraft.world.item.Item> circuit6 = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("gt6modern", "circuit6"));
        TagKey<net.minecraft.world.item.Item> circuit7 = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("gt6modern", "circuit7"));
        TagKey<net.minecraft.world.item.Item> circuit8 = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("gt6modern", "circuit8"));

        require(circuit6(helper).is(circuit6),
            "source tier-6 circuit item was not under gt6modern:circuit6");
        require(!tech(30305).is(circuit6),
            "tier-5 circuit was wrongly accepted under gt6modern:circuit6");

        require(items.getTag(circuit7).isPresent(),
            "gt6modern:circuit7 tag was not registered");
        require(items.getTag(circuit8).isPresent(),
            "gt6modern:circuit8 tag was not registered");
        require(items.getTag(circuit7).orElseThrow().size() == 0,
            "gt6modern:circuit7 tag was not empty");
        require(items.getTag(circuit8).orElseThrow().size() == 0,
            "gt6modern:circuit8 tag was not empty");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void bedrockDrillControllerCraftingConsumesInputsExactlyOnce(GameTestHelper helper) {
        craftExactlyOnce(helper, List.of(
            tech(30502), tech(12045), tech(30502),
            circuit6(helper), materialStack("titanium", "casing_machine_dense"), circuit6(helper),
            materialStack("tungstensteel", "gear_gt"),
            materialStack("tungstensteel", "tool_head_drill"),
            materialStack("tungstensteel", "gear_gt")),
            "gt6modern:machine/multiblock_processor/17999");
        helper.succeed();
    }

    // ---- Bedrock drill head -------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void bedrockDrillHeadNativeRecipeMatchesReviewedAlternatives(GameTestHelper helper) {
        CraftingRecipe recipe = craftingRecipe(helper, DRILL_HEAD);

        CraftingInput diamondMatch = CraftingInput.of(3, 3, List.of(
            new ItemStack(Items.DIAMOND),
            materialStack("tungstensteel", "tool_head_drill"),
            new ItemStack(Items.DIAMOND),
            materialStack("tungstensteel", "gear_gt"),
            materialStack("tungstensteel", "casing_machine_dense"),
            materialStack("tungstensteel", "gear_gt"),
            new ItemStack(Items.DIAMOND),
            materialStack("tungstensteel", "tool_head_drill"),
            new ItemStack(Items.DIAMOND)));
        require(recipe.matches(diamondMatch, helper.getLevel()),
            "head recipe did not match the diamond D alternative");

        CraftingInput diamantineMatch = CraftingInput.of(3, 3, List.of(
            materialStack("diamantine", "gem"),
            materialStack("tungstensteel", "tool_head_drill"),
            materialStack("diamantine", "gem"),
            materialStack("tungstensteel", "gear_gt"),
            materialStack("tungstensteel", "casing_machine_dense"),
            materialStack("tungstensteel", "gear_gt"),
            materialStack("diamantine", "gem"),
            materialStack("tungstensteel", "tool_head_drill"),
            materialStack("diamantine", "gem")));
        require(recipe.matches(diamantineMatch, helper.getLevel()),
            "head recipe did not match the diamantine gem alternative");

        CraftingInput emeraldReject = CraftingInput.of(3, 3, List.of(
            new ItemStack(Items.EMERALD),
            materialStack("tungstensteel", "tool_head_drill"),
            new ItemStack(Items.EMERALD),
            materialStack("tungstensteel", "gear_gt"),
            materialStack("tungstensteel", "casing_machine_dense"),
            materialStack("tungstensteel", "gear_gt"),
            new ItemStack(Items.EMERALD),
            materialStack("tungstensteel", "tool_head_drill"),
            new ItemStack(Items.EMERALD)));
        require(!recipe.matches(emeraldReject, helper.getLevel()),
            "head recipe wrongly accepted an emerald in the D slots");

        CraftingInput wrongGear = CraftingInput.of(3, 3, List.of(
            new ItemStack(Items.DIAMOND),
            materialStack("tungstensteel", "tool_head_drill"),
            new ItemStack(Items.DIAMOND),
            materialStack("steel", "gear_gt"),
            materialStack("tungstensteel", "casing_machine_dense"),
            materialStack("steel", "gear_gt"),
            new ItemStack(Items.DIAMOND),
            materialStack("tungstensteel", "tool_head_drill"),
            new ItemStack(Items.DIAMOND)));
        require(!recipe.matches(wrongGear, helper.getLevel()),
            "head recipe wrongly accepted a non-tungsten-steel gear");

        ItemStack assembled = recipe.assemble(diamondMatch, helper.getLevel().registryAccess());
        require(assembled.is(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "machine/multiblock_part/18103"))),
            "head assemble did not return the registered drill head item");
        require(assembled.getCount() == 1, "head assemble count was not 1");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void bedrockDrillHeadCraftingConsumesInputsExactlyOnce(GameTestHelper helper) {
        craftExactlyOnce(helper, List.of(
            new ItemStack(Items.DIAMOND),
            materialStack("tungstensteel", "tool_head_drill"),
            new ItemStack(Items.DIAMOND),
            materialStack("tungstensteel", "gear_gt"),
            materialStack("tungstensteel", "casing_machine_dense"),
            materialStack("tungstensteel", "gear_gt"),
            new ItemStack(Items.DIAMOND),
            materialStack("tungstensteel", "tool_head_drill"),
            new ItemStack(Items.DIAMOND)),
            "gt6modern:machine/multiblock_part/18103");
        helper.succeed();
    }

    // ---- Wall welding recipe ------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void denseTitaniumWallWeldsWithLightEnergy(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var index = UniversalProcessingRecipeManager.instance().index(registries);
        RecipeMapId welder = RecipeMapId.gt6Modern("welder");

        ItemStack densePlate = materialStack("titanium", "plate_dense");
        densePlate.setCount(4);
        RecipeItemStack normalized = adapter.toRecipeInput(densePlate, registries).orElseThrow();
        require(normalized.components().get(MaterialFormKeys.materialIdComponent()).equals(
                MaterialFormKeys.quotedMaterialId("gt6modern:titanium")),
            "normalized dense plate did not carry the titanium material component");

        Optional<UniversalRecipeMatch> found = index.find(welder, 10,
            List.of(normalized), List.of(), StarterEnergyTypes.LIGHT, 64);
        require(found.isPresent(),
            "published welder recipe did not match dense titanium plate at selector 10");
        UniversalRecipeMatch match = found.orElseThrow();
        var recipe = match.recipe();

        require(recipe.id().toString().equals("gt6modern:welder/b01_dense_titanium_wall"),
            "welder recipe id was not the reviewed dense titanium wall recipe");
        require(recipe.durationTicks() == 512, "welder recipe duration was not 512");
        require(recipe.selector() == 10, "welder recipe selector was not 10");
        require(recipe.energy().energyType().equals(StarterEnergyTypes.LIGHT),
            "welder recipe energy type was not LIGHT");
        require(recipe.energy().unitsPerTick() == 64,
            "welder recipe energy amount was not 64");
        require(recipe.itemInputs().size() == 1,
            "welder recipe did not declare exactly one item input");
        require(match.itemAllocations().size() == 1,
            "welder recipe did not allocate exactly one item input");
        require(match.itemAllocations().get(0).consumedCount() == 4,
            "welder recipe did not consume exactly four dense plates");

        ItemStack produced = adapter.toMinecraftOutput(recipe.itemOutputs().get(0), registries);
        require(produced.is(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "machine/multiblock_part/18026"))),
            "wall output did not convert to machine/multiblock_part/18026");
        require(produced.getCount() == 1,
            "wall output count was not 1 after adapter conversion");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void denseTitaniumWallRejectsWrongInputsAndEnergy(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var index = UniversalProcessingRecipeManager.instance().index(registries);
        RecipeMapId welder = RecipeMapId.gt6Modern("welder");

        ItemStack denseTitaniumStack = materialStack("titanium", "plate_dense");
        denseTitaniumStack.setCount(4);
        RecipeItemStack denseTitanium = adapter.toRecipeInput(
            denseTitaniumStack, registries).orElseThrow();

        ItemStack normalTitaniumStack = materialStack("titanium", "plate");
        normalTitaniumStack.setCount(4);
        RecipeItemStack normalTitanium = adapter.toRecipeInput(
            normalTitaniumStack, registries).orElseThrow();

        ItemStack denseSteelStack = materialStack("steel", "plate_dense");
        denseSteelStack.setCount(4);
        RecipeItemStack denseSteel = adapter.toRecipeInput(
            denseSteelStack, registries).orElseThrow();

        require(index.find(welder, 9, List.of(denseTitanium), List.of(),
                StarterEnergyTypes.LIGHT, 64).isEmpty(),
            "welder recipe accepted selector 9");
        require(index.find(welder, 10, List.of(denseTitanium), List.of(),
                StarterEnergyTypes.LIGHT, 63).isEmpty(),
            "welder recipe accepted 63 LU/t");
        require(index.find(welder, 10, List.of(denseTitanium), List.of(),
                StarterEnergyTypes.ELECTRICITY, 64).isEmpty(),
            "welder recipe accepted ELECTRICITY energy");
        require(index.find(welder, 10, List.of(denseTitanium), List.of(),
                StarterEnergyTypes.LIGHT, 64).isPresent(),
            "welder recipe rejected its reviewed energy and selector");
        require(index.find(welder, 10, List.of(normalTitanium), List.of(),
                StarterEnergyTypes.LIGHT, 64).isEmpty(),
            "welder recipe accepted non-dense titanium plate");
        require(index.find(welder, 10, List.of(denseSteel), List.of(),
                StarterEnergyTypes.LIGHT, 64).isEmpty(),
            "welder recipe accepted dense steel plate");
        denseTitaniumStack.setCount(3);
        var tooFew = adapter.toRecipeInput(denseTitaniumStack, registries).orElseThrow();
        require(index.find(welder, 10, List.of(tooFew), List.of(),
                StarterEnergyTypes.LIGHT, 64).isEmpty(),
            "welder recipe accepted only three dense plates");
        helper.succeed();
    }

    /** Actual world ticker and published recipe; the dense plates are endpoint inputs. */
    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void denseTitaniumWallRealWelderConsumesInputsAndLightExactlyOnce(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(
            "gt6modern:machine/basic_processing/20332")).get().defaultBlockState());
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            var machine = (MachineBlockEntity) helper.getBlockEntity(pos);
            machine.basicProcessing().setRecipeSelector(10);
            ItemStack plates = materialStack("titanium", "plate_dense");
            plates.setCount(4);
            require(machine.itemHandler(Direction.UP).insertItem(0, plates, false).isEmpty(),
                "real Welder did not admit four dense titanium plates");
            var energy = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                helper.absolutePos(pos), Direction.UP);
            for (Direction side : Direction.values()) {
                if (side != Direction.UP) {
                    require(helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                            helper.absolutePos(pos), side) == null,
                        "real Welder exposed native light input on forbidden face " + side);
                }
            }
            require(energy != null, "real Welder has no native light input");
            require(energy.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 64, 512), false)
                    .acceptedPackets() == 0,
                "real Welder accepted EU instead of its source LU supply");
            var received = energy.receive(new EnergyPacket(StarterEnergyTypes.LIGHT, 64, 512), false);
            require(received.acceptedPackets() == 512 && !received.overcharged(),
                "real Welder did not accept exactly 32768 LU");
        }).thenIdle(1).thenExecute(() -> {
            var machine = (MachineBlockEntity) helper.getBlockEntity(pos);
            var state = machine.basicProcessing().state();
            require(GameTestAssertions.present(state.selectedRecipeId(), "B01WorldResourceAcquisitionGameTests.java:438: state.selectedRecipeId()").toString()
                    .equals("gt6modern:welder/b01_dense_titanium_wall"),
                "real Welder did not start the published B01 wall recipe");
            require(state.durationTicks() == 512 && state.energyUnitsPerTick() == 64
                    && state.batchCount() == 1,
                "real Welder changed the source wall work or batch size");
            requireWelderWorkBoundary(machine, 1);
        }).thenIdle(510).thenExecute(() -> {
            requireWelderWorkBoundary((MachineBlockEntity) helper.getBlockEntity(pos), 511);
        }).thenIdle(1).thenExecute(() -> {
            var machine = (MachineBlockEntity) helper.getBlockEntity(pos);
            requireEmptyInputs(machine, "completed Welder");
            require(machine.basicProcessing().recipeSelector() == 10,
                "Welder consumed or changed the non-consuming selector");
            require(machine.basicProcessing().energyBuffer().storedUnits() == 0,
                "Welder did not consume exactly 512 times 64 LU");
            var output = machine.itemHandler(Direction.DOWN);
            int count = 0;
            for (int slot = 0; slot < output.getSlots(); slot++) {
                ItemStack stack = output.extractItem(slot, 64, false);
                if (stack.isEmpty()) continue;
                require(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()
                        .equals("gt6modern:machine/multiblock_part/18026"),
                    "Welder produced an unexpected item");
                count += stack.getCount();
            }
            require(count == 1, "Welder did not produce exactly one dense titanium wall");
        }).thenIdle(20).thenExecute(() -> {
            var machine = (MachineBlockEntity) helper.getBlockEntity(pos);
            requireEmptyInputs(machine, "empty Welder");
            var output = machine.itemHandler(Direction.DOWN);
            for (int slot = 0; slot < output.getSlots(); slot++) {
                require(output.getStackInSlot(slot).isEmpty(),
                    "Welder duplicated the extracted wall without fresh inputs");
            }
            require(machine.basicProcessing().energyBuffer().storedUnits() == 0,
                "empty Welder created energy");
        }).thenSucceed();
    }

    // ---- Fixture helpers -----------------------------------------------------

    private static void craftExactlyOnce(GameTestHelper helper, List<ItemStack> inputs,
            String outputId) {
        Fixture fixture = place(helper);
        ToolCraftingTableMenu menu = open(fixture);
        for (int slot = 0; slot < inputs.size(); slot++) {
            fixture.table.inventory().setStackInSlot(21 + slot, inputs.get(slot));
        }
        menu.broadcastChanges();
        clickOutput(menu, fixture.player);
        ItemStack acquired = menu.getCarried().copy();
        require(acquired.getCount() == 1
                && BuiltInRegistries.ITEM.getKey(acquired.getItem()).toString().equals(outputId),
            "actual table did not craft exactly one " + outputId);
        for (int slot = 0; slot < inputs.size(); slot++) {
            require(fixture.table.inventory().getStackInSlot(21 + slot).isEmpty(),
                "actual table did not consume source grid slot " + slot + " for " + outputId);
        }
        menu.setCarried(ItemStack.EMPTY);
        menu.broadcastChanges();
        clickOutput(menu, fixture.player);
        require(menu.getCarried().isEmpty(),
            "empty table duplicated " + outputId + " on repeated output click");
    }

    private static void requireWelderWorkBoundary(MachineBlockEntity machine, long workTicks) {
        require(machine.basicProcessing().state().progressTicks() == workTicks,
            "Welder did not advance exactly one work tick per world tick at " + workTicks);
        require(machine.basicProcessing().energyBuffer().storedUnits() == (512 - workTicks) * 64,
            "Welder did not consume exactly 64 LU per work tick at " + workTicks);
        var output = machine.itemHandler(Direction.DOWN);
        for (int slot = 0; slot < output.getSlots(); slot++) {
            require(output.getStackInSlot(slot).isEmpty(),
                "Welder published output before work tick 512");
        }
    }

    private static void requireEmptyInputs(MachineBlockEntity machine, String context) {
        var inputs = machine.itemHandler(Direction.UP);
        for (int slot = 0; slot < inputs.getSlots(); slot++) {
            require(inputs.getStackInSlot(slot).isEmpty(), context + " retained input slot " + slot);
        }
    }

    private static Fixture place(GameTestHelper helper) {
        helper.setBlock(TABLE, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")).get()
            .defaultBlockState());
        BlockPos pos = helper.absolutePos(TABLE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return new Fixture(pos, player,
            (ToolCraftingTableBlockEntity) helper.getLevel().getBlockEntity(pos));
    }

    private static ToolCraftingTableMenu open(Fixture fixture) {
        fixture.player.gameMode.useItemOn(fixture.player, fixture.player.serverLevel(),
            ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(fixture.pos).add(0, .5, 0),
                Direction.UP, fixture.pos, false));
        return (ToolCraftingTableMenu) fixture.player.containerMenu;
    }

    private static void clickOutput(ToolCraftingTableMenu menu,
            net.minecraft.server.level.ServerPlayer player) {
        menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
    }

    private static CraftingRecipe craftingRecipe(GameTestHelper helper, ResourceLocation id) {
        RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(id).orElseThrow(
            () -> new GameTestAssertException(
                "reviewed recipe resource was not published: " + id));
        if (!(holder.value() instanceof CraftingRecipe crafting)) {
            throw new GameTestAssertException(
                "reviewed recipe resource was not a crafting recipe: " + id);
        }
        return crafting;
    }

    private static ItemStack materialStack(String material, String form) {
        var id = ResourceLocation.parse(
            MaterialFormKeys.formItemId(form).toString());
        var item = BuiltInRegistries.ITEM.get(id);
        requireRegistered(item, id);
        ItemStack stack = new ItemStack(item);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:" + material);
        return stack;
    }

    private static ItemStack tech(int id) {
        var loc = ResourceLocation.fromNamespaceAndPath("gt6modern",
            "standalone_multi_item_technological_" + id);
        var item = BuiltInRegistries.ITEM.get(loc);
        requireRegistered(item, loc);
        return new ItemStack(item);
    }

    private static ItemStack circuit6(GameTestHelper helper) {
        return tech(30306);
    }

    private static void requireRegistered(net.minecraft.world.item.Item item,
            ResourceLocation id) {
        if (item == Items.AIR) {
            throw new GameTestAssertException("registered source item missing: " + id);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Fixture(BlockPos pos, net.minecraft.server.level.ServerPlayer player,
            ToolCraftingTableBlockEntity table) { }
}
