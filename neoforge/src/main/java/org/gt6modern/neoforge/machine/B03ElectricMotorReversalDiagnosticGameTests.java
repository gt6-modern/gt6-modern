// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.gametest.GameTestPlayers;

/** Actual LV Motor reversal via held paid tools, not acquisition, UI or other machine families. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricMotorReversalDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Host(BlockPos pos,EnergyConverterBlockEntity motor,MachineBlockEntity receiver) {}
    private record Baseline(long received,long emitted,long gameTime) {}

    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void lvElectricMotorSurvivalReversalClearsPaidEnergyAndInvertsSignedRu(GameTestHelper helper) {
        var level=helper.getLevel();var player=ordinarySurvivalPlayer(helper,at(helper,6,3,4));
        var control=receiver(helper,player,at(helper,2,4,4));
        var front=receiver(helper,player,at(helper,6,4,4));
        var pos=at(helper,6,3,4);
        place(helper,player,pos,"energy_converter/10021",pos.above(),Direction.DOWN);
        var motor=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
        require(motor!=null&&motor.inputRecommended()==32&&motor.getBlockState().getValue(BlockStateProperties.FACING)==Direction.UP,
            "actual registered LV Motor source");
        Host[] h={new Host(pos,motor,front)};Baseline[] before={null};var issues=new ArrayList<String>();
        var monkey=tool("monkey_wrench",0);var lens=tool("magnifying_glass",0);
        var broken=tool("monkey_wrench",100000);var saw=tool("saw",0);
        helper.startSequence().thenIdle(4).thenExecute(()->{
            var cp=port(helper,control.getBlockPos(),Direction.DOWN);
            var plus=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,1);
            var minus=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,-16,1);
            require(cp!=null&&units(control)==0&&sign(control)==0&&cp.receive(plus,true).acceptedPackets()==1
                &&cp.receive(minus,true).acceptedPackets()==1&&units(control)==0&&sign(control)==0,"independent receiver simulations");
            require(cp.receive(plus,false).acceptedPackets()==1&&units(control)==16&&sign(control)==1,"actual positive RU control");
            require(cp.receive(minus,false).acceptedPackets()==1&&units(control)==32&&sign(control)==-1,"actual negative RU control");
            System.out.println("B03_MOTOR_REVERSAL_RECEIVER_CONTROL directPlus=16 directMinus=-16 retained=32 lastSign=-1");
            require(h[0].motor().storageEnergy()==0&&h[0].motor().totalEmittedUnits()==0&&units(front)==0,"cold Motor fixture");
            verifyFaces(helper,h[0]);
            before[0]=pay(helper,h[0],Direction.DOWN,32);
            rejectTool(helper,player,h[0],saw,"wrong_saw",issues);
            rejectTool(helper,player,h[0],broken,"broken_monkey",issues);
            inspect(helper,player,h[0],lens,issues);
            reverse(helper,player,h[0],monkey,100,issues,"first");
        }).thenIdle(1).thenExecute(()->{
            observeTick(helper,h[0],before[0],0,issues,"first-paid-store-cleared");
            before[0]=pay(helper,h[0],Direction.WEST,32);
        }).thenIdle(1).thenExecute(()->{
            observeTick(helper,h[0],before[0],-16,issues,"intended-reversed-positive-eu");
            before[0]=pay(helper,h[0],Direction.DOWN,-32);
        }).thenIdle(1).thenExecute(()->{
            observeTick(helper,h[0],before[0],16,issues,"intended-reversed-negative-eu");
            // Reconstruct from the observed valid saved host only: no invented reverse state or sign.
            var current=h[0].motor();var state=current.getBlockState();
            var saved=current.saveWithoutMetadata(level.registryAccess());level.removeBlockEntity(pos);
            var restored=new EnergyConverterBlockEntity(pos,state);
            restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
            require(level.getBlockEntity(pos)==restored&&restored.saveWithoutMetadata(level.registryAccess()).equals(saved)
                &&restored.storageEnergy()==0&&restored.totalEmittedUnits()==current.totalEmittedUnits(),"actual observed same-ID reload");
            h[0]=new Host(pos,restored,front);verifyFaces(helper,h[0]);
            System.out.println("B03_MOTOR_REVERSAL_RELOAD observedPaidStorage=0 priorEmitted="+restored.totalEmittedUnits()
                +" exactObservedSnapshot=true sameJvm=true");
            before[0]=pay(helper,h[0],Direction.WEST,32);
        }).thenIdle(1).thenExecute(()->{
            observeTick(helper,h[0],before[0],-16,issues,"intended-reversed-after-reload");
            before[0]=pay(helper,h[0],Direction.WEST,-32);
            reverse(helper,player,h[0],monkey,200,issues,"second");
        }).thenIdle(1).thenExecute(()->{
            observeTick(helper,h[0],before[0],0,issues,"second-paid-store-cleared");
            before[0]=pay(helper,h[0],Direction.DOWN,32);
        }).thenIdle(1).thenExecute(()->{
            observeTick(helper,h[0],before[0],16,issues,"intended-restored-normal");
            before[0]=baseline(helper,h[0]);
        }).thenIdle(3).thenExecute(()->{
            observe(issues,h[0].motor().storageEnergy()==0&&units(front)==before[0].received()
                &&h[0].motor().totalEmittedUnits()==before[0].emitted(),"no unpaid repeat");
            System.out.println("B03_MOTOR_REVERSAL_SUMMARY actualToolDamage="+damage(monkey)+" magnifierDamage="+damage(lens)
                +" actualFinalReceived="+units(front)+" actualFinalEmitted="+h[0].motor().totalEmittedUnits()
                +" retained="+h[0].motor().storageEnergy()+" issues="+issues+" result="+(issues.isEmpty()?"PASS":"RED"));
            require(issues.isEmpty(),"actual LV Motor reversal discrepancies: "+issues);
        }).thenSucceed();
    }

    private static ServerPlayer ordinarySurvivalPlayer(GameTestHelper helper,BlockPos pos){
        // NeoForge's makeMockServerPlayerInLevel hardcodes isCreative() true; actual held
        // reversal requires an ordinary connected survival player, not that mock subclass.
        var player=B04FilterTestSupport.player(helper,pos);
        require(player.getClass()==ServerPlayer.class&&!player.isCreative()&&!player.isSpectator()&&player.mayBuild(),
            "plain connected survival actor");
        helper.testInfo.addListener(new GameTestListener() {
            private ServerPlayer owned=player;
            private void release(){if(owned!=null){GameTestPlayers.release(owned);owned=null;}}
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testPassed(GameTestInfo info,GameTestRunner runner){release();}
            @Override public void testFailed(GameTestInfo info,GameTestRunner runner){release();}
            @Override public void testAddedForRerun(GameTestInfo oldInfo,GameTestInfo newInfo,GameTestRunner runner){release();}
        });
        return player;
    }

    private static void rejectTool(GameTestHelper helper,ServerPlayer player,Host h,ItemStack stack,String label,List<String> issues) {
        var before=stack.copy();var state=h.motor().saveWithoutMetadata(helper.getLevel().registryAccess());var facing=h.motor().getBlockState();
        var result=use(helper,player,h.pos(),stack);
        boolean unchanged=ItemStack.matches(before,player.getMainHandItem())&&h.motor().getBlockState().equals(facing)
            &&state.equals(h.motor().saveWithoutMetadata(helper.getLevel().registryAccess()));
        System.out.println("B03_MOTOR_REVERSAL_TOOL kind="+label+" action="+result+" beforeDamage="+damage(before)
            +" afterDamage="+damage(player.getMainHandItem())+" unchanged="+unchanged+" retained="+h.motor().storageEnergy());
        observe(issues,!result.consumesAction()&&unchanged,label+" did not reject without mutation");
    }

    private static void inspect(GameTestHelper helper,ServerPlayer player,Host h,ItemStack lens,List<String> issues) {
        var before=ToolItemStateAdapter.read(lens).orElseThrow();
        var state=h.motor().saveWithoutMetadata(helper.getLevel().registryAccess());var facing=h.motor().getBlockState();
        var result=use(helper,player,h.pos(),lens);
        boolean unchanged=state.equals(h.motor().saveWithoutMetadata(helper.getLevel().registryAccess()))
            &&h.motor().getBlockState().equals(facing);
        boolean paid=ToolItemStateAdapter.read(player.getMainHandItem()).orElseThrow().equals(before.use(1,true).orElseThrow());
        System.out.println("B03_MOTOR_REVERSAL_TOOL kind=magnifier action="+result+" beforeDamage="+before.damage()
            +" afterDamage="+damage(player.getMainHandItem())+" unchanged="+unchanged+" retained="+h.motor().storageEnergy());
        observe(issues,result.consumesAction()&&paid&&unchanged,"magnifier did not pay source work1 without machine mutation");
    }

    private static void reverse(GameTestHelper helper,ServerPlayer player,Host h,ItemStack wrench,long expectedDamage,
                                List<String> issues,String label) {
        var before=ToolItemStateAdapter.read(wrench).orElseThrow();long prior=h.motor().storageEnergy();
        var facing=h.motor().getBlockState().getValue(BlockStateProperties.FACING);long emitted=h.motor().totalEmittedUnits();
        var result=use(helper,player,h.pos(),wrench);
        var after=ToolItemStateAdapter.read(player.getMainHandItem()).orElseThrow();
        boolean paid=after.equals(before.use(100,true).orElseThrow());
        boolean unchangedFacing=h.motor().getBlockState().getValue(BlockStateProperties.FACING)==facing;
        System.out.println("B03_MOTOR_REVERSAL_TOOL kind=monkey stage="+label+" action="+result+" beforeDamage="+before.damage()
            +" afterDamage="+after.damage()+" beforePaid="+prior+" afterPaid="+h.motor().storageEnergy()
            +" facingUnchanged="+unchangedFacing+" emitted="+h.motor().totalEmittedUnits());
        observe(issues,result.consumesAction()&&paid&&after.damage()==expectedDamage&&prior==32&&h.motor().storageEnergy()==0
            &&unchangedFacing&&h.motor().totalEmittedUnits()==emitted,label+" real monkeywrench did not charge100 and clear paid store");
    }

    private static ItemInteractionResult use(GameTestHelper helper,ServerPlayer player,BlockPos pos,ItemStack stack) {
        player.setPos(pos.getCenter().add(2,0,0));player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        require(player.mayBuild()&&!player.isCreative()&&!player.isSpectator()&&player.getMainHandItem()==stack,"actual held survival tool");
        var hit=new BlockHitResult(pos.getCenter().add(.5,0,0),Direction.EAST,pos,false);
        return helper.getLevel().getBlockState(pos).useItemOn(stack,helper.getLevel(),player,InteractionHand.MAIN_HAND,hit);
    }

    private static ItemStack tool(String kind,long damage) {
        var key=ResourceLocation.parse("gt6modern:standalone_tool_"+kind);var item=BuiltInRegistries.ITEM.get(key);
        require(BuiltInRegistries.ITEM.getKey(item).equals(key),"registered physical source tool "+key);
        var stack=new ItemStack(item);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),
            100000,damage,0,0,0,"default"));
        String action=switch(kind){case "monkey_wrench"->"monkeywrench";case "magnifying_glass"->"magnifyingglass";default->"saw";};
        require(ToolItemStateAdapter.supportsAction(stack,action),"valid source tool action "+action);
        return stack;
    }

    private static long damage(ItemStack stack){return ToolItemStateAdapter.read(stack).orElseThrow().damage();}
    private static Baseline baseline(GameTestHelper helper,Host h){
        return new Baseline(units(h.receiver()),h.motor().totalEmittedUnits(),helper.getLevel().getGameTime());
    }
    private static Baseline pay(GameTestHelper helper,Host h,Direction side,long signed) {
        var before=baseline(helper,h);require(h.motor().storageEnergy()==0,"paid pulse needs zero input storage");
        var input=port(helper,h.pos(),side);require(input!=null,"real nonfront EU input");
        long count=input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,signed,1),false).acceptedPackets();
        require(count==1&&h.motor().storageEnergy()==32,"actual EU payment "+signed);
        System.out.println("B03_MOTOR_REVERSAL_PAYMENT side="+side+" eu="+signed+" accepted="+count+
            " retained="+h.motor().storageEnergy()+" previousRU="+before.received());
        return before;
    }
    private static void observeTick(GameTestHelper helper,Host h,Baseline before,long expected,List<String> issues,String label){
        long elapsed=helper.getLevel().getGameTime()-before.gameTime();
        long delta=units(h.receiver())-before.received(),emitted=h.motor().totalEmittedUnits()-before.emitted();
        int sign=sign(h.receiver());
        System.out.println("B03_MOTOR_REVERSAL_NATURAL stage="+label+" elapsed="+elapsed+" expectedSignedRU="+expected
            +" observedDeltaRU="+delta+" observedLastSign="+sign+" observedCountedRU="+emitted+" retainedEU="+h.motor().storageEnergy());
        observe(issues,elapsed==1&&delta==Math.abs(expected)&&emitted==Math.abs(expected)&&h.motor().storageEnergy()==0
            &&(expected==0||sign==Long.signum(expected)),label+" natural signed output/debit");
    }
    private static void verifyFaces(GameTestHelper helper,Host h){
        var rated=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1);
        var front=port(helper,h.pos(),Direction.UP);var west=port(helper,h.pos(),Direction.WEST);
        require((front==null||front.receive(rated,true).acceptedPackets()==0&&front.receive(rated,false).acceptedPackets()==0)
            &&west!=null&&west.receive(rated,true).acceptedPackets()==1&&h.motor().storageEnergy()==0,"real nonfront/front gate");
    }

    private static MachineBlockEntity receiver(GameTestHelper helper,ServerPlayer player,BlockPos pos){
        helper.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(helper,player,pos,"basic_processing/20181",pos.below(),Direction.UP);
        var receiver=(MachineBlockEntity)helper.getLevel().getBlockEntity(pos);
        require(receiver!=null&&receiver.entry().legacyId()==20181&&receiver.basicProcessing()!=null
            &&receiver.basicProcessing().energyBuffer().minimumPacketSize()==16
            &&receiver.basicProcessing().energyBuffer().maximumPacketSize()==64
            &&port(helper,pos,Direction.DOWN)!=null,"actual Mechanical Mixer signed receiver");
        return receiver;
    }
    private static void place(GameTestHelper helper,ServerPlayer player,BlockPos pos,String path,BlockPos support,Direction clicked) {
        var key=ResourceLocation.parse("gt6modern:machine/"+path);var item=BuiltInRegistries.ITEM.get(key);
        require(item instanceof BlockItem&&BuiltInRegistries.ITEM.getKey(item).equals(key),"actual supplied registered item "+key);
        var block=(BlockItem)item;var stack=new ItemStack(item);
        helper.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        player.setPos(pos.getCenter().add(0,0,2));player.setYRot(0);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var point=Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,clicked.getStepZ()*.5);
        require(block.place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,
            new BlockHitResult(point,clicked,support,false))).consumesAction()&&player.getMainHandItem().isEmpty()
            &&helper.getLevel().getBlockState(pos).is(block.getBlock()),"actual supplied survival placement "+key);
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos p,Direction d){return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,p,d);}
    private static long units(MachineBlockEntity m){return m.basicProcessing().energyBuffer().storedUnits();}
    private static int sign(MachineBlockEntity m){return m.basicProcessing().energyBuffer().lastSign();}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void observe(List<String> issues,boolean value,String issue){if(!value)issues.add(issue);}
    private static void require(boolean value,String reason){if(!value)throw new GameTestAssertException(reason);}
}
