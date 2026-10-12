// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.gt6modern.neoforge.gametest.B04BottleCrateGameTests.*;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.BottleCrateState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Supplies registered bolts/tools/fluid as B02 inputs; actual native craft and placement follow. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04BottleCrateAcquisitionGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_bottle_crate")
    public static void bottleCrateSixSourceRecipesConsumeSuppliedMaterialsAndReturnToolsAndGlueContainers(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (var wood : BottleCrateState.WOODS) {
                f.set(f.anchor, Blocks.CRAFTING_TABLE.defaultBlockState());
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                require(click(f.actor, f.anchor, Direction.SOUTH, new Vec3(.5, .5, 1)).consumesAction(), "crafting table click failed");
                require(f.actor.containerMenu instanceof CraftingMenu, "native CraftingMenu missing");
                CraftingMenu menu = (CraftingMenu) f.actor.containerMenu;
                var holder = f.level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/bottle_crate/" + wood.name())).orElseThrow();
                require(holder.value() instanceof SourceCraftingRecipe source && source.pattern().equals(List.of("sfr", "PGP", "BPB"))
                    && !source.mirrored(), "wrong pinned source recipe");
                ItemStack glue = switch (wood.index() % 4) {
                    case 0 -> fillGlueBottle();
                    case 1 -> item("gt6modern:standalone_multi_item_bottles_2200");
                    case 2 -> item("gt6modern:glue_bucket");
                    default -> item("gt6modern:slime_bucket");
                };
                ItemStack remainder = glue.getCraftingRemainingItem();
                require(remainder.is(wood.index() % 4 < 2 ? Items.GLASS_BOTTLE : Items.BUCKET), "wrong native glue remainder");
                String[] roles = {"saw", "file", "softhammer"};
                for (int tool = 0; tool < roles.length; tool++) menu.getSlot(tool + 1).set(tool(roles[tool]));
                ItemStack planks = item(wood.plankId()).copyWithCount(3);
                ItemStack bolts = MaterialFormStacks.create(MaterialId.gt6Modern("wood"), "bolt", 2);
                for (int slot : new int[]{4, 6, 8}) menu.getSlot(slot).set(planks.split(1));
                for (int slot : new int[]{7, 9}) menu.getSlot(slot).set(bolts.split(1));
                menu.getSlot(5).set(glue);
                require(planks.isEmpty() && bolts.isEmpty(), "supplied input counts must be exactly3planks/2bolts");
                ItemStack correctPlank = menu.getSlot(4).getItem();
                menu.getSlot(4).set(item(wood.index() == 0 ? "minecraft:spruce_planks" : "minecraft:oak_planks"));
                require(menu.getSlot(0).getItem().isEmpty(), "mixed wood species crafted a crate");
                menu.getSlot(4).set(correctPlank);
                ItemStack realGlue = menu.getSlot(5).getItem();
                menu.getSlot(5).set(new ItemStack(Items.SLIME_BALL));
                require(menu.getSlot(0).getItem().isEmpty(), "ordinary slime ball illegally replaced source itemGlue");
                menu.getSlot(5).set(realGlue);
                menu.clicked(0, 0, ClickType.PICKUP, f.actor);
                ItemStack acquired = menu.getCarried().copy();
                require(acquired.getCount() == 1 && acquired.is(item(wood.machineId()).getItem()), "real output click failed " + wood.name());
                menu.setCarried(ItemStack.EMPTY);
                long[] wear = {100, 400, 800};
                for (int tool = 0; tool < roles.length; tool++) {
                    require(ToolItemStateAdapter.read(menu.getSlot(tool + 1).getItem()).orElseThrow().damage() == 5000 + wear[tool],
                        "source tool remainder damage mismatch " + roles[tool]);
                    menu.getSlot(tool + 1).set(ItemStack.EMPTY);
                }
                require(ItemStack.matches(remainder, menu.getSlot(5).getItem()), "glue container not returned exactly once");
                menu.getSlot(5).set(ItemStack.EMPTY);
                for (int slot : new int[]{4, 6, 7, 8, 9}) require(menu.getSlot(slot).getItem().isEmpty(), "material consumption mismatch");
                f.actor.closeContainer();
                f.set(f.anchor, Blocks.AIR.defaultBlockState());
                f.set(f.anchor.below(), Blocks.STONE.defaultBlockState());
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, acquired);
                require(click(f.actor, f.anchor.below(), Direction.UP, new Vec3(.5, 1, .5)).consumesAction(), "crafted crate placement failed");
                require(f.actor.getMainHandItem().isEmpty(), "survival placement did not consume one crafted crate");
                require(f.level.getBlockState(f.anchor).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)
                    == f.actor.getDirection().getOpposite(), "source compass (north at yaw zero) placement facing changed");
                require(f.level.getBlockEntity(f.anchor) instanceof MachineBlockEntity host && host.bottleCrate() != null,
                    "crafted crate missing playable runtime");
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 13));
                clickCell(f.actor, f.anchor, 4);
                require(((MachineBlockEntity) f.level.getBlockEntity(f.anchor)).bottleCrate().getItem(4).getCount() == 13,
                    "crafted crate does not accept bottles");
                ((MachineBlockEntity) f.level.getBlockEntity(f.anchor)).bottleCrate().clearContent();
                f.set(f.anchor, Blocks.AIR.defaultBlockState());
            }
        }
        helper.succeed();
    }

    private static ItemStack fillGlueBottle() {
        ItemStack glass = new ItemStack(Items.GLASS_BOTTLE);
        var handler = glass.getCapability(Capabilities.FluidHandler.ITEM);
        require(handler != null, "empty bottle native capability absent");
        FluidStack glue = new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("glue")).get(), 250);
        require(handler.fill(glue, IFluidHandler.FluidAction.SIMULATE) == 250 && handler.getContainer().is(Items.GLASS_BOTTLE),
            "glue fill simulation mutated empty bottle");
        require(handler.fill(glue, IFluidHandler.FluidAction.EXECUTE) == 250, "actual glue bottle fill failed");
        ItemStack filled = handler.getContainer();
        require(filled.is(item("gt6modern:standalone_multi_item_bottles_32766").getItem()) && filled.getCount() == 1,
            "glue fill produced wrong bottle");
        return filled;
    }
    private static ItemStack tool(String role) {
        ItemStack stack = item("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100000, 5000, 0, 0, 0, "default"));
        return stack;
    }
}
