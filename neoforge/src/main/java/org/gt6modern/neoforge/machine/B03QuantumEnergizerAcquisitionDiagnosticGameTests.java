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

/** Pinned quantum energizer workbench acquisition; supplied components, not LU/QU runtime. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03QuantumEnergizerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_QUANTUM_ENERGIZER_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private record Wrong(String label, int slot, ItemStack replacement) {}

    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void quantumEnergizerExistingHeaterPaidControl(GameTestHelper helper) {
        WORKBENCH.positive(helper, true);
    }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void quantumEnergizerExistingBronzeLathePaidControl(GameTestHelper helper) {
        WORKBENCH.positive(helper, false);
    }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void quantumEnergizer10121SourceAcquisition(GameTestHelper helper) { diagnose(helper, 1); }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void quantumEnergizer10122SourceAcquisition(GameTestHelper helper) { diagnose(helper, 2); }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void quantumEnergizer10123SourceAcquisition(GameTestHelper helper) { diagnose(helper, 3); }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void quantumEnergizer10124SourceAcquisition(GameTestHelper helper) { diagnose(helper, 4); }
    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void quantumEnergizer10125SourceAcquisition(GameTestHelper helper) { diagnose(helper, 5); }

    private static void diagnose(GameTestHelper helper, int tier) {
        int id = 10120 + tier;
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu = WORKBENCH.open(helper, actor);
            WORKBENCH.paidControl(actor, menu, true, "target-" + id);
            WORKBENCH.paidControl(actor, menu, false, "target-" + id);
            var expected = WORKBENCH.item("machine/laser_chain/" + id);
            var canonical = List.of(component(30504), component(12100+tier), component(30504),
                component(12140+tier), WORKBENCH.typed("osmiridium", "casing_machine"), component(12120+tier),
                component(30504), component(12100+tier), component(30504));
            int wrongTier = tier == 1 ? 2 : tier - 1;
            var wrongs = List.of(new Wrong("ruby-processor",0,component(30502)),
                new Wrong("missing-sapphire-processor",8,ItemStack.EMPTY),
                new Wrong("wrong-field-tier",1,component(12100+wrongTier)),
                new Wrong("wrong-sensor-tier",3,component(12140+wrongTier)),
                new Wrong("wrong-emitter-tier",5,component(12120+wrongTier)),
                new Wrong("wrong-casing-material",4,WORKBENCH.typed("iridium","casing_machine")),
                new Wrong("double-casing",4,WORKBENCH.typed("osmiridium","casing_machine_double")));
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
            if (!pass) throw new GameTestAssertException("Quantum Energizer "+id+" "+verdict);
            helper.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }

    private static ItemStack component(int id) {
        return WORKBENCH.item("standalone_multi_item_technological_" + id);
    }
}
