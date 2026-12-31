// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** Bounded native single-ingredient paper lookup; never registers a dynamic recipe globally. */
final class LvAutocrafterPaperRecipeResolver {
    private static final ResourceLocation USED_PAPER_ID = ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_7011");
    private static final String BLUEPRINT_DATA_KEY = "gt6modern_crafting_blueprint";
    private static final int BLUEPRINT_VERSION = 1;
    private static final int SOURCE_INPUT_SLOTS = 9;
    // Pinned RecipeMapAutocrafting L130: dynamic crafting uses this raw work and rate.
    private static final long SOURCE_DURATION_TICKS = 1024;
    private static final long SOURCE_ENERGY_PER_TICK = 16;
    record Candidate(UniversalProcessingRecipe recipe,List<RecipeItemStack> exactInputs) {
        Candidate { exactInputs=List.copyOf(exactInputs); }
    }

    static Optional<List<ItemStack>> singleTemplate(ItemStack paper,HolderLookup.Provider registries) {
        if(paper.isEmpty() || paper.getCount()!=1 || !BuiltInRegistries.ITEM.getKey(paper.getItem()).equals(USED_PAPER_ID))return Optional.empty();
        var root=paper.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(!root.contains(BLUEPRINT_DATA_KEY, Tag.TAG_COMPOUND))return Optional.empty();
        var data=root.getCompound(BLUEPRINT_DATA_KEY);
        if(!data.contains("version",Tag.TAG_INT)||data.getInt("version") != BLUEPRINT_VERSION)return Optional.empty();
        var grid=new ArrayList<ItemStack>(9);int occupied=0;
        for(int i=0;i<9;i++){
            String key="slot_"+i;
            if(!data.contains(key)){grid.add(ItemStack.EMPTY);continue;}
            if(!data.contains(key,Tag.TAG_COMPOUND))return Optional.empty();
            var stack=ItemStack.parse(registries,data.getCompound(key));
            if(stack.isEmpty()||stack.orElseThrow().isEmpty()||stack.orElseThrow().getCount()!=1||++occupied!=1)return Optional.empty();
            grid.add(stack.orElseThrow());
        }
        return occupied==1?Optional.of(List.copyOf(grid)):Optional.empty();
    }

    static Optional<Candidate> resolve(Level level,ItemStack paper,List<ItemStack> actualInputs,ItemStackRecipeAdapter adapter) {
        if(level.isClientSide())return Optional.empty();
        var registries=level.registryAccess();
        var template=singleTemplate(paper,registries);
        if(template.isEmpty())return Optional.empty();
        var grid=template.orElseThrow();
        var planned=grid.stream().filter(s->!s.isEmpty()).findFirst().orElseThrow();
        var exact=exactInputs(planned,actualInputs,registries,adapter);
        if(exact.stream().allMatch(s->s.itemCount()==0))return Optional.empty();
        var input=CraftingInput.of(3,3,grid);
        var holder=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level);
        if(holder.isEmpty())return Optional.empty();
        var nativeRecipe=holder.orElseThrow().value();
        if(nativeRecipe.getClass()!=ShapedRecipe.class&&nativeRecipe.getClass()!=ShapelessRecipe.class)return Optional.empty();
        if(nativeRecipe.getRemainingItems(input).stream().anyMatch(s->!s.isEmpty()))return Optional.empty();
        var result=nativeRecipe.assemble(input,registries);
        var source=adapter.toRecipeInput(planned,registries);
        var output=adapter.toRecipeInput(result,registries);
        if(source.isEmpty()||output.isEmpty()||!ItemStack.matches(result,adapter.toMinecraftOutput(output.orElseThrow(),registries)))return Optional.empty();
        var id=holder.orElseThrow().id();
        var semantic=source.orElseThrow();
        var recipe=new UniversalProcessingRecipe(RecipeId.gt6Modern("dynamic_autocrafter/"+id.getNamespace()+"/"+id.getPath()),
            RecipeMapId.gt6Modern("autocrafter"),
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(semantic.itemId(),semantic.components()),1)),
            List.of(output.orElseThrow()), List.of(org.gt6modern.core.recipe.ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
            List.of(), List.of(), SOURCE_DURATION_TICKS,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, SOURCE_ENERGY_PER_TICK), 0, RecipeFlags.LEGACY_DEFAULTS);
        return Optional.of(new Candidate(recipe,exact));
    }

    static List<RecipeItemStack> exactInputs(ItemStack planned,List<ItemStack> owned,HolderLookup.Provider registries,ItemStackRecipeAdapter adapter) {
        var masked=new ArrayList<RecipeItemStack>(owned.size());
        for(int i=0;i<owned.size();i++){
            var stack=owned.get(i);
            masked.add(i<SOURCE_INPUT_SLOTS&&!stack.isEmpty()&&ItemStack.isSameItemSameComponents(planned,stack)
                ?adapter.toRecipeInput(stack,registries).orElseGet(RecipeItemStack::emptySlot):RecipeItemStack.emptySlot());
        }
        return List.copyOf(masked);
    }

    private LvAutocrafterPaperRecipeResolver(){}
}
