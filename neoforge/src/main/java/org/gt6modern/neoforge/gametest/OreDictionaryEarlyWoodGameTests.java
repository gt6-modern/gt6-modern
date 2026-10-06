// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.slf4j.Logger;

/** Actual publication check for the GT-owned early wood source callbacks. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionaryEarlyWoodGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void saplingAndLogCallbacksReachTheirActualMachineIndexes(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var index = UniversalProcessingRecipeManager.instance().index(registries);
        var water4 = List.of(new FluidVolume(FluidId.parse("minecraft:water"), 4));
        var sapling = adapter.toRecipeInput(new ItemStack(Items.OAK_SAPLING), registries)
            .orElseThrow();
        var cutter = index.find(RecipeMapId.gt6Modern("cutter"), List.of(sapling), water4,
            StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow(() ->
                new GameTestAssertException("source treeSapling Cutter callback was not published"))
            .recipe();
        var stickOutput = adapter.toRecipeInput(new ItemStack(Items.STICK), registries)
            .orElseThrow();
        if (cutter.durationTicks() != 64
                || !cutter.itemOutputs().equals(List.of(stickOutput))) {
            throw new GameTestAssertException(
                "source treeSapling Cutter route changed: id=" + cutter.id()
                    + " outputs=" + cutter.itemOutputs() + " expected=" + List.of(stickOutput)
                    + " duration=" + cutter.durationTicks());
        }

        var log = adapter.toRecipeInput(new ItemStack(Items.OAK_LOG), registries).orElseThrow();
        var frozenLog = expected("gt6modern:log_frozen", adapter, registries);
        var logWater1000 = List.of(new FluidVolume(FluidId.parse("minecraft:water"), 1000));
        var freezer = index.find(RecipeMapId.gt6Modern("freezer"), List.of(log),
            logWater1000, StarterEnergyTypes.CRYO, 16).orElseThrow(() ->
                new GameTestAssertException(
                    "source logWood Freezer callback was not published: log=" + log
                        + " water=" + logWater1000)).recipe();
        if (!freezer.id().toString().startsWith("gt6modern:oredict/wood/189/")
                || freezer.durationTicks() != 16
                || freezer.energy().unitsPerTick() != 16
                || !freezer.energy().energyType().equals(StarterEnergyTypes.CRYO)
                || !freezer.fluidInputs().equals(logWater1000)
                || !freezer.itemOutputs().equals(List.of(frozenLog))) {
            throw new GameTestAssertException(
                "source logWood Freezer route changed: id=" + freezer.id()
                    + " outputs=" + freezer.itemOutputs() + " expected=" + List.of(frozenLog)
                    + " fluids=" + freezer.fluidInputs() + " expected=" + logWater1000
                    + " duration=" + freezer.durationTicks()
                    + " rate=" + freezer.energy().unitsPerTick());
        }

        var water250 = List.of(new FluidVolume(FluidId.parse("minecraft:water"), 250));
        var iceRecipe = index.find(RecipeMapId.gt6Modern("freezer"), 0, List.of(), water250,
            StarterEnergyTypes.CRYO, 16).orElseThrow(() ->
                new GameTestAssertException(
                    "source0662 selector0 water->ice route was not published: water=" + water250))
            .recipe();
        if (!iceRecipe.id().toString().equals(
                    "gt6modern:f04/vanilla_fixed/source_0662/freezer/water")
                || !iceRecipe.itemInputs().isEmpty()
                || !iceRecipe.fluidInputs().equals(water250)
                || !iceRecipe.itemOutputs().isEmpty()
                || !iceRecipe.fluidOutputs().equals(List.of(new FluidVolume(FluidId.parse(
                    "gt6modern:ice"), 250)))) {
            throw new GameTestAssertException(
                "source0662 water->ice route changed: id=" + iceRecipe.id()
                    + " items=" + iceRecipe.itemOutputs()
                    + " fluids=" + iceRecipe.fluidOutputs()
                    + " expected fluid=gt6modern:ice 250");
        }
        var snowball = expected("minecraft:snowball", adapter, registries);
        var snowballRecipe = index.find(RecipeMapId.gt6Modern("freezer"), 1, List.of(),
                water250, StarterEnergyTypes.CRYO, 16).orElseThrow(() ->
                new GameTestAssertException(
                    "source0663 selector1 water->snowball route was not published"))
            .recipe();
        if (!snowballRecipe.id().toString().equals(
                    "gt6modern:f04/vanilla_fixed/source_0663/freezer/water")
                || !snowballRecipe.fluidInputs().equals(water250)
                || !snowballRecipe.itemOutputs().equals(List.of(snowball))) {
            throw new GameTestAssertException(
                "source0663 water->snowball route changed: id=" + snowballRecipe.id()
                    + " outputs=" + snowballRecipe.itemOutputs() + " expected=" + List.of(snowball)
                    + " fluids=" + snowballRecipe.fluidInputs() + " expected=" + water250);
        }

        if (index.find(RecipeMapId.gt6Modern("pressure_washer"), List.of(log),
                List.of(new FluidVolume(FluidId.parse("minecraft:water"), 200)),
                StarterEnergyTypes.KINETIC_ROTATION, 16).isPresent()) {
            throw new GameTestAssertException(
                "WoodDictionary-owned oak log duplicated its managed processing callback");
        }
        var dynamicLog = adapter.toRecipeInput(new ItemStack(Items.CHERRY_LOG), registries)
            .orElseThrow();
        var pressure = index.find(RecipeMapId.gt6Modern("pressure_washer"),
            List.of(dynamicLog),
            List.of(new FluidVolume(FluidId.parse("minecraft:water"), 200)),
            StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow(() ->
                new GameTestAssertException(
                    "source logWood Pressure Washer callback was not published"))
            .recipe();
        var beam = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:beam_2")));
        beam.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("variant", "3")));
        var expectedPressure = List.of(
            adapter.toRecipeInput(beam, registries).orElseThrow(),
            adapter.toRecipeInput(org.gt6modern.neoforge.item.MaterialFormStacks.create(
                org.gt6modern.core.material.MaterialId.gt6Modern("bark"), "dust", 1),
                registries).orElseThrow());
        if (!pressure.itemOutputs().equals(expectedPressure)) {
            throw new GameTestAssertException(
                "source logWood Pressure Washer outputs changed: id=" + pressure.id()
                    + " outputs=" + pressure.itemOutputs() + " expected=" + expectedPressure);
        }

        assertLateWoodBathCallbacks(helper, adapter);
        helper.succeed();
    }

    private static void assertLateWoodBathCallbacks(GameTestHelper helper,
            ItemStackRecipeAdapter adapter) {
        var registries = helper.getLevel().registryAccess();
        var manager = UniversalProcessingRecipeManager.instance();
        var index = manager.index(registries);
        var cherry = adapter.toRecipeInput(new ItemStack(Items.CHERRY_PLANKS), registries)
            .orElseThrow();
        var oak = adapter.toRecipeInput(new ItemStack(Items.OAK_PLANKS), registries)
            .orElseThrow();
        var treated = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:planks")));
        treated.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("variant", "10")));
        var treatedIdentity = adapter.toRecipeInput(treated, registries).orElseThrow();
        var oils = List.of(
            "gt6modern:seed_oil", "gt6modern:lin_oil", "gt6modern:hemp_oil",
            "gt6modern:nut_oil", "gt6modern:binnie_juiceolive",
            "gt6modern:sunflower_oil", "gt6modern:creosote");
        for (int oilIndex = 0; oilIndex < oils.size(); oilIndex++) {
            String oil = oils.get(oilIndex);
            var fluid = List.of(new FluidVolume(FluidId.parse(oil), 100));
            var recipe = index.find(RecipeMapId.gt6Modern("bath"), List.of(cherry), fluid,
                org.gt6modern.core.energy.EnergyTypeId.gt6Modern("tu"), 0)
                .orElseThrow(() -> new GameTestAssertException(
                    "source plankWood bath callback was not published for " + oil))
                .recipe();
            if (!recipe.id().toString().startsWith(
                        "gt6modern:oredict/wood/" + (257 + oilIndex) + "/")
                    || recipe.durationTicks() != 144
                    || recipe.energy().unitsPerTick() != 0
                    || !recipe.energy().energyType().equals(
                        org.gt6modern.core.energy.EnergyTypeId.gt6Modern("tu"))
                    || !recipe.itemOutputs().equals(List.of(treatedIdentity))) {
                throw new GameTestAssertException(
                    "source plankWood bath route changed for " + oil);
            }
            if (index.find(RecipeMapId.gt6Modern("bath"), List.of(oak), fluid,
                    org.gt6modern.core.energy.EnergyTypeId.gt6Modern("tu"), 0).isPresent()) {
                throw new GameTestAssertException(
                    "WoodDictionary-owned oak plank published post-ignore bath " + oil);
            }
        }

        requireAssembler(index, adapter, registries, 237, 0, 32, Items.NOTE_BLOCK,
            new ItemStack(Items.OAK_PLANKS, 8), new ItemStack(Items.REDSTONE));
        requireAssembler(index, adapter, registries, 238, 0, 64, Items.JUKEBOX,
            new ItemStack(Items.OAK_PLANKS, 8), new ItemStack(Items.DIAMOND));
        requireAssembler(index, adapter, registries, 242, 1, 16, Items.OAK_BUTTON,
            new ItemStack(Items.OAK_PLANKS));
        requireAssembler(index, adapter, registries, 243, 2, 32,
            Items.OAK_PRESSURE_PLATE,
            new ItemStack(Items.OAK_PLANKS, 2));
        requireAssembler(index, adapter, registries, 244, 3, 48, Items.OAK_TRAPDOOR,
            new ItemStack(Items.OAK_PLANKS, 3));
        requireAssembler(index, adapter, registries, 245, 4, 64, Items.CRAFTING_TABLE,
            new ItemStack(Items.OAK_PLANKS, 4));
        requireAssembler(index, adapter, registries, 246, 6, 96, Items.OAK_DOOR,
            new ItemStack(Items.OAK_PLANKS, 2));
        requireAssembler(index, adapter, registries, 247, 8, 128, Items.CHEST,
            new ItemStack(Items.OAK_PLANKS, 8));
        requireAssembler(index, adapter, registries, 248, 0, 64, Items.BOOKSHELF,
            new ItemStack(Items.OAK_PLANKS, 6), new ItemStack(Items.BOOK, 3));

        var taggedGtPlanks = BuiltInRegistries.ITEM.getTag(ItemTags.PLANKS)
            .map(holders -> holders.stream().map(holder -> holder.value())
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace()
                    .equals("gt6modern"))
                .toList())
            .orElseGet(List::of);
        for (var item : taggedGtPlanks) {
            var input = adapter.toRecipeInput(new ItemStack(item), registries).orElseThrow();
            for (String oil : oils) {
                if (index.find(RecipeMapId.gt6Modern("bath"), List.of(input),
                        List.of(new FluidVolume(FluidId.parse(oil), 100)),
                        org.gt6modern.core.energy.EnergyTypeId.gt6Modern("tu"), 0)
                        .isPresent()) {
                    throw new GameTestAssertException(
                        "WoodDictionary-owned GT plank published post-ignore bath "
                            + BuiltInRegistries.ITEM.getKey(item) + " / " + oil);
                }
            }
        }
        LOGGER.info("F08 LateWood checked {} GT-owned plank tag members", taggedGtPlanks.size());
    }

    private static void requireAssembler(UniversalRecipeIndex index,
            ItemStackRecipeAdapter adapter,
            net.minecraft.core.HolderLookup.Provider registries,
            int sourceLine, int selector, int durationTicks,
            net.minecraft.world.item.Item output, ItemStack... stacks) {
        var inputs = java.util.Arrays.stream(stacks)
            .map(stack -> adapter.toRecipeInput(stack, registries).orElseThrow())
            .toList();
        var recipe = index.find(RecipeMapId.gt6Modern("assembler"), selector,
                inputs, List.of(), StarterEnergyTypes.ELECTRICITY, 16)
            .orElseThrow(() -> new GameTestAssertException(
                "WoodDictionary-owned oak plank lost pre-ignore assembler callback "
                    + sourceLine))
            .recipe();
        if (!recipe.id().toString().startsWith(
                    "gt6modern:oredict/wood/" + sourceLine + "/")
                || recipe.durationTicks() != durationTicks
                || recipe.energy().unitsPerTick() != 16
                || !recipe.energy().energyType().equals(StarterEnergyTypes.ELECTRICITY)
                || !recipe.itemOutputs().equals(List.of(adapter.toRecipeInput(
                    new ItemStack(output), registries).orElseThrow()))) {
            throw new GameTestAssertException(
                "Oak plank assembler callback changed for " + sourceLine
                    + ": " + recipe.id());
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void gtTreeLogsPublishOnlyTheirPreIgnoredDryingFamily(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var index = UniversalProcessingRecipeManager.instance().index(registries);
        var fluids = List.of(
            FluidId.parse("minecraft:water"),
            FluidId.parse("gt6modern:potion_mineralwater"),
            FluidId.parse("gt6modern:distilled_water"),
            FluidId.parse("gt6modern:spectral_dew"));
        var ids = List.of("rubber", "maple", "willow", "bluemahoe", "hazel",
            "cinnamon", "coconut", "rainbowood", "bluespruce");
        for (String name : ids) {
            var itemId = ResourceLocation.parse("gt6modern:" + name + "_log");
            var item = BuiltInRegistries.ITEM.get(itemId);
            if (item == Items.AIR) {
                throw new GameTestAssertException("missing GT tree source " + itemId);
            }
            var input = adapter.toRecipeInput(new ItemStack(item), registries).orElseThrow();
            var treeFrozenLog = expected("gt6modern:log_frozen", adapter, registries);
            for (var fluid : fluids) {
                var treeWater1000 = List.of(new FluidVolume(fluid, 1000));
                var treeFreezer = index.find(RecipeMapId.gt6Modern("freezer"), List.of(input),
                        treeWater1000, StarterEnergyTypes.CRYO, 16)
                    .orElseThrow(() -> new GameTestAssertException(
                        itemId + " missed source189 freezer route " + fluid));
                if (!treeFreezer.recipe().id().toString()
                            .startsWith("gt6modern:oredict/wood/189/")
                        || !treeFreezer.recipe().fluidInputs().equals(treeWater1000)
                        || !treeFreezer.recipe().itemOutputs().equals(List.of(treeFrozenLog))) {
                    throw new GameTestAssertException(
                        itemId + " source189 freezer route changed for " + fluid + ": id="
                            + treeFreezer.recipe().id() + " outputs="
                            + treeFreezer.recipe().itemOutputs() + " expected="
                            + List.of(treeFrozenLog) + " fluids="
                            + treeFreezer.recipe().fluidInputs() + " expected=" + treeWater1000);
                }
            }
            if (index.find(RecipeMapId.gt6Modern("drying"), List.of(input), List.of(),
                    StarterEnergyTypes.HEAT, 16).isEmpty()
                    || index.find(RecipeMapId.gt6Modern("fermenter"), List.of(input), List.of(),
                    StarterEnergyTypes.HEAT, 16).isEmpty()) {
                throw new GameTestAssertException(
                    itemId + " missed source190/191 drying family");
            }
            if (index.find(RecipeMapId.gt6Modern("pressure_washer"), List.of(input),
                    List.of(new FluidVolume(FluidId.parse("minecraft:water"), 200)),
                    StarterEnergyTypes.KINETIC_ROTATION, 16).isPresent()) {
                throw new GameTestAssertException(
                    itemId + " bypassed the WoodDictionary ignored guard");
            }
            if (index.findManual(RecipeMapId.gt6Modern("lathe"), List.of(input), List.of(), 16)
                    .isPresent()
                    || index.findManual(RecipeMapId.gt6Modern("coke_oven"),
                        List.of(input), List.of(), 16).isPresent()) {
                throw new GameTestAssertException(
                    itemId + " published post-ignore lathe/coke callbacks");
            }
            var grid = CraftingInput.of(1, 1, List.of(new ItemStack(item)));
            helper.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
                .filter(holder -> holder.id().toString().startsWith("gt6modern:oredict/wood/"))
                .ifPresent(holder -> {
                    throw new GameTestAssertException(
                        itemId + " published post-ignore native callback " + holder.id());
                });
        }
        helper.succeed();
    }

    private static org.gt6modern.core.recipe.RecipeItemStack expected(String id,
            ItemStackRecipeAdapter adapter,
            net.minecraft.core.HolderLookup.Provider registries) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        return adapter.toRecipeInput(new ItemStack(item), registries).orElseThrow();
    }
}
