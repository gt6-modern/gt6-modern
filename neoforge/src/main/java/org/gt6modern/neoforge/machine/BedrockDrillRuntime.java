// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.multiblock.BedrockDrillDeposit;
import org.gt6modern.core.multiblock.BedrockDrillRunState;
import org.gt6modern.core.recipe.ore.OreProcessingProfile;
import org.gt6modern.core.recipe.ore.generated.GeneratedReviewedOreProcessingProfiles;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.BedrockOreFloorBlockEntity;

/**
 * Platform runtime of the Bedrock Mining Drill (legacy 17999,
 * {@code MultiTileEntityBedrockDrill}). Core owns the deposit condition
 * ({@link BedrockDrillDeposit}) and the tick economy
 * ({@link BedrockDrillRunState}); this class owns the world access, the
 * platform handlers and persistence.
 *
 * <p>Legacy authority: energy is {@code TD.Energy.RU} with capacity 40000, an
 * injection guard at {@code mEnergy > 40000}, the input size window 1024/2048/
 * 4096 and {@code explode(6)} above 4096 (L274-L293); the only accepted fluid
 * is the {@code FluidsGT.LUBRICANT} family drained 100 mB all-or-nothing
 * (L155, L295-L300); the single slot refuses insertion and allows extraction
 * (L303-L308); an occupied slot is first moved into the neighbour above
 * (L152-L154).</p>
 *
 * <p>Deliberate modern differences (D156): the deposit layer is sampled by
 * {@link DepositSampler} because it sits outside the structure volume; the
 * legacy {@code oreBroken*} host blocks are replaced by the sampled material's
 * {@code ore} form (`gt6modern:form_ore` + the material component), since the
 * catalog's {@code ore_raw} form exists only for a reviewed subset of materials;
 * the per-dimension stone tables collapse onto the
 * modern vanilla palette; and the tank accepts the registered
 * {@code gt6modern:lubricant} fluid (the legacy family is catalog data).</p>
 */
