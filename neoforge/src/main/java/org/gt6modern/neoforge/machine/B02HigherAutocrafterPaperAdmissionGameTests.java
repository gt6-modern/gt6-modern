// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B02LvAutocrafterOrdinaryAdmissionContrastGameTests.*;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Source-equivalent genuine-paper admission in the four higher electric Autocrafters. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HigherAutocrafterPaperAdmissionGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_HIGHER_AUTOCRAFTER_PAPER_ADMISSION";
    private static final int LV = 20341;
    private static final int MV = 20342;
    private static final int HV = 20343;
    private static final int EV = 20344;
    private static final int IV = 20345;
    private static final int PAPER_SLOT = BasicProcessingMenu.PLAYER_START;

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void lvPositiveControl(GameTestHelper helper) {
        exercise(helper, LV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void mv20342GenuinePaperAdmission(GameTestHelper helper) {
        exercise(helper, MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void hv20343GenuinePaperAdmission(GameTestHelper helper) {
        exercise(helper, HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void ev20344GenuinePaperAdmission(GameTestHelper helper) {
        exercise(helper, EV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void iv20345GenuinePaperAdmission(GameTestHelper helper) {
        exercise(helper, IV);
    }

    private static void exercise(GameTestHelper helper, int id) {
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1, 2, 1)));
        try {
            require(actor.getClass() == ServerPlayer.class && !actor.isCreative() && !actor.isSpectator()
                && actor.mayBuild() && actor.connection != null, "FIXTURE_OR_COVERAGE_BLOCKED: survival actor");
            var table = place(helper, actor, new BlockPos(1, 2, 1), "machine/tool_machine/5000181");
            var host = machine(helper, place(helper, actor, new BlockPos(3, 2, 3),
                "machine/basic_processing/" + id), id);
            helper.startSequence().thenIdle(5).thenExecute(() -> {
                try {
                    verifyAdmission(helper, actor, table, host, id);
                } finally {
                    B04FilterTestSupport.closePlayer(actor);
                }
            }).thenSucceed();
        } catch (RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static void verifyAdmission(GameTestHelper helper, ServerPlayer actor, BlockPos table,
                                        MachineBlockEntity host, int id) {
        var blueprint = encodeAndPaySource(helper, actor, table);
        var expected = blueprint.paper().copy();
        var menu = openMachine(helper, actor, host);
        require(host.basicProcessing().energyBuffer().storedUnits() == 0 && menu.getCarried().isEmpty(),
            "FIXTURE_OR_COVERAGE_BLOCKED: clean unpowered host");

        int playerSlot = emptyPlayerSlot(menu);
        put(actor, menu, playerSlot, blueprint.paper());
        var shifted = menu.quickMoveStack(actor, playerSlot);

        if (menu.blueprintSlotIndex() != PAPER_SLOT) {
            require(menu.blueprintSlotIndex() == -1 && menu.getType() == Gt6Menus.BASIC_PROCESSING.get()
                && menu.playerStart() == PAPER_SLOT, "UNEXPECTED_MENU_LAYOUT id=" + id);
            // Recover the exact paper rather than lose it if the generic menu admits it as an ordinary item.
            ItemStack recovered;
            boolean routedOrdinary = menu.getSlot(playerSlot).getItem().isEmpty();
            if (routedOrdinary) {
                int location = -1;
                for (int index = 0; index < BasicProcessingInventory.INPUT_SLOTS; index++) {
                    if (ItemStack.matches(expected, menu.getSlot(index).getItem())) {
                        require(location == -1, "duplicate paper in ordinary inventory");
                        location = index;
                    }
                }
                require(location >= 0 && ItemStack.matches(expected, shifted), "paper lost in generic shift-click");
                recovered = take(actor, menu, location, expected);
            } else {
                require(shifted.isEmpty(), "unexpected generic shift return");
                recovered = take(actor, menu, playerSlot, expected);
            }
            put(actor, menu, playerSlot, recovered);
            require(ItemStack.matches(expected, menu.getSlot(playerSlot).getItem()) && ordinaryEmpty(menu),
                "paper recovery or ordinary inventory conservation");
            System.out.println(MARKER + "_SUMMARY id=" + id + " realSourcePaid=1 menuSlots=" + menu.slots.size()
                + " specialIndex=" + menu.blueprintSlotIndex() + " ordinaryMisroute=" + routedOrdinary
                + " exactPaperRecovered=true energy=0 result=SOURCE_PAPER_SLOT_RED");
            throw new GameTestAssertException("SOURCE_PAPER_SLOT_RED: genuine paper has no dedicated slot id=" + id);
        }

        require(menu.getType() == Gt6Menus.LV_AUTOCRAFTER.get() && menu.playerStart() == PAPER_SLOT + 1
            && menu.getSlot(PAPER_SLOT).getMaxStackSize() == 1, "dedicated menu contract id=" + id);
        require(ItemStack.matches(expected, shifted) && menu.getSlot(playerSlot).getItem().isEmpty()
            && ItemStack.matches(expected, menu.getSlot(PAPER_SLOT).getItem()), "genuine shift admission id=" + id);
        actor.closeContainer();
        menu = openMachine(helper, actor, host);
        require(ItemStack.matches(expected, menu.getSlot(PAPER_SLOT).getItem()) && ordinaryEmpty(menu),
            "genuine paper retained on actual close/reopen id=" + id);
        var recovered = take(actor, menu, PAPER_SLOT, expected);
        put(actor, menu, emptyPlayerSlot(menu), recovered);
        require(menu.getSlot(PAPER_SLOT).getItem().isEmpty() && ordinaryEmpty(menu)
            && host.basicProcessing().energyBuffer().storedUnits() == 0, "exact recovery and zero energy id=" + id);
        System.out.println(MARKER + "_SUMMARY id=" + id + " realSourcePaid=1 menuSlots=" + menu.slots.size()
            + " specialIndex=" + menu.blueprintSlotIndex() + " exactPaperRecovered=true reopen=true"
            + " energy=0 result=PASS");
    }

    private static boolean ordinaryEmpty(BasicProcessingMenu menu) {
        for (int index = 0; index < BasicProcessingInventory.SLOT_COUNT; index++) {
            if (!menu.getSlot(index).getItem().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static void require(boolean condition, String detail) {
        if (!condition) {
            throw new GameTestAssertException(detail);
        }
    }
}
