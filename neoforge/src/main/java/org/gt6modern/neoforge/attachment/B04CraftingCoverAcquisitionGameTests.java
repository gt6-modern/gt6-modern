// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.CraftingCoverState;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Native fixtures are not Blank manufacturing or independent TCP-client evidence. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04CraftingCoverAcquisitionGameTests {
    private B04CraftingCoverAcquisitionGameTests() { }

    static void installCrafting(ServerPlayer actor, BlockEntity owner, Direction face) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); actor.setShiftKeyDown(false);
        actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1001));
        require(use(actor, owner.getBlockPos(), face).consumesAction(), "survival Crafting1001 placement handled");
        require(actor.getMainHandItem().isEmpty(), "one actual1001 consumed");
        require(((SideAttachmentHost) owner).attachments().attachment(AttachmentDirections.attachmentSide(face))
            .orElseThrow().id().equals(CraftingCoverState.ID), "exact1001 installed");
    }

    static CraftingMenu open(ServerPlayer actor, BlockPos pos, Direction face, ItemStack held, boolean sneak) {
        actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1.5)); actor.setShiftKeyDown(sneak);
        actor.setItemInHand(InteractionHand.MAIN_HAND, held); var before = held.copy();
        require(use(actor, pos, face).consumesAction() && actor.containerMenu instanceof CraftingMenu, "actual cover opens vanilla workbench");
        require(ItemStack.matches(before, actor.getMainHandItem()), "opening preserves held item");
        return (CraftingMenu) actor.containerMenu;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_vertical_real_blank_recipe_consumes_both_inputs(GameTestHelper helper) {
        // Requires the separately coordinated provider registration/generated recipe phase.
        try (Fixture f = new Fixture(helper)) {
            var table = f.table(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            require(use(f.actor, table, Direction.SOUTH).consumesAction() && f.actor.containerMenu instanceof CraftingMenu, "real table menu");
            var holder = f.level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/crafting_cover/1001")).orElseThrow();
            require(holder.value() instanceof SourceCraftingRecipe recipe && recipe.pattern().equals(List.of("C", "Q")), "exact registered pinned recipe");
            var menu = (CraftingMenu) f.actor.containerMenu;
            menu.getSlot(1).set(new ItemStack(Items.CRAFTING_TABLE)); menu.getSlot(4).set(cover(1000));
            require(menu.getSlot(0).getItem().is(cover(1001).getItem()), "actual registered Blank1000 accepted");
            menu.getSlot(4).set(new ItemStack(Items.IRON_NUGGET)); require(menu.getSlot(0).getItem().isEmpty(), "iron nugget cannot replace Blank1000");
            menu.getSlot(4).set(cover(1000));
            menu.clicked(0, 0, ClickType.PICKUP, f.actor);
            require(menu.getCarried().is(cover(1001).getItem()) && menu.getCarried().getCount() == 1, "normal result take gives one1001");
            require(menu.getSlot(1).getItem().isEmpty() && menu.getSlot(4).getItem().isEmpty(), "both recipe inputs consumed");
            var output = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY); f.actor.closeContainer();
            var host = f.machine(f.origin, DRAWER); f.actor.setItemInHand(InteractionHand.MAIN_HAND, output);
            use(f.actor, f.origin, Direction.EAST); require(f.actor.getMainHandItem().isEmpty(), "crafted output actually installed");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_held_empty_sneak_independent_grids_remainders_close_and_source_lifetime(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var host = f.machine(f.origin, DRAWER); installCrafting(f.actor, host, Direction.EAST);
            var other = player(f.level, f.origin);
            try {
                var first = open(f.actor, f.origin, Direction.EAST, new ItemStack(Items.DIAMOND, 3), true);
                var second = open(other, f.origin, Direction.EAST, ItemStack.EMPTY, false);
                require(first != second, "each player owns a new menu and grid");
                for (int slot : new int[]{1, 2, 3}) first.getSlot(slot).set(new ItemStack(Items.MILK_BUCKET));
                first.getSlot(4).set(new ItemStack(Items.SUGAR)); first.getSlot(5).set(new ItemStack(Items.EGG)); first.getSlot(6).set(new ItemStack(Items.SUGAR));
                for (int slot : new int[]{7, 8, 9}) first.getSlot(slot).set(new ItemStack(Items.WHEAT));
                require(first.getSlot(0).getItem().is(Items.CAKE), "ordinary vanilla cake result");
                for (int slot = 0; slot <= 9; slot++) require(second.getSlot(slot).getItem().isEmpty(), "other player's grid stays independent");
                var unused = named(Items.EMERALD, 7, "player B unused grid"); second.getSlot(9).set(unused.copy());
                f.actor.setPos(Vec3.atCenterOf(f.origin).add(50, 0, 0)); f.set(f.origin, Blocks.AIR.defaultBlockState());
                require(first.stillValid(f.actor) && second.stillValid(other), "pinned workbench remains valid after distance and host removal");
                first.clicked(0, 0, ClickType.PICKUP, f.actor);
                require(first.getCarried().is(Items.CAKE) && first.getCarried().getCount() == 1, "normal result click still works after host removal");
                first.setCarried(ItemStack.EMPTY);
                for (int slot : new int[]{1, 2, 3}) require(first.getSlot(slot).getItem().is(Items.BUCKET), "vanilla bucket remainders");
                for (int slot = 4; slot <= 9; slot++) require(first.getSlot(slot).getItem().isEmpty(), "cake inputs consumed once");
                f.actor.closeContainer(); other.closeContainer();
                require(B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, new ItemStack(Items.BUCKET)) == 3, "close returns three bucket remainders");
                require(B04ConveyorCoverLifecycleGameTests.inventoryCount(other, unused) == 7, "close returns other player's unused grid");
                require(other.getInventory().items.stream().anyMatch(s -> ItemStack.matches(s, unused)), "close preserves unused full stack components");
            } finally { close(other); }
        }
        helper.succeed();
    }
}
