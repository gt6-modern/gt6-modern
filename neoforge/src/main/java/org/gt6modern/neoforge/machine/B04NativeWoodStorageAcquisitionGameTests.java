// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04NativeWoodStorageGameTests.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.NativeWoodStorageVariant;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Registered B02/B06 inputs are fixtures; every output is taken and placed by a survival player. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04NativeWoodStorageAcquisitionGameTests {
    private B04NativeWoodStorageAcquisitionGameTests() { }

    static ItemStack planks(NativeWoodStorageVariant wood) {
        ItemStack stack = item(wood.planksId().toString());
        if (wood != NativeWoodStorageVariant.BLUE_SPRUCE) stack.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("variant", Integer.toString(wood.plankVariant()))));
        return stack;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_native_wood_storage_acquisition")
    public static void allThirtyFourCraftTwiceThroughSurvivalMenuAndPlaceWithExactSourceRemainders(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var table = helper.absolutePos(REL); var target = table.east(2);
        var oldTable = level.getBlockState(table); var oldTarget = level.getBlockState(target); var oldFloor = level.getBlockState(target.below());
        var actor = player(level, table); int crafts = 0;
        var content = CompleteContentCatalog.loadDefault();
        var legalBolts = RuleMaterialProfiles.members("Wood").stream().map(profile -> profile.materialId())
            .filter(material -> content.supports(material, "bolt")).sorted().toList();
        require(legalBolts.size() >= 2, "mixed legal ANY.Wood bolt fixture requires two existing inputs");
        try {
            for (var entry : allEntries()) {
                boolean shelf = shelf(entry); var wood = wood(entry);
                actor.getInventory().clearContent(); actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
                level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
                require(click(actor, table, Direction.SOUTH).consumesAction() && actor.containerMenu instanceof CraftingMenu,
                    "actual survival CraftingMenu missing");
                var menu = (CraftingMenu) actor.containerMenu;
                String recipeId = "gt6modern:b04/" + (shelf ? "bookshelf/" : "bottle_crate/") + wood.woodName();
                var recipe = level.getRecipeManager().byKey(ResourceLocation.parse(recipeId)).orElseThrow().value();
                require(recipe instanceof SourceCraftingRecipe source
                    && source.pattern().equals(shelf ? List.of("PPP", "sfr", "PPP") : List.of("sfr", "PGP", "BPB"))
                    && !source.mirrored(), "wrong source shape/mirror " + recipeId);
                var tools = new LinkedHashMap<Integer, ItemStack>();
                int offset = shelf ? 4 : 1;
                tools.put(offset, tool("saw")); tools.put(offset + 1, tool("file")); tools.put(offset + 2, tool("softhammer"));
                tools.forEach((slot, stack) -> menu.getSlot(slot).set(stack.copy()));
                var outputs = new ArrayList<ItemStack>();
                for (int take = 0; take < 2; take++) {
                    for (int slot : shelf ? List.of(1, 2, 3, 7, 8, 9) : List.of(4, 6, 8)) menu.getSlot(slot).set(planks(wood));
                    ItemStack glueRemainder = ItemStack.EMPTY;
                    if (!shelf) {
                        // Independently selected ANY.Wood inputs may be different materials.
                        menu.getSlot(7).set(MaterialFormStacks.create(legalBolts.get(0), "bolt", 1));
                        menu.getSlot(9).set(MaterialFormStacks.create(legalBolts.get(1), "bolt", 1));
                        ItemStack glue = glue(wood.ordinal() % 4);
                        glueRemainder = glue.getCraftingRemainingItem();
                        require(glueRemainder.getCount() == 1 && glueRemainder.is(wood.ordinal() % 4 < 2 ? Items.GLASS_BOTTLE : Items.BUCKET),
                            "wrong actual glue container remainder");
                        menu.getSlot(5).set(glue);
                    }
                    require(menu.getSlot(0).getItem().is(item(entry.id().toString()).getItem())
                        && menu.getSlot(0).getItem().getCount() == 1, "registered recipe result missing " + recipeId);
                    int plankSlot = shelf ? 1 : 4;
                    var wrongWood = NativeWoodStorageVariant.values()[(wood.ordinal() + 1) % NativeWoodStorageVariant.values().length];
                    reject(menu, plankSlot, planks(wrongWood), "mixed/wrong variant " + recipeId);
                    if (wood != NativeWoodStorageVariant.BLUE_SPRUCE) {
                        ItemStack missing = planks(wood); missing.remove(DataComponents.BLOCK_STATE);
                        reject(menu, plankSlot, missing, "missing block-state variant " + recipeId);
                        ItemStack wrong = planks(wood); wrong.set(DataComponents.BLOCK_STATE,
                            new BlockItemStateProperties(Map.of("variant", Integer.toString((wood.plankVariant() + 1) % 16))));
                        reject(menu, plankSlot, wrong, "wrong variant of same registered plank " + recipeId);
                    }
                    if (take == 0 && WOODS.contains(wood)) {
                        reject(menu, plankSlot, new ItemStack(Items.OAK_PLANKS), "wrong item");
                        ItemStack fireproof = item(wood == NativeWoodStorageVariant.BLUE_SPRUCE ? "gt6modern:planks2_fireproof" : "gt6modern:planks_fireproof");
                        if (wood != NativeWoodStorageVariant.BLUE_SPRUCE) fireproof.set(DataComponents.BLOCK_STATE, planks(wood).get(DataComponents.BLOCK_STATE));
                        reject(menu, plankSlot, fireproof, "fireproof plank substitution");
                        for (int toolSlot : tools.keySet()) reject(menu, toolSlot, ItemStack.EMPTY, "missing source tool");
                        ItemStack saw = menu.getSlot(offset).getItem().copy(), hammer = menu.getSlot(offset + 2).getItem().copy();
                        menu.getSlot(offset).set(hammer); menu.getSlot(offset + 2).set(saw);
                        require(menu.getSlot(0).getItem().isEmpty(), "unapproved mirrored sfr recipe");
                        menu.getSlot(offset).set(saw); menu.getSlot(offset + 2).set(hammer);
                        if (!shelf) {
                            reject(menu, 7, MaterialFormStacks.create(MaterialId.gt6Modern("steel"), "bolt", 1), "nonwood bolt");
                            reject(menu, 5, new ItemStack(Items.SLIME_BALL), "slime ball is not source glue");
                        }
                    }
                    Map<Integer, ItemStack> beforeTools = new LinkedHashMap<>();
                    tools.keySet().forEach(slot -> beforeTools.put(slot, menu.getSlot(slot).getItem().copy()));
                    menu.clicked(0, 0, ClickType.PICKUP, actor);
                    ItemStack result = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
                    require(result.getCount() == 1 && result.is(item(entry.id().toString()).getItem()), "real result take failed " + recipeId);
                    outputs.add(result);
                    for (int slot = 1; slot <= 9; slot++) {
                        var remaining = menu.getSlot(slot).getItem();
                        if (tools.containsKey(slot)) {
                            ItemStack expected = beforeTools.get(slot).copy();
                            long wear = slot == offset ? 100 : slot == offset + 1 ? 400 : 800;
                            ToolItemStateAdapter.write(expected, ToolItemStateAdapter.read(expected).orElseThrow().use(wear, true).orElseThrow());
                            require(ItemStack.matches(expected, remaining), "source tool wear/components mismatch " + recipeId + " slot " + slot);
                        } else if (!shelf && slot == 5) {
                            require(ItemStack.matches(glueRemainder, remaining), "glue did not return exactly one native container");
                            menu.getSlot(slot).set(ItemStack.EMPTY);
                        } else require(remaining.isEmpty(), "material not consumed once " + recipeId);
                    }
                    require(menu.getSlot(0).getItem().isEmpty(), "continuous result take duplicated exhausted materials");
                    menu.clicked(0, 0, ClickType.PICKUP, actor);
                    require(menu.getCarried().isEmpty(), "empty result slot manufactured another product");
                }
                tools.keySet().forEach(slot -> menu.getSlot(slot).set(ItemStack.EMPTY)); actor.closeContainer();
                for (ItemStack acquired : outputs) {
                    clear(level, target); level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                    actor.setPos(Vec3.atCenterOf(target).add(0, 0, 2)); actor.setYRot((crafts % 4) * 90); actor.setXRot(0);
                    actor.setItemInHand(InteractionHand.MAIN_HAND, acquired);
                    require(click(actor, target.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "crafted native furniture did not place/consume");
                    require(level.getBlockEntity(target) instanceof MachineBlockEntity, "native placed result has no host");
                    var host = (MachineBlockEntity) level.getBlockEntity(target);
                    require(host.entry().id().equals(entry.id()) && (shelf ? host.bookshelf() != null : host.bottleCrate() != null), "craft→place changed exact runtime/identity");
                    var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, target, Direction.UP);
                    require(handler != null && handler.getSlots() == (shelf ? 28 : 9)
                        && item(entry.id().toString()).getMaxStackSize() == wood.maxItemStack(shelf), "acquired runtime slots/stack limit drift");
                    ItemStack supplied = shelf ? B04BookshelfLifecycleGameTests.writtenBook(wood.woodName()) : bottles(37, wood.woodName());
                    int last = shelf ? 27 : 8;
                    require(handler.insertItem(last, supplied.copy(), false).isEmpty()
                        && ItemStack.matches(supplied, handler.extractItem(last, 64, false)), "acquired last slot changed native components");
                    clear(level, target); crafts++;
                }
            }
            require(crafts == 68, "all34 products require two actual consecutive crafts and placements"); helper.succeed();
        } finally {
            close(actor); clear(level, target); level.setBlockAndUpdate(target, oldTarget);
            level.setBlockAndUpdate(target.below(), oldFloor); level.setBlockAndUpdate(table, oldTable);
        }
    }

    private static void reject(CraftingMenu menu, int slot, ItemStack wrong, String reason) {
        ItemStack original = menu.getSlot(slot).getItem().copy(); menu.getSlot(slot).set(wrong);
        require(menu.getSlot(0).getItem().isEmpty(), "recipe accepted " + reason);
        menu.getSlot(slot).set(original);
        require(!menu.getSlot(0).getItem().isEmpty(), "negative fixture did not restore recipe " + reason);
    }
    private static ItemStack glue(int kind) {
        if (kind != 0) return item(switch (kind) {
            case 1 -> "gt6modern:standalone_multi_item_bottles_2200";
            case 2 -> "gt6modern:glue_bucket";
            default -> "gt6modern:slime_bucket";
        });
        ItemStack empty = new ItemStack(Items.GLASS_BOTTLE);
        var handler = empty.getCapability(Capabilities.FluidHandler.ITEM);
        require(handler != null, "empty bottle native fluid capability absent");
        var fluid = new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("glue")).get(), 250);
        require(handler.fill(fluid, IFluidHandler.FluidAction.SIMULATE) == 250 && handler.getContainer().is(Items.GLASS_BOTTLE), "glue fill simulation mutated bottle");
        require(handler.fill(fluid, IFluidHandler.FluidAction.EXECUTE) == 250, "actual glue bottle fill failed");
        require(handler.getContainer().is(item("gt6modern:standalone_multi_item_bottles_32766").getItem()), "wrong actual filled glue bottle");
        return handler.getContainer();
    }
    private static ItemStack tool(String role) {
        ItemStack stack = item("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern(role.equals("softhammer") ? "rubber" : "steel"),
            MaterialId.gt6Modern("spruce"), 100_000, 5_000, 0, 0, 0, "default"));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Native furniture " + role)); return stack;
    }
}
