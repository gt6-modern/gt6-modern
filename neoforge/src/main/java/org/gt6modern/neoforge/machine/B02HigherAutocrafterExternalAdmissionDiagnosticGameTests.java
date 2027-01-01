// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B02LvAutocrafterOrdinaryAdmissionContrastGameTests.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Ordinary external admission only. All offered and held items must be recoverable exactly once. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HigherAutocrafterExternalAdmissionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_HIGHER_AUTOCRAFTER_EXTERNAL_ADMISSION";
    private static final int ORDINARY_INPUT = 0;
    private static final int PAPER_SLOT = 39;

    private record Observation(boolean valid, int simulatedRemainder, int actualRemainder) {
        boolean admits() {
            return valid && simulatedRemainder == 0 && actualRemainder == 0;
        }

        boolean rejects() {
            return !valid && simulatedRemainder == 1 && actualRemainder == 1;
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void mvAutocrafter20342ExternalAdmissionDiagnostic(GameTestHelper helper) {
        probe(helper, 20342);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void hvAutocrafter20343ExternalAdmissionDiagnostic(GameTestHelper helper) {
        probe(helper, 20343);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void evAutocrafter20344ExternalAdmissionDiagnostic(GameTestHelper helper) {
        probe(helper, 20344);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void ivAutocrafter20345ExternalAdmissionDiagnostic(GameTestHelper helper) {
        probe(helper, 20345);
    }

    private static void probe(GameTestHelper helper, int id) {
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1, 2, 1)));
        try {
            require(actor.getClass() == ServerPlayer.class && !actor.isCreative() && !actor.isSpectator()
                && actor.mayBuild() && actor.connection != null, "actual survival actor");
            var table = place(helper, actor, new BlockPos(1, 2, 1), "machine/tool_machine/5000181");
            var host = machine(helper, place(helper, actor, new BlockPos(3, 2, 3),
                "machine/basic_processing/" + id), id);
            helper.startSequence().thenIdle(5).thenExecute(() -> {
                try {
                    exercise(helper, actor, table, host, id);
                } finally {
                    B04FilterTestSupport.closePlayer(actor);
                }
            }).thenSucceed();
        } catch (RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static void exercise(GameTestHelper helper, ServerPlayer actor, BlockPos table,
                                 MachineBlockEntity host, int id) {
        var source = encodeAndPaySource(helper, actor, table);
        var paper = source.paper().copy();
        var menu = openMachine(helper, actor, host);
        require(menu.getType() == Gt6Menus.LV_AUTOCRAFTER.get() && menu.blueprintSlotIndex() == PAPER_SLOT
            && menu.playerStart() == PAPER_SLOT + 1 && menu.slots.size() == 76, "actual dedicated paper host");
        state(menu, host, ItemStack.EMPTY);
        var oak = new ItemStack(Items.OAK_LOG);
        var birch = new ItemStack(Items.BIRCH_LOG);
        int oakSlot = emptyPlayerSlot(menu);
        put(actor, menu, oakSlot, oak.copy());
        int birchSlot = emptyPlayerSlot(menu);
        put(actor, menu, birchSlot, birch.copy());

        var absent = observe(helper, actor, menu, host, oakSlot, oak, "absent_oak");
        put(actor, menu, PAPER_SLOT, source.paper());
        actor.closeContainer();
        menu = openMachine(helper, actor, host);
        state(menu, host, paper);
        var wrong = observe(helper, actor, menu, host, birchSlot, birch, "held_birch");
        var matched = observe(helper, actor, menu, host, oakSlot, oak, "held_oak");
        state(menu, host, paper);
        var held = take(actor, menu, PAPER_SLOT, paper);
        var removed = observe(helper, actor, menu, host, oakSlot, oak, "removed_oak");
        state(menu, host, ItemStack.EMPTY);
        put(actor, menu, PAPER_SLOT, held);
        state(menu, host, paper);
        require(ItemStack.matches(oak, menu.getSlot(oakSlot).getItem())
            && ItemStack.matches(birch, menu.getSlot(birchSlot).getItem()), "both owned inputs returned once");
        boolean contrasts = absent.rejects() && wrong.rejects() && removed.rejects();
        String result = contrasts && matched.admits() ? "PASS"
            : contrasts && matched.rejects() ? "SOURCE_EXTERNAL_ADMISSION_RED" : "OTHER_EXTERNAL_BOUNDARY";
        System.out.println(MARKER + "_SUMMARY id=" + id + " sourcePaid=1 sourceOutput=" + source.output().getCount()
            + " absentRejected=" + absent.rejects() + " heldWrongRejected=" + wrong.rejects()
            + " heldMatchingAdmitted=" + matched.admits() + " heldMatchingRejected=" + matched.rejects()
            + " removedRejected=" + removed.rejects() + " exactOwnedOak=1 exactOwnedBirch=1"
            + " exactPaper=true energy=0 processing=NOT_TESTED extraction=NOT_TESTED result=" + result);
        if (!"PASS".equals(result)) {
            throw new GameTestAssertException(result + " legacy ID " + id);
        }
    }

    private static Observation observe(GameTestHelper helper, ServerPlayer actor, BasicProcessingMenu menu,
                                       MachineBlockEntity host, int playerSlot, ItemStack expected, String label) {
        var input = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, host.getBlockPos(), Direction.UP);
        require(input != null && input.getSlots() >= 9, "real UP item handler");
        ItemStack offered = take(actor, menu, playerSlot, expected);
        require(ordinaryEmpty(menu), "empty ordinary slots before simulation");
        boolean valid = input.isItemValid(ORDINARY_INPUT, offered);
        var simulated = input.insertItem(ORDINARY_INPUT, offered, true);
        int simulatedRemainder = simulated.getCount();
        require(ordinaryEmpty(menu) && ItemStack.matches(expected, offered)
            && (simulated.isEmpty() || ItemStack.matches(expected, simulated)), "simulation does not debit");
        var actual = input.insertItem(ORDINARY_INPUT, offered, false);
        int actualRemainder = actual.getCount();
        if (actual.isEmpty()) {
            require(ItemStack.matches(expected, menu.getSlot(ORDINARY_INPUT).getItem()), "exact item received");
            actual = take(actor, menu, ORDINARY_INPUT, expected);
        }
        require(ItemStack.matches(expected, actual) && ordinaryEmpty(menu), "exact item recovered");
        put(actor, menu, playerSlot, actual);
        System.out.println(MARKER + "_UP label=" + label + " valid=" + valid + " simulationRemainder="
            + simulatedRemainder + " actualRemainder=" + actualRemainder + " returned=1 returnedExact=true");
        return new Observation(valid, simulatedRemainder, actualRemainder);
    }

    private static boolean ordinaryEmpty(BasicProcessingMenu menu) {
        for (int i = 0; i < BasicProcessingInventory.SLOT_COUNT; i++) {
            if (!menu.getSlot(i).getItem().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static void state(BasicProcessingMenu menu, MachineBlockEntity host, ItemStack paper) {
        require(ItemStack.matches(paper, menu.getSlot(PAPER_SLOT).getItem()) && ordinaryEmpty(menu)
            && menu.getCarried().isEmpty() && host.basicProcessing().energyBuffer().storedUnits() == 0,
            "exact physical paper and empty unpowered host");
    }

    private static void require(boolean condition, String detail) {
        if (!condition) {
            throw new GameTestAssertException("FIXTURE_OR_PAYMENT_BOUNDARY: " + detail);
        }
    }
}
