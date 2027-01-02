// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.energy.CompleteEnergyCatalog;
import org.gt6modern.core.energy.EnergyAmountMeaning;
import org.gt6modern.core.energy.EnergyFamilyDefinition;
import org.gt6modern.core.energy.EnergySizeMeaning;
import org.gt6modern.core.energy.PacketEnergyBuffer;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.machine.BasicProcessingPlan;
import org.gt6modern.core.machine.BasicProcessingPlanner;
import org.gt6modern.core.machine.BasicProcessingRuntime;
import org.gt6modern.core.machine.BasicProcessingSnapshot;
import org.gt6modern.core.machine.BasicProcessingTickResult;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingTickEvent;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.FluidRecipeIndex;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.energy.PacketEnergyCapabilityAdapter;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/** NeoForge transaction coordinator shared by every basic-processing catalog row. */
public final class BasicProcessingMachineRuntime {
    private static final int PERSISTENCE_SCHEMA_VERSION = 4;
    private static final String STOPPED = "stopped";
    private static final long ENERGY_BUFFER_TICKS = 600;
    private static final String SCHEMA = "schema_version";
    private static final String INVENTORY = "inventory";
    private static final String FLUIDS = "fluids";
    private static final String PROCESSING = "processing";
    private static final String RECIPE_SELECTOR = "recipe_selector";
    private static final String UNIVERSAL_PENDING = "universal_pending_items";
    private static final String AUTOCRAFTER_PAPER = "autocrafter_paper_blueprint";
    private static final int FIRST_ELECTRIC_AUTOCRAFTER_ID = 20341;
    private static final int LAST_ELECTRIC_AUTOCRAFTER_ID = 20345;
    private static final RecipeMapId AUTOCRAFTER = RecipeMapId.gt6Modern("autocrafter");
    private static final ResourceLocation BLANK_PAPER = ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_7010");
    private static final ResourceLocation USED_PAPER = ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_7011");
    private static final RecipeMapId WELDER = RecipeMapId.gt6Modern("welder");
    private static final int INVALID_PHYSICAL_SELECTOR = -1;

    private final BasicProcessingConfig config;
    private final Function<ItemStack, Optional<MaterialFormStack>> itemInputAdapter;
    private final Function<MaterialFormStack, ItemStack> itemOutputAdapter;
    private final Function<FluidStack, Optional<FluidVolume>> fluidInputAdapter;
    private final Function<FluidVolume, FluidStack> fluidOutputAdapter;
    private final Runnable changeListener;
    private final IntUnaryOperator chanceRoll;
    private final BasicProcessingInventory inventory;
    private final ItemStackHandler lvAutocrafterPaper;
    private final boolean lvAutocrafterPaperProcessing;
    private HolderLookup.Provider autocrafterPaperRegistries;
    private final BasicProcessingFluidStorage fluids;
    private final int cannerInputBase;
    private Supplier<UniversalRecipeIndex> cannerRecipeIndex = () -> null;
    private final boolean smelterFluidBoundary;
    private Supplier<UniversalRecipeIndex> smelterRecipeIndex = () -> null;
    private final PacketEnergyBuffer energyBuffer;
    private final Gt6EnergyHandler nativeEnergyHandler;
    private BasicProcessingRuntime processing = new BasicProcessingRuntime();
    private boolean stopped;
    private int recipeSelector;
    private final ItemStackRecipeAdapter universalAdapter = new ItemStackRecipeAdapter();
    private List<org.gt6modern.core.recipe.RecipeItemStack> universalPending = List.of();

    public BasicProcessingMachineRuntime(MachineCatalogEntry entry, Runnable changeListener) {
        this(
            entry,
            new ItemStackRecipeAdapter(),
            new FluidStackAdapter(),
            changeListener,
            bound -> ThreadLocalRandom.current().nextInt(bound)
        );
    }

    private BasicProcessingMachineRuntime(
        MachineCatalogEntry entry,
        ItemStackRecipeAdapter itemAdapter,
        FluidStackAdapter fluidAdapter,
        Runnable changeListener,
        IntUnaryOperator chanceRoll
    ) {
        this(
            entry,
            itemAdapter::toCoreInput,
            itemAdapter::toMinecraftOutput,
            fluidAdapter::toCore,
            fluidAdapter::toPlatform,
            changeListener,
            chanceRoll
        );
    }

