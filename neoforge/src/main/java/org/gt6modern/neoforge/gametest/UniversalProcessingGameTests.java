// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual Food L41/RM.food_can consumer; no test recipe is injected into the catalog. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class UniversalProcessingGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template=TEMPLATE,timeoutTicks=20)
    public void reviewedUniversalSnapshotSurvivesInitialResourceReload(GameTestHelper helper) {
        var generated = org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes
            .all().stream().map(recipe -> recipe.id().toString())
            .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
        var publishedRecipes = org.gt6modern.neoforge.recipe
            .UniversalProcessingRecipeManager.instance().recipes();
        var published = publishedRecipes.stream().map(recipe -> recipe.id().toString())
            .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
        if (generated.size()
                != org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes.all().size()
                || published.size() != publishedRecipes.size()
                || !published.equals(generated)) {
            var missing = new java.util.TreeSet<>(generated);
            missing.removeAll(published);
            var extra = new java.util.TreeSet<>(published);
            extra.removeAll(generated);
            throw new GameTestAssertException(
                "Reviewed universal snapshot IDs changed or were lost on initial reload: generated="
                    + generated.size() + ", published=" + published.size()
                    + ", missing=" + missing + ", extra=" + extra
            );
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=20)
    public void realSourceStoneRegistrationIsAvailableAfterServerStarted(GameTestHelper helper) {
        // LoaderItemData1305 -> stoneNetherBrick -> OreDict88; no test registration or refresh.
        var input=new org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter().toRecipeInput(
            new ItemStack(Items.NETHER_BRICKS),helper.getLevel().registryAccess()).orElseThrow();
        var match=org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager.instance()
            .index(helper.getLevel().registryAccess()).findManual(
                org.gt6modern.core.recipe.RecipeMapId.gt6Modern("crusher"),
                java.util.List.of(input),java.util.List.of(),16);
        if(match.isEmpty()) throw new GameTestAssertException("source stoneNetherBrick registration was not published on server initial load");
        if(!match.orElseThrow().recipe().outputChances().equals(java.util.List.of(10000,9000,8000,7000)))
            throw new GameTestAssertException("source NetherBrick crusher independent chance vector was not retained");
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public void realCannerTicksTheRegisteredNamedFoodRecipe(GameTestHelper helper) {
        var pos=new BlockPos(3,1,3);
        var machineId=ResourceLocation.parse("gt6modern:machine/basic_processing/20161");
        var emptyCanId=ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_998");
        var outputId=ResourceLocation.parse("gt6modern:standalone_multi_item_cans_12");
        if(!BuiltInRegistries.ITEM.containsKey(emptyCanId)||!BuiltInRegistries.ITEM.containsKey(outputId))
            throw new GameTestAssertException("source can items are not registered");
        helper.setBlock(pos,Gt6Blocks.machineBlocks().get(machineId).get().defaultBlockState());
        // The normal world ticker must bind admission before a player/pipe can insert arbitrary food.
        helper.startSequence().thenIdle(1).thenExecute(()->{
            var machine=(MachineBlockEntity)helper.getBlockEntity(pos);
            var inputs=machine.itemHandler(Direction.UP);
            if(!inputs.insertItem(0,new ItemStack(Items.ROTTEN_FLESH),false).isEmpty()
                    ||!inputs.insertItem(1,new ItemStack(BuiltInRegistries.ITEM.get(emptyCanId)),false).isEmpty())
                throw new GameTestAssertException("world Canner did not admit its actual source food and empty can");
            var energy=helper.getLevel().getCapability(
                org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                helper.absolutePos(pos),machine.facing().getOpposite());
            if(energy==null) throw new GameTestAssertException("Canner has no registered rear energy capability");
            var received=energy.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,16),false);
            if(received.acceptedPackets()!=16)
                throw new GameTestAssertException("Canner did not receive its real EU supply");
        }).thenIdle(40).thenExecute(()->{
            var machine=(MachineBlockEntity)helper.getBlockEntity(pos);
            var output=machine.itemHandler(Direction.DOWN);
            int count=0;
            for(int slot=0;slot<output.getSlots();slot++) {
                ItemStack stack=output.getStackInSlot(slot);
                if(stack.isEmpty()) continue;
                if(!BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(outputId)
                        ||!Component.translatable("item.gt6modern.canned_food.meat")
                            .equals(stack.get(DataComponents.CUSTOM_NAME)))
                    throw new GameTestAssertException("Canner lost the source can identity or custom name");
                count+=stack.getCount();
            }
            if(count!=1||!machine.itemHandler(Direction.UP).getStackInSlot(0).isEmpty()
                    ||!machine.itemHandler(Direction.UP).getStackInSlot(1).isEmpty())
                throw new GameTestAssertException("Canner did not consume exactly one food/can and emit one named can");
        }).thenSucceed();
    }
}
