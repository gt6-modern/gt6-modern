// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Source electric heater runtime diagnostic: registered hosts, paid EU ports and real heat receivers. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricHeaterRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,long input,long output) {}
    private record Host(Source source,BlockPos pos,EnergyConverterBlockEntity heater,MachineBlockEntity front,MachineBlockEntity wrong) {}
    private static final List<Source> SOURCES=List.of(new Source(10001,32,16),new Source(10002,128,64),
        new Source(10003,512,256),new Source(10004,2048,1024),new Source(10005,8192,4096));

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public void electricHeaterFiveTiersPaySourceHeatToRealFrontReceivers(GameTestHelper helper){
        verifySourceHeat(helper,hosts(helper),false);
    }

    static void verifyAcquiredHeatersPaySourceHeat(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        require(acquired.size()==SOURCES.size(),"paid acquisition count");
        var level=helper.getLevel();
        var hosts=new ArrayList<Host>();
        for(int i=0;i<SOURCES.size();i++) {
            var source=SOURCES.get(i);var item=acquired.get(i);
            var pos=helper.absolutePos(new BlockPos(1+4*(i%3),1,2+4*(i/3)));
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            var front=boiler(helper,pos.north());
            var wrong=boiler(helper,pos.east());
            player.setPos(pos.getCenter().add(0,0,2));player.setYRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND,item);
            var hit=new BlockHitResult(pos.north().getCenter().add(0,0,.5),Direction.SOUTH,pos.north(),false);
            require(item.getItem() instanceof BlockItem block
                &&block.place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,item,hit)).consumesAction()
                &&player.getMainHandItem().isEmpty(),"placement did not spend acquired heater "+source.id());
            require(level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"placed acquired heater missing "+source.id());
            var heater=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
            require(heater.getBlockState().getBlock()==Gt6Blocks.machineBlocks().get(
                    ResourceLocation.parse("gt6modern:machine/energy_converter/"+source.id())).get()
                &&heater.getBlockState().getValue(BlockStateProperties.FACING)==Direction.NORTH,
                "placed heater identity/facing mismatch "+source.id());
            hosts.add(new Host(source,pos,heater,front,wrong));
            System.out.println("B03_ELECTRIC_HEATER_ACQUIRED_RUNTIME id="+source.id()+" placement=PAID_WORKBENCH");
        }
        verifySourceHeat(helper,hosts,true);
    }

    private static void verifySourceHeat(GameTestHelper helper,List<Host> hosts,boolean acquired) {
        var level=helper.getLevel();
        var issues=new ArrayList<String>();
        helper.startSequence().thenIdle(7).thenExecute(()->{
            for(var h:hosts){
                var s=h.source();var heater=h.heater();
                long coldFront=heat(h.front()),coldWrong=heat(h.wrong());
                if(coldFront!=0||coldWrong!=0||heater.storageEnergy()!=0||heater.totalEmittedUnits()!=0)
                    issues.add(s.id()+": cold free heat/storage");
                if(heater.inputRecommended()!=s.input()||heater.storageCapacity()!=2*s.input())
                    issues.add(s.id()+": wrong source rate/capacity");
                var rear=port(helper,h.pos(),Direction.SOUTH);
                var front=port(helper,h.pos(),Direction.NORTH);
                var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.input(),1);
                if(rear==null||front==null) {
                    issues.add(s.id()+": missing real packet capability");
                    continue;
                }
                var invalid=new EnergyPacket(StarterEnergyTypes.HEAT,s.input(),1);
                if(front.receive(packet,true).acceptedPackets()!=0||front.receive(packet,false).acceptedPackets()!=0
                    ||rear.receive(invalid,true).acceptedPackets()!=0||rear.receive(invalid,false).acceptedPackets()!=0)
                    issues.add(s.id()+": wrong side/family accepted");
                long start=heater.storageEnergy();
                long simulated=rear.receive(packet,true).acceptedPackets();
                if(simulated!=1||heater.storageEnergy()!=start)issues.add(s.id()+": simulation debited or rejected");
                long accepted=rear.receive(packet,false).acceptedPackets();
                if(accepted!=1||heater.storageEnergy()!=s.input())issues.add(s.id()+": real source EU payment wrong");
                System.out.println("B03_ELECTRIC_HEATER_COLD id="+s.id()+" frontHU="+coldFront+" wrongHU="+coldWrong
                    +" sourceIn="+heater.inputRecommended()+" storageCap="+heater.storageCapacity()
                    +" simulatedPackets="+simulated+" acceptedPackets="+accepted+" storedEU="+heater.storageEnergy());
            }
        }).thenIdle(5).thenExecute(()->{
            for(var h:hosts){
                var s=h.source();long upper=heat(h.front()),wrong=heat(h.wrong());
                var state=h.heater();
                if(upper!=s.output()||wrong!=0||state.storageEnergy()!=0||state.totalEmittedUnits()!=s.output())
                    issues.add(s.id()+": paid receiver mismatch");
                System.out.println("B03_ELECTRIC_HEATER_PAID id="+s.id()+" expectedEU="+s.input()+" expectedHU="+s.output()
                    +" actualFrontHU="+upper+" wrongHU="+wrong+" retainedEU="+state.storageEnergy()
                    +" countedHU="+state.totalEmittedUnits());
            }
            if(acquired) {
                var lv=hosts.getFirst();
                level.setBlockAndUpdate(lv.pos().north(),Blocks.AIR.defaultBlockState());
                float damage=contact(helper,lv.pos());
                require(Math.abs(damage-1.6F)<.001F,"actual acquired LV heater contact was not paid-active");
                System.out.println("B03_ELECTRIC_HEATER_ACQUIRED_CONTACT id=10001 actualDamage="+damage);
            }
            var high=hosts.getLast();var heater=high.heater();
            // Existing east-side wrong receiver becomes the real front sink on rotation.
            level.setBlockAndUpdate(high.pos(),heater.getBlockState().setValue(BlockStateProperties.FACING,Direction.EAST));
            require(level.getBlockEntity(high.pos()) instanceof EnergyConverterBlockEntity,"rotated registered heater missing");
            var rotated=(EnergyConverterBlockEntity)level.getBlockEntity(high.pos());
            var rotatedRear=port(helper,high.pos(),Direction.WEST);
            var rotatedFront=port(helper,high.pos(),Direction.EAST);
            var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,high.source().input(),2);
            if(rotatedRear==null||rotatedFront==null){
                issues.add("rotated high-tier world capability missing");
            }else{
                if(rotated.getBlockState().getValue(BlockStateProperties.FACING)!=Direction.EAST
                    ||rotatedFront.receive(packet,false).acceptedPackets()!=0
                    ||rotatedRear.receive(packet,true).acceptedPackets()!=2
                    ||rotated.storageEnergy()!=0
                    ||rotatedRear.receive(packet,false).acceptedPackets()!=2
                    ||rotated.storageEnergy()!=2*high.source().input())
                    issues.add("rotated high-tier full capacitor admission failed");
            }
        }).thenIdle(5).thenExecute(()->{
            var high=hosts.getLast();
            var rotated=(EnergyConverterBlockEntity)level.getBlockEntity(high.pos());
            long previousFront=heat(high.front()),currentFront=heat(high.wrong());
            if(previousFront!=high.source().output()||currentFront!=2*high.source().output()
                ||rotated.storageEnergy()!=0||rotated.totalEmittedUnits()!=3*high.source().output())
                issues.add("rotated high-tier paid heat conservation mismatch");
            System.out.println("B03_ELECTRIC_HEATER_ROTATE id="+high.source().id()+" facing="+rotated.getBlockState().getValue(BlockStateProperties.FACING)
                +" newPaidEU="+2*high.source().input()+" oldFrontHU="+previousFront+" newFrontHU="+currentFront
                +" retainedEU="+rotated.storageEnergy()+" totalHU="+rotated.totalEmittedUnits()+" issues="+issues);
            require(issues.isEmpty(),"actual electric heater payment/direction discrepancies: "+issues);
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=130)
    public void electricHeaterActualPaidActiveContactComparedWithHotControl(GameTestHelper helper){
        var level=helper.getLevel();
        var hosts=hosts(helper);
        var hotPos=helper.absolutePos(new BlockPos(9,1,9));
        level.setBlockAndUpdate(hotPos,block("burning_box_generator",9103,Direction.NORTH));
        require(level.getBlockEntity(hotPos) instanceof HotFluidGeneratorBlockEntity,"real HOT control missing");
        var hot=(HotFluidGeneratorBlockEntity)level.getBlockEntity(hotPos);
        var issues=new ArrayList<String>();
        long[] accepted=new long[hosts.size()];
        helper.startSequence().thenIdle(7).thenExecute(()->{
            float hotCold=contact(helper,hotPos,Direction.UP,.125);
            require(hotCold==0.0F,"HOT cold positive-control fixture mismatch");
            for(int i=0;i<hosts.size();i++){
                var h=hosts.get(i);
                // The real HU sink occupies the open front; remove it only for the
                // physical collision probe, then replace it before accepting any EU.
                long coldHeat=heat(h.front());
                level.setBlockAndUpdate(h.pos().north(),Blocks.AIR.defaultBlockState());
                float cold=contact(helper,h.pos());
                if(cold!=0||coldHeat!=0||h.heater().storageEnergy()!=0)
                    issues.add(h.source().id()+": cold contact/heat mismatch");
                hosts.set(i,new Host(h.source(),h.pos(),h.heater(),boiler(helper,h.pos().north()),h.wrong()));
                System.out.println("B03_ELECTRIC_HEATER_CONTACT_COLD id="+h.source().id()+" damage="+cold);
            }
            var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,hotPos,Direction.DOWN);
            require(tank!=null&&tank.fill(new FluidStack(Fluids.LAVA,100),FluidAction.EXECUTE)==100,"actual HOT control fuel rejected");
        }).thenExecuteFor(12,()->{
            // A real payment through each rear world capability on natural server ticks.
            for(int i=0;i<hosts.size();i++){
                var h=hosts.get(i);
                var rear=port(helper,h.pos(),Direction.SOUTH);
                if(rear!=null)accepted[i]+=rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,h.source().input(),1),false).acceptedPackets();
            }
        }).thenIdle(1).thenExecute(()->{
            var hotState=hot.state();
            long consumed=100-(hotState.input()==null?0:hotState.input().amountMb());
            float hotActive=contact(helper,hotPos,Direction.UP,.125);
            require(consumed>0&&(hotState.energy()>0||hotState.active())&&Math.abs(hotActive-1.6F)<0.001F,
                "HOT positive control did not burn actual contact: mB="+consumed+" energy="+hotState.energy()+" damage="+hotActive);
            System.out.println("B03_ELECTRIC_HEATER_CONTACT_HOT_CONTROL consumedLavaMb="+consumed
                +" retainedHU="+hotState.energy()+" active="+hotState.active()+" coldDamage=0.0 activeDamage="+hotActive);
            for(int i=0;i<hosts.size();i++){
                var h=hosts.get(i);var s=h.source();
                long received=heat(h.front()),wrong=heat(h.wrong());
                level.setBlockAndUpdate(h.pos().north(),Blocks.AIR.defaultBlockState());
                float damage=contact(helper,h.pos()),expected=Math.min(10F,s.output()/10F);
                // Incoming packets and real received heat establish an active source,
                // not a fabricated internal activity flag.
                boolean actualPaid=accepted[i]>=4&&received>0
                    &&received==h.heater().totalEmittedUnits()&&wrong==0;
                if(!actualPaid)issues.add(s.id()+": active contact payment fixture unproven");
                else if(Math.abs(damage-expected)>0.001F)issues.add(s.id()+": expected active contact "+expected+" actual "+damage);
                require(contact(helper,h.pos(),Direction.SOUTH,0)==0F
                    &&contact(helper,h.pos(),Direction.UP,0)==0F
                    &&contact(helper,h.pos(),Direction.WEST,0)==0F,
                    "active heater closed faces allowed heat contact "+s.id());
                System.out.println("B03_ELECTRIC_HEATER_CONTACT_ACTIVE id="+s.id()+" acceptedPackets="+accepted[i]
                    +" acceptedEU="+accepted[i]*s.input()+" frontHU="+received+" wrongHU="+wrong
                    +" retainedEU="+h.heater().storageEnergy()+" damage="+damage+" expectedDamage="+expected+" activeProven="+actualPaid);
            }
            var rotated=hosts.getLast();
            level.setBlockAndUpdate(rotated.pos(),rotated.heater().getBlockState().setValue(BlockStateProperties.FACING,Direction.WEST));
            require(Math.abs(contact(helper,rotated.pos(),Direction.WEST,.125)-10F)<.001F
                &&contact(helper,rotated.pos(),Direction.NORTH,0)==0F
                &&contact(helper,rotated.pos(),Direction.UP,0)==0F,
                "paid rotated front recess or closed original front failed");
            require(issues.isEmpty(),"actual electric heater contact differences: "+issues);
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=140)
    public void electricHeaterNoReceiverPaidContactStopResumeHistoryAndProtection(GameTestHelper helper){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,1,3));
        level.setBlockAndUpdate(pos,block("energy_converter",10001,Direction.NORTH));
        level.setBlockAndUpdate(pos.north(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        var previous=new long[]{0};var shifts=new int[]{0};var untilCold=new int[]{0};
        helper.startSequence().thenIdle(7).thenExecute(()->{
            var h=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
            require(contact(helper,pos)==0F&&h.storageEnergy()==0,"fresh heater hot");
            var rear=port(helper,pos,Direction.SOUTH);
            require(rear!=null&&rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,1,1),false).acceptedPackets()==1,
                "real below-threshold packet not admitted");
        }).thenIdle(3).thenExecute(()->{
            var h=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
            require(h.storageEnergy()==0&&h.totalEmittedUnits()==0&&contact(helper,pos)==0F,"below-threshold waste made heater hot");
            require(port(helper,pos,Direction.SOUTH).receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1),false).acceptedPackets()==1,
                "no-receiver rated payment failed");
        }).thenIdle(2).thenExecute(()->{
            var h=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
            require(h.storageEnergy()==0&&h.totalEmittedUnits()==0,"LV waste changed without receiver");
            require(Math.abs(contact(helper,pos)-1.6F)<0.001F,"paid neighbourless heater lacks active contact");
            var firepig=outsidePig(helper,pos,Direction.NORTH);
            firepig.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE,100));
            require(enterContact(pos,Direction.NORTH,.125,firepig)==0F,"fire resistance ignored");
            var suited=outsidePig(helper,pos,Direction.NORTH);
            var slots=new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST,net.minecraft.world.entity.EquipmentSlot.LEGS,net.minecraft.world.entity.EquipmentSlot.FEET};
            var parts=new String[]{"head","chest","legs","boots"};
            for(int i=0;i<slots.length;i++)suited.setItemSlot(slots[i],new net.minecraft.world.item.ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_armor_hazmat_heat_"+parts[i]))));
            require(enterContact(pos,Direction.NORTH,.125,suited)==0F,"full heat hazmat ignored");
            h.setMachineOn(false);
            require(contact(helper,pos)==0F,"stopped contact still hot");
            var rejected=port(helper,pos,Direction.SOUTH).receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1),false);
            require(rejected.acceptedPackets()==0,"stopped heater accepted input");
            var saved=h.saveWithoutMetadata(level.registryAccess());
            long paidHistory=history(h);
            require(paidHistory!=0,"paid activity missing from saved snapshot");
            level.removeBlockEntity(pos);
            var restored=new EnergyConverterBlockEntity(pos,h.getBlockState());
            restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
            require(history(restored)==paidHistory&&contact(helper,pos)==0F,"stopped reconstruction lost activity history");
            restored.setMachineOn(true);
            require(Math.abs(contact(helper,pos)-1.6F)<0.001F,"resumed retained paid activity lost");
            previous[0]=history(restored);
            untilCold[0]=64-Long.numberOfTrailingZeros(previous[0]);
            System.out.println("B03_ELECTRIC_HEATER_WASTE actualPaidEU=32 emittedHU=0 retainedEU=0 activeDamage=1.6 stopDamage=0 fireResistDamage=0 fullHazmatDamage=0 reconstructedHistory="+paidHistory+" cooldownRemaining="+untilCold[0]);
        }).thenExecuteFor(70,()->{
            var h=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
            long next=history(h);
            if(next!=previous[0]){
                require(next==(previous[0]<<1),"natural inactive history did not shift exactly once");
                shifts[0]++;
                previous[0]=next;
            }
        }).thenExecute(()->{
            var h=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
            require(history(h)==0&&shifts[0]==untilCold[0]&&contact(helper,pos)==0F
                &&h.storageEnergy()==0&&h.totalEmittedUnits()==0,"exact natural cooldown mismatch");
            System.out.println("B03_ELECTRIC_HEATER_COOLDOWN naturalInactiveShifts="+shifts[0]+" expected="+untilCold[0]+" coldContactDamage=0 PASS");
        }).thenSucceed();
    }

    private static long history(EnergyConverterBlockEntity host){
        return host.saveWithoutMetadata(host.getLevel().registryAccess()).getCompound("gt6modern_energy_converter").getLong("heater_activity_history");
    }

    private static List<Host> hosts(GameTestHelper helper){
        var level=helper.getLevel();
        List<Host> result=new ArrayList<>();
        for(int i=0;i<SOURCES.size();i++){
            var s=SOURCES.get(i);
            var pos=helper.absolutePos(new BlockPos(1+4*(i%3),1,2+4*(i/3)));
            level.setBlockAndUpdate(pos,block("energy_converter",s.id(),Direction.NORTH));
            require(level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual registered electric heater missing "+s.id());
            var heater=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
            var front=boiler(helper,pos.north());
            var wrong=boiler(helper,pos.east());
            result.add(new Host(s,pos,heater,front,wrong));
        }
        return result;
    }
    private static MachineBlockEntity boiler(GameTestHelper helper,BlockPos pos){
        var level=helper.getLevel();
        level.setBlockAndUpdate(pos,block("boiler_tank",1202,Direction.NORTH));
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"real boiler missing");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        require(host.survivalSteam()!=null&&host.survivalSteam().boiler!=null,"actual heat receiver missing");
        return host;
    }
    private static net.minecraft.world.level.block.state.BlockState block(String family,int id,Direction facing){
        var state=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+family+"/"+id)).get().defaultBlockState();
        return state.hasProperty(BlockStateProperties.FACING)?state.setValue(BlockStateProperties.FACING,facing)
            :state.setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
    }
    private static Gt6EnergyHandler port(GameTestHelper helper,BlockPos pos,Direction side){
        return helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static long heat(MachineBlockEntity host){return host.survivalSteam().boiler.snapshot().heat();}
    private static float contact(GameTestHelper helper,BlockPos pos){
        return contact(helper,pos,Direction.NORTH,.125);
    }
    private static float contact(GameTestHelper helper,BlockPos pos,Direction side,double depth){
        return enterContact(pos,side,depth,outsidePig(helper,pos,side));
    }
    private static Pig outsidePig(GameTestHelper helper,BlockPos pos,Direction side){
        Pig pig=EntityType.PIG.create(helper.getLevel());
        require(pig!=null,"living contact pig missing");
        pig.setNoAi(true);pig.setNoGravity(true);
        double offset=.5+pig.getBbWidth()/2+.125;
        double x=pos.getX()+.5+side.getStepX()*offset,z=pos.getZ()+.5+side.getStepZ()*offset;
        double y=switch(side){
            case UP -> pos.getY()+1.125;
            case DOWN -> pos.getY()-pig.getBbHeight()-.125;
            default -> pos.getY()+.02;
        };
        pig.setPos(x,y,z);
        require(!pig.getBoundingBox().intersects(new AABB(pos)),"pig starts inside contact cell");
        require(helper.getLevel().addFreshEntity(pig),"living contact pig not added to world");
        return pig;
    }
    private static float enterContact(BlockPos pos,Direction side,double expectedDepth,Pig pig){
        var before=pig.getBoundingBox();
        float start=pig.getHealth();
        pig.move(MoverType.SELF,new Vec3(-side.getStepX(),-side.getStepY(),-side.getStepZ()));
        var after=pig.getBoundingBox();
        double depth=switch(side){
            case NORTH -> after.maxZ-pos.getZ();
            case SOUTH -> pos.getZ()+1-after.minZ;
            case WEST -> after.maxX-pos.getX();
            case EAST -> pos.getX()+1-after.minX;
            case UP -> pos.getY()+1-after.minY;
            case DOWN -> after.maxY-pos.getY();
        };
        float damage=start-pig.getHealth();
        System.out.println("B03_ELECTRIC_HEATER_NATURAL_CONTACT pos="+pos+" approach="+side
            +" before="+before+" after="+after+" depth="+depth+" expectedDepth="+expectedDepth+" damage="+damage);
        require(Math.abs(depth-expectedDepth)<.001,"engine did not clamp at exact contact face "+side+" depth="+depth);
        require(expectedDepth==0||after.intersects(new AABB(pos)),"recess did not admit living contact");
        pig.discard();
        return damage;
    }
    private static void require(boolean value,String message){if(!value)throw new GameTestAssertException(message);}
}