    BasicProcessingMachineRuntime(
        MachineCatalogEntry entry,
        Function<ItemStack, Optional<MaterialFormStack>> itemInputAdapter,
        Function<MaterialFormStack, ItemStack> itemOutputAdapter,
        Function<FluidStack, Optional<FluidVolume>> fluidInputAdapter,
        Function<FluidVolume, FluidStack> fluidOutputAdapter,
        Runnable changeListener,
        IntUnaryOperator chanceRoll
    ) {
        this.config = BasicProcessingConfig.fromCatalog(entry);
        this.itemInputAdapter = Objects.requireNonNull(itemInputAdapter, "itemInputAdapter");
        this.itemOutputAdapter = Objects.requireNonNull(itemOutputAdapter, "itemOutputAdapter");
        this.fluidInputAdapter = Objects.requireNonNull(fluidInputAdapter, "fluidInputAdapter");
        this.fluidOutputAdapter = Objects.requireNonNull(fluidOutputAdapter, "fluidOutputAdapter");
        this.changeListener = Objects.requireNonNull(changeListener, "changeListener");
        this.chanceRoll = Objects.requireNonNull(chanceRoll, "chanceRoll");
        inventory = new BasicProcessingInventory(
            itemInputAdapter, itemOutputAdapter, changeListener
        );
        lvAutocrafterPaper = entry.family() == MachineFamily.BASIC_PROCESSING
            && entry.legacyId() >= FIRST_ELECTRIC_AUTOCRAFTER_ID
            && entry.legacyId() <= LAST_ELECTRIC_AUTOCRAFTER_ID
            && entry.legacyClass().equals("MultiTileEntityBasicMachineElectric")
            && config.recipeMapId().equals(AUTOCRAFTER)
            ? createAutocrafterPaperSlot(changeListener) : null;
        lvAutocrafterPaperProcessing = hasLvAutocrafterPaperSlot()
            && entry.legacyId() == FIRST_ELECTRIC_AUTOCRAFTER_ID;
        if (hasLvAutocrafterPaperSlot()) {
            inventory.bindAutocrafterAdmission(BasicProcessingMachineRuntime::ordinaryAutocrafterItem,
                this::matchesAutocrafterPaper);
        }
        cannerInputBase = isCannerFluidBoundary(entry) ? Math.toIntExact(entry.tankCapacity()) : 0;
        smelterFluidBoundary = isSmelterFluidBoundary(entry);
        fluids = createFluidStorage(changeListener);
        EnergyFamilyDefinition family = energyFamily(entry, config);
        long minimum = family.sizeIrrelevant() ? 1 : config.minimumInputUnits();
        long recommended = family.sizeIrrelevant() ? 1 : config.recommendedInputUnits();
        long maximum = family.sizeIrrelevant() ? 1 : config.maximumInputUnits();
        long capacity = Math.multiplyExact(config.maximumInputUnits(), ENERGY_BUFFER_TICKS);
        energyBuffer = new PacketEnergyBuffer(
            family, minimum, recommended, maximum, capacity
        );
        PacketEnergyCapabilityAdapter resolvedHandler =
            new PacketEnergyCapabilityAdapter(energyBuffer, changeListener);
        nativeEnergyHandler = new Gt6EnergyHandler() {
            @Override public org.gt6modern.core.energy.EnergyTypeId energyType() {
                return resolvedHandler.energyType();
            }

            @Override public boolean acceptsEnergyType(org.gt6modern.core.energy.EnergyTypeId offered) {
                return resolvedHandler.acceptsEnergyType(offered);
            }

            @Override public org.gt6modern.core.energy.EnergyReception receive(
                    org.gt6modern.core.energy.EnergyPacket packet, boolean simulate) {
                if (stopped) {
                    return new org.gt6modern.core.energy.EnergyReception(0, energyBuffer.storedUnits(), false);
                }
                return resolvedHandler.receive(packet, simulate);
            }
        };
    }

    public boolean machineOn() {
        return !stopped;
    }

    public void setMachineOn(boolean on) {
        boolean nextStopped = !on;
        if (this.stopped != nextStopped) {
            this.stopped = nextStopped;
            changeListener.run();
        }
    }

    public BasicProcessingConfig config() {
        return config;
    }

    public BasicProcessingInventory inventory() {
        return inventory;
    }

