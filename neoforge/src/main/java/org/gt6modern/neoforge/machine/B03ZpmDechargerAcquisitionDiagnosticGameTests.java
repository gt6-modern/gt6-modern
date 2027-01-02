// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Pinned Loader L1000–1001 ZPM decharger acquisition; supplied components, not item or energy behavior. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ZpmDechargerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_ZPM_DECHARGER_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private record Wrong(String label, int slot, ItemStack replacement) {}

    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void zpmDechargerExistingHeaterPaidControl(GameTestHelper helper) {
        WORKBENCH.positive(helper, true);
    }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void zpmDechargerExistingBronzeLathePaidControl(GameTestHelper helper) {
        WORKBENCH.positive(helper, false);
    }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void zpmDecharger11170ActualSource(GameTestHelper helper) { diagnose(helper, 11170); }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void zpmDecharger11171ActualSource(GameTestHelper helper) { diagnose(helper, 11171); }

    private static void diagnose(GameTestHelper helper, int id) {
        int processor = id == 11170 ? 30502 : 30504;
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu = WORKBENCH.open(helper, actor);
            WORKBENCH.paidControl(actor, menu, true, "target-" + id);
            WORKBENCH.paidControl(actor, menu, false, "target-" + id);
            var expected = WORKBENCH.item("machine/crystal_charger/" + id);
            var canonical = List.of(component(processor), component(30306), component(processor),
                component(30306), WORKBENCH.typed("osmiridium", "casing_machine_dense"), component(30306),
                component(12106), component(30306), component(12106));
            var wrongs = List.of(new Wrong("other-processor",0,component(id == 11170 ? 30504 : 30502)),
                new Wrong("missing-processor",0,ItemStack.EMPTY),
                new Wrong("wrong-circuit-tier",1,component(30305)),
                new Wrong("missing-circuit",3,ItemStack.EMPTY),
                new Wrong("wrong-field-tier",6,component(12105)),
                new Wrong("wrong-casing-material",4,WORKBENCH.typed("iridium","casing_machine_dense")),
                new Wrong("ordinary-casing",4,WORKBENCH.typed("osmiridium","casing_machine")));
            int negative = 0, unexpectedPreview = 0;
            for (var wrong: wrongs) {
                WORKBENCH.fixture(!ItemStack.matches(canonical.get(wrong.slot()), wrong.replacement()),
                    "distinct physical wrong " + wrong.label());
                var grid = new ArrayList<ItemStack>(canonical.stream().map(ItemStack::copy).toList());
                grid.set(wrong.slot(),wrong.replacement());
                var before = WORKBENCH.transfer(actor,menu,grid);
                var preview = menu.getSlot(0).getItem().copy();
                boolean empty = preview.isEmpty();
                if (empty) { WORKBENCH.emptyTake(actor,menu,before); negative++; }
                else { WORKBENCH.unchanged(menu,before); unexpectedPreview++; }
                WORKBENCH.recover(actor,menu,before);
                System.out.println(MARKER+"_WRONG id="+id+" grid="+wrong.label()
                    +" preview="+WORKBENCH.key(preview)+" take="+(empty?"0":"NOT_ATTEMPTED")+" debit=0");
            }
            var before = WORKBENCH.transfer(actor,menu,canonical);
            int paid = 0, absent = 0, other = 0;
            if (menu.getSlot(0).getItem().isEmpty()) {
                WORKBENCH.emptyTake(actor,menu,before); WORKBENCH.recover(actor,menu,before); absent++;
            } else if (WORKBENCH.matchesResult(menu,expected)) {
                WORKBENCH.actualPay(actor,menu,before,expected,Map.of(),9); paid++;
            } else {
                System.out.println(MARKER+"_OTHER id="+id+" preview="+WORKBENCH.key(menu.getSlot(0).getItem()));
                WORKBENCH.unchanged(menu,before); WORKBENCH.recover(actor,menu,before); other++;
            }
            boolean pass = paid == 1 && negative == wrongs.size();
            String verdict = pass ? "PASS" : other > 0 || unexpectedPreview > 0
                ? "OTHER_PREVIEW_NOT_TAKEN" : "SOURCE_ACQUISITION_RED";
            System.out.println(MARKER+"_SUMMARY id="+id+" actualPaid="+paid+" absentNoDebit="+absent
                +" otherPreview="+other+" negative="+wrongs.size()+" negativeNoDebit="+negative
                +" unexpectedNegativePreview="+unexpectedPreview+" controlsPaid=2 suppliedComponents=true result="+verdict);
            if (!pass) throw new GameTestAssertException("ZPM Decharger "+id+" "+verdict);
            helper.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }

    private static ItemStack component(int id) {
        return WORKBENCH.item("standalone_multi_item_technological_" + id);
    }
}
