// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.HashSet;
import java.math.BigInteger;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.AlloyRuleCatalog;

/** Unit-based crucible state, independent of world and inventory adapters. */
public final class SmelteryState {
    public enum Kind { GAS_ESCAPED, BOILED, BURNED, ACID_DESTROYED, EXPLODED, MELTED, SOLIDIFIED, MELTDOWN, FIRE, HEAT_DAMAGE, ALLOYED }
    public record Event(Kind kind, MoltenMaterialState material, long temperatureKelvin, long magnitude) {}
    public record Snapshot(int version, long temperatureKelvin, long previousTemperatureKelvin,
            long storedHeatUnits, int cooldownTicks, boolean newContent,
            List<MoltenMaterialState> contents, boolean destroyed) {
        public Snapshot { contents = List.copyOf(contents); }
    }
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    public static final long CAPACITY_UNITS = 16 * U;
    private final ToolMaterialProfile vessel;
    private final Function<MaterialId, RuleMaterialProfile> profiles;
    private final Map<MaterialId, Long> content = new LinkedHashMap<>();
    private long temperature;
    private long energy;
    private long previousTemperature;
    private int cooldown = 100;
    private boolean newContent;
    private boolean destroyed;
    public SmelteryState(ToolMaterialProfile vessel, long initialKelvin,
            Function<MaterialId, RuleMaterialProfile> profiles) {
        this.vessel = Objects.requireNonNull(vessel);
        this.profiles = Objects.requireNonNull(profiles);
        if (initialKelvin < 1) throw new IllegalArgumentException("Temperature must be positive");
        temperature = initialKelvin;
    }
    public boolean add(List<MoltenMaterialState> incoming, long kelvin) {
        if (destroyed) return false;
        if (kelvin < 1) throw new IllegalArgumentException("Temperature must be positive");
        long total = content.values().stream().reduce(0L, Math::addExact);
        for (var stack : incoming) total = Math.addExact(total, stack.amount().units());
        if (total > CAPACITY_UNITS) return false;
        double oldWeight = weight();
        double addedWeight = incoming.stream().mapToDouble(stack -> profiles.apply(stack.materialId()).weight(stack.amount())).sum();
        long mixedTemperature = temperature;
        if (oldWeight + addedWeight > 0) {
            long difference = Math.abs(temperature - kelvin);
            long denominator = (long) (oldWeight + addedWeight);
            long scaled = denominator == 0 ? difference : scale(difference, (long) oldWeight, denominator);
            mixedTemperature = kelvin + Long.compare(temperature, kelvin) * scaled;
        }
        var updated = new LinkedHashMap<>(content);
        for (var stack : incoming) {
            var material = profiles.apply(stack.materialId());
            var target = mixedTemperature >= material.meltingPointKelvin() && kelvin < material.meltingPointKelvin()
                ? material.smelting() : mixedTemperature < material.meltingPointKelvin() && kelvin >= material.meltingPointKelvin()
                ? material.solidifying() : null;
            if (target == null) updated.merge(stack.materialId(), stack.amount().units(), Math::addExact);
            else {
                Objects.requireNonNull(profiles.apply(target.materialId()), "Unresolved phase target");
                long converted = scale(stack.amount().units(), target.amount().units(), U);
                if (converted > 0) updated.merge(target.materialId(), converted, Math::addExact);
            }
        }
        temperature = mixedTemperature;
        content.clear();
        content.putAll(updated);
        newContent = true;
        return true;
    }
    public void injectHeat(long signedHeatUnits) { if (!destroyed) energy = Math.addExact(energy, signedHeatUnits); }
    public long injectAir(long positiveKineticUnits, boolean oxygen, MaterialId air) {
        if (destroyed || !oxygen || positiveKineticUnits <= 0) return 0;
        long total = content.values().stream().reduce(0L, Math::addExact);
        long available = Math.max(0, CAPACITY_UNITS - total);
        long amount = BigInteger.valueOf(positiveKineticUnits).multiply(BigInteger.valueOf(U / 1000))
            .min(BigInteger.valueOf(available)).longValueExact();
        return amount > 0 && add(List.of(new MoltenMaterialState(air, new MaterialAmount(amount))), temperature) ? amount : 0;
    }
    public long pourInto(MoldState mold, boolean outputFormExists) {
        return pourInto(mold, id -> outputFormExists);
    }
    public long pourInto(MoldState mold, Predicate<MaterialId> outputFormExists) {
        if (destroyed) return 0;
        for (var entry : content.entrySet()) {
            var material = profiles.apply(entry.getKey());
            if (temperature >= material.meltingPointKelvin() && material.smelting().materialId().equals(entry.getKey())) {
                long accepted = mold.fill(new MoltenMaterialState(entry.getKey(), new MaterialAmount(entry.getValue())), temperature,
                    outputFormExists.test(material.solidifying().materialId()));
                if (accepted > 0) { entry.setValue(entry.getValue() - accepted); return accepted; }
            }
        }
        return 0;
    }
    /** Crucible mold-input accepts the complete offer, or a single U fallback. */
    public long fill(MoltenMaterialState incoming, long kelvin) {
        if (incoming.amount().units() <= 0) return 0;
        if (add(List.of(incoming), kelvin)) return incoming.amount().units();
        if (incoming.amount().units() > U && add(List.of(new MoltenMaterialState(incoming.materialId(), MaterialAmount.ONE_WHOLE)), kelvin)) return U;
        return 0;
    }
    /** Commit a platform-preflighted extraction; rejected requests leave every unit untouched. */
    public boolean remove(MaterialId materialId, MaterialAmount amount) {
        if (destroyed || amount.units() <= 0) return false;
        long available = content.getOrDefault(materialId, 0L);
        if (available < amount.units()) return false;
        content.put(materialId, available - amount.units());
        return true;
    }
    /** Single-threaded server transaction with no externally visible intermediate state. */
    public long transferTo(SmelteryState receiver) {
        Objects.requireNonNull(receiver);
        if (destroyed || receiver == this) return 0;
        for (var entry : content.entrySet()) {
            var material = profiles.apply(entry.getKey());
            if (temperature >= material.meltingPointKelvin() && material.smelting().materialId().equals(entry.getKey())) {
                long accepted = receiver.fill(new MoltenMaterialState(entry.getKey(), new MaterialAmount(entry.getValue())), temperature);
                if (accepted > 0) {
                    entry.setValue(entry.getValue() - accepted);
                    return accepted;
                }
            }
        }
        return 0;
    }
    /** No-alloy tick for callers that have explicitly selected an empty rule set. */
    public List<Event> tick(long ambientKelvin) { return tick(ambientKelvin, List.of()); }
    public List<Event> tick(long ambientKelvin, List<AlloyRuleCatalog.Rule> rules) {
        if (destroyed) return List.of();
        if (ambientKelvin < 1) throw new IllegalArgumentException("Temperature must be positive");
        var events = new ArrayList<Event>();
        alloy(rules, events);
        var added = new LinkedHashMap<MaterialId, Long>();
        var iterator = content.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var material = profiles.apply(entry.getKey());
            var stack = new MoltenMaterialState(entry.getKey(), new MaterialAmount(entry.getValue()));
            if (entry.getValue() <= 0 || entry.getKey().value().path().equals("air")) {
                iterator.remove();
            } else if (material.gramsPerCubicCentimeter() <= 0.0012) {
                events.add(new Event(Kind.GAS_ESCAPED, stack, temperature, 0));
                iterator.remove();
            } else if (temperature >= material.boilingPointKelvin() ||
                    (temperature > 313 && material.hasProperty("FLAMMABLE") && !material.hasProperty("UNBURNABLE") && !material.hasProperty("MELTING"))) {
                events.add(new Event(temperature >= material.boilingPointKelvin() ? Kind.BOILED : Kind.BURNED, stack, temperature, 0));
                iterator.remove();
                if (material.boilingPointKelvin() >= 320) events.add(new Event(Kind.HEAT_DAMAGE, stack, material.boilingPointKelvin(), 2));
                if (material.boilingPointKelvin() >= 2000) events.add(new Event(Kind.FIRE, stack, temperature, Math.max(1, scale(stack.amount().units(), 9, U))));
                if (material.hasProperty("EXPLOSIVE")) {
                    long strength = stack.amount().units() >= CAPACITY_UNITS ? 6 : 1 + scale(stack.amount().units(), 5, CAPACITY_UNITS);
                    events.add(new Event(Kind.EXPLODED, stack, temperature, strength));
                    content.clear();
                    destroyed = true;
                    return List.copyOf(events);
                }
            } else if (!vessel.acidProof() && material.hasProperty("ACID")) {
                events.add(new Event(Kind.ACID_DESTROYED, stack, temperature, 0));
                content.clear();
                destroyed = true;
                return List.copyOf(events);
            } else {
                var target = temperature >= material.meltingPointKelvin() && (previousTemperature < material.meltingPointKelvin() || newContent)
                    ? material.smelting() : temperature < material.meltingPointKelvin() && (previousTemperature >= material.meltingPointKelvin() || newContent)
                    ? material.solidifying() : null;
                if (target != null) {
                    Objects.requireNonNull(profiles.apply(target.materialId()), "Unresolved phase target");
                    long amount = scale(entry.getValue(), target.amount().units(), U);
                    if (!target.materialId().equals(entry.getKey()) || amount != entry.getValue()) {
                        events.add(new Event(temperature >= material.meltingPointKelvin() ? Kind.MELTED : Kind.SOLIDIFIED,
                            new MoltenMaterialState(target.materialId(), new MaterialAmount(amount)), temperature, entry.getValue()));
                    }
                    iterator.remove();
                    if (amount > 0) added.merge(target.materialId(), amount, Math::addExact);
                }
            }
        }
        added.forEach((id, amount) -> content.merge(id, amount, Math::addExact));
        newContent = false;
        previousTemperature = temperature;
        long required = 1 + (long) (weight() / 100);
        long conversions = energy / required;
        if (cooldown > 0) cooldown--;
        if (conversions != 0) {
            energy -= conversions * required;
            temperature = Math.addExact(temperature, conversions);
            cooldown = 100;
        }
        if (cooldown <= 0) { cooldown = 10; temperature += Long.compare(ambientKelvin, temperature); }
        temperature = Math.max(temperature, Math.min(200, ambientKelvin));
        if (temperature > vessel.maximumTemperatureKelvin()) {
            events.add(new Event(Kind.MELTDOWN, null, temperature, 0));
            if (temperature >= 320) events.add(new Event(Kind.HEAT_DAMAGE, null, temperature, 2));
            events.add(new Event(Kind.FIRE, null, temperature, temperature / 25));
            content.clear();
            destroyed = true;
        }
        return List.copyOf(events);
    }
    private void alloy(List<AlloyRuleCatalog.Rule> rules, List<Event> events) {
        AlloyRuleCatalog.Rule selected = null;
        long maximumYield = 0;
        long selectedConversions = 0;
        // D134: content order is semantic; unspecified per-material HashMap reference
        // order is represented by the catalog's stable source registration order.
        var candidates = new ArrayList<AlloyRuleCatalog.Rule>();
        var visitedProducts = new HashSet<MaterialId>();
        for (var materialId : content.keySet()) {
            if (temperature < profiles.apply(materialId).meltingPointKelvin()) continue;
            for (var reference : rules) {
                if (visitedProducts.contains(reference.product()) || reference.undividedComponents().stream()
                        .noneMatch(component -> component.materialId().equals(materialId))) continue;
                visitedProducts.add(reference.product());
                for (var candidate : rules) if (candidate.product().equals(reference.product())) candidates.add(candidate);
            }
        }
        for (var rule : candidates) {
            if (temperature < profiles.apply(rule.product()).meltingPointKelvin()) continue;
            int solid = 0;
            boolean anyMolten = false;
            long conversions = Long.MAX_VALUE;
            for (var component : rule.undividedComponents()) {
                boolean molten = temperature >= profiles.apply(component.materialId()).meltingPointKelvin();
                if (!molten) solid++; else anyMolten = true;
                long unitsPerConversion = Math.max(1, component.amount().units() / U);
                conversions = Math.min(conversions, content.getOrDefault(component.materialId(), 0L) / unitsPerConversion);
            }
            if (!anyMolten || solid > 1 || conversions <= 0) continue;
            long yield = Math.multiplyExact(conversions, rule.commonDivider());
            if (yield > maximumYield) { selected = rule; selectedConversions = conversions; maximumYield = yield; }
        }
        if (selected == null) return;
        var updated = new LinkedHashMap<>(content);
        for (var component : selected.undividedComponents()) {
            var product = BigInteger.valueOf(selectedConversions).multiply(BigInteger.valueOf(component.amount().units()));
            var ratio = product.divideAndRemainder(BigInteger.valueOf(U));
            long consumed = ratio[0].add(ratio[1].signum() == 0 ? BigInteger.ZERO : BigInteger.ONE).longValueExact();
            long remaining = updated.get(component.materialId()) - consumed;
            if (remaining < 0) throw new IllegalArgumentException("Alloy component ratio cannot consume available material");
            updated.put(component.materialId(), remaining);
        }
        updated.merge(selected.product(), maximumYield, Math::addExact);
        content.clear();
        content.putAll(updated);
        events.add(new Event(Kind.ALLOYED, new MoltenMaterialState(selected.product(), new MaterialAmount(maximumYield)), temperature, selectedConversions));
    }
    private double weight() {
        double result = vessel.material().weight(new MaterialAmount(7 * U));
        for (var entry : content.entrySet()) result += profiles.apply(entry.getKey()).weight(new MaterialAmount(entry.getValue()));
        return result;
    }
    private static long scale(long amount, long numerator, long denominator) {
        return BigInteger.valueOf(amount).multiply(BigInteger.valueOf(numerator)).divide(BigInteger.valueOf(denominator)).longValueExact();
    }
    public long temperatureKelvin() { return temperature; }
    public long storedHeatUnits() { return energy; }
    public Snapshot snapshot() { return new Snapshot(1, temperature, previousTemperature, energy, cooldown, newContent, contents(), destroyed); }
    public void restore(Snapshot snapshot) {
        Objects.requireNonNull(snapshot);
        if (snapshot.version() != 1 || snapshot.temperatureKelvin() < 1 || snapshot.previousTemperatureKelvin() < 0
                || snapshot.cooldownTicks() < 0 || snapshot.cooldownTicks() > 100) throw new IllegalArgumentException("Invalid crucible snapshot");
        var restored = new LinkedHashMap<MaterialId, Long>();
        long total = 0;
        for (var stack : snapshot.contents()) {
            if (profiles.apply(stack.materialId()) == null) throw new IllegalArgumentException("Unknown crucible material");
            if (restored.putIfAbsent(stack.materialId(), stack.amount().units()) != null) throw new IllegalArgumentException("Duplicate crucible material");
            total = Math.addExact(total, stack.amount().units());
        }
        if (snapshot.destroyed() && !restored.isEmpty()) throw new IllegalArgumentException("Destroyed crucible retains content");
        if (total > CAPACITY_UNITS) throw new IllegalArgumentException("Crucible snapshot exceeds capacity");
        content.clear();
        content.putAll(restored);
        temperature = snapshot.temperatureKelvin();
        previousTemperature = snapshot.previousTemperatureKelvin();
        energy = snapshot.storedHeatUnits();
        cooldown = snapshot.cooldownTicks();
        newContent = snapshot.newContent();
        destroyed = snapshot.destroyed();
    }
    public List<MoltenMaterialState> contents() {
        return content.entrySet().stream().map(entry -> new MoltenMaterialState(entry.getKey(), new MaterialAmount(entry.getValue()))).toList();
    }
}
