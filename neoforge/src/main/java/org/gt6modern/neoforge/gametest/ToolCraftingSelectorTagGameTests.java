// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingSelectorTagGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation SELECTOR = ResourceLocation.fromNamespaceAndPath("gt6modern", "selector_tag");
    private static final ResourceLocation CONFIGURATION =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "selector_configuration");

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void sourceConfigurationRangePersistsButAdvancedAdmissionIsOnlyTwoThroughNine(GameTestHelper helper) {
        Fixture fixture = place(helper);
        ToolCraftingTableMenu menu = open(fixture);
        for (int configuration : new int[] {0, 1, 10, 24}) {
            require(!menu.slots.get(30).mayPlace(selector(configuration)),
                "advanced table admitted source selector configuration " + configuration);
        }
        for (int configuration = 2; configuration <= 9; configuration++) {
            ItemStack selector = selector(configuration);
            require(menu.slots.get(30).mayPlace(selector),
                "advanced table rejected source selector configuration " + configuration);
            ItemStack restored = ItemStack.parse(helper.getLevel().registryAccess(),
                selector.save(helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
            require(configuration(restored) == configuration,
                "selector configuration did not survive its real ItemStack codec");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void sourceTwoThroughNineLayoutsAreExactGhostsAndDoNotMoveTheOwnedInput(GameTestHelper helper) {
        Fixture fixture = place(helper);
        fixture.table.inventory().setStackInSlot(24, new ItemStack(Items.OAK_PLANKS));
        List<Set<Integer>> layouts = List.of(
            Set.of(3, 6), Set.of(3, 4, 5), Set.of(0, 1, 3, 4),
            Set.of(1, 3, 4, 5, 7), Set.of(0, 1, 2, 3, 4, 5),
            Set.of(0, 1, 2, 3, 4, 5, 7), Set.of(0, 1, 2, 3, 5, 6, 7, 8),
            Set.of(0, 1, 2, 3, 4, 5, 6, 7, 8));
        for (int configuration = 2; configuration <= 9; configuration++) {
            fixture.table.inventory().setStackInSlot(30, selector(configuration));
            List<ItemStack> grid = templateGrid(fixture.table);
            Set<Integer> expected = layouts.get(configuration - 2);
            for (int slot = 0; slot < 9; slot++) {
                require(grid.get(slot).is(Items.OAK_PLANKS) == expected.contains(slot),
                    "selector configuration " + configuration + " produced the wrong source layout at " + slot);
            }
            require(fixture.table.inventory().getStackInSlot(24).is(Items.OAK_PLANKS)
                && fixture.table.inventory().getStackInSlot(24).getCount() == 1,
                "selector preview moved or consumed its owned source input");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void mixedPhysicalGridIsConsolidatedTransactionallyBeforeSelectorCrafting(GameTestHelper helper) {
        Fixture fixture = place(helper);
        fixture.table.inventory().setStackInSlot(21, new ItemStack(Items.OAK_PLANKS, 2));
        fixture.table.inventory().setStackInSlot(22, new ItemStack(Items.COBBLESTONE));
        fixture.table.inventory().setStackInSlot(28, new ItemStack(Items.OAK_PLANKS));
        fixture.table.inventory().setStackInSlot(30, selector(3));
        ToolCraftingTableMenu menu = open(fixture);
        menu.broadcastChanges();
        int output = java.util.stream.IntStream.range(0, menu.slots.size())
            .filter(index -> menu.slots.get(index).x == 135 && menu.slots.get(index).y == 64)
            .findFirst().orElseThrow(() -> new GameTestAssertException("crafting output slot is not present"));
        menu.clickMenuButton(fixture.player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        require(menu.getCarried().is(Items.OAK_SLAB) && menu.getCarried().getCount() == 6,
            "mixed source grid did not craft through the selector's horizontal-three layout");
        for (int slot = 21; slot <= 29; slot++) require(fixture.table.inventory().getStackInSlot(slot).isEmpty(),
            "selector transaction left a source grid item behind at " + slot);
        int cobblestone = 0;
        for (int slot = 0; slot <= 15; slot++) if (fixture.table.inventory().getStackInSlot(slot).is(Items.COBBLESTONE))
            cobblestone += fixture.table.inventory().getStackInSlot(slot).getCount();
        for (int slot = 35; slot <= 70; slot++) if (fixture.table.inventory().getStackInSlot(slot).is(Items.COBBLESTONE))
            cobblestone += fixture.table.inventory().getStackInSlot(slot).getCount();
        require(cobblestone == 1, "selector transaction lost or duplicated its unrelated grid item");
        require(configuration(fixture.table.inventory().getStackInSlot(30)) == 3,
            "selector transaction consumed or reconfigured the Selector Tag");
        helper.succeed();
    }

    private static Fixture place(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(
            "gt6modern:machine/tool_machine/5000181")));
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setPos(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5);
        return new Fixture(pos, (ToolCraftingTableBlockEntity) helper.getLevel().getBlockEntity(pos), player, helper);
    }

    private static ToolCraftingTableMenu open(Fixture fixture) {
        fixture.player.gameMode.useItemOn(fixture.player, fixture.helper.getLevel(), ItemStack.EMPTY,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(fixture.pos).add(0, .5, 0),
                Direction.UP, fixture.pos, false));
        return (ToolCraftingTableMenu) fixture.player.containerMenu;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static ItemStack selector(int configuration) {
        var item = BuiltInRegistries.ITEM.get(SELECTOR);
        require(item != Items.AIR, "registered source Selector Tag item is missing");
        DataComponentType component = BuiltInRegistries.DATA_COMPONENT_TYPE.get(CONFIGURATION);
        require(component != null, "versioned selector_configuration component is missing");
        ItemStack stack = new ItemStack(item);
        stack.set(component, configuration);
        return stack;
    }

    @SuppressWarnings("rawtypes")
    private static int configuration(ItemStack stack) {
        DataComponentType component = BuiltInRegistries.DATA_COMPONENT_TYPE.get(CONFIGURATION);
        Object value = component == null ? null : stack.get(component);
        return value instanceof Integer integer ? integer : -1;
    }

    @SuppressWarnings("unchecked")
    private static List<ItemStack> templateGrid(ToolCraftingTableBlockEntity table) {
        try {
            Method method = ToolCraftingTableBlockEntity.class.getDeclaredMethod("blueprintGrid");
            method.setAccessible(true);
            return (List<ItemStack>) method.invoke(table);
        } catch (ReflectiveOperationException exception) {
            throw new GameTestAssertException("could not inspect the actual crafting template grid: " + exception);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Fixture(BlockPos pos, ToolCraftingTableBlockEntity table,
        net.minecraft.server.level.ServerPlayer player, GameTestHelper helper) { }
}
