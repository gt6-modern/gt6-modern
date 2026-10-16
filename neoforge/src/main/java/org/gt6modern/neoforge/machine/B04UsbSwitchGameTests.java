// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Registered runtime/menu/capability tests. Prepared in the overlay; require native execution. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04UsbSwitchGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_usb_switch";
    private static final BlockPos REL = new BlockPos(2,2,2);
    private static void require(boolean value,String message) { if(!value) throw new GameTestAssertException(message); }
    private static MachineBlockEntity place(GameTestHelper h,boolean disk) {
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/computer/"+(disk?19001:19000)));
        require(block instanceof UsbSwitchBlock,"exact COMPUTER block dispatch missing");
        h.getLevel().setBlockAndUpdate(h.absolutePos(REL),block.defaultBlockState());
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(REL));
        require(host!=null && host.usbSwitch()!=null,"runtime missing"); return host;
    }
    private static ItemStack media(int id) {
        var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_"+id)));
        require(!stack.isEmpty(),"missing physical registered USB medium "+id);return stack;
    }
    private static CompoundTag data(String value) { var tag=new CompoundTag();tag.putString("opaque",value);return tag; }
    private static CompoundTag save(GameTestHelper h,MachineBlockEntity host) {
        var tag=new CompoundTag();host.saveAdditional(tag,h.getLevel().registryAccess());return tag;
    }
    private static void tick(GameTestHelper h,MachineBlockEntity host) {
        var state=host.getBlockState();
        var ticker=((EntityBlock)state.getBlock()).getTicker(h.getLevel(),state,
            org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(host.entry().family()));
        require(ticker!=null,"production ticker missing");ticker.tick(h.getLevel(),host.getBlockPos(),state,host);
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void actualPhysicalTiersAllSidePortCopiesAndOneItemSlots(GameTestHelper h) {
        var host=place(h,false);var r=host.usbSwitch();require(r.slots()==16,"USB is not 16 physical slots");
        require(r.inventory().insertItem(0,new ItemStack(Items.DIAMOND),false).getCount()==1,"non-stick inserted");
        require(r.inventory().insertItem(0,media(32021),false).getCount()==1,"drive inserted into stick switch");
        for(int physical=1;physical<=4;physical++) {
            r.replace(0,media(32000+physical));
            for(int offered=0;offered<=4;offered++) {
                CompoundTag payload=data("p"+physical+"t"+offered);
                boolean accepted=r.write(offered,payload);require(accepted==(physical>=Math.max(1,offered)),"write physical-tier mismatch");
                if(!accepted) continue;
                payload.putString("opaque","caller changed");
                for(int requested=0;requested<=4;requested++) {
                    var result=r.read(requested); boolean readable=physical>=Math.max(1,requested) && offered<=requested;
                    require((result!=null)==readable,"read physical/data-tier mismatch");
                    if(result!=null) { require(!result.getString("opaque").equals("caller changed"),"write input aliased");result.putString("opaque","reader changed"); }
                }
                require(!r.read(offered).getString("opaque").equals("reader changed"),"read output aliased");
            }
        }
        r.replace(0,ItemStack.EMPTY);
        var supplied=media(32004);supplied.setCount(3);
        var remainder=r.inventory().insertItem(0,supplied,false);
        require(remainder.getCount()==2 && supplied.getCount()==3 && r.stack(0).getCount()==1,"single physical slot/count ownership");
        supplied.setCount(1);require(r.stack(0).getCount()==1,"insert input alias");
        for(Direction side:Direction.values()) {
            var port=h.getLevel().getCapability(Gt6MachineCapabilities.USB_DATA,host.getBlockPos(),side);
            require(port!=null && port.write(1,data(side.getName())),"sided registered opaque port missing");
            require(port.read(1).getString("opaque").equals(side.getName()),"side changed selected record");
        }
        require(!r.write(-1,data("bad")) && !r.write(5,data("bad")),"invalid tier accepted");
        h.succeed();
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void diskRecordsAreIndependentAndClearPreservesUnrelatedComponents(GameTestHelper h) {
        var host=place(h,true);var r=host.usbSwitch();require(r.slots()==1,"HDD is not one physical slot");
        var disk=media(32024);disk.set(DataComponents.CUSTOM_NAME,Component.literal("kept name"));
        var unrelated=data("unrelated");disk.set(DataComponents.CUSTOM_DATA,CustomData.of(unrelated));
        r.replace(0,disk);
        for(int i=0;i<16;i++) { r.setMode(i);require(r.read(4)==null,"missing disk record was empty-present");require(r.write(3,data("record"+i)),"disk write refused"); }
        for(int i=0;i<16;i++) { r.setMode(i);require(r.read(3).getString("opaque").equals("record"+i),"disk records alias"); }
        r.setMode(7);var blank=media(32001);require(r.copyHeld(blank),"blank held stick failed to clear disk record");
        require(r.read(4)==null,"cleared disk record still present");r.setMode(8);require(r.read(4)!=null,"clear affected adjacent disk record");
        for(int i=0;i<16;i++) { r.setMode(i);require(r.write(0,new CompoundTag()),"empty clear refused"); }
        require(UsbMedia.tag(r.stack(0)).equals(unrelated),"clear changed unrelated custom data or retained empty drive envelope");
        require(r.stack(0).get(DataComponents.CUSTOM_NAME).equals(disk.get(DataComponents.CUSTOM_NAME)),"clear changed item components");
        h.succeed();
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void stickAbsentVersusEmptyAndHeldCopyNeverConsumesSource(GameTestHelper h) {
        var host=place(h,false);var r=host.usbSwitch();r.replace(0,media(32004));
        require(r.read(1)==null,"blank untagged stick is not unavailable");
        var tagged=media(32004);tagged.set(DataComponents.CUSTOM_DATA,CustomData.of(data("unrelated")));r.replace(0,tagged);
        require(r.read(1)!=null && r.read(1).isEmpty(),"tagged data-absent stick must return empty present compound");
        var source=UsbMedia.write(media(32003),false,0,3,data("blueprint is opaque"));var before=source.copy();
        require(r.copyHeld(source) && ItemStack.matches(source,before),"held copy consumed or mutated source");
        require(r.read(2)==null && r.read(3).getString("opaque").equals("blueprint is opaque"),"held data tier lost");
        r.setMode(1);r.replace(1,media(32001));require(!r.copyHeld(source),"low physical-tier target accepted data");
        require(ItemStack.matches(source,before),"refused copy mutated held source");
        h.succeed();
    }
    private static final class CountingChest extends ChestBlockEntity {
        int changes;
        CountingChest(BlockPos pos,BlockState state) { super(pos,state); }
        @Override public void setChanged() { changes++; super.setChanged(); }
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void selectorOnlyNotifiesCompatibleCabledNeighborsOnce(GameTestHelper h) {
        var host=place(h,false);var r=host.usbSwitch();r.replace(0,media(32004));
        var neighbors=new java.util.ArrayList<CountingChest>();
        for(Direction side:Direction.values()) {
            var pos=host.getBlockPos().relative(side);h.getLevel().setBlockAndUpdate(pos,Blocks.CHEST.defaultBlockState());
            var chest=new CountingChest(pos,Blocks.CHEST.defaultBlockState());h.getLevel().setBlockEntity(chest);
            var cable=media(32011);var tag=new CompoundTag();tag.putByte(UsbMedia.DIRECTION,(byte)side.getOpposite().get3DDataValue());
            cable.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));chest.setItem(0,cable);chest.setItem(1,cable.copy());
            neighbors.add(chest);
        }
        neighbors.forEach(c->c.changes=0);r.setMode(1);
        for(var c:neighbors) require(c.changes==1,"mode did not notify each eligible inventory exactly once");
        r.setMode(1);for(var c:neighbors) require(c.changes==1,"same mode notified inventory");
        r.replace(1,media(32004));r.write(1,data("write"));for(var c:neighbors) require(c.changes==1,"medium/data mutation invented cable invalidation");
        var bad=neighbors.getFirst();var badCable=media(32011);var wrong=new CompoundTag();wrong.putByte(UsbMedia.DIRECTION,(byte)Direction.EAST.get3DDataValue());badCable.set(DataComponents.CUSTOM_DATA,CustomData.of(wrong));
        bad.setItem(0,badCable);bad.setItem(1,ItemStack.EMPTY);bad.changes=0;r.setMode(2);require(bad.changes==0,"wrong-direction cable notified");
        for(int wildcard=6;wildcard<=7;wildcard++) {
            wrong.putByte(UsbMedia.DIRECTION,(byte)wildcard);badCable.set(DataComponents.CUSTOM_DATA,CustomData.of(wrong));bad.setItem(0,badCable.copy());bad.changes=0;
            r.setMode(wildcard);require(bad.changes==1,"source SIDES_EQUAL wildcard direction lost");
        }
        h.succeed();
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void worldReloadNewOwnerCachedHandlesAndPassiveTick(GameTestHelper h) {
        var old=place(h,true);var r=old.usbSwitch();r.replace(0,media(32024));r.setMode(12);r.write(2,data("restart"));
        var saved=save(h,old);var cached=r.inventory();var expected=saved.copy();
        // New BE at the same loaded position: old handles must not mutate either owner.
        var restored=new MachineBlockEntity(old.getType(),old.getBlockPos(),old.getBlockState(),old.entry());
        restored.loadAdditional(saved,h.getLevel().registryAccess());h.getLevel().setBlockEntity(restored);
        require(!r.live() && !r.write(0,data("stale")) && cached.extractItem(0,1,false).isEmpty(),"stale owner handle remained live");
        require(restored.usbSwitch().mode()==12 && restored.usbSwitch().read(2).getString("opaque").equals("restart"),"new BE reload lost mode/data");
        require(save(h,restored).equals(expected),"reload changed supported owner");
        tick(h,restored);var energy=restored.energyState();var chunk=h.getLevel().getChunkAt(restored.getBlockPos());boolean unsaved=chunk.isUnsaved();
        try {
            chunk.setUnsaved(false);for(int i=0;i<100;i++) tick(h,restored);
            require(!chunk.isUnsaved(),"idle passive switch dirtied chunk");
            require(energy.equals(restored.energyState()) && restored.lastEmittedUnits()==0,"USB generated energy");
            for(Direction side:Direction.values()) require(restored.nativeEnergyHandler(side)==null && restored.fluidHandler(side)==null,"USB exposed non-source resource port");
        } finally { if(unsaved)chunk.setUnsaved(true); }
        restored.onChunkUnloaded();require(!restored.usbSwitch().live() && restored.usbSwitch().read(2)==null,"unloaded owner retained data access");
        h.succeed();
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void wholeOwnerMalformedFutureAndOldPaidShellSurviveRecovery(GameTestHelper h) {
        var host=place(h,false);host.usbSwitch().replace(3,media(32003));host.usbSwitch().setMode(3);host.usbSwitch().write(2,data("paid"));var good=save(h,host);
        for(int kind=0;kind<6;kind++) {
            var bad=good.copy();var root=bad.getCompound("gt6modern_machine");
            if(kind==0)root.putInt("schema_version",99);
            if(kind==1)bad.put("gt6modern_machine",IntTag.valueOf(7));
            if(kind==2)root.put("old_generic_inventory",data("paid stack"));
            if(kind==3)root.getCompound("usb_switch").putInt("mode",3);
            if(kind==4)root.getCompound("covers").putString("future_paid_cover","preserve");
            if(kind==5){root.remove("usb_switch");root.put("energy",data("old generic payload"));}
            var raw=bad.get("gt6modern_machine").copy();host.loadAdditional(bad,h.getLevel().registryAccess());
            require(host.usbSwitch().unreadable() && host.usbSwitch().read(0)==null && !host.usbSwitch().write(0,null),"unsupported whole owner activated");
            require(host.itemHandler(null)==null,"unsupported owner exposed items");tick(h,host);
            require(raw.equals(save(h,host).get("gt6modern_machine")),"opaque owner normalized or lost");
            var drops=Block.getDrops(host.getBlockState(),h.getLevel(),host.getBlockPos(),host);
            require(drops.size()==1,"opaque recovery self-drop missing, kind="+kind);
            var block=(UsbSwitchBlock)host.getBlockState().getBlock();
            require(drops.getFirst().is(block.asItem()) && drops.getFirst().getCount()==1,
                "opaque recovery must export exactly its own shell, kind="+kind);
            require(raw.equals(UsbMedia.tag(drops.getFirst()).get("gt6modern:usb_switch_recovery")),
                "opaque recovery loot omitted whole raw owner, kind="+kind);
            require(raw.equals(save(h,host).get("gt6modern_machine")),"loot preview mutated opaque owner");
            require(!block.canHarvestBlock(host.getBlockState(),h.getLevel(),host.getBlockPos(),null),
                "recovery loot opened ordinary harvest");
            require(!block.onDestroyedByPlayer(host.getBlockState(),h.getLevel(),host.getBlockPos(),null,true,
                h.getLevel().getFluidState(host.getBlockPos())),"recovery loot opened player destruction");
            require(!block.canEntityDestroy(host.getBlockState(),h.getLevel(),host.getBlockPos(),null),
                "recovery loot opened entity destruction");
            block.onBlockExploded(host.getBlockState(),h.getLevel(),host.getBlockPos(),null);
            require(h.getLevel().getBlockEntity(host.getBlockPos())==host
                && raw.equals(save(h,host).get("gt6modern_machine")),"destructive callback lost opaque owner");
            h.getLevel().removeBlock(host.getBlockPos(),false);host=place(h,false);
            block.setPlacedBy(h.getLevel(),host.getBlockPos(),host.getBlockState(),null,drops.getFirst());
            require(raw.equals(save(h,host).get("gt6modern_machine")),"opaque raw lost on actual loot-placement boundary");
            host.loadAdditional(good,h.getLevel().registryAccess());require(host.usbSwitch().read(2).getString("opaque").equals("paid"),"supported replacement did not restore authority");
        }
        var drops=host.usbSwitch().takeContentsForRemoval();require(drops.size()==1 && drops.getFirst().getCount()==1,"normal content drop lost medium");
        require(host.usbSwitch().takeContentsForRemoval().isEmpty(),"repeat removal duplicated medium");h.succeed();
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void malformedAndFutureMediaCannotBeOverwritten(GameTestHelper h) {
        var host=place(h,true);var r=host.usbSwitch();
        for(int kind=0;kind<4;kind++) {
            var disk=media(32024);var root=new CompoundTag();root.putInt(UsbMedia.SCHEMA,1);
            if(kind==0)root.putInt(UsbMedia.SCHEMA,99);
            if(kind==1)root.putString(UsbMedia.DRIVE,"malformed paid state");
            if(kind==2){var records=new CompoundTag();records.putInt(UsbMedia.TIER+"0",1);root.put(UsbMedia.DRIVE,records);}
            if(kind==3)root.putString("gt.usb.future","keep");
            disk.set(DataComponents.CUSTOM_DATA,CustomData.of(root));r.replace(0,disk);
            require(r.read(4)==null && !r.write(0,null),"unknown media overwritten");require(ItemStack.matches(r.stack(0),disk),"unknown media changed");
        }
        h.succeed();
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void actualSelectorCoverTicksPersistModeAndRemovalResetsOnlyOnce(GameTestHelper h) {
        var host=place(h,false);var r=host.usbSwitch();
        var definition=org.gt6modern.neoforge.attachment.Gt6Attachments.CATALOG.entries().stream()
            .filter(e->e.legacyClass().equals("CoverSelectorTag")).findFirst().orElseThrow();
        var cover=org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(definition.id()).defaultAttachment();
        cover=cover.withState(cover.state().with("mode","9"));
        host.installCover(Direction.UP,cover);tick(h,host);
        require(host.attachmentMode()==9,"actual selector pre-tick did not command USB leaf");
        r.replace(9,media(32004));r.write(2,data("selected"));var saved=save(h,host);
        var fresh=new MachineBlockEntity(host.getType(),host.getBlockPos(),host.getBlockState(),host.entry());
        fresh.loadAdditional(saved,h.getLevel().registryAccess());h.getLevel().setBlockEntity(fresh);tick(h,fresh);
        require(fresh.usbSwitch().mode()==9 && fresh.usbSwitch().read(2)!=null,"selector plus medium did not restart together");
        fresh.removeCover(Direction.UP);tick(h,fresh);require(fresh.usbSwitch().mode()==0,"selector removal did not reset source mode");
        fresh.usbSwitch().setMode(4);tick(h,fresh);require(fresh.usbSwitch().mode()==4,"selector removal replayed after consumption");
        h.succeed();
    }
    private static ServerPlayer player(GameTestHelper h,MachineBlockEntity host) {
        var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),"usb-menu-player"),false);
        var p=new ServerPlayer(h.getLevel().getServer(),h.getLevel(),cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);new EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection,p,cookie);p.setGameMode(GameType.SURVIVAL);
        p.setPos(Vec3.atCenterOf(host.getBlockPos()));return p;
    }
    @GameTest(template=TEMPLATE,batch=BATCH)
    public static void physicalMenuShiftClickReplayCloseAndDeniedPlayer(GameTestHelper h) {
        var host=place(h,false);var player=player(h,host);
        try {
            var pos=host.getBlockPos();var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
            host.getBlockState().useWithoutItem(h.getLevel(),player,hit);
            require(player.containerMenu instanceof UsbSwitchMenu,"ordinary click did not open source GUI");
            var menu=(UsbSwitchMenu)player.containerMenu;require(menu.slots.size()==52,"USB menu slot count");
            for(int i=0;i<16;i++) require(menu.getSlot(i).x==53+i%4*18 && menu.getSlot(i).y==8+i/4*18,"source USB grid mismatch");
            player.getInventory().setItem(0,media(32004).copyWithCount(3));menu.clicked(43,0,ClickType.QUICK_MOVE,player);
            require(host.usbSwitch().stack(0).getCount()==1 && host.usbSwitch().stack(1).getCount()==1 && host.usbSwitch().stack(2).getCount()==1,"shift did not split physical one-item slots");
            menu.clicked(43,0,ClickType.QUICK_MOVE,player);require(host.usbSwitch().stack(3).isEmpty(),"replayed transfer duplicated item");
            var held=UsbMedia.write(media(32003),false,0,2,data("clicked"));player.setItemInHand(InteractionHand.MAIN_HAND,held);
            ((UsbSwitchBlock)host.getBlockState().getBlock()).useItemOn(held,host.getBlockState(),h.getLevel(),pos,player,InteractionHand.MAIN_HAND,hit);
            require(host.usbSwitch().read(2).getString("opaque").equals("clicked") && held.getCount()==1,"held click did not copy once");
            player.setGameMode(GameType.SPECTATOR);menu.clicked(0,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"denied player extracted media");
            player.setGameMode(GameType.SURVIVAL);player.closeContainer();menu.quickMoveStack(player,0);require(!host.usbSwitch().stack(0).isEmpty(),"closed menu retained mutation authority");
        } finally {
            player.closeContainer();player.connection.onDisconnect(new DisconnectionDetails(Component.literal("USB fixture complete")));
        }
        h.succeed();
    }
}
