// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PressureValveWorldGameTests.*;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.gas;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.tank;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native lifecycle and paid survival tools. Embedded players are not independent TCP evidence. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04PressureValveLifecycleGameTests {
    private B04PressureValveLifecycleGameTests() { }
    static int owned(net.minecraft.server.level.ServerPlayer actor) {
        return B04PumpCoverLifecycleGameTests.owned(actor,cover(2000));
    }
    static List<BlockEntity> pair(Fixture f) {
        var owners=new ArrayList<BlockEntity>();
        for(String id:List.of(BRONZE,CATALOG)) {
            var owner=place(f,f.origin.offset(owners.size()*4,0,0),id);installValve(f.actor,owner,Direction.WEST,cover(2000));stop(f,owner);owners.add(owner);
        }
        return owners;
    }
    static Probe disconnect(GameTestHelper h,Fixture f,List<BlockEntity> owners) {
        return new Probe(h,1,tick->owners.forEach(o->signal(f,o,true)),tick->{
            for(var owner:owners)require(PressureValveCoverHosts.disconnected(owner,Direction.WEST),"natural post records durable mask");
        });
    }
    static void click(Fixture f,BlockEntity owner,Direction side,ItemStack tool) {
        f.actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0,0,1.5));f.actor.setItemInHand(InteractionHand.MAIN_HAND,tool);valveUse(f.actor,owner.getBlockPos(),side);
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=100,batch="b04_pressure_valve")
    public static void b04valve_six_real_shape_hits_first_install_last_removal_and_historical_wrench(GameTestHelper h) {
        String catalog=org.gt6modern.core.transport.CompleteTransportCatalog.loadDefault()
            .entries(org.gt6modern.core.transport.TransportKind.FLUID_PIPE).stream()
            .filter(e->e.channelCount()==1&&e.diameterPixels()==8).findFirst().orElseThrow().id().toString();
        try(Fixture f=new Fixture(h)) {
            for(String id:List.of(BRONZE,catalog))for(Direction face:Direction.values()) {
                f.set(f.origin,Blocks.AIR.defaultBlockState());var owner=place(f,f.origin,id);
                var naked=shapeHit(f.actor,f.origin,face);var local=naked.getLocation().subtract(Vec3.atLowerCornerOf(f.origin));
                double coordinate=face.getAxis().choose(local.x,local.y,local.z);
                double expected=face.getAxisDirection()==Direction.AxisDirection.POSITIVE?.75:.25;
                require(Math.abs(coordinate-expected)<1e-6,"six real bare 8px pipe hits are .25/.75, never fabricated cube faces");
                installValve(f.actor,owner,face,cover(2000));
                var covered=shapeHit(f.actor,f.origin,face).getLocation().subtract(Vec3.atLowerCornerOf(f.origin));
                require(Math.abs(face.getAxis().choose(covered.x,covered.y,covered.z)
                    -(face.getAxisDirection()==Direction.AxisDirection.POSITIVE?1:0))<1e-6,"installed cover exposes actual full-cube selection");
                var wrench=tool("wrench");var before=wrench.copy();click(f,owner,face,wrench);
                assertWork(before,f.actor.getMainHandItem(),"wrench",10000);require(PressureValveCoverHosts.disconnected(owner,face),"real installed host wrench creates historical bit");
                var crowbar=tool("crowbar");before=crowbar.copy();int count=owned(f.actor);click(f,owner,face,crowbar);
                assertWork(before,f.actor.getMainHandItem(),"crowbar",10000);require(owned(f.actor)==count+1&&!PressureValveCoverHosts.hasValve(owner,face),"last paid cover removed exactly once");
                var bareAgain=shapeHit(f.actor,f.origin,face).getLocation().subtract(Vec3.atLowerCornerOf(f.origin));
                require(Math.abs(face.getAxis().choose(bareAgain.x,bareAgain.y,bareAgain.z)-expected)<1e-6,"last removal restores actual narrow selection");
                wrench=tool("wrench");before=wrench.copy();click(f,owner,face,wrench);assertWork(before,f.actor.getMainHandItem(),"wrench",10000);
                require(!PressureValveCoverHosts.disconnected(owner,face),"historical wrench accepts shape-derived .25/.75 hit");
            }
        }
        h.succeed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_crowbar_returns_one_but_only_paid_host_wrench_reconnects(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=pair(f);
        for(var owner:owners)installValve(f.actor,owner,Direction.EAST,cover(2000));
        var readiness=valveReady(owners);Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked)
          .thenExecute(()->probe[0]=disconnect(h,f,owners)).thenWaitUntil(()->probe[0].await()).thenExecute(()->{
            for(var owner:owners) {
                var crowbar=tool("crowbar");var before=crowbar.copy();int prior=owned(f.actor);
                click(f,owner,Direction.WEST,crowbar);assertWork(before,f.actor.getMainHandItem(),"crowbar",10000);
                require(!PressureValveCoverHosts.hasValve(owner,Direction.WEST)&&owned(f.actor)==prior+1,"exact paid removal and return");
                require(PressureValveCoverHosts.disconnected(owner,Direction.WEST),"cover removal retains historical disconnection");
                valveUse(f.actor,owner.getBlockPos(),Direction.WEST);assertWork(before,f.actor.getMainHandItem(),"crowbar",10000);require(owned(f.actor)==prior+1,"repeated crowbar cannot duplicate");
                var worn=B04ConveyorCoverLifecycleGameTests.worn("wrench",99);var wornBefore=worn.copy();click(f,owner,Direction.WEST,worn);
                require(ItemStack.matches(wornBefore,f.actor.getMainHandItem())&&PressureValveCoverHosts.disconnected(owner,Direction.WEST),"insufficient wrench rejects mask/payment atomically");
                var wrench=tool("wrench");before=wrench.copy();click(f,owner,Direction.WEST,wrench);
                assertWork(before,f.actor.getMainHandItem(),"wrench",10000);require(!PressureValveCoverHosts.disconnected(owner,Direction.WEST),"actual host wrench clears only selected historical face");
                require(PressureValveCoverHosts.disconnected(owner,Direction.EAST)&&PressureValveCoverHosts.hasValve(owner,Direction.EAST),"other naturally disconnected face and its paid cover remain unchanged");
                require(B04PumpCoverAcquisitionGameTests.fluid(f.level,owner.getBlockPos(),Direction.WEST)
                    .fill(gas("air",1),IFluidHandler.FluidAction.EXECUTE)==1,"historical public face really reopens after paid reconnection");
            }
          }).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_denied_distance_spectator_hit_and_tools_do_not_mutate_paid_state(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=pair(f);var readiness=valveReady(owners);Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked)
          .thenExecute(()->probe[0]=disconnect(h,f,owners)).thenWaitUntil(()->probe[0].await()).thenExecute(()->{
            for(var owner:owners) {
                var beforeState=owner.saveWithoutMetadata(f.level.registryAccess());
                for(int denial=0;denial<4;denial++) {
                    var tool=denial==3?B04ConveyorCoverLifecycleGameTests.worn("crowbar",99):tool("crowbar");var before=tool.copy();
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND,tool);f.actor.setGameMode(denial==0?GameType.SPECTATOR:GameType.SURVIVAL);
                    f.actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0,0,denial==1?30:1.5));
                    if(denial==2)f.actor.gameMode.useItemOn(f.actor,f.level,tool,InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(owner.getBlockPos()).add(30,0,0),Direction.WEST,owner.getBlockPos(),false));
                    else valveUse(f.actor,owner.getBlockPos(),Direction.WEST);
                    require(ItemStack.matches(before,f.actor.getMainHandItem())&&beforeState.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"denied survival action keeps mask,cover,fluid,payment "+denial);
                }
                f.actor.setGameMode(GameType.SURVIVAL);
            }
          }).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_save_roundtrip_partial_update_and_old_complete_mask_semantics(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=pair(f);var readiness=valveReady(owners);Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked)
          .thenExecute(()->probe[0]=disconnect(h,f,owners)).thenWaitUntil(()->probe[0].await()).thenExecute(()->{
            for(var old:owners) {
                var saved=old.saveWithoutMetadata(f.level.registryAccess());var owner=replace(f,old,saved);
                require(PressureValveCoverHosts.disconnected(owner,Direction.WEST)&&PressureValveCoverHosts.hasValve(owner,Direction.WEST),"full codec retains paid cover and durable mask");
                require(PressureValveCoverHosts.age(owner)==0,"local age never persisted");
                owner.loadWithComponents(new CompoundTag(),f.level.registryAccess());
                require(PressureValveCoverHosts.disconnected(owner,Direction.WEST),"unrelated partial update does not reset mask");
                var legacy=saved.copy();legacy.getCompound(payload(owner)).remove(MASK);owner.loadWithComponents(legacy,f.level.registryAccess());
                require(!PressureValveCoverHosts.disconnected(owner,Direction.WEST)&&!PressureValveCoverHosts.unreadable(owner),"old complete pipe without new field reads mask zero");
                owner.loadWithComponents(saved,f.level.registryAccess());require(PressureValveCoverHosts.disconnected(owner,Direction.WEST),"valid full snapshot restores exact state");
                require(!PressureValveCoverHosts.disconnected(owner,Direction.EAST),"unrelated original face remains unchanged");
            }
          }).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_future_bad_mask_lossless_cached_io_tools_and_atomic_full_recovery(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=pair(f);var readiness=ready(owners);
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            for(var owner:owners) {
                var gas=gas("air",1);var component=new CompoundTag();component.putString("origin","original paid native quarantine inventory");
                gas.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(component));
                owner.setComponents(net.minecraft.core.component.DataComponentMap.builder()
                    .set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("original Valve owner component")).build());
                owner.getPersistentData().putString("valve_owner_marker","original owner persistent data");
                seed(owner,gas,17);var cached=tank(owner);var valid=owner.saveWithoutMetadata(f.level.registryAccess());
                var paid=((SideAttachmentHost)owner).attachments().savePersistent();
                var future=new CompoundTag();future.putInt("schema_version",999);future.putInt("mask",16);future.putString("future_payload","retain me");
                var badMask=new CompoundTag();badMask.putInt("schema_version",1);badMask.putInt("mask",64);
                for(Tag raw:List.of(future,badMask,StringTag.valueOf("future mask encoding"),IntTag.valueOf(-1))) {
                    var bad=valid.copy();bad.getCompound(payload(owner)).put(MASK,raw.copy());
                    var unknown=new CompoundTag();unknown.putString("future_owner_field","whole snapshot, not just mask");bad.put("unknown_valve_owner",unknown);
                    if(raw instanceof StringTag) {
                        // An opaque future envelope need not have independently readable current cover/fluid fields.
                        bad.getCompound("gt6modern_attachments").putInt("schema_version",987);
                        var fluidRecord=bad.getCompound(payload(owner));
                        if(owner instanceof org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity)fluidRecord.getCompound("tank").putString("amount_mb","future amount encoding");
                        else fluidRecord.getList("channels",Tag.TAG_COMPOUND).getCompound(0).getCompound("tank").putString("amount_mb","future amount encoding");
                    }
                    var detached=owner.getType().create(owner.getBlockPos(),owner.getBlockState());
                    require(detached!=null&&detached.getClass()==owner.getClass()&&detached.getLevel()==null,
                        "fresh same-type owner stays detached and unregistered");
                    detached.loadWithComponents(bad,f.level.registryAccess());
                    require(PressureValveCoverHosts.unreadable(detached)&&bad.equals(detached.saveWithoutMetadata(f.level.registryAccess())),
                        "first-load opaque snapshot preserves whole raw owner components and persistent data without an older live projection");
                    owner.loadWithComponents(bad,f.level.registryAccess());
                    require(PressureValveCoverHosts.unreadable(owner),"unrecognized mask quarantines owner");
                    require(bad.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"future whole-owner raw NBT retained losslessly");
                    var quarantined=owner.saveWithoutMetadata(f.level.registryAccess());
                    var badCovers=valid.copy();badCovers.getCompound("gt6modern_attachments").putInt("schema_version",999);
                    var candidatePipe=badCovers.getCompound(payload(owner));
                    if(owner instanceof org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity)candidatePipe.getCompound("tank").putLong("amount_mb",3);
                    else candidatePipe.getList("channels",Tag.TAG_COMPOUND).getCompound(0).getCompound("tank").putLong("amount_mb",3);
                    var badPipe=valid.copy();
                    if(owner instanceof org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity)badPipe.getCompound(payload(owner)).remove("tank");
                    else badPipe.getCompound(payload(owner)).remove("channels");
                    badPipe.getCompound("gt6modern_attachments").put("sides",new net.minecraft.nbt.ListTag());
                    var missingPipe=valid.copy();missingPipe.remove(payload(owner));
                    var missingCovers=valid.copy();missingCovers.remove("gt6modern_attachments");
                    var candidates=new ArrayList<CompoundTag>(List.of(badCovers,badPipe,missingPipe,missingCovers,new CompoundTag()));
                    if(owner instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity) {
                        var missingTransport=valid.copy();missingTransport.remove("gt6modern_transport");candidates.add(missingTransport);
                    }
                    for(var rejected:candidates) {
                        owner.loadWithComponents(rejected,f.level.registryAccess());
                        require(PressureValveCoverHosts.unreadable(owner)&&quarantined.equals(owner.saveWithoutMetadata(f.level.registryAccess())),
                            "rejected complete/partial recovery leaves whole raw, exact original fluid/components and mask unchanged");
                        require(paid.equals(((SideAttachmentHost)owner).attachments().savePersistent()),"detached failed recovery never partially mutates live paid covers");
                        require(cached.fill(gas,IFluidHandler.FluidAction.EXECUTE)==0&&cached.drain(1,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"cached IO remains quarantined after every rejected recovery");
                    }
                    var tool=tool("crowbar");var before=tool.copy();click(f,owner,Direction.WEST,tool);
                    require(ItemStack.matches(before,f.actor.getMainHandItem())&&paid.equals(((SideAttachmentHost)owner).attachments().savePersistent()),"unknown-state tools cannot discard future paid data");
                    f.actor.gameMode.destroyBlock(owner.getBlockPos());require(f.level.getBlockEntity(owner.getBlockPos())==owner,"survival break guard retains unknown state");
                    require(quarantined.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"tool/break denial preserves complete opaque snapshot");
                    owner.loadWithComponents(valid,f.level.registryAccess());
                    require(!PressureValveCoverHosts.unreadable(owner)&&stored(owner)==17&&valid.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"valid complete snapshot restores exact paid covers, fluids and components atomically");
                    require(cached.fill(gas,IFluidHandler.FluidAction.SIMULATE)==1&&cached.drain(gas.copyWithAmount(1),IFluidHandler.FluidAction.SIMULATE).getAmount()==1,"existing cached handler reopens only after successful full restore");
                }
            }
          }).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_first_partial_future_mask_retains_prior_complete_owner_and_unknown_fields(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=pair(f);var readiness=ready(owners);
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            for(var owner:owners) {
                var identity=gas("air",1);var fluidData=new CompoundTag();fluidData.putString("origin","before first partial update");
                identity.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(fluidData));
                owner.setComponents(net.minecraft.core.component.DataComponentMap.builder().set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    net.minecraft.network.chat.Component.literal("existing owner before partial quarantine")).build());
                owner.getPersistentData().putString("original_engine","must survive first partial quarantine");
                seed(owner,identity,17);var cached=tank(owner);var original=owner.saveWithoutMetadata(f.level.registryAccess());
                var originalComponents=owner.components();var originalEngine=owner.getPersistentData().copy();
                var paid=((SideAttachmentHost)owner).attachments().savePersistent();
                var partial=new CompoundTag();var partialPipe=new CompoundTag();
                partialPipe.putString(MASK,"future partial mask format");partialPipe.putString("future_pipe_field","retain incoming unknown pipe field");partial.put(payload(owner),partialPipe);
                partial.putString("future_owner_field","retain incoming unknown owner field");
                var expected=original.copy();expected.getCompound(payload(owner)).put(MASK,partialPipe.get(MASK).copy());
                expected.getCompound(payload(owner)).putString("future_pipe_field",partialPipe.getString("future_pipe_field"));
                expected.putString("future_owner_field",partial.getString("future_owner_field"));
                owner.loadWithComponents(partial,f.level.registryAccess());
                require(PressureValveCoverHosts.unreadable(owner)&&expected.equals(owner.saveWithoutMetadata(f.level.registryAccess())),
                    "FIRST partial bad mask retains prior complete 17mB/tank/fluid components/paid covers/owner data and incoming unknown fields");
                require(expected.get("components").equals(original.get("components"))&&owner.getPersistentData().equals(originalEngine)
                    &&paid.equals(((SideAttachmentHost)owner).attachments().savePersistent()),"first opaque partial preserves complete owner components plus existing live engine and paid covers");
                require(cached.fill(identity,IFluidHandler.FluidAction.EXECUTE)==0&&cached.drain(identity,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"old cached IO closes immediately on first partial malformed mask");
                owner.loadWithComponents(new CompoundTag(),f.level.registryAccess());
                require(expected.equals(owner.saveWithoutMetadata(f.level.registryAccess()))&&PressureValveCoverHosts.unreadable(owner),"later empty partial cannot release first quarantine");
                owner.loadWithComponents(original,f.level.registryAccess());
                require(!PressureValveCoverHosts.unreadable(owner)&&stored(owner)==17&&original.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"original complete valid owner recovers full retained inventory without loss");
                require(cached.drain(identity,IFluidHandler.FluidAction.SIMULATE).getAmount()==1,"cached identity-aware IO reopens only after complete recovery");
            }
        }).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_open_owned_session_blocks_full_recovery_before_live_engine_mutation(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=pair(f);var readiness=ready(owners);
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            for(var owner:owners) {
                var identity=gas("air",1);var data=new CompoundTag();data.putString("origin","real original session identity");
                identity.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(data));
                owner.setComponents(net.minecraft.core.component.DataComponentMap.builder().set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    net.minecraft.network.chat.Component.literal("owner with an outstanding typed debit")).build());
                owner.getPersistentData().putString("engine_marker","original live engine, never clear while session is open");
                seed(owner,identity,17);var cached=tank(owner);var original=owner.saveWithoutMetadata(f.level.registryAccess());
                var originalComponents=owner.components();var originalEngine=owner.getPersistentData().copy();var paid=((SideAttachmentHost)owner).attachments().savePersistent();
                var recovery=original.copy();recovery.getCompound("NeoForgeData").putString("engine_marker","authorized replacement engine after session closes");
                try(var source=PressureValveCoverHosts.source(owner,Direction.WEST)) {
                    require(source!=null,"open genuine owned transfer session on current placed owner");
                    var borrowed=source.drain(identity.copyWithAmount(7),IFluidHandler.FluidAction.EXECUTE);
                    require(borrowed.getAmount()==7&&net.neoforged.neoforge.fluids.FluidStack.isSameFluidSameComponents(identity,borrowed)&&stored(owner)==10,
                        "actual typed seven-unit debit leaves ten in original tank");
                    var bad=owner.saveWithoutMetadata(f.level.registryAccess());bad.getCompound(payload(owner)).putString(MASK,"future while owned session is open");
                    owner.loadWithComponents(bad,f.level.registryAccess());require(PressureValveCoverHosts.unreadable(owner),"bad mask quarantines with old session still open");
                    var opaque=owner.saveWithoutMetadata(f.level.registryAccess());owner.loadWithComponents(recovery,f.level.registryAccess());
                    // Vanilla loadWithComponents parses the supplied original components after loadAdditional.
                    // Check this projection before opaque save serialization intentionally hides that projection.
                    require(owner.components().equals(originalComponents)&&owner.getPersistentData().equals(originalEngine)
                        &&paid.equals(((SideAttachmentHost)owner).attachments().savePersistent()),"busy recovery leaves live persistent engine and paid covers unchanged; vanilla original components remain exact");
                    require(PressureValveCoverHosts.unreadable(owner)&&opaque.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"otherwise valid complete recovery is rejected while original session is open");
                    require(cached.fill(identity,IFluidHandler.FluidAction.EXECUTE)==0&&cached.drain(identity,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"cached IO stays closed after busy recovery rejection");
                    source.restoreExactly(borrowed); // Quarantine denies new debits, never repayment to this original exclusive session.
                    require(source.drain(identity,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"repayment does not reopen new debits through quarantined source");
                    require(opaque.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"typed repayment cannot silently replace opaque save envelope");
                }
                owner.loadWithComponents(recovery,f.level.registryAccess());
                require(!PressureValveCoverHosts.unreadable(owner)&&stored(owner)==17&&recovery.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"same full valid recovery succeeds after original session closes");
                require(owner.getPersistentData().getString("engine_marker").equals("authorized replacement engine after session closes")
                    &&owner.components().equals(originalComponents)&&paid.equals(((SideAttachmentHost)owner).attachments().savePersistent()),"successful recovery applies requested engine while preserving exact paid components/covers");
                require(cached.drain(identity.copyWithAmount(17),IFluidHandler.FluidAction.SIMULATE).getAmount()==17,"all original typed inventory visible after closed-session recovery");
            }
        }).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_cached_owner_replacement_cannot_debit_new_pipe(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=pair(f);var readiness=ready(owners);
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            for(var old:owners) {
                seed(old,gas("air",1),31);var cached=tank(old);var source=PressureValveCoverHosts.source(old,Direction.WEST);
                require(source!=null,"genuine old owned session");var identity=source.getFluidInTank(0);var borrowed=source.drain(identity.copyWithAmount(7),IFluidHandler.FluidAction.EXECUTE);
                require(borrowed.getAmount()==7,"actual old owner debit");
                var next=replace(f,old,old.saveWithoutMetadata(f.level.registryAccess()));
                require(cached.drain(1,IFluidHandler.FluidAction.EXECUTE).isEmpty()&&cached.fill(gas("air",1),IFluidHandler.FluidAction.EXECUTE)==0,"old public cache refuses after replacement");
                require(source.drain(identity,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"old session denies further debit");
                source.restoreExactly(borrowed);source.close();
                require(stored(next)==24,"rollback belongs to ORIGINAL session, never credits replacement");
                require(PressureValveCoverHosts.source(old,Direction.WEST)==null,"removed owner cannot open fresh session");
            }
          }).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=1800,batch="b04_pressure_valve_unload")
    public static void b04valve_physical_unload_retains_mask_no_catchup_and_stale_cache_closes(GameTestHelper h) {
        var f=new B04VentCoverWorldGameTests.NativeFixture(h,h.getLevel(),new BlockPos(993008,240,993008));
        var owner=f.place(f.base,CATALOG);installValve(f.actor,owner,Direction.WEST,cover(2000));B04VentCoverWorldGameTests.installStop(f.actor,owner,Direction.UP);
        var readiness=valveReady(List.of(owner));var cached=tank(owner);CompoundTag[] saved=new CompoundTag[1];BlockEntity[] restored=new BlockEntity[1];
        B04VentCoverWorldGameTests.Readiness[] again=new B04VentCoverWorldGameTests.Readiness[1];Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            probe[0]=new Probe(h,1,tick->{seed(owner,gas("air",1),19);B04VentCoverWorldGameTests.signal(f.level,owner,Direction.UP,true);},tick->require(PressureValveCoverHosts.disconnected(owner,Direction.WEST),"natural disconnect before save"));
        }).thenWaitUntil(()->probe[0].await()).thenExecute(()->B04VentCoverWorldGameTests.signal(f.level,owner,Direction.UP,false))
          .thenWaitUntil(()->require(((SideAttachmentHost)owner).attachments().hostState().stopped(),"controller stopped before physical eviction"))
          .thenExecute(()->{saved[0]=owner.saveWithoutMetadata(f.level.registryAccess());f.level.save(null,true,false);for(var owned:f.ownedChunks) f.level.getChunkSource().removeRegionTicket(f.ticket,owned,2,owned);})
          .thenWaitUntil(()->{var current=f.level.getChunkSource().getChunkNow(f.chunk.x,f.chunk.z);boolean removed=owner.isRemoved();require(current==null&&removed,"physical eviction pending: FULLnull="+(current==null)+" removed="+removed+" ownedChunks="+f.ownedChunks);})
          .thenExecuteFor(21,()->{
              require(f.level.getChunkSource().getChunkNow(f.chunk.x,f.chunk.z)==null,"observing old handlers must not force-load chunk");
              require(cached.fill(gas("air",1),IFluidHandler.FluidAction.EXECUTE)==0&&cached.drain(1,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"unloaded cached IO denies");
              require(PressureValveCoverHosts.source(owner,Direction.WEST)==null,"unloaded source denies without loading");
          }).thenExecute(()->{
              for(var owned:f.ownedChunks) f.level.getChunkSource().addRegionTicket(f.ticket,owned,2,owned);f.level.getChunk(f.chunk.x,f.chunk.z);restored[0]=f.level.getBlockEntity(f.base);
              require(restored[0]!=null&&restored[0]!=owner,"new disk-loaded owner");again[0]=ready(List.of(restored[0]));
          }).thenWaitUntil(()->again[0].visible()).thenExecute(()->again[0].drainEntityIo()).thenWaitUntil(()->again[0].ticked()).thenExecute(()->{
              require(stored(restored[0])==19&&PressureValveCoverHosts.disconnected(restored[0],Direction.WEST),"disk-loaded quantity and persistent bit survive no catchup");
              require(saved[0].getCompound("gt6modern_attachments").equals(restored[0].saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_attachments")),"paid covers survive physical reload");
          }).thenSucceed();
    }
}
