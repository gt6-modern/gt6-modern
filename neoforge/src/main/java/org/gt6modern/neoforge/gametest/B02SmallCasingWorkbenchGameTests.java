// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SmallCasingWorkbenchGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 80)
    public void paysNineTinyStainlessPlatesForTwoCasings(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0, .5, 0), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "actual vanilla workbench did not open");
        var menu = (CraftingMenu) player.containerMenu;

        var manager = level.getRecipeManager();
        var id = ResourceLocation.parse("gt6modern:handler_material_conversion");
        var loaded = manager.byKey(id).orElseThrow(() -> new GameTestAssertException(
            traceRemoval(level, id)));
        require(loaded.value() instanceof CraftingRecipe, "loaded handler is not a workbench recipe");
        var handler = (CraftingRecipe) loaded.value();
        var tin = MaterialFormStacks.create(MaterialId.gt6Modern("tin"), "ingot", 1);
        require(handler.matches(grid(tin), level), "loaded handler rejected the nine-tin control");

        var stainless = MaterialId.gt6Modern("stainless_steel");
        var adapter = new ItemStackRecipeAdapter();
        var plate = adapter.toMinecraftOutput(
            CatalogRecipeFormResolver.resolve(stainless, "plate_tiny", 1).orElseThrow(), level.registryAccess());
        var expected = adapter.toMinecraftOutput(
            CatalogRecipeFormResolver.resolve(stainless, "casing_small", 2).orElseThrow(), level.registryAccess());
        var direct = MaterialFormStacks.create(stainless, "plate_tiny", 1);
        require(ItemStack.matches(plate, direct), "prior fixture differs from canonical tiny stainless plate");
        var exact = grid(plate);
        require(exact.ingredientCount() == 9, "actual input count was not nine");
        require(handler.matches(exact, level), "loaded L610 matcher rejected nine exact tiny stainless plates");
        require(ItemStack.matches(expected, handler.assemble(exact, level.registryAccess())),
            "L610 matcher succeeded but assembled a different output");
        var selected = manager.getRecipeFor(RecipeType.CRAFTING, exact, level);
        require(selected.filter(r -> r.id().equals(id)).isPresent(),
            "recipe manager selected " + selected.map(r -> r.id().toString()).orElse("nothing"));
        for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(exact.getItem(i).copy());
        require(ItemStack.matches(expected, menu.getSlot(0).getItem()),
            "the actual workbench suppressed the matching L610 output");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(ItemStack.matches(expected, menu.getCarried()), "paid take did not return two small casings");
        for (int i = 0; i < 9; i++) require(menu.getSlot(i + 1).getItem().isEmpty(), "unpaid tiny plate: " + i);
        require(menu.getSlot(0).getItem().isEmpty(), "unexpected repeat output");
        player.closeContainer();
        helper.succeed();
    }

    // Diagnostic only: replay the native editor into an isolated staging object.
    // Never publish those staged recipes to the live RecipeManager.
    private static String traceRemoval(net.minecraft.server.level.ServerLevel level, ResourceLocation id) {
        try {
            var nativeEdits = org.gt6modern.neoforge.recipe.NativeRecipeEdits.class;
            var sourceMethod = nativeEdits.getDeclaredMethod("reloadingSourceSnapshot",
                net.minecraft.world.item.crafting.RecipeManager.class);
            sourceMethod.setAccessible(true);
            var source = (List<?>) sourceMethod.invoke(null, level.getRecipeManager());
            if (source.stream().map(net.minecraft.world.item.crafting.RecipeHolder.class::cast)
                    .noneMatch(holder -> holder.id().equals(id))) {
                return "published handler absent and pre-edit source absent; server recipe resource present="
                    + level.getServer().getResourceManager().getResource(
                        ResourceLocation.parse("gt6modern:recipe/handler_material_conversion.json")).isPresent();
            }
            var editorClass = org.gt6modern.neoforge.recipe.NativeRecipeEdits.Editor.class;
            var constructor = editorClass.getDeclaredConstructor(net.minecraft.server.level.ServerLevel.class,
                java.util.Collection.class);
            constructor.setAccessible(true);
            var editor = constructor.newInstance(level, source);
            var recipesField = editorClass.getDeclaredField("recipes");
            recipesField.setAccessible(true);
            var staged = (java.util.Map<?, ?>) recipesField.get(editor);
            var domainField = nativeEdits.getDeclaredField("DOMAINS");
            domainField.setAccessible(true);
            var domains = (java.util.Map<?, ?>) domainField.get(null);
            record Operations(String name, int order,
                List<org.gt6modern.neoforge.recipe.NativeRecipeEdits.Operation> list) {}
            var ordered = new ArrayList<Operations>();
            for (Object domain : domains.values()) {
                var idMethod = domain.getClass().getDeclaredMethod("id");
                var orderMethod = domain.getClass().getDeclaredMethod("sourceOrder");
                var opsMethod = domain.getClass().getDeclaredMethod("operations");
                idMethod.setAccessible(true);
                orderMethod.setAccessible(true);
                opsMethod.setAccessible(true);
                var ops = (java.util.function.Supplier<?>) opsMethod.invoke(domain);
                var list = ((List<?>) ops.get()).stream()
                    .map(org.gt6modern.neoforge.recipe.NativeRecipeEdits.Operation.class::cast).toList();
                ordered.add(new Operations((String) idMethod.invoke(domain), (Integer) orderMethod.invoke(domain), list));
            }
            ordered.sort(java.util.Comparator.comparingInt(Operations::order).thenComparing(Operations::name));
            for (var domain : ordered) {
                for (int operation = 0; operation < domain.list().size(); operation++) {
                    domain.list().get(operation).apply(editor);
                    if (!staged.containsKey(id)) return "pre-edit handler present; removed by native domain "
                        + domain.name() + " at operation index " + operation;
                }
            }
            return "pre-edit handler present but absent from published world; isolated replay did not remove it";
        } catch (ReflectiveOperationException e) {
            return "diagnostic could not inspect native staged recipe lists: " + e;
        }
    }

    private static CraftingInput grid(ItemStack item) {
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < 9; i++) slots.add(item.copy());
        return CraftingInput.of(3, 3, slots);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
