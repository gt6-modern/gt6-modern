// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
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
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingTickEvent;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.FluidRecipeIndex;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.energy.PacketEnergyCapabilityAdapter;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** NeoForge transaction coordinator shared by every basic-processing catalog row. */
public final class BasicProcessingMachineRuntime {
    private static final int PERSISTENCE_SCHEMA_VERSION = 2;
    private static final long ENERGY_BUFFER_TICKS = 600;
    private static final String SCHEMA = "schema_version";
    private static final String INVENTORY = "inventory";
    private static final String FLUIDS = "fluids";
    private static final String PROCESSING = "processing";
    private static final String RECIPE_SELECTOR = "recipe_selector";

    private final BasicProcessingConfig config;
    private final Function<ItemStack, Optional<MaterialFormStack>> itemInputAdapter;
    private final Function<MaterialFormStack, ItemStack> itemOutputAdapter;
    private final Function<FluidStack, Optional<FluidVolume>> fluidInputAdapter;
    private final Function<FluidVolume, FluidStack> fluidOutputAdapter;
    private final Runnable changeListener;
    private final IntUnaryOperator chanceRoll;
    private final BasicProcessingInventory inventory;
    private final BasicProcessingFluidStorage fluids;
    private final PacketEnergyBuffer energyBuffer;
    private final Gt6EnergyHandler nativeEnergyHandler;
    private BasicProcessingRuntime processing = new BasicProcessingRuntime();
    private int recipeSelector;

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
        fluids = new BasicProcessingFluidStorage(
            Integer.MAX_VALUE, fluidInputAdapter, fluidOutputAdapter, changeListener
        );
        EnergyFamilyDefinition family = energyFamily(entry, config);
        long minimum = family.sizeIrrelevant() ? 1 : config.minimumInputUnits();
        long recommended = family.sizeIrrelevant() ? 1 : config.recommendedInputUnits();
        long maximum = family.sizeIrrelevant() ? 1 : config.maximumInputUnits();
        long capacity = Math.multiplyExact(config.maximumInputUnits(), ENERGY_BUFFER_TICKS);
        energyBuffer = new PacketEnergyBuffer(
            family, minimum, recommended, maximum, capacity
        );
        nativeEnergyHandler = new PacketEnergyCapabilityAdapter(energyBuffer, changeListener);
    }

    public BasicProcessingConfig config() {
        return config;
    }

    public BasicProcessingInventory inventory() {
        return inventory;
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

    public int recipeSelector() {
        return recipeSelector;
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
        Objects.requireNonNull(fluidRecipes, "fluidRecipes");
        BasicProcessingSnapshot before = processing.state();
        long energyBefore = energyBuffer.storedUnits();
        if (before.phase() == ProcessingPhase.IDLE) {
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

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag root = new CompoundTag();
        root.putInt(SCHEMA, PERSISTENCE_SCHEMA_VERSION);
        root.put(INVENTORY, inventory.serializeNBT(registries));
        root.put(FLUIDS, fluids.save());
        root.put(PROCESSING, BasicProcessingSnapshotNbt.write(processing.state()));
        root.putInt(RECIPE_SELECTOR, recipeSelector);
        return root;
    }

    public void load(CompoundTag root, HolderLookup.Provider registries) {
        if (!root.contains(SCHEMA, Tag.TAG_INT)
            || (root.getInt(SCHEMA) != 1
                && root.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION)
            || !root.contains(INVENTORY, Tag.TAG_COMPOUND)
            || !root.contains(FLUIDS, Tag.TAG_COMPOUND)
            || !root.contains(PROCESSING, Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Invalid basic-processing machine save");
        }
        int loadedSelector = root.getInt(SCHEMA) == 1 ? 0 : readRecipeSelector(root);
        ItemStackHandler validatedInventory = new ItemStackHandler(BasicProcessingInventory.SLOT_COUNT);
        validatedInventory.deserializeNBT(registries, root.getCompound(INVENTORY));
        BasicProcessingFluidStorage validatedFluids = new BasicProcessingFluidStorage(
            Integer.MAX_VALUE, fluidInputAdapter, fluidOutputAdapter, () -> { }
        );
        validatedFluids.load(root.getCompound(FLUIDS));
        BasicProcessingSnapshot validatedProcessing = BasicProcessingSnapshotNbt.read(
            root.getCompound(PROCESSING)
        );
        inventory.deserializeNBT(registries, root.getCompound(INVENTORY));
        fluids.load(root.getCompound(FLUIDS));
        processing.restoreState(validatedProcessing);
        recipeSelector = loadedSelector;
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
            List<MaterialFormStack> itemOutputs =
                BasicProcessingPlanner.potentialItemOutputs(recipe, batch);
            List<FluidVolume> fluidOutputs =
                BasicProcessingPlanner.potentialFluidOutputs(recipe, batch);
            if (!inventory.outputsFit(itemOutputs) || !fluids.outputsFit(fluidOutputs)) {
                continue;
            }
            BasicProcessingPlan plan = BasicProcessingPlanner.plan(
                config, recipe, fluids.semanticInputs(), batch, chanceRoll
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
