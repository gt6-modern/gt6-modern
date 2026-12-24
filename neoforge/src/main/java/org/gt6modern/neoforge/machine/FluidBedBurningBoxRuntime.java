// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.fuel.StarterFuelMaps;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CatalogFormVocabulary;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.FluidBedBurningBox;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** World adapter for fluid bed burning boxes. Only the pure box owns fluid and paid HU. */
final class FluidBedBurningBoxRuntime {
    final MachineBlockEntity host;
    final FluidBedBurningBox box;
    FluidBedBurningBoxFluidAccess session;
    private static final String EXTINGUISHER_TAG="gt.remaining";

    FluidBedBurningBoxRuntime(MachineBlockEntity host,int id){this.host=host;box=new FluidBedBurningBox(id);}
    boolean live(){
        var level=host.getLevel();
        if(!(level instanceof ServerLevel server)||host.isRemoved()||host.hasUnreadableSurvivalSteamState())return false;
        var pos=host.getBlockPos();
        var chunk=server.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        return chunk!=null&&chunk.getBlockEntities().get(pos)==host;
    }
    boolean allowsFluid(Direction side,FluidStack stack,boolean filling){
        if(side==null)return true;
        var attachment=AttachmentSide.parse(side.getName());
        return filling?host.attachments().allowsFluidFill(attachment,stack):host.attachments().allowsFluidDrain(attachment,stack);
    }
    IFluidHandler fluidHandler(Direction side){return live()?new FluidBedBurningBoxFluidAccess(this,side,false,false):null;}
    FluidBedBurningBoxFluidAccess transaction(Direction side,boolean tap){
        if(!live()||session!=null)return null;
        return session=new FluidBedBurningBoxFluidAccess(this,side,true,tap);
    }
    void tick(Level level){
        if(!live()||session!=null)return;
        var pos=host.getBlockPos();var mouth=pos.relative(host.facing());var before=box.snapshot();
        if(!before.burning()&&level.hasChunkAt(mouth)
            &&level.getBlockState(mouth).is(net.minecraft.tags.BlockTags.FIRE)&&level.random.nextInt(200)==0)box.ignite();
        var current=box.snapshot();
        if(current.burning()&&current.heat()-(current.heat()>=box.definition().rate()?box.definition().rate():0)<box.definition().rate()*2L){
            igniteBlock(level,mouth);
            for(Direction side:Direction.values())igniteBlock(level,mouth.relative(side));
        }
        boolean air=level.hasChunkAt(mouth)&&level.getBlockState(mouth).getCollisionShape(level,mouth).isEmpty()
            &&level.getFluidState(mouth).isEmpty();
        var result=box.tick(air);
        if(result.offeredHeat()>0){
            if(level.hasChunkAt(pos.above())&&host.attachments().accessPolicy(AttachmentSide.UP).allowsConnection()){
                var consumer=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos.above(),Direction.DOWN);
                if(consumer!=null&&consumer.acceptsEnergyType(StarterEnergyTypes.HEAT))
                    consumer.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,result.offeredHeat()),false);
            }
            if(level.random.nextInt(box.definition().efficiency())==0)
                igniteBlock(level,pos.offset(level.random.nextInt(5)-2,level.random.nextInt(4)-1,level.random.nextInt(5)-2));
        }
        if(!before.equals(box.snapshot()))host.setChanged();
    }
    private static void igniteBlock(Level level,BlockPos pos){
        if(!level.hasChunkAt(pos))return;
        var state=level.getBlockState(pos);
        if(state.is(Blocks.FIRE)||!state.getFluidState().isEmpty()
            ||!state.getCollisionShape(level,pos).isEmpty()&&!(state.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock))return;
        for(Direction side:Direction.values()){
            var other=pos.relative(side);
            if(state.isFlammable(level,pos,side)){
                level.setBlockAndUpdate(pos,Blocks.FIRE.defaultBlockState());return;
            }
            if(level.hasChunkAt(other)){
                var neighbor=level.getBlockState(other);
                if(neighbor.is(Blocks.CHEST)||neighbor.is(Blocks.TRAPPED_CHEST)||neighbor.isFlammable(level,other,side.getOpposite())){
                    level.setBlockAndUpdate(pos,Blocks.FIRE.defaultBlockState());return;
                }
            }
        }
    }
    float contactDamage(){return live()&&box.snapshot().burning()
        ?Math.min(10f,box.definition().rate()/10f):0;}
    ItemInteractionResult use(ItemStack held,Player player,InteractionHand hand,BlockHitResult hit){
        var level=host.getLevel();
        boolean front=hit.getDirection()==host.facing();
        int spray=sprayId(held);
        if(level==null)return ItemInteractionResult.FAIL;
        if(level.isClientSide)return held.isEmpty()?ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION:ItemInteractionResult.SUCCESS;
        if(!live()||session!=null||player.isSpectator()||!player.mayBuild()||player.level()!=level
            ||!level.mayInteract(player,host.getBlockPos())||!player.mayUseItemAt(host.getBlockPos(),hit.getDirection(),held))return ItemInteractionResult.FAIL;
        if(held.is(Items.FLINT_AND_STEEL)){
            if(!front)return ItemInteractionResult.FAIL;
            box.ignite();held.hurtAndBreak(1,player,net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
            host.setChanged();return ItemInteractionResult.SUCCESS;
        }
        if(spray==1998||spray==1999){
            if(!front||held.getCount()!=1)return ItemInteractionResult.FAIL;
            var tag=held.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
            int uses=spray==1998?256:tag.getInt(EXTINGUISHER_TAG);
            if(uses<=0||uses>256)return ItemInteractionResult.FAIL;
            if(!player.isCreative()){
                int remaining=Math.max(0,uses-10);
                var replacement=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
                    "gt6modern:standalone_multi_item_random_tools_"+(remaining==0?999:1999))));
                if(replacement.isEmpty())return ItemInteractionResult.FAIL;
                tag.remove(EXTINGUISHER_TAG);
                if(remaining>0)tag.putInt(EXTINGUISHER_TAG,remaining);
                if(!tag.isEmpty())replacement.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
                player.setItemInHand(hand,replacement);
            }
            box.extinguish();host.setChanged();return ItemInteractionResult.SUCCESS;
        }
        String action=java.util.stream.Stream.of("wrench","plunger","magnifyingglass")
            .filter(a->ToolItemStateAdapter.supportsAction(held,a)).findFirst().orElse(null);
        if(action!=null){
            long work=action.equals("plunger")?(box.snapshot().fluid()==null?0:box.snapshot().fluid().amountMb())
                :action.equals("wrench")?10000:1;
            if(work==0)return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            var local=hit.getLocation().subtract(host.getBlockPos().getX(),host.getBlockPos().getY(),host.getBlockPos().getZ());
            var direction=SensorPanelInteractions.wrenchTarget(hit.getDirection(),local.x,local.y,local.z);
            if(action.equals("wrench")&&(box.snapshot().burning()||!direction.getAxis().isHorizontal()))return ItemInteractionResult.FAIL;
            var before=box.snapshot();var original=held.copy();
            var paid=ToolItemStateAdapter.prepareUse(held,action,work,level.random);
            if(paid.isEmpty()||!before.equals(box.snapshot())||player.getItemInHand(hand)!=held||!ItemStack.matches(original,held))
                return ItemInteractionResult.FAIL;
            switch(action){
                case "plunger"->box.drain(work,true,false);
                case "wrench"->{
                    level.setBlockAndUpdate(host.getBlockPos(),host.getBlockState().setValue(HorizontalDirectionalBlock.FACING,direction));
                    level.invalidateCapabilities(host.getBlockPos());
                }
                default->{
                    var fuel=box.snapshot().fluid();
                    var stack=FluidBedBurningBoxFluidAccess.stack(fuel);
                    player.displayClientMessage(stack.isEmpty()
                        ? net.minecraft.network.chat.Component.translatable("message.gt6modern.fluid_container.empty")
                        : net.minecraft.network.chat.Component.translatable("message.gt6modern.fluid_container.contents",
                            stack.getHoverName(),fuel.amountMb(),box.definition().capacity()),false);
                }
            }
            ToolItemStateAdapter.write(held,paid.orElseThrow());player.getInventory().setChanged();host.setChanged();
            return ItemInteractionResult.SUCCESS;
        }
        if(FluidUtil.interactWithFluidHandler(player,hand,level,host.getBlockPos(),hit.getDirection()))
            return ItemInteractionResult.SUCCESS;
        if (!front) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (box.snapshot().burning()) return ItemInteractionResult.SUCCESS;
        if (held.isEmpty()) {
            var extracted=box.extractAsh(64,false);
            if(extracted==null) extracted=box.extractFuel(64,false);
            if(extracted!=null) {player.setItemInHand(hand,stack(extracted));host.setChanged();}
        } else {
            var ref=fuel(held);
            int inserted=ref==null?0:box.insert(ref.material(),ref.form(),held.getCount(),false);
            if(inserted>0) {held.shrink(inserted);host.setChanged();}
            else {
                var ash=box.snapshot().ash();
                if(ash!=null&&ItemStack.isSameItemSameComponents(held,stack(ash))) {
                    var extracted=box.extractAsh(held.getMaxStackSize()-held.getCount(),false);
                    if(extracted!=null){held.grow(extracted.count());host.setChanged();}
                }
            }
        }
        return ItemInteractionResult.SUCCESS;
    }
    private static int sprayId(ItemStack stack){
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(!id.getNamespace().equals("gt6modern"))return -1;
        return switch(id.getPath()){
            case "standalone_multi_item_random_tools_1998"->1998;
            case "standalone_multi_item_random_tools_1999"->1999;
            default->-1;
        };
    }
    static ItemStack stack(FluidBedBurningBox.Stack ref) {
        return ref==null?ItemStack.EMPTY:MaterialFormStacks.create(catalogMaterial(ref.material()),ref.form(),ref.count());
    }
    /** FM.FluidBed's reviewed source key for legacy MT.PetCoke/8390 differs from its catalog ID. */
    static MaterialId catalogMaterial(NamespacedId sourceMaterial){
        return sourceMaterial.equals(NamespacedId.parse("gt6modern:pet_coke"))
            ? MaterialId.gt6Modern("petroleum_coke"):CatalogMaterialBindings.catalogId(new MaterialId(sourceMaterial));
    }
    private static FluidBedBurningBox.Stack fuel(ItemStack offered) {
        if(offered.isEmpty())return null;
        String form;
        if(offered.getItem() instanceof MaterialFormItem item)form=item.form().path();
        else if(offered.getItem() instanceof MaterialFormBlockItem item)form=item.form().path();
        else return null;
        MaterialId material;
        try { material=MaterialFormStacks.material(offered); }
        catch(IllegalArgumentException malformed){return null;}
        for(var row:StarterFuelMaps.FLUID_BED.entries()) {
            if(!catalogMaterial(row.inputMaterial()).equals(material)
                ||!CatalogFormVocabulary.catalogPath(row.inputForm()).equals(form))continue;
            var ref=new FluidBedBurningBox.Stack(row.inputMaterial(),row.inputForm(),1);
            // Do not discard extra custom components when storing the canonical stack identity.
            return ItemStack.isSameItemSameComponents(offered,stack(ref))?ref:null;
        }
        return null;
    }
    IItemHandler itemHandler(Direction side) {
        if(!live()||side==host.facing())return null;
        Direction facing=host.facing();
        return new IItemHandler(){
            private boolean accessible(){return live()&&session==null&&host.facing()==facing&&side!=facing;}
            private void check(int slot){if(slot<0||slot>1)throw new IllegalArgumentException("slot");}
            public int getSlots(){return 2;}
            public ItemStack getStackInSlot(int slot){
                check(slot);if(!accessible())return ItemStack.EMPTY;
                return stack(slot==0?box.snapshot().fuel():box.snapshot().ash());
            }
            public int getSlotLimit(int slot){check(slot);return 64;}
            public boolean isItemValid(int slot,ItemStack offered){
                check(slot);return accessible()&&slot==0&&fuel(offered)!=null;
            }
            public ItemStack insertItem(int slot,ItemStack offered,boolean simulate){
                if(!isItemValid(slot,offered))return offered;
                var ref=fuel(offered);
                int accepted=box.insert(ref.material(),ref.form(),offered.getCount(),simulate);
                if(!simulate&&accepted>0)host.setChanged();
                var remainder=offered.copy();remainder.shrink(accepted);return remainder;
            }
            public ItemStack extractItem(int slot,int amount,boolean simulate){
                check(slot);if(!accessible()||slot!=1)return ItemStack.EMPTY;
                var extracted=box.extractAsh(amount,simulate);
                if(!simulate&&extracted!=null)host.setChanged();
                return stack(extracted);
            }
        };
    }
    CompoundTag save(){
        var s=box.snapshot();var tag=new CompoundTag();
        tag.putInt("schema",s.schema());tag.putInt("id",s.legacyId());tag.putLong("heat",s.heat());
        tag.putBoolean("burning",s.burning());
        if(s.fluid()!=null){tag.putString("fluid",s.fluid().fluidId().toString());tag.putLong("mb",s.fluid().amountMb());}
        writeStack(tag,"fuel",s.fuel());writeStack(tag,"ash",s.ash());writeStack(tag,"pending",s.pending());
        return tag;
    }
    FluidBedBurningBox.Snapshot read(CompoundTag tag){
        require(tag,"schema",Tag.TAG_INT);require(tag,"id",Tag.TAG_INT);require(tag,"heat",Tag.TAG_LONG);
        require(tag,"burning",Tag.TAG_BYTE);
        if(tag.getByte("burning")!=0&&tag.getByte("burning")!=1)
            throw new IllegalArgumentException("Invalid fluid bed burning flag");
        FluidVolume fluid=null;
        if(tag.contains("fluid")||tag.contains("mb")){
            require(tag,"fluid",Tag.TAG_STRING);require(tag,"mb",Tag.TAG_LONG);
            fluid=new FluidVolume(FluidId.parse(tag.getString("fluid")),tag.getLong("mb"));
        }
        var snapshot=new FluidBedBurningBox.Snapshot(tag.getInt("schema"),tag.getInt("id"),readStack(tag,"fuel"),
            fluid,readStack(tag,"ash"),readStack(tag,"pending"),tag.getLong("heat"),tag.getBoolean("burning"));
        var staged=new FluidBedBurningBox(box.definition().legacyId());staged.restore(snapshot);return snapshot;
    }
    private static void writeStack(CompoundTag tag,String key,FluidBedBurningBox.Stack ref){
        if(ref==null)return;
        var stack=new CompoundTag();stack.putString("material",ref.material().toString());
        stack.putString("form",ref.form());stack.putInt("count",ref.count());tag.put(key,stack);
    }
    private static FluidBedBurningBox.Stack readStack(CompoundTag tag,String key){
        if(!tag.contains(key))return null;
        require(tag,key,Tag.TAG_COMPOUND);var stack=tag.getCompound(key);
        require(stack,"material",Tag.TAG_STRING);require(stack,"form",Tag.TAG_STRING);require(stack,"count",Tag.TAG_INT);
        return new FluidBedBurningBox.Stack(NamespacedId.parse(stack.getString("material")),stack.getString("form"),stack.getInt("count"));
    }
    private static void require(CompoundTag tag,String key,int type){
        if(!tag.contains(key,type))throw new IllegalArgumentException("Missing fluid bed burning box field "+key);
    }
}
