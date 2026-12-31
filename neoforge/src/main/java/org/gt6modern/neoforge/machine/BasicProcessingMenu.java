// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** One player view of the existing catalog runtime; display stacks never enter its inventory. */
public final class BasicProcessingMenu extends AbstractContainerMenu {
    public static final int ITEMS=BasicProcessingInventory.SLOT_COUNT;
    public static final int TANKS=BasicProcessingFluidStorage.INPUT_TANKS+BasicProcessingFluidStorage.OUTPUT_TANKS;
    public static final int PLAYER_START=ITEMS+TANKS;
    public static final int DATA_COUNT=17;
    private static final java.util.List<org.gt6modern.core.machine.MachineCatalogEntry> ENTRIES=
        MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING).stream().sorted().toList();
    private final MachineBlockEntity host;
    private final boolean lvAutocrafter;
    private final ContainerData data;
    private final ItemStackHandler displays=new ItemStackHandler(TANKS);

    public BasicProcessingMenu(int id,Inventory playerInventory){this(id,playerInventory,null);}
    BasicProcessingMenu(int id,Inventory playerInventory,MachineBlockEntity host){
        this(id,playerInventory,host,false);
    }
    public static BasicProcessingMenu lvAutocrafter(int id,Inventory playerInventory){
        return new BasicProcessingMenu(id,playerInventory,null,true);
    }
    static BasicProcessingMenu lvAutocrafter(int id,Inventory playerInventory,MachineBlockEntity host){
        return new BasicProcessingMenu(id,playerInventory,host,true);
    }
    private BasicProcessingMenu(int id,Inventory playerInventory,MachineBlockEntity host,boolean lvAutocrafter){
        super(lvAutocrafter?Gt6Menus.LV_AUTOCRAFTER.get():Gt6Menus.BASIC_PROCESSING.get(),id);
        this.host=host;
        this.lvAutocrafter=lvAutocrafter;
        var inventory=host==null?new ItemStackHandler(ITEMS):host.basicProcessing().inventory();
        data=host==null?new SimpleContainerData(DATA_COUNT):new ContainerData(){
            @Override public int get(int index){
                var runtime=host.basicProcessing();
                if(index<12){long value=switch(index/4){case 0->runtime.state().progressTicks();case 1->runtime.state().durationTicks();default->runtime.energyBuffer().storedUnits();};return word(value,index%4);}
                return switch(index){case 12->runtime.state().phase().ordinal();case 13,14->word(runtime.recipeSelector(),index-13);case 15,16->word(ENTRIES.indexOf(host.entry()),index-15);default->0;};
            }
            @Override public void set(int index,int value){} // client data can never write runtime state
            @Override public int getCount(){return DATA_COUNT;}
        };
        for(int index=0;index<ITEMS;index++){
            boolean output=index>=BasicProcessingInventory.OUTPUT_START;
            int local=index%BasicProcessingInventory.INPUT_SLOTS;
            addSlot(new SlotItemHandler(inventory,index,(output?180:8)+(local%6)*18,34+(local/6)*18){
                @Override public boolean mayPlace(ItemStack stack){return !output&&super.mayPlace(stack);}
                @Override public void setChanged(){
                    super.setChanged();
                    // Vanilla stack merges mutate the handler's stack without calling setStackInSlot.
                    if(host!=null)host.setChanged();
                }
            });
        }
        for(int index=0;index<TANKS;index++){
            boolean output=index>=BasicProcessingFluidStorage.INPUT_TANKS;
            int local=output?index-BasicProcessingFluidStorage.INPUT_TANKS:index;
            addSlot(new SlotItemHandler(displays,index,(output?120:8)+local*18,84){
                @Override public boolean mayPlace(ItemStack stack){return false;}
                @Override public boolean mayPickup(Player player){return false;}
            });
        }
        if(lvAutocrafter){
            var paper=host==null?BasicProcessingMachineRuntime.createAutocrafterPaperSlot(()->{}):
                host.basicProcessing().lvAutocrafterPaperSlot();
            addSlot(new SlotItemHandler(paper,0,135,34){
                @Override public void setChanged(){
                    super.setChanged();
                    if(host!=null)host.setChanged();
                }
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(playerInventory,9+row*9+col,69+col*18,150+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(playerInventory,col,69+col*18,208));
        addDataSlots(data);
        refreshFluids();
    }
    static int word(long value,int word){return (int)(value>>>(word*16))&0xffff;}
    private long value(int offset,int words){long result=0;for(int i=0;i<words;i++)result|=((long)data.get(offset+i)&0xffff)<<(i*16);return result;}
    public long progressTicks(){return value(0,4);}
    public long durationTicks(){return value(4,4);}
    public long storedEnergy(){return value(8,4);}
    public int recipeSelector(){return (int)value(13,2);}
    public ProcessingPhase phase(){int phase=data.get(12);return phase>=0&&phase<ProcessingPhase.values().length?ProcessingPhase.values()[phase]:ProcessingPhase.IDLE;}
    public String energySymbol(){int index=(int)value(15,2);return index>=0&&index<ENTRIES.size()?ENTRIES.get(index).energyAccepted():"";}
    public int scaledProgress(int width){return durationTicks()<=0?0:(int)Math.clamp((double)progressTicks()/durationTicks()*width,0,width);}
    public FluidStack displayedFluid(int tank){return displays.getStackInSlot(tank).getOrDefault(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),SimpleFluidContent.EMPTY).copy();}
    public static boolean displaySlot(int slot){return slot>=ITEMS&&slot<PLAYER_START;}
    public int blueprintSlotIndex(){return lvAutocrafter?PLAYER_START:-1;}
    public int playerStart(){return lvAutocrafter?PLAYER_START+1:PLAYER_START;}
    private void refreshFluids(){
        if(host==null)return;
        var fluids=host.basicProcessing().fluids();
        for(int i=0;i<TANKS;i++){
            var fluid=i<BasicProcessingFluidStorage.INPUT_TANKS?fluids.inputView().getFluidInTank(i):fluids.outputView().getFluidInTank(i-BasicProcessingFluidStorage.INPUT_TANKS);
            var icon=fluid.isEmpty()?ItemStack.EMPTY:new ItemStack(Items.BUCKET);
            if(!icon.isEmpty())icon.set(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),SimpleFluidContent.copyOf(fluid));
            if(!ItemStack.matches(icon,displays.getStackInSlot(i)))displays.setStackInSlot(i,icon);
        }
    }
    @Override public void broadcastChanges(){refreshFluids();super.broadcastChanges();}
    @Override public void clicked(int slot,int button,ClickType type,Player player){
        if(displaySlot(slot)||host!=null&&!stillValid(player))return;
        super.clicked(slot,button,type,player);
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||displaySlot(index)||host!=null&&!stillValid(player))return ItemStack.EMPTY;
        var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;
        var stack=slot.getItem();var original=stack.copy();
        boolean moved;
        if(index<ITEMS||index==blueprintSlotIndex()){
            moved=moveItemStackTo(stack,playerStart(),slots.size(),true);
        }else if(lvAutocrafter&&BasicProcessingMachineRuntime.isUsedAutocrafterPaper(stack)){
            moved=moveItemStackTo(stack,blueprintSlotIndex(),blueprintSlotIndex()+1,false);
        }else{
            moved=moveItemStackTo(stack,0,BasicProcessingInventory.INPUT_SLOTS,false);
        }
        if(!moved)return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();
        slot.onTake(player,stack);return original;
    }
    @Override public boolean stillValid(Player player){
        return host==null||!player.isSpectator()&&!host.isRemoved()&&host.getLevel()!=null
            &&host.getLevel().getBlockEntity(host.getBlockPos())==host
            &&host.getLevel().mayInteract(player,host.getBlockPos())
            &&player.distanceToSqr(host.getBlockPos().getCenter())<=64;
    }
}
