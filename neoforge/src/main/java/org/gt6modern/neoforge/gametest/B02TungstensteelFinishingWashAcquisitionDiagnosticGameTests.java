// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.gt6modern.neoforge.gametest.B02FinishingWashAcquisitionGameTestSupport.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** Actual source paid survival acquisition and processing; legal assembly parts, tools and energy are supplied. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TungstensteelFinishingWashAcquisitionDiagnosticGameTests {
    private static final Tier WSTEEL = new Tier("tungstensteel","TungstenSteel","TUNGSTENSTEEL",
        3,2048,"pipe_huge",26164);
    private record Wrong(char symbol, ItemStack replacement, String reason) {}

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void tungstensteelFinishingWashSourceAcquisitionDiagnostic(GameTestHelper helper) {
        var player=workbenchPlayer(helper);
        var menu=(CraftingMenu)player.containerMenu;
        var issues=new ArrayList<String>();
        int controls=0,paid=0,absent=0,other=0,negative=0;
        for(var shape:SHAPES) {
            int id=shape.id(WSTEEL);
            try {
                var control=probe(helper,player,menu,shape,TITANIUM,WSTEEL);
                if(control.status().equals("PASS")&&!control.machine().isEmpty())controls++;
                else issues.add("Ti control "+shape.id(TITANIUM)+": "+control.status());
                System.out.println("B02_WSTEEL_FINISHING_WASH_CONTROL id="+shape.id(TITANIUM)+" result="+control.status());
            } catch(GameTestAssertException failure) {
                issues.add("Ti control "+shape.id(TITANIUM)+": "+failure.getMessage());
                reset(menu);
            }
            var wrong=new ArrayList<Wrong>(List.of(
                new Wrong('M',component(helper,shape,'M',TITANIUM),"wrong-titanium-casing"),
                new Wrong('G',component(helper,shape,'G',TITANIUM),"wrong-titanium-gear")));
            if(shape==PRESSURE_WASHER) {
                wrong.add(new Wrong('P',component(helper,shape,'P',TITANIUM),"wrong-titanium-large-stainless-pipe"));
                wrong.add(new Wrong('P',wrongSteelPipe(helper),"wrong-steel-huge-pipe"));
                wrong.add(new Wrong('R',MaterialFormStacks.create(MaterialId.gt6Modern("tungstensteel"),"rotor",1),
                    "wrong-tungstensteel-rotor"));
            }
            if(shape==SANDER)wrong.add(new Wrong('X',new ItemStack(Items.SAND),"sand-not-sandstone"));
            for(var w:wrong) {
                try {
                    rejectWrongPart(helper,player,menu,shape,WSTEEL,w.symbol(),w.replacement());
                    negative++;
                    System.out.println("B02_WSTEEL_FINISHING_WASH_NEGATIVE id="+id+" reason="+w.reason()+" noPreviewNoDebit=true");
                } catch(GameTestAssertException failure) {
                    issues.add(id+" "+w.reason()+": "+failure.getMessage());
                    reset(menu);
                }
            }
            try {
                var result=probe(helper,player,menu,shape,WSTEEL,WSTEEL);
                if(result.status().equals("PASS")&&!result.machine().isEmpty())paid++;
                else if(result.status().equals("ABSENT_NO_DEBIT")) {
                    absent++;
                    issues.add(id+" ABSENT_NO_DEBIT");
                } else {
                    other++;
                    issues.add(id+" "+result.status());
                }
                System.out.println("B02_WSTEEL_FINISHING_WASH_TARGET id="+id+" result="+result.status());
            } catch(GameTestAssertException failure) {
                issues.add(id+" legal observation: "+failure.getMessage());
                reset(menu);
            }
        }
        player.closeContainer();
        System.out.println("B02_WSTEEL_FINISHING_WASH_DIAGNOSTIC_SUMMARY titaniumPaid="+controls+" targetPaid="+paid
            +" absentNoDebit="+absent+" otherPreview="+other+" negativeNoDebit="+negative+" issues="+issues);
        require(controls==4&&negative==12&&paid==4&&issues.isEmpty(),"actual WSteel survival acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=600)
    public void paidTungstensteelSluiceFeedsPaidTungstensteelCentrifuge(GameTestHelper helper) {
        paidSluiceFeedsPaidCentrifuge(helper,WSTEEL);
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=500)
    public void paidTungstensteelSanderSharpensCopper(GameTestHelper helper) {
        paidSanderSharpensCopper(helper,WSTEEL);
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=500)
    public void paidTungstensteelPressureWasherDebarksCherry(GameTestHelper helper) {
        paidPressureWasherDebarksCherry(helper,WSTEEL);
    }

    private static ItemStack wrongSteelPipe(GameTestHelper helper) {
        var pipe=new ItemStackRecipeAdapter().toMinecraftOutput(
            CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("steel"),"pipe_huge",1).orElseThrow(),
            helper.getLevel().registryAccess());
        require(BuiltInRegistries.ITEM.getKey(pipe.getItem()).equals(ResourceLocation.parse("gt6modern:transport/fluid_pipe/26144")),
            "wrong-material huge-pipe fixture missing");
        return pipe;
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
}