    // The source paper slot is a separate, player-only inventory, never a processing ingredient.
    boolean hasLvAutocrafterPaperSlot() {
        return lvAutocrafterPaper != null;
    }

    // LV retains its already verified full template resolver.
    boolean supportsLvAutocrafterPaperProcessing() {
        return lvAutocrafterPaperProcessing;
    }

    boolean supportsAutocrafterPaperProcessing() {
        return hasLvAutocrafterPaperSlot();
    }

    ItemStackHandler lvAutocrafterPaperSlot() {
        if (lvAutocrafterPaper == null) throw new IllegalStateException("Not an electric Autocrafter paper owner");
        return lvAutocrafterPaper;
    }

    static boolean isUsedAutocrafterPaper(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(USED_PAPER);
    }

    private static boolean ordinaryAutocrafterItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return !BLANK_PAPER.equals(key) && !USED_PAPER.equals(key);
    }

    private boolean matchesAutocrafterPaper(ItemStack offered) {
        if (autocrafterPaperRegistries == null) return false;
        ItemStack paper = lvAutocrafterPaper.getStackInSlot(0);
        if (!isUsedAutocrafterPaper(paper)) return false;
        if (!supportsLvAutocrafterPaperProcessing()) {
            // 高阶外部投料复用已验证的九格真实蓝图解析，保持 LV 与静态配方准入不变。
            return LvAutocrafterPaperRecipeResolver.typedTemplate(paper, autocrafterPaperRegistries)
                .map(grid -> grid.stream().anyMatch(template -> !template.isEmpty()
                    && ItemStack.isSameItemSameComponents(template, offered)))
                .orElse(false);
        }
        var root = paper.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!root.contains("gt6modern_crafting_blueprint", Tag.TAG_COMPOUND)) return false;
        var data = root.getCompound("gt6modern_crafting_blueprint");
        if (!data.contains("version", Tag.TAG_INT) || data.getInt("version") != 1) return false;
        boolean matches = false;
        for (int slot = 0; slot < 9; slot++) {
            String key = "slot_" + slot;
            if (!data.contains(key)) continue;
            if (!data.contains(key, Tag.TAG_COMPOUND)) return false;
            var template = ItemStack.parse(autocrafterPaperRegistries, data.getCompound(key));
            if (template.isEmpty() || template.orElseThrow().isEmpty()) return false;
            ItemStack decoded = template.orElseThrow();
            matches |= ItemStack.isSameItemSameComponents(decoded, offered);
        }
        return matches;
    }

    static ItemStackHandler createAutocrafterPaperSlot(Runnable changed) {
        return new ItemStackHandler(1) {
            @Override public int getSlotLimit(int slot) { return 1; }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                return slot == 0 && isUsedAutocrafterPaper(stack);
            }
            @Override public void setStackInSlot(int slot, ItemStack stack) {
                validateAutocrafterPaper(stack);
                super.setStackInSlot(slot, stack);
            }
            @Override protected void onContentsChanged(int slot) { changed.run(); }
        };
    }

    private static ItemStack validateAutocrafterPaper(ItemStack paper) {
        if (!paper.isEmpty() && (!isUsedAutocrafterPaper(paper) || paper.getCount() != 1)) {
            throw new IllegalArgumentException("Invalid electric Autocrafter paper stack");
        }
        return paper;
    }

    ItemStack takeLvAutocrafterPaperForRemoval() {
        var paper = lvAutocrafterPaperSlot().getStackInSlot(0);
        if (paper.isEmpty()) return ItemStack.EMPTY;
        // Consume ownership before the caller publishes the drop.
        lvAutocrafterPaper.setStackInSlot(0, ItemStack.EMPTY);
        return paper;
    }

    public BasicProcessingFluidStorage fluids() {
        return fluids;
    }

    public PacketEnergyBuffer energyBuffer() {
        return energyBuffer;
    }

    public Gt6EnergyHandler nativeEnergyHandler() {
        return nativeEnergyHandler;
    }

    public BasicProcessingSnapshot state() {
        return processing.state();
    }

    public BasicProcessingTickResult tick(RecipeIndex recipes) {
        return tick(recipes, new FluidRecipeIndex(List.of()));
    }

    /** Actual-item universal production entry; legacy overloads retain their existing contracts. */
    public BasicProcessingTickResult tick(org.gt6modern.core.recipe.UniversalRecipeIndex recipes,
            HolderLookup.Provider registries) {
        return tickUniversal(recipes,registries,null);
    }

    BasicProcessingTickResult tick(org.gt6modern.core.recipe.UniversalRecipeIndex recipes, Level level) {
        Objects.requireNonNull(level);
        return tickUniversal(recipes,level.registryAccess(),level);
    }

    private BasicProcessingTickResult tickUniversal(org.gt6modern.core.recipe.UniversalRecipeIndex recipes,
            HolderLookup.Provider registries, Level level) {
        Objects.requireNonNull(recipes);
        Objects.requireNonNull(registries);
        if (hasLvAutocrafterPaperSlot()) autocrafterPaperRegistries = registries;
        inventory.bindUniversalAdmission(stack -> isPhysicalSelector(stack) ? readPhysicalSelector(stack) >= 0
            : universalAdapter.toRecipeInput(stack,registries)
                .filter(item -> recipes.containsInput(config.recipeMapId(),item)).isPresent());
        var before=processing.state();
        long energyBefore=energyBuffer.storedUnits();
        if(before.phase()==ProcessingPhase.IDLE && !stopped && canStartNewPlan()) tryStartUniversal(recipes,registries,level);
        var active=processing.state();
        if(active.phase()==ProcessingPhase.IDLE) return processing.tick(false,true);
        var planned=UniversalProcessingInventory.outputs(inventory,universalPending,registries);
        boolean fits=planned.isPresent() && inventory.outputsFit(active.pendingItemOutputs())
            && fluids.outputsFit(active.pendingFluidOutputs());
        boolean powered=active.phase()==ProcessingPhase.OUTPUT_BLOCKED || active.energyUnitsPerTick()==0
            || energyBuffer.consumeExact(active.energyUnitsPerTick(),false);
        var result=processing.tick(powered,fits);
        if(result.event()==ProcessingTickEvent.COMPLETED) {
            if(universalPending.isEmpty()) inventory.insertOutputsExact(result.completedItemOutputs());
            else UniversalProcessingInventory.publishOutputs(inventory,planned.orElseThrow());
            fluids.insertOutputsExact(result.completedFluidOutputs());
            universalPending=List.of();
        }
        if(!processing.state().equals(before)||energyBefore!=energyBuffer.storedUnits()) changeListener.run();
        return result;
    }

    private void tryStartUniversal(org.gt6modern.core.recipe.UniversalRecipeIndex recipes,
            HolderLookup.Provider registries, Level level) {
        var actualInputs=UniversalProcessingInventory.inputs(inventory);
        int selector = effectiveSelector(actualInputs::get);
        if (selector == INVALID_PHYSICAL_SELECTOR) return;
        // A source ST.tag(...) is a nonconsuming selector, not a recipe ingredient.
        // Keep its positional placeholder so all paid allocations retain physical slot indices.
        var items = usesPhysicalSelector()
            ? actualInputs.stream().map(stack -> isPhysicalSelector(stack) ? RecipeItemStack.emptySlot()
                : universalAdapter.toRecipeInput(stack,registries).orElseGet(RecipeItemStack::emptySlot)).toList()
            : UniversalProcessingInventory.semantic(actualInputs,registries);
        var availableFluids=fluids.semanticInputs();
        var matched=recipes.findMachineDriven(config.recipeMapId(),selector,items,availableFluids,
            config.timeUnit()?Long.MAX_VALUE:config.maximumInputUnits());
        boolean dynamic=false;
        org.gt6modern.core.recipe.UniversalProcessingRecipe recipe;
        if(matched.isPresent()) {
            recipe=matched.orElseThrow().recipe();
        } else {
            if(!supportsAutocrafterPaperProcessing() || level==null || level.isClientSide()) return;
            var scope = supportsLvAutocrafterPaperProcessing()
                ? LvAutocrafterPaperRecipeResolver.TemplateScope.LV_FULL
                : LvAutocrafterPaperRecipeResolver.TemplateScope.HIGHER_ORDINARY;
            var candidate=LvAutocrafterPaperRecipeResolver.resolve(level,lvAutocrafterPaper.getStackInSlot(0),actualInputs,
                universalAdapter,config,scope);
            if(candidate.isEmpty()) return;
            recipe=candidate.orElseThrow().recipe();
            items=candidate.orElseThrow().exactInputs();
            dynamic=true;
        }
        if(recipe.flags().needsEmptyOutput() && (!inventory.outputsEmpty()||!fluids.outputsEmpty())) return;
        int maximum=org.gt6modern.core.machine.UniversalProcessingPlanner.maximumBatchMachineDriven(config,recipe,items,availableFluids);
        if(dynamic) maximum=Math.min(maximum,1);
        for(int batch=maximum;batch>=1;batch--) {
            var allocation=org.gt6modern.core.machine.UniversalProcessingPlanner.matchBatch(recipe,items,availableFluids,batch).orElseThrow();
            var remainders=UniversalProcessingInventory.remainders(recipe,allocation.itemAllocations(),actualInputs,registries);
            var possible=new java.util.ArrayList<>(org.gt6modern.core.machine.UniversalProcessingPlanner.potentialItemOutputs(recipe,batch));
            possible.addAll(remainders);
            int selectedBatch=batch;
            var fluidOutputs=recipe.fluidOutputs().stream().map(fluid->new FluidVolume(fluid.fluidId(),
                Math.multiplyExact(fluid.amountMb(),selectedBatch))).toList();
            if(UniversalProcessingInventory.outputs(inventory,possible,registries).isEmpty() || !fluids.outputsFit(fluidOutputs)) continue;
            var plan=org.gt6modern.core.machine.UniversalProcessingPlanner.planMachineDriven(config,recipe,items,availableFluids,batch,chanceRoll).orElseThrow();
            var pending=new java.util.ArrayList<>(plan.pendingItems());
            pending.addAll(remainders);
            // No inventory/fluid mutation until every output, remainder and consumed slot has passed preflight.
            if(!UniversalProcessingInventory.inputsUnchanged(inventory,actualInputs)||!fluids.semanticInputs().equals(availableFluids)) return;
            UniversalProcessingInventory.consume(inventory,actualInputs,plan.itemAllocations());
            fluids.consumeInputsExact(plan.work().consumedFluidInputs());
            universalPending=List.copyOf(pending);
            processing.start(plan.work());
            return;
        }
    }

    public int recipeSelector() {
        return usesPhysicalSelector()
            ? Math.max(0, effectiveSelector(inventory::getStackInSlot)) : recipeSelector;
    }

    private boolean usesPhysicalSelector() {
        return config.recipeMapId().equals(WELDER)
            || config.recipeMapId().equals(org.gt6modern.core.recipe.StarterRecipeMaps.NANOFAB);
    }

    private boolean isPhysicalSelector(ItemStack stack) {
        return usesPhysicalSelector() && stack.is(Gt6Items.SELECTOR_TAG.get());
    }

    private static int readPhysicalSelector(ItemStack stack) {
        var value = stack.get(Gt6DataComponents.SELECTOR_CONFIGURATION.get());
        return stack.getCount() == 1 && value != null && value >= 0 && value <= 24
            ? value : INVALID_PHYSICAL_SELECTOR;
    }

    private int effectiveSelector(IntFunction<ItemStack> inputAt) {
        if (!usesPhysicalSelector()) return recipeSelector;
        int configured = recipeSelector;
        boolean found = false;
        for (int slot = 0; slot < BasicProcessingInventory.INPUT_SLOTS; slot++) {
            var input = inputAt.apply(slot);
            if (!isPhysicalSelector(input)) continue;
            if (found) return INVALID_PHYSICAL_SELECTOR;
            configured = readPhysicalSelector(input);
            if (configured == INVALID_PHYSICAL_SELECTOR) return configured;
            found = true;
        }
        return configured;
    }

    public void setRecipeSelector(int recipeSelector) {
        if (recipeSelector < 0) {
            throw new IllegalArgumentException("Recipe selector must not be negative");
        }
        if (this.recipeSelector != recipeSelector) {
            this.recipeSelector = recipeSelector;
            changeListener.run();
        }
    }

    public BasicProcessingTickResult tick(RecipeIndex recipes, FluidRecipeIndex fluidRecipes) {
        Objects.requireNonNull(recipes, "recipes");
        if(!universalPending.isEmpty()) {
            throw new IllegalStateException("Actual-item pending outputs require the registry-aware tick overload");
        }
        Objects.requireNonNull(fluidRecipes, "fluidRecipes");
        BasicProcessingSnapshot before = processing.state();
        long energyBefore = energyBuffer.storedUnits();
        if (before.phase() == ProcessingPhase.IDLE && !stopped && canStartNewPlan()) {
            tryStart(recipes, fluidRecipes);
        }

        BasicProcessingSnapshot active = processing.state();
        if (active.phase() == ProcessingPhase.IDLE) {
            return processing.tick(false, true);
        }
        boolean outputsFit = inventory.outputsFit(active.pendingItemOutputs())
            && fluids.outputsFit(active.pendingFluidOutputs());
        boolean workAvailable = active.phase() == ProcessingPhase.OUTPUT_BLOCKED
            || active.energyUnitsPerTick() == 0
            || energyBuffer.consumeExact(active.energyUnitsPerTick(), false);
        BasicProcessingTickResult result = processing.tick(workAvailable, outputsFit);
        if (result.event() == ProcessingTickEvent.COMPLETED) {
            inventory.insertOutputsExact(result.completedItemOutputs());
            fluids.insertOutputsExact(result.completedFluidOutputs());
        }
        if (!processing.state().equals(before) || energyBuffer.storedUnits() != energyBefore) {
            changeListener.run();
        }
        return result;
    }

    static boolean isCannerFluidBoundary(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.BASIC_PROCESSING
            && entry.legacyId() >= 20161 && entry.legacyId() <= 20165;
    }

    /** The host resolves the currently published index on demand, including after reload. */
    void bindCannerFluidRecipeIndex(Supplier<UniversalRecipeIndex> index) {
        if (cannerInputBase <= 0) throw new IllegalStateException("Not a Canner fluid input");
        cannerRecipeIndex = Objects.requireNonNull(index, "index");
    }

    static boolean isSmelterFluidBoundary(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.BASIC_PROCESSING
            && entry.legacyId() >= 20241 && entry.legacyId() <= 20244;
    }

    void bindSmelterFluidRecipeIndex(Supplier<UniversalRecipeIndex> index) {
        if (!smelterFluidBoundary) throw new IllegalStateException("Not a Smelter fluid input");
        smelterRecipeIndex = Objects.requireNonNull(index, "index");
    }

    private boolean canStartNewPlan() {
        // Already-active saved work does not re-enter this new-plan threshold.
        return !smelterFluidBoundary || energyBuffer.storedUnits() >= config.minimumInputUnits();
    }

    private BasicProcessingFluidStorage createFluidStorage(Runnable listener) {
        if (smelterFluidBoundary) {
            return new BasicProcessingFluidStorage(Integer.MAX_VALUE, fluidInputAdapter, fluidOutputAdapter, listener,
                1000, fluid -> {
                    var index = smelterRecipeIndex.get();
                    return index == null ? 0L : index.maxIndividualFluidInputAmount(config.recipeMapId(), fluid);
                }, true);
        }
        if (cannerInputBase == 0) {
            return new BasicProcessingFluidStorage(Integer.MAX_VALUE, fluidInputAdapter, fluidOutputAdapter, listener);
        }
        return new BasicProcessingFluidStorage(Integer.MAX_VALUE, fluidInputAdapter, fluidOutputAdapter, listener,
            cannerInputBase, fluid -> {
                var index = cannerRecipeIndex.get();
                return index == null ? 0L : index.maxIndividualFluidInputAmount(config.recipeMapId(), fluid);
            });
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag root = new CompoundTag();
        root.putInt(SCHEMA, PERSISTENCE_SCHEMA_VERSION);
        root.put(INVENTORY, inventory.serializeNBT(registries));
        root.put(FLUIDS, fluids.save(registries));
        root.put(PROCESSING, BasicProcessingSnapshotNbt.write(processing.state()));
        root.putInt(RECIPE_SELECTOR, recipeSelector);
        root.put(UNIVERSAL_PENDING,writeUniversalPending(registries));
        root.putBoolean(STOPPED, stopped);
        if (lvAutocrafterPaper != null && !lvAutocrafterPaper.getStackInSlot(0).isEmpty()) {
            root.put(AUTOCRAFTER_PAPER, lvAutocrafterPaper.getStackInSlot(0).save(registries));
        }
        return root;
    }

    public void load(CompoundTag root, HolderLookup.Provider registries) {
        if (!root.contains(SCHEMA, Tag.TAG_INT)
            || (root.getInt(SCHEMA) != 1 && root.getInt(SCHEMA) != 2
                && root.getInt(SCHEMA) != 3
                && root.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION)
            || !root.contains(INVENTORY, Tag.TAG_COMPOUND)
            || !root.contains(FLUIDS, Tag.TAG_COMPOUND)
            || !root.contains(PROCESSING, Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Invalid basic-processing machine save");
        }
        int loadedSchema = root.getInt(SCHEMA);
        if (loadedSchema == PERSISTENCE_SCHEMA_VERSION && !root.contains(STOPPED, Tag.TAG_BYTE)) {
            throw new IllegalArgumentException("Missing stopped field in schema 4 save");
        }
        boolean loadedStopped = loadedSchema == PERSISTENCE_SCHEMA_VERSION && root.getBoolean(STOPPED);
        int loadedSelector = loadedSchema == 1 ? 0 : readRecipeSelector(root);
        ItemStackHandler validatedInventory = new ItemStackHandler(BasicProcessingInventory.SLOT_COUNT);
        validatedInventory.deserializeNBT(registries, root.getCompound(INVENTORY));
        BasicProcessingFluidStorage validatedFluids = createFluidStorage(() -> { });
        validatedFluids.load(root.getCompound(FLUIDS), registries);
        BasicProcessingSnapshot validatedProcessing = BasicProcessingSnapshotNbt.read(
            root.getCompound(PROCESSING)
        );
        var validatedPending=root.getInt(SCHEMA)<3 ? List.<org.gt6modern.core.recipe.RecipeItemStack>of()
            : readUniversalPending(root,registries);
        if(!validatedPending.isEmpty() && (validatedProcessing.phase()==ProcessingPhase.IDLE
                || !validatedProcessing.pendingItemOutputs().isEmpty()))
            throw new IllegalArgumentException("Invalid mixed or idle universal pending state");
        ItemStack paper = ItemStack.EMPTY;
        if (lvAutocrafterPaper != null && root.contains(AUTOCRAFTER_PAPER)) {
            if (!root.contains(AUTOCRAFTER_PAPER, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Invalid electric Autocrafter paper save");
            }
            paper = validateAutocrafterPaper(ItemStack.parse(registries, root.getCompound(AUTOCRAFTER_PAPER))
                .orElseThrow(() -> new IllegalArgumentException("Invalid electric Autocrafter paper item")));
            if (paper.isEmpty()) throw new IllegalArgumentException("Empty stored electric Autocrafter paper item");
        }
        inventory.deserializeNBT(registries, root.getCompound(INVENTORY));
        fluids.load(root.getCompound(FLUIDS), registries);
        processing.restoreState(validatedProcessing);
        recipeSelector = loadedSelector;
        universalPending=validatedPending;
        stopped = loadedStopped;
        if (lvAutocrafterPaper != null) lvAutocrafterPaper.setStackInSlot(0, paper);
    }

    private net.minecraft.nbt.ListTag writeUniversalPending(HolderLookup.Provider registries) {
        var result=new net.minecraft.nbt.ListTag();
        for(var pending:universalPending) {
            var prototype=universalAdapter.toMinecraftOutput(UniversalProcessingInventory.withCount(pending,1),registries);
            long remaining=pending.itemCount();
            while(remaining>0) {
                int count=Math.toIntExact(Math.min(remaining,prototype.getMaxStackSize()));
                var actual=prototype.copyWithCount(count);
                result.add(ItemStack.CODEC.encodeStart(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),actual).getOrThrow());
                remaining-=count;
            }
        }
        return result;
    }

    private List<org.gt6modern.core.recipe.RecipeItemStack> readUniversalPending(CompoundTag root,HolderLookup.Provider registries) {
        if(!root.contains(UNIVERSAL_PENDING,Tag.TAG_LIST)) throw new IllegalArgumentException("Missing universal pending items");
        var result=new java.util.ArrayList<org.gt6modern.core.recipe.RecipeItemStack>();
        var encoded=(net.minecraft.nbt.ListTag)root.get(UNIVERSAL_PENDING);
        for(var value:encoded) {
            var actual=ItemStack.CODEC.parse(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),value).getOrThrow();
            if(actual.isEmpty()||actual.getCount()>actual.getMaxStackSize()) throw new IllegalArgumentException("Invalid pending item stack");
            result.add(universalAdapter.toRecipeInput(actual,registries).orElseThrow());
        }
        return List.copyOf(result);
    }

    private static int readRecipeSelector(CompoundTag root) {
        if (!root.contains(RECIPE_SELECTOR, Tag.TAG_INT) || root.getInt(RECIPE_SELECTOR) < 0) {
            throw new IllegalArgumentException("Invalid basic-processing recipe selector");
        }
        return root.getInt(RECIPE_SELECTOR);
    }

    private void tryStart(RecipeIndex recipes, FluidRecipeIndex fluidRecipes) {
        Optional<ProcessingRecipe> matched = recipes.find(
            config.recipeMapId(),
            inventory.semanticInputs(),
            fluids.semanticInputs(),
            config.acceptedEnergyType(),
            config.maximumInputUnits()
        );
        if (matched.isPresent()) {
            tryStart(matched.orElseThrow());
            return;
        }
        fluidRecipes.find(
            config.recipeMapId(),
            recipeSelector,
            fluids.semanticInputs(),
            config.acceptedEnergyType(),
            config.maximumInputUnits()
        ).ifPresent(this::tryStart);
    }

    private void tryStart(ProcessingRecipe recipe) {
        int maximum = BasicProcessingPlanner.maximumBatch(
            config, recipe, inventory.semanticInputs(), fluids.semanticInputs()
        );
        for (int batch = maximum; batch >= 1; batch--) {
            List<MaterialFormStack> itemOutputs =
                BasicProcessingPlanner.potentialItemOutputs(recipe, batch);
            List<FluidVolume> fluidOutputs =
                BasicProcessingPlanner.potentialFluidOutputs(recipe, batch);
            if (recipe.flags().needsEmptyOutput()
                && (!inventory.outputsEmpty() || !fluids.outputsEmpty())) {
                return;
            }
            if (!inventory.outputsFit(itemOutputs) || !fluids.outputsFit(fluidOutputs)) {
                continue;
            }
            BasicProcessingPlan plan = BasicProcessingPlanner.plan(
                config, recipe, inventory.semanticInputs(), fluids.semanticInputs(), batch, chanceRoll
            );
            inventory.consumeInputsExact(plan.consumedItemInputs());
            fluids.consumeInputsExact(plan.consumedFluidInputs());
            processing.start(plan);
            return;
        }
    }

    private void tryStart(FluidProcessingRecipe recipe) {
        int maximum = BasicProcessingPlanner.maximumBatch(
            config, recipe, fluids.semanticInputs()
        );
        for (int batch = maximum; batch >= 1; batch--) {
            List<FluidVolume> fluidOutputs =
                BasicProcessingPlanner.potentialFluidOutputs(recipe, batch);
            if (!fluids.outputsFit(fluidOutputs)) continue;
            BasicProcessingPlan plan = BasicProcessingPlanner.plan(
                config, recipe, fluids.semanticInputs(), batch
            );
            fluids.consumeInputsExact(plan.consumedFluidInputs());
            processing.start(plan);
            return;
        }
    }

    private static EnergyFamilyDefinition energyFamily(
        MachineCatalogEntry entry,
        BasicProcessingConfig config
    ) {
        return CompleteEnergyCatalog.loadDefault().get(config.acceptedEnergyType()).orElseGet(
            () -> supplementalEnergyFamily(entry, config)
        );
    }

    private static EnergyFamilyDefinition supplementalEnergyFamily(
        MachineCatalogEntry entry,
        BasicProcessingConfig config
    ) {
        String symbol = entry.energyAccepted().toUpperCase(java.util.Locale.ROOT);
        boolean sizeIrrelevant = symbol.equals("CU") || symbol.equals("QU")
            || symbol.equals("TU");
        boolean signedSize = symbol.equals("MU") || symbol.equals("QU");
        boolean exploding = symbol.equals("LU") || symbol.equals("MU")
            || symbol.equals("QU");
        EnergyAmountMeaning amountMeaning = symbol.equals("CU")
            ? EnergyAmountMeaning.HEAT : symbol.equals("MU")
                ? EnergyAmountMeaning.POWER : EnergyAmountMeaning.AMPERAGE;
        return new EnergyFamilyDefinition(
            config.acceptedEnergyType(),
            entry.energyAccepted(),
            sizeIrrelevant ? EnergySizeMeaning.IRRELEVANT : EnergySizeMeaning.VOLTAGE,
            amountMeaning,
            signedSize,
            sizeIrrelevant,
            false,
            exploding,
            false,
            Math.max(1, entry.sourceLine())
        );
    }
}
