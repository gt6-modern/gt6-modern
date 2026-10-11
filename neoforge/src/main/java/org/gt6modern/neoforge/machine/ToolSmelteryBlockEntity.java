// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.math.BigInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.core.machine.tool.SmelteryState;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;

/** Real crucible input ownership. Thermal conversion consumes this slot in the following stage. */
public final class ToolSmelteryBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_smeltery";
    private static final CompleteContentCatalog CONTENT_CATALOG = CompleteContentCatalog.loadDefault();
    private static final CompleteFluidCatalog FLUID_CATALOG = CompleteFluidCatalog.loadDefault();
    private static final FluidStackAdapter FLUID_ADAPTER = new FluidStackAdapter();
    private ItemStack pendingInput = ItemStack.EMPTY;
    private SmelteryState materials;
    public ToolSmelteryBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TOOL_SMELTERY.get(), pos, state);
    }
    /** Actual thermal state exposed to the B04 thermometer. */
    public long temperatureKelvin() {
        return materials().temperatureKelvin();
    }


    /** Aggregate weight of currently loaded materials; 0.0 when uninitialized. */
    public double contentsWeightKg() {
        if (materials == null) return 0.0;
        double total = 0.0;
        for (var content : materials.contents()) {
            total += RuleMaterialProfiles.require(content.materialId()).weight(content.amount());
        }
        return total;
    }

    public ItemStack takePendingInput() {
        ItemStack result = pendingInput;
        pendingInput = ItemStack.EMPTY;
        setChanged();
        return result;
    }
    /** Single-threaded, preflighted transfer of one complete receiving cast. */
    public boolean fillMoldAtSide(ToolMoltenReceiver mold, net.minecraft.core.Direction crucibleSide,
        net.minecraft.core.Direction moldSide) {
        if (level == null || level.isClientSide || mold == null || mold.getLevel() != level) return false;
        var source = materials();
        for (var content : source.contents()) {
            if (content.amount().units() <= 0) continue;
            var profile = RuleMaterialProfiles.require(content.materialId());
            if (source.temperatureKelvin() < profile.meltingPointKelvin()
                || !profile.smelting().materialId().equals(content.materialId())) continue;
            long accepted = mold.fillMold(content, source.temperatureKelvin(), moldSide, true);
            if (accepted <= 0) {
                // The legacy faucet may melt during an otherwise rejected pour.
                // Keep that receiver-specific effect without bypassing the
                // simulate contract for ordinary zero-accepting receivers.
                if (mold instanceof ToolFaucetBlockEntity faucet
                    && faucet.meltsOnRejectedOffer(content, source.temperatureKelvin(), moldSide)) {
                    mold.fillMold(content, source.temperatureKelvin(), moldSide, false);
                }
                continue;
            }
            if (accepted > content.amount().units()) continue;
            var before = source.snapshot();
            if (!source.remove(content.materialId(), new MaterialAmount(accepted))) return false;
            // The receiving method has no world callbacks and fills exactly a
            // complete cast or zero. Offer only the amount preflighted above.
            long committed = mold.fillMold(new MoltenMaterialState(content.materialId(), new MaterialAmount(accepted)),
                source.temperatureKelvin(), moldSide, false);
            if (committed == 0) { source.restore(before); return false; }
            if (committed != accepted) throw new IllegalStateException("Mold changed its complete-cast contract during transfer");
            setChanged();
            return true;
        }
        return false;
    }
    private SmelteryState materials() {
        if (materials == null) {
            var id = NamespacedId.parse(BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString());
            var profile = ToolThermalCatalog.all().get(id);
            if (profile == null) throw new IllegalStateException("Missing crucible profile " + id);
            materials = new SmelteryState(profile, level == null ? 293
                : ToolThermalEnvironment.ambientKelvin(level, worldPosition), RuleMaterialProfiles::require);
        }
        return materials;
    }
    public org.gt6modern.neoforge.energy.Gt6EnergyHandler nativeEnergyHandler(net.minecraft.core.Direction side) {
        return new org.gt6modern.neoforge.energy.Gt6EnergyHandler() {
            @Override public org.gt6modern.core.energy.EnergyTypeId energyType() {
                return org.gt6modern.core.energy.StarterEnergyTypes.HEAT;
            }
            @Override public boolean acceptsEnergyType(org.gt6modern.core.energy.EnergyTypeId offered) {
                return offered.equals(energyType()) || offered.equals(org.gt6modern.core.energy.StarterEnergyTypes.CRYO)
                    || offered.equals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH)
                    || offered.equals(org.gt6modern.core.energy.StarterEnergyTypes.VIS_IGNIS);
            }
            @Override public org.gt6modern.core.energy.EnergyReception receive(
                org.gt6modern.core.energy.EnergyPacket packet, boolean simulate) {
                long before = materials().snapshot().storedHeatUnits();
                if (level == null || level.isClientSide || !acceptsEnergyType(packet.energyType())) {
                    return new org.gt6modern.core.energy.EnergyReception(0, Math.max(0, before), false);
                }
                if (packet.energyType().equals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH)) {
                    if (!simulate && packet.signedSize() > 0) {
                        // WD.oxygen is true without Galacticraft's optional world
                        // provider; it is not a solid-block/collectable-air check.
                        materials().injectAir(packet.totalAbsoluteUnits(), true, MaterialId.gt6Modern("air"));
                        setChanged();
                    }
                    return new org.gt6modern.core.energy.EnergyReception(packet.packetCount(), Math.max(0, before), false);
                }
                long after;
                long delta = packet.energyType().equals(org.gt6modern.core.energy.StarterEnergyTypes.CRYO)
                    ? -packet.totalAbsoluteUnits() : packet.totalAbsoluteUnits();
                try {
                    after = Math.addExact(before, delta);
                } catch (ArithmeticException unrepresentableHeat) {
                    return new org.gt6modern.core.energy.EnergyReception(0, Math.max(0, before), false);
                }
                if (!simulate) {
                    materials().injectHeat(delta);
                    setChanged();
                }
                // This is the nonnegative buffer view, not a packet delta. Signed
                // thermal energy has its own complete snapshot representation.
                return new org.gt6modern.core.energy.EnergyReception(packet.packetCount(),
                    Math.max(0, simulate ? before : after), false);
            }
        };
    }
    /** Handles a recognized held fluid container, including source-defined rejection without fallback item behavior. */
    public boolean interactFluidContainer(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return false;
        var probe = FluidUtil.getFluidHandler(held.copyWithCount(1)).orElse(null);
        if (probe == null) return false;
        FluidStack contained = probe.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (!contained.isEmpty()) depositHeldFluid(player, hand, held, contained);
        else fillHeldContainer(player, hand, held);
        return true;
    }
    private void depositHeldFluid(Player player, InteractionHand hand, ItemStack held, FluidStack offered) {
        FluidVolume volume = FLUID_ADAPTER.toCore(offered).orElse(null);
        if (volume == null) return;
        FluidCatalogEntry association = FLUID_CATALOG.get(volume.fluidId()).orElse(null);
        if (association == null || association.materialId().isEmpty()
                || association.phase() == FluidPhase.GAS || association.phase() == FluidPhase.PLASMA
                || LegacyTapFluidClassification.isCatalogAcid(association)) return;
        MaterialId materialId = MaterialId.parse(association.materialId());
        var profile = RuleMaterialProfiles.require(materialId);
        long units = scaleFloor(volume.amountMb(), MaterialAmount.UNITS_PER_WHOLE,
            association.amountPerMaterialUnitMb());
        if (units <= 0) return;
        long incomingKelvin = Math.min(Math.max(association.temperatureKelvin(),
            Math.addExact(profile.meltingPointKelvin(), 25)), Math.subtractExact(profile.boilingPointKelvin(), 1));
        var incoming = new MoltenMaterialState(materialId, new MaterialAmount(units));
        SmelteryState target = materials();
        var before = target.snapshot();
        var candidate = new SmelteryState(ToolThermalCatalog.all().get(
            NamespacedId.parse(BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString())),
            before.temperatureKelvin(), RuleMaterialProfiles::require);
        candidate.restore(before);
        if (!candidate.add(java.util.List.of(incoming), incomingKelvin)) return;

        var commitContainer = FluidUtil.getFluidHandler(held.copyWithCount(1)).orElse(null);
        if (commitContainer == null) return;
        FluidStack drained = commitContainer.drain(offered, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty() || drained.getAmount() != offered.getAmount()
                || !FluidStack.isSameFluidSameComponents(drained, offered)) return;
        ItemStack output = commitContainer.getContainer().copy();
        if (!canDeliver(player, held, output)) return;
        if (!target.add(java.util.List.of(incoming), incomingKelvin)) {
            target.restore(before);
            throw new IllegalStateException("Smeltery fluid target changed after preflight");
        }
        deliverContainer(player, hand, held, output);
        setChanged();
    }
    private void fillHeldContainer(Player player, InteractionHand hand, ItemStack held) {
        SmelteryState source = materials();
        var lightest = source.contents().stream().filter(content -> content.amount().units() > 0)
            .min(java.util.Comparator.comparingDouble(content ->
                RuleMaterialProfiles.require(content.materialId()).gramsPerCubicCentimeter())).orElse(null);
        if (lightest == null) return;
        var profile = RuleMaterialProfiles.require(lightest.materialId());
        if (source.temperatureKelvin() < profile.meltingPointKelvin()) return;
        FluidCatalogEntry association = FLUID_CATALOG.entries().stream()
            .filter(entry -> entry.phase() == FluidPhase.LIQUID
                && entry.materialId().equals(lightest.materialId().toString()))
            .findFirst().orElse(null);
        if (association == null || association.temperatureKelvin() >= 320
                && source.temperatureKelvin() < association.temperatureKelvin()) return;
        long availableMb = scaleFloor(lightest.amount().units(), association.amountPerMaterialUnitMb(),
            MaterialAmount.UNITS_PER_WHOLE);
        if (availableMb <= 0) return;
        int offeredMb = (int) Math.min(Integer.MAX_VALUE, availableMb);
        FluidStack offered = FLUID_ADAPTER.toPlatform(new FluidVolume(association.id(), offeredMb));
        var commitContainer = FluidUtil.getFluidHandler(held.copyWithCount(1)).orElse(null);
        if (commitContainer == null) return;
        int accepted = commitContainer.fill(offered, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return;
        long removedUnits = scaleCeiling(accepted, MaterialAmount.UNITS_PER_WHOLE,
            association.amountPerMaterialUnitMb());
        var before = source.snapshot();
        var candidate = new SmelteryState(ToolThermalCatalog.all().get(
            NamespacedId.parse(BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString())),
            before.temperatureKelvin(), RuleMaterialProfiles::require);
        candidate.restore(before);
        if (!candidate.remove(lightest.materialId(), new MaterialAmount(removedUnits))) return;
        int filled = commitContainer.fill(offered.copyWithAmount(accepted), IFluidHandler.FluidAction.EXECUTE);
        if (filled != accepted) return;
        ItemStack output = commitContainer.getContainer().copy();
        if (!canDeliver(player, held, output)) return;
        if (!source.remove(lightest.materialId(), new MaterialAmount(removedUnits))) {
            source.restore(before);
            throw new IllegalStateException("Smeltery material source changed after preflight");
        }
        deliverContainer(player, hand, held, output);
        setChanged();
    }
    private static boolean canDeliver(Player player, ItemStack held, ItemStack output) {
        return held.getCount() == 1 || output.isEmpty()
            || player.getInventory().getSlotWithRemainingSpace(output) >= 0
            || player.getInventory().getFreeSlot() >= 0;
    }
    private static void deliverContainer(Player player, InteractionHand hand, ItemStack held, ItemStack output) {
        if (held.getCount() == 1) {
            player.setItemInHand(hand, output);
            return;
        }
        ItemStack delivered = output.copy();
        if (!delivered.isEmpty() && !(player.getInventory().add(delivered) && delivered.isEmpty())) {
            throw new IllegalStateException("Smeltery container output no longer fits after preflight");
        }
        held.shrink(1);
    }
    private static long scaleFloor(long amount, long numerator, long denominator) {
        return BigInteger.valueOf(amount).multiply(BigInteger.valueOf(numerator))
            .divide(BigInteger.valueOf(denominator)).longValueExact();
    }
    private static long scaleCeiling(long amount, long numerator, long denominator) {
        var quotient = BigInteger.valueOf(amount).multiply(BigInteger.valueOf(numerator))
            .divideAndRemainder(BigInteger.valueOf(denominator));
        return quotient[0].add(quotient[1].signum() == 0 ? BigInteger.ZERO : BigInteger.ONE).longValueExact();
    }
    public void takeColdMaterial(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!pendingInput.isEmpty()) {
            if (held.isEmpty()) player.setItemInHand(hand, takePendingInput());
            return;
        }
        var lightest = materials().contents().stream()
            .filter(content -> content.amount().units() > 0)
            .min(java.util.Comparator.comparingDouble(content ->
                RuleMaterialProfiles.require(content.materialId()).gramsPerCubicCentimeter())).orElse(null);
        if (lightest == null || materials().temperatureKelvin() >=
            RuleMaterialProfiles.require(lightest.materialId()).meltingPointKelvin()) return;
        MaterialAmount scrapAmount = RuleMaterialProfiles.formAmount("scrap_gt");
        if (lightest.amount().units() < scrapAmount.units()) return;
        if (!CONTENT_CATALOG.supports(lightest.materialId(), "scrap_gt")) return;
        ItemStack output = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:form_scrap_gt")));
        if (output.isEmpty()) return;
        output.set(Gt6DataComponents.MATERIAL_ID.get(), lightest.materialId().toString());
        if (!held.isEmpty() && (!ItemStack.isSameItemSameComponents(held, output)
            || held.getCount() >= held.getMaxStackSize())) return;
        if (!materials().remove(lightest.materialId(), scrapAmount)) return;
        if (held.isEmpty()) player.setItemInHand(hand, output); else held.grow(1);
        player.causeFoodExhaustion(.1F);
        setChanged();
    }
    private void convertPendingInput() {
        if (pendingInput.isEmpty() || level == null) return;
        var compound = org.gt6modern.core.machine.tool.ToolMaterialInput.fromCompound(
            NamespacedId.parse(BuiltInRegistries.ITEM.getKey(pendingInput.getItem()).toString()));
        if (!compound.isEmpty()) {
            if (materials().add(compound, ToolThermalEnvironment.ambientKelvin(level, worldPosition))) {
                pendingInput.shrink(1);
                setChanged();
            }
            return;
        }
        MaterialId materialId;
        String formPath;
        var form = pendingInput.getItem() instanceof MaterialFormItem itemForm ? itemForm.form()
            : pendingInput.getItem() instanceof org.gt6modern.neoforge.item.MaterialFormBlockItem blockForm ? blockForm.form() : null;
        if (form != null) {
            try {
                materialId = org.gt6modern.neoforge.item.MaterialFormStacks.material(pendingInput);
            } catch (IllegalArgumentException invalidMaterial) {
                return;
            }
            formPath = form.path();
            if (!CONTENT_CATALOG.supports(materialId, formPath)) return;
        } else {
            var input = new ItemStackRecipeAdapter().toCoreInput(pendingInput);
            if (input.isEmpty()) return;
            materialId = input.get().variant().materialId();
            formPath = input.get().variant().formId().value().path();
        }
        // The shared source projection handles ore crushing before ordinary prefix
        // quantities, including raw bundles and the STANDARD_ORE/DENSE_ORE tags.
        var inputMaterials = org.gt6modern.core.machine.tool.ToolMaterialInput.fromForm(materialId, formPath);
        if (materials().add(inputMaterials, ToolThermalEnvironment.ambientKelvin(level, worldPosition))) {
            pendingInput.shrink(1);
            setChanged();
        }
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, ToolSmelteryBlockEntity smeltery) {
        if (level.isClientSide) return;
        collectRain(level, pos, smeltery);
        smeltery.convertPendingInput();
        if (smeltery.materials != null) {
            var events = smeltery.materials.tick(ToolThermalEnvironment.ambientKelvin(level, pos),
                org.gt6modern.core.recipe.rule.AlloyRuleCatalog.all());
            if (dispatchWorldEvents(level, pos, events)) return;
            smeltery.setChanged();
        }
        if (!smeltery.pendingInput.isEmpty()) return;
        AABB opening = new AABB(pos.getX() + .125, pos.getY() + .125, pos.getZ() + .125,
            pos.getX() + .875, pos.getY() + 1.125, pos.getZ() + .875);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, opening,
            entity -> entity.isAlive() && !entity.getItem().isEmpty())) {
            ItemStack collected = item.getItem().copy();
            smeltery.pendingInput = collected;
            item.discard();
            smeltery.setChanged();
            break;
        }
    }

    private static void collectRain(Level level, BlockPos pos, ToolSmelteryBlockEntity smeltery) {
        BlockPos opening = pos.above();
        BlockState above = level.getBlockState(opening);
        var climate = level.getBiome(pos).value().getModifiedClimateSettings();
        if (level.getGameTime() % 600 != 10 || !level.isRaining() || !level.canSeeSky(opening)
            || climate.downfall() <= 0 || level.getBiome(pos).value().getBaseTemperature() < .2F
            || !above.getFluidState().isEmpty()
            || above.isFaceSturdy(level, opening, Direction.DOWN)
            || above.isFaceSturdy(level, opening, Direction.UP)) return;
        long rainfallHundredths = Math.max(1L, (long) (climate.downfall() * 100));
        if (level.isThundering()) rainfallHundredths = Math.multiplyExact(rainfallHundredths, 2);
        MaterialAmount amount = MaterialAmount.ofWholeFraction(rainfallHundredths, 1000);
        if (smeltery.materials().add(java.util.List.of(new MoltenMaterialState(
            MaterialId.gt6Modern("water"), amount)), ToolThermalEnvironment.ambientKelvin(level, pos))) {
            smeltery.setChanged();
        }
    }
    private static boolean dispatchWorldEvents(Level level, BlockPos pos, java.util.List<SmelteryState.Event> events) {
        boolean meltdown = false;
        for (var event : events) {
            switch (event.kind()) {
                case GAS_ESCAPED, BOILED, BURNED -> fizz(level, pos);
                case HEAT_DAMAGE -> damageNearby(level, pos, event.temperatureKelvin(), event.magnitude());
                case FIRE -> spreadFire(level, pos, event.magnitude());
                case EXPLODED -> {
                    level.explode(null, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5,
                        (float) event.magnitude(), Level.ExplosionInteraction.BLOCK);
                    return true;
                }
                case ACID_DESTROYED -> {
                    fizz(level, pos);
                    level.removeBlock(pos, false);
                    return true;
                }
                case MELTDOWN -> { fizz(level, pos); meltdown = true; }
                default -> { }
            }
        }
        if (meltdown) {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 1), 3);
            return true;
        }
        return false;
    }
    private static void fizz(Level level, BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,
            net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
    }
    private static void damageNearby(Level level, BlockPos pos, long kelvin, long multiplier) {
        if (kelvin <= 320 || multiplier <= 0) return;
        AABB range = new AABB(pos.getX() - 3, pos.getY() - 1, pos.getZ() - 3,
            pos.getX() + 4, pos.getY() + 4, pos.getZ() + 4);
        float amount = (float) Math.max(1, multiplier * (kelvin - 300) / 50.0);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, range)) {
            if (!ToolThermalProtection.protects(living, kelvin)) {
                living.hurt(living.damageSources().hotFloor(), amount);
            }
        }
    }
    private static void spreadFire(Level level, BlockPos pos, long attempts) {
        for (long i = 0; i < attempts; i++) {
            BlockPos target = pos.offset(level.random.nextInt(7) - 3,
                level.random.nextInt(5) - 1, level.random.nextInt(7) - 3);
            boolean checkFlammability = level.random.nextInt(3) != 0;
            if (!level.hasChunkAt(target) || !level.getWorldBorder().isWithinBounds(target)) continue;
            BlockState old = level.getBlockState(target);
            if (old.is(Blocks.FIRE) || old.is(Blocks.SOUL_FIRE)
                    || old.getFluidState().is(FluidTags.LAVA)
                    || !old.is(BlockTags.WOOL_CARPETS) && !old.getCollisionShape(level, target).isEmpty()) continue;
            boolean ignite = old.isFlammable(level, target, Direction.UP) || !checkFlammability;
            if (!ignite) {
                for (Direction direction : Direction.values()) {
                    BlockPos adjacentPos = target.relative(direction);
                    BlockState adjacent = level.getBlockState(adjacentPos);
                    if (adjacent.is(Blocks.CHEST) || adjacent.is(Blocks.TRAPPED_CHEST)
                            || adjacent.isFlammable(level, adjacentPos, direction.getOpposite())) {
                        ignite = true;
                        break;
                    }
                }
            }
            if (ignite) level.setBlock(target, BaseFireBlock.getState(level, target), 3);
        }
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString());
        if (!pendingInput.isEmpty()) data.put("pending_input", pendingInput.save(registries));
        if (materials != null) {
            var snapshot = materials.snapshot();
            CompoundTag thermal = new CompoundTag();
            thermal.putInt("version", snapshot.version());
            thermal.putLong("temperature", snapshot.temperatureKelvin());
            thermal.putLong("previous_temperature", snapshot.previousTemperatureKelvin());
            thermal.putLong("heat", snapshot.storedHeatUnits());
            thermal.putInt("cooldown", snapshot.cooldownTicks());
            thermal.putBoolean("new_content", snapshot.newContent());
            thermal.putBoolean("destroyed", snapshot.destroyed());
            var contents = new net.minecraft.nbt.ListTag();
            for (var material : snapshot.contents()) {
                CompoundTag entry = new CompoundTag();
                entry.putString("material", material.materialId().toString());
                entry.putLong("amount", material.amount().units());
                contents.add(entry);
            }
            thermal.put("contents", contents);
            data.put("thermal", thermal);
        }
        tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        if (data.getInt("version") != 1 || !data.getString("machine_id").equals(
            BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString())) return;
        ItemStack candidate = data.contains("pending_input", Tag.TAG_COMPOUND)
            ? ItemStack.parse(registries, data.getCompound("pending_input")).orElse(null) : ItemStack.EMPTY;
        if (candidate == null || candidate.getCount() > candidate.getMaxStackSize()) return;
        SmelteryState restored = null;
        if (data.contains("thermal", Tag.TAG_COMPOUND)) {
            var thermal = data.getCompound("thermal");
            try {
                var contents = new java.util.ArrayList<MoltenMaterialState>();
                for (Tag element : thermal.getList("contents", Tag.TAG_COMPOUND)) {
                    var entry = (CompoundTag) element;
                    contents.add(new MoltenMaterialState(MaterialId.parse(entry.getString("material")),
                        new MaterialAmount(entry.getLong("amount"))));
                }
                var id = NamespacedId.parse(BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString());
                restored = new SmelteryState(ToolThermalCatalog.all().get(id), 293, RuleMaterialProfiles::require);
                restored.restore(new SmelteryState.Snapshot(thermal.getInt("version"),
                    thermal.getLong("temperature"), thermal.getLong("previous_temperature"),
                    thermal.getLong("heat"), thermal.getInt("cooldown"), thermal.getBoolean("new_content"),
                    contents, thermal.getBoolean("destroyed")));
            } catch (IllegalArgumentException | ArithmeticException malformedThermalState) {
                return;
            }
        }
        pendingInput = candidate;
        materials = restored;
    }
}
