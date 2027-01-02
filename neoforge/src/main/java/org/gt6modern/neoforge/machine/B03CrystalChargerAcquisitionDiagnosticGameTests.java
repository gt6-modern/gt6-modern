// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Pinned Loader L969–972: six lower-tier ordinary and large crystal charger workbench sources. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03CrystalChargerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_CRYSTAL_CHARGER_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final int SMALL_BASE = 10130;
    private static final int LARGE_BASE = 10140;
    private static final int FIELD_BASE = 12100;
    private static final int CIRCUIT_BASE = 30300;
    private static final int EMERALD_PROCESSOR = 30503;
    private static final int[] CIRCUIT_SLOTS = {1, 4};
    private record Row(int tier, String casing, boolean large) {
        int id() { return (large ? LARGE_BASE : SMALL_BASE) + tier; }
        int minimumCircuit() { return Math.max(1, tier); }
        int lawful() { return 1 + 2 * (6 - minimumCircuit()); }
        int negativeCount() { return large ? 6 : 5; }
    }
    private record Variant(String label, List<ItemStack> grid) {}
    private record Wrong(String label, int slot, ItemStack replacement) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW_NOT_TAKEN }
    private static final String[] CASINGS = {"tin_alloy", "steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalChargerExistingHeaterPaidControl(GameTestHelper h) { WORKBENCH.positive(h, true); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalChargerExistingBronzeLathePaidControl(GameTestHelper h) { WORKBENCH.positive(h, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10130ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(0, CASINGS[0], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10131ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(1, CASINGS[1], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10132ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(2, CASINGS[2], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10133ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(3, CASINGS[3], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10134ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(4, CASINGS[4], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10135ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(5, CASINGS[5], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10140ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(0, CASINGS[0], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10141ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(1, CASINGS[1], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10142ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(2, CASINGS[2], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10143ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(3, CASINGS[3], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10144ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(4, CASINGS[4], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10145ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(5, CASINGS[5], true)); }
    private static void diagnose(GameTestHelper h,Row row){
        var bench = WORKBENCH;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=bench.open(h,actor);
            // A target cannot inherit a pass from another GameTest world or process.
            bench.paidControl(actor,menu,true,"target-"+row.id());
            bench.paidControl(actor,menu,false,"target-"+row.id());
            var expected=charger(row.tier(), row.large());
            var canonical=canonical(row);
            var variants=variants(row,canonical);
            var wrongs=wrongs(row,canonical);
            bench.fixture(variants.size()==row.lawful()&&wrongs.size()==row.negativeCount(),"bounded source sample count");
            int paid=0,absent=0,other=0,rejected=0,wrongPreview=0,ordinaryPreview=0;
            for(var wrong:wrongs){
                var altered=replace(canonical,wrong.slot(),wrong.replacement());
                var before=bench.transfer(actor,menu,altered);
                var preview=menu.getSlot(0).getItem().copy();
                boolean noPreview=preview.isEmpty();
                if(noPreview){bench.emptyTake(actor,menu,before);rejected++;}
                else {
                    bench.unchanged(menu,before);
                    // 普通机壳是同档普通机的合法配方，但不是大型机；预览不得扣料或误取大型机。
                    if (row.large() && "wrong-center".equals(wrong.label())
                        && ItemStack.matches(charger(row.tier(), false), preview)) {
                        ordinaryPreview++;
                    } else {
                        wrongPreview++;
                    }
                }
                bench.recover(actor,menu,before);
                System.out.println(MARKER+"_WRONG id="+row.id()+" grid="+wrong.label()
                    +" preview="+bench.key(preview)+" take="+(noPreview?"0":"NOT_ATTEMPTED")+" debit=0");
            }
            for(var v:variants){
                var outcome=lawful(actor,menu,row,expected,v);
                switch(outcome){
                    case PAID -> paid++;
                    case ABSENT_NO_DEBIT -> absent++;
                    case OTHER_PREVIEW_NOT_TAKEN -> other++;
                }
            }
            int expectedOrdinaryPreview = row.large() ? 1 : 0;
            boolean pass = paid == row.lawful() && rejected == row.negativeCount() - expectedOrdinaryPreview
                && ordinaryPreview == expectedOrdinaryPreview && wrongPreview == 0;
            String verdict=pass?"PASS":(other>0||wrongPreview>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED");
            System.out.println(MARKER+"_SUMMARY id="+row.id()+" lawful="+variants.size()+" actualPaid="+paid
                +" absentNoDebit="+absent+" otherPreview="+other+" negative="+wrongs.size()+" negativeNoDebit="+rejected
                +" expectedOrdinaryPreviewNoDebit="+ordinaryPreview+" unexpectedNegativePreview="+wrongPreview
                +" controlsPaid=2 suppliedComponents=true result="+verdict);
            check(pass,"Crystal Charger source acquisition "+row.id()+" "+verdict);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }


    private static List<ItemStack> canonical(Row row) {
        var field = component(FIELD_BASE + row.tier());
        var circuit = component(CIRCUIT_BASE + row.minimumCircuit());
        var processor = component(EMERALD_PROCESSOR);
        return List.of(field, circuit, field.copy(), field.copy(), circuit.copy(), field.copy(),
            processor, center(row), processor.copy());
    }

    private static ItemStack center(Row row) {
        return row.large() ? charger(row.tier(), false) : WORKBENCH.typed(row.casing(), "casing_machine");
    }

    private static ItemStack charger(int tier, boolean large) {
        // T0 的现代注册路径带消歧后缀，旧版 ID 仍用于行为账本。
        String id = tier == 0 ? (large ? "101401016" : "101301015")
            : Integer.toString((large ? LARGE_BASE : SMALL_BASE) + tier);
        return WORKBENCH.item("machine/crystal_charger/" + id);
    }

    private static List<Variant> variants(Row row, List<ItemStack> canonical) {
        var variants = new ArrayList<Variant>();
        variants.add(new Variant("canonical", canonical));
        for (int slot : CIRCUIT_SLOTS) {
            for (int tier = row.minimumCircuit() + 1; tier <= 6; tier++) {
                variants.add(new Variant("higher-circuit-" + tier + "-slot-" + slot,
                    replace(canonical, slot, component(CIRCUIT_BASE + tier))));
            }
        }
        return List.copyOf(variants);
    }

    private static List<Wrong> wrongs(Row row, List<ItemStack> canonical) {
        int adjacent = row.tier() == 0 ? 1 : row.tier() - 1;
        var wrongs = new ArrayList<>(List.of(
            new Wrong("adjacent-field-tier", 0, component(FIELD_BASE + adjacent)),
            new Wrong("non-emerald-processor", 6, component(30502)),
            new Wrong("wrong-center", 7, WORKBENCH.typed(row.casing(),
                row.large() ? "casing_machine" : "casing_machine_double")),
            new Wrong("lower-circuit-or-board", 1, component(row.minimumCircuit() == 1
                ? 30201 : CIRCUIT_BASE + row.minimumCircuit() - 1)),
            new Wrong("missing-field", 3, ItemStack.EMPTY)));
        if (row.large()) {
            wrongs.add(new Wrong("adjacent-small-charger-tier", 7, charger(adjacent, false)));
        }
        for (var wrong : wrongs) {
            WORKBENCH.fixture(!ItemStack.matches(canonical.get(wrong.slot()), wrong.replacement()),
                "distinct physical wrong " + wrong.label());
        }
        return List.copyOf(wrongs);
    }
    private static List<ItemStack> replace(List<ItemStack> old,int slot,ItemStack replacement){
        var result=new ArrayList<ItemStack>(old.stream().map(ItemStack::copy).toList());
        result.set(slot,replacement);
        return result;
    }

    private static Outcome lawful(ServerPlayer actor,CraftingMenu menu,Row row,ItemStack expected,Variant v){
        var bench = WORKBENCH;
        var before=bench.transfer(actor,menu,v.grid());
        Outcome outcome;
        if(menu.getSlot(0).getItem().isEmpty()){
            bench.emptyTake(actor,menu,before);bench.recover(actor,menu,before);outcome=Outcome.ABSENT_NO_DEBIT;
        } else if(bench.matchesResult(menu,expected)){
            bench.actualPay(actor,menu,before,expected,Map.of(),9);outcome=Outcome.PAID;
        } else {
            System.out.println(MARKER+"_OTHER id="+row.id()+" grid="+v.label()+" preview="+bench.key(menu.getSlot(0).getItem()));
            bench.unchanged(menu,before);bench.recover(actor,menu,before);outcome=Outcome.OTHER_PREVIEW_NOT_TAKEN;
        }
        System.out.println(MARKER+"_LAWFUL id="+row.id()+" grid="+v.label()+" outcome="+outcome+
            " solidsPaid="+(outcome==Outcome.PAID?9:0)+" toolWear=0");
        return outcome;
    }

    private static ItemStack component(int id) {
        return WORKBENCH.item("standalone_multi_item_technological_" + id);
    }

    private static void check(boolean ok, String detail) {
        if (!ok) throw new GameTestAssertException(detail);
    }
    private static final String EARNED_MARKER = "B03_CRYSTAL_CHARGER_EARNED_PLACEMENT";
    private static final int CENTER_SLOT = 7;
    private static final int NORMAL_SLOTS = 4;
    private static final int LARGE_SLOTS = 16;

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10130EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(0, CASINGS[0], false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10131EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(1, CASINGS[1], false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10132EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(2, CASINGS[2], false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10133EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(3, CASINGS[3], false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10134EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(4, CASINGS[4], false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10135EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(5, CASINGS[5], false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10140EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(0, CASINGS[0], true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10141EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(1, CASINGS[1], true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10142EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(2, CASINGS[2], true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10143EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(3, CASINGS[3], true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10144EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(4, CASINGS[4], true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10145EarnedPlacement(GameTestHelper h) {
        earnedPlacement(h, new Row(5, CASINGS[5], true));
    }

    private static ItemStack earnSmall(ServerPlayer actor, CraftingMenu menu, int tier) {
        var row = new Row(tier, CASINGS[tier], false);
        var before = WORKBENCH.transfer(actor, menu, canonical(row));
        var expected = charger(tier, false);
        WORKBENCH.fixture(WORKBENCH.matchesResult(menu, expected), "actual ordinary charger preview " + row.id());
        var paid = WORKBENCH.actualPay(actor, menu, before, expected, Map.of(), 9);
        System.out.println(EARNED_MARKER + "_SMALL id=" + row.id()
            + " actualTake=1 consumedSolids=9 repeatTake=0 result=PASS");
        return paid;
    }

    private static void earnedPlacement(GameTestHelper h, Row row) {
        var actor = B04FilterTestSupport.player(h, h.absolutePos(new BlockPos(1, 1, 1)));
        try {
            var menu = WORKBENCH.open(h, actor);
            var actual = earnSmall(actor, menu, row.tier());
            if (row.large()) {
                // 将刚由实际工作台付费获得的普通机组装到大型机，不另行创建中心材料。
                var field = component(FIELD_BASE + row.tier());
                var circuit = component(CIRCUIT_BASE + row.minimumCircuit());
                var processor = component(EMERALD_PROCESSOR);
                var grid = List.of(field, circuit, field.copy(), field.copy(), circuit.copy(), field.copy(),
                    processor, ItemStack.EMPTY, processor.copy());
                var before = new ArrayList<>(WORKBENCH.transfer(actor, menu, grid));
                int menuSlot = CENTER_SLOT + 1;
                WORKBENCH.fixture(menu.getCarried().isEmpty() && menu.getSlot(menuSlot).getItem().isEmpty(),
                    "actual large charger center initially empty");
                var smallWitness = actual.copy();
                menu.setCarried(actual);
                menu.clicked(menuSlot, 0, net.minecraft.world.inventory.ClickType.PICKUP, actor);
                WORKBENCH.fixture(menu.getCarried().isEmpty()
                    && ItemStack.matches(smallWitness, menu.getSlot(menuSlot).getItem()), "actual earned center moved");
                before.set(CENTER_SLOT, smallWitness);
                var expected = charger(row.tier(), true);
                WORKBENCH.fixture(WORKBENCH.matchesResult(menu, expected), "actual large charger preview " + row.id());
                actual = WORKBENCH.actualPay(actor, menu, before, expected, Map.of(), 9);
            }
            actor.closeContainer();
            placeEarnedCharger(h, actor, row, actual);
            System.out.println(EARNED_MARKER + "_SUMMARY id=" + row.id()
                + " actualTake=1 consumedSolids=9 earnedSmallDebit=" + (row.large() ? 1 : 0)
                + " repeatTake=0 placedSpent=1 slots=" + (row.large() ? LARGE_SLOTS : NORMAL_SLOTS)
                + " suppliedComponents=true noRuntimeClaim=true result=PASS");
            h.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }

    private static void placeEarnedCharger(GameTestHelper h, ServerPlayer actor, Row row, ItemStack actual) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(3, 1, 3));
        WORKBENCH.fixture(level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isAir(),
            "clear actual placement support " + row.id());
        level.setBlockAndUpdate(pos.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2, 0, 0));
        actor.setYRot(0);
        actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, actual);
        var hit = new net.minecraft.world.phys.BlockHitResult(pos.below().getCenter().add(0, .5, 0),
            net.minecraft.core.Direction.UP, pos.below(), false);
        WORKBENCH.fixture(actual.getItem() instanceof net.minecraft.world.item.BlockItem block
            && actual.getCount() == 1 && block.place(new net.minecraft.world.item.context.BlockPlaceContext(
                actor, net.minecraft.world.InteractionHand.MAIN_HAND, actual, hit)).consumesAction()
            && actual.isEmpty() && actor.getMainHandItem().isEmpty(), "actual paid stack placement spent one");
        var state = level.getBlockState(pos);
        var registered = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(charger(row.tier(), row.large()).getItem());
        WORKBENCH.fixture(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(registered)
            && state.getBlock() instanceof BatteryBoxBlock box && box.entry().legacyId() == row.id()
            && box.entry().legacyClass().equals(row.large() ? "MultiTileEntityCrystalChargerLarge" : "MultiTileEntityCrystalCharger")
            && level.getBlockEntity(pos) instanceof BatteryBoxBlockEntity, "actual exact registered charger identity");
        var host = (BatteryBoxBlockEntity) level.getBlockEntity(pos);
        int slots = row.large() ? LARGE_SLOTS : NORMAL_SLOTS;
        long voltage = LegacyVoltages.V[row.tier()];
        var inventory = host.itemHandler(net.minecraft.core.Direction.UP);
        var energy = host.nativeEnergyHandler(net.minecraft.core.Direction.UP);
        WORKBENCH.fixture(inventory != null && inventory.getSlots() == slots && host.inputPerPacket() == voltage
            && host.outputPerPacket() == voltage && host.energyStored() == 0
            && energy != null && energy.energyType().equals(org.gt6modern.core.energy.StarterEnergyTypes.LIGHT),
            "actual placed inventory and declared LU endpoint identity; not runtime proof");
    }

}