public final class BedrockDrillRuntime {
    /** Legacy {@code getEnergyCapacity()} and the {@code mEnergy > 40000} guard. */
    public static final long ENERGY_CAPACITY = BedrockDrillRunState.ENERGY_CAPACITY;
    /** Legacy {@code getEnergySizeInputMax()} → {@code explode(6)}. */
    public static final long MAX_PACKET_SIZE = 4096L;
    /** Legacy {@code getEnergySizeInputRecommended()}. */
    public static final long RECOMMENDED_PACKET_SIZE = 2048L;
    /** Modern tank capacity: 160 mB-runs of lubricant, i.e. the legacy tank scale. */
    public static final int TANK_CAPACITY = 16_000;
    /** Legacy {@code explode(6)} mapped 1:1 onto the modern explosion power. */
    public static final float EXPLOSION_POWER = 6.0F;
    /** The registered modern lubricant fluid the tank accepts. */
    public static final ResourceLocation LUBRICANT =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "lubricant");
    /**
     * The material's ore form ({@code gt6modern:form_ore} + the material
     * component): the legacy {@code oreBroken*} host blocks carry the sampled
     * ore material, and {@code ore} is the catalog's ore form
     * ({@code StarterMaterialForms.ORE}).
     */
    static final String ORE_FORM = "ore";
    /** Legacy bedrock dust ({@code OP.dust.mat(MT.Bedrock)}) form. */
    static final String DUST_FORM = "dust";

    private static final String TAG = "gt6modern_bedrock_drill";
    private static final String SCHEMA = "schema";
    private static final int SCHEMA_VERSION = 1;
    private static volatile Map<MaterialId, List<MaterialId>> byproductCache;

    /** Nine deposit samples in legacy sweep order for the controller's column. */
    @FunctionalInterface
    public interface DepositSampler {
        List<BedrockDrillDeposit.Sample> sample(BlockPos controllerPos);
    }

    /** Moves the finished item into the inventory above; returns the remainder. */
    @FunctionalInterface
    public interface UpwardOutput {
        ItemStack move(BlockPos controllerPos, ItemStack stack);
    }

    private final Runnable changed;
    private final EnergyTypeId energyType;
    private final DepositSampler depositSampler;
    private final UpwardOutput upwardOutput;
    private final Runnable explosion;
    private final Set<ResourceLocation> acceptedFluids;
    private final IFluidHandler fluidHandler = new LubricantTank();
    private final IItemHandler itemHandler = new OutputSlot();
    private final Gt6EnergyHandler energyHandler = new RuInput();

    private BedrockDrillRunState.Snapshot state = BedrockDrillRunState.Snapshot.empty(0);
    private ItemStack output = ItemStack.EMPTY;

    public BedrockDrillRuntime(
        EnergyTypeId energyType,
        Set<ResourceLocation> acceptedFluids,
        DepositSampler depositSampler,
        UpwardOutput upwardOutput,
        Runnable explosion,
        Runnable changed
    ) {
        this.energyType = Objects.requireNonNull(energyType, "energyType");
        this.acceptedFluids = Set.copyOf(Objects.requireNonNull(acceptedFluids, "acceptedFluids"));
        this.depositSampler = Objects.requireNonNull(depositSampler, "depositSampler");
        this.upwardOutput = Objects.requireNonNull(upwardOutput, "upwardOutput");
        this.explosion = Objects.requireNonNull(explosion, "explosion");
        this.changed = Objects.requireNonNull(changed, "changed");
    }

    private static volatile BedrockDrillRunState.Spec overworldSpec;
    private static volatile BedrockDrillRunState.Spec netherSpec;

    /** The modern Overworld / Nether spec pair, resolved from the reviewed catalogs. */
    public static BedrockDrillRunState.Spec specFor(boolean nether) {
        BedrockDrillRunState.Spec cached = nether ? netherSpec : overworldSpec;
        if (cached == null) {
            cached = BedrockDrillRunState.Spec.forDimension(
                nether
                    ? BedrockDrillRunState.NETHER_STONES
                    : BedrockDrillRunState.OVERWORLD_STONES,
                bedrockDust()
            );
            if (nether) {
                netherSpec = cached;
            } else {
                overworldSpec = cached;
            }
        }
        return cached;
    }

    static Optional<MaterialId> bedrockDust() {
        MaterialId bedrock = MaterialId.gt6Modern("bedrock");
        return CompleteContentCatalog.loadDefault().supports(bedrock, DUST_FORM)
            ? Optional.of(bedrock) : Optional.empty();
    }

    /** Reviewed ore-processing byproducts (legacy {@code mByProducts}). */
    static Map<MaterialId, List<MaterialId>> byproducts() {
        Map<MaterialId, List<MaterialId>> cached = byproductCache;
        if (cached == null) {
            Map<MaterialId, List<MaterialId>> built = new HashMap<>();
            for (OreProcessingProfile profile : GeneratedReviewedOreProcessingProfiles.all()) {
                built.put(profile.materialId(), profile.byproducts());
            }
            cached = Map.copyOf(built);
            byproductCache = cached;
        }
        return cached;
    }

    public BedrockDrillRunState.Snapshot state() {
        return state;
    }

    public ItemStack outputStack() {
        return output;
    }

    public Gt6EnergyHandler energyHandler() {
        return energyHandler;
    }

    public IFluidHandler fluidHandler() {
        return fluidHandler;
    }

    public IItemHandler itemHandler() {
        return itemHandler;
    }

    public boolean runningPossible(boolean formed, boolean nether) {
        return BedrockDrillRunState.runningPossible(state, formed, specFor(nether));
    }

    /** One server tick: upward auto-output first, then the extraction attempt. */
    public void tickServer(Level level, BlockPos pos, boolean formed) {
        if (!output.isEmpty()) {
            output = upwardOutput.move(pos, output);
            changed.run();
        }
        if (!formed || !output.isEmpty()) {
            return;
        }
        BedrockDrillDeposit.Result deposit = BedrockDrillDeposit.evaluate(
            pos.getY() - level.getMinBuildHeight(), depositSampler.sample(pos));
        if (!deposit.valid()) {
            return;
        }
        BedrockDrillRunState.Result result = BedrockDrillRunState.tick(
            deposit.materials(), specFor(Level.NETHER.equals(level.dimension())), state, false, true,
            level.getRandom()::nextInt,
            material -> byproducts().getOrDefault(material, List.of()),
            BedrockDrillRunState.HexoriumSplit.NONE
        );
        if (!result.ran()) {
            return;
        }
        state = result.state();
        result.output().ifPresent(produced -> output = stackFor(produced));
        changed.run();
    }

    /** Legacy host block table reduced to the modern vanilla forms (D156). */
    ItemStack stackFor(BedrockDrillRunState.Output produced) {
        return switch (produced.form()) {
            case ORE, BYPRODUCT -> MaterialFormStacks.create(produced.material(), ORE_FORM, 1);
            case BEDROCK_DUST -> MaterialFormStacks.create(produced.material(), DUST_FORM, 1);
            case STONE -> new ItemStack(switch (produced.stone()) {
                case COBBLESTONE -> Items.COBBLESTONE;
                case COBBLED_DEEPSLATE -> Items.COBBLED_DEEPSLATE;
                case NETHERRACK -> Items.NETHERRACK;
            });
        };
    }

    /** The nine deposit cells of one controller column, in legacy sweep order. */
    public static List<BedrockDrillDeposit.Sample> worldSamples(Level level, BlockPos controllerPos) {
        List<BedrockDrillDeposit.Sample> samples = new java.util.ArrayList<>(9);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                samples.add(sampleAt(level, controllerPos.offset(i, -5, j)));
            }
        }
        return List.copyOf(samples);
    }

    /** Level-backed classification of one deposit cell. */
    public static BedrockDrillDeposit.Sample sampleAt(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.is(Blocks.BEDROCK)) {
            return BedrockDrillDeposit.Sample.plainBedrock();
        }
        boolean large = state.is(Gt6Blocks.BEDROCK_ORE_FLOOR.get());
        boolean small = state.is(Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get());
        if (!large && !small) {
            return BedrockDrillDeposit.Sample.foreign();
        }
        MaterialId material = level.getBlockEntity(pos) instanceof BedrockOreFloorBlockEntity floor
            && floor.state() != null ? floor.state().material() : null;
        if (material == null) {
            return BedrockDrillDeposit.Sample.foreign();
        }
        return large
            ? BedrockDrillDeposit.Sample.largeOre(material)
            : BedrockDrillDeposit.Sample.smallOre(material);
    }

    public CompoundTag save(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA, SCHEMA_VERSION);
        tag.putLong("energy", state.energy());
        tag.putInt("lubricant", state.lubricant());
        tag.putInt("stone_type", state.stoneType());
        if (!output.isEmpty()) {
            tag.put("output", output.save(registries));
        }
        return tag;
    }

    public void load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        if (tag == null || !tag.contains(SCHEMA, net.minecraft.nbt.Tag.TAG_INT)
            || tag.getInt(SCHEMA) != SCHEMA_VERSION) {
            return;
        }
        state = new BedrockDrillRunState.Snapshot(
            tag.getLong("energy"), tag.getInt("lubricant"), tag.getInt("stone_type"));
        output = tag.contains("output", net.minecraft.nbt.Tag.TAG_COMPOUND)
            ? ItemStack.parseOptional(registries, tag.getCompound("output")) : ItemStack.EMPTY;
    }

    /** Legacy {@code doInject}: capacity guard, size window and over-size explosion. */
    private final class RuInput implements Gt6EnergyHandler {
        @Override
        public EnergyTypeId energyType() {
            return energyType;
        }

        @Override
        public EnergyReception receive(EnergyPacket packet, boolean simulate) {
            if (!packet.energyType().equals(energyType)) {
                return new EnergyReception(0, state.energy(), false);
            }
            if (state.energy() > ENERGY_CAPACITY) {
                return new EnergyReception(0, state.energy(), true);
            }
            long size = packet.absoluteSize();
            if (size > MAX_PACKET_SIZE) {
                // Legacy returns aAmount here too: the over-sized packet is taken and
                // the machine explodes instead of accepting its units.
                if (!simulate) {
                    explosion.run();
                }
                return new EnergyReception(packet.packetCount(), state.energy(), true);
            }
            long units;
            try {
                units = packet.totalAbsoluteUnits();
            } catch (ArithmeticException overflow) {
                return new EnergyReception(0, state.energy(), false);
            }
            if (!simulate) {
                state = state.withEnergy(state.energy() + units);
                changed.run();
            }
            return new EnergyReception(packet.packetCount(), state.energy() + (simulate ? units : 0), false);
        }
    }

    /** Legacy {@code mTank}: lubricant only, drained 100 mB all-or-nothing. */
    private final class LubricantTank implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            checkTank(tank);
            return state.lubricant() > 0
                ? new FluidStack(BuiltInRegistries.FLUID.get(LUBRICANT), state.lubricant())
                : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            checkTank(tank);
            return TANK_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack fluid) {
            checkTank(tank);
            return !fluid.isEmpty()
                && acceptedFluids.contains(BuiltInRegistries.FLUID.getKey(fluid.getFluid()));
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!isFluidValid(0, resource)) {
                return 0;
            }
            int accepted = Math.min(resource.getAmount(), TANK_CAPACITY - state.lubricant());
            if (accepted <= 0) {
                return 0;
            }
            if (action.execute()) {
                state = state.withLubricant(state.lubricant() + accepted);
                changed.run();
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !BuiltInRegistries.FLUID.getKey(resource.getFluid())
                .equals(LUBRICANT)) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            int drained = Math.min(maxDrain, state.lubricant());
            if (drained <= 0) {
                return FluidStack.EMPTY;
            }
            if (action.execute()) {
                state = state.withLubricant(state.lubricant() - drained);
                changed.run();
            }
            return new FluidStack(BuiltInRegistries.FLUID.get(LUBRICANT), drained);
        }

        private void checkTank(int tank) {
            if (tank != 0) {
                throw new IllegalArgumentException("tank " + tank);
            }
        }
    }

    /** Legacy single slot: extraction only, insertion refused. */
    private final class OutputSlot implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            checkSlot(slot);
            return output;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            checkSlot(slot);
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            checkSlot(slot);
            if (output.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack extracted = output.copyWithCount(Math.min(amount, output.getCount()));
            if (!simulate) {
                output = output.getCount() > extracted.getCount()
                    ? output.copyWithCount(output.getCount() - extracted.getCount())
                    : ItemStack.EMPTY;
                changed.run();
            }
            return extracted;
        }

        @Override
        public int getSlotLimit(int slot) {
            checkSlot(slot);
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            checkSlot(slot);
            return false;
        }

        private void checkSlot(int slot) {
            if (slot != 0) {
                throw new IllegalArgumentException("slot " + slot);
            }
        }
    }
}
