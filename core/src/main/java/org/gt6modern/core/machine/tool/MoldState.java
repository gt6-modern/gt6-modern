// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.math.BigInteger;
import java.util.Objects;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;

/** Pure casting state; platform owns mold shapes, available forms and output stacks. */
public final class MoldState {
    public enum Kind { SOLIDIFIED, MELTDOWN }
    public record Event(Kind kind, MoltenMaterialState material, long temperatureKelvin) {}
    public record Snapshot(int version, long temperatureKelvin, Optional<MoltenMaterialState> content,
            Optional<MoltenMaterialState> output, boolean destroyed) {}
    private final ToolMaterialProfile vessel;
    private final MaterialAmount required;
    private final Function<MaterialId, RuleMaterialProfile> profiles;
    private long temperature;
    private MoltenMaterialState content;
    private MoltenMaterialState output;
    private boolean destroyed;
    public MoldState(ToolMaterialProfile vessel, MaterialAmount required, long initialKelvin,
            Function<MaterialId, RuleMaterialProfile> profiles) {
        this.vessel = Objects.requireNonNull(vessel);
        this.required = Objects.requireNonNull(required);
        this.profiles = Objects.requireNonNull(profiles);
        if (initialKelvin < 1) throw new IllegalArgumentException("Temperature must be positive");
        temperature = initialKelvin;
    }
    public long fill(MoltenMaterialState incoming, long kelvin, boolean outputFormExists) {
        if (destroyed || content != null || output != null || !outputFormExists || required.units() == 0) return 0;
        if (kelvin < 1) throw new IllegalArgumentException("Temperature must be positive");
        var material = profiles.apply(incoming.materialId());
        if (!vessel.acidProof() && material.hasProperty("ACID")) return 0;
        var numerator = BigInteger.valueOf(required.units()).multiply(BigInteger.valueOf(material.solidifying().amount().units()));
        var quotient = numerator.divideAndRemainder(BigInteger.valueOf(MaterialAmount.UNITS_PER_WHOLE));
        long consumed = quotient[0].add(quotient[1].signum() == 0 ? BigInteger.ZERO : BigInteger.ONE).longValueExact();
        if (consumed <= 0 || incoming.amount().units() < consumed) return 0;
        content = new MoltenMaterialState(incoming.materialId(), required);
        temperature = kelvin;
        return consumed;
    }
    public List<Event> tick(long ambientKelvin) {
        if (destroyed) return List.of();
        if (ambientKelvin < 1) throw new IllegalArgumentException("Temperature must be positive");
        temperature += Long.compare(ambientKelvin, temperature) * Math.min(5, Math.abs(ambientKelvin - temperature));
        if (content == null) return List.of();
        if (content.amount().units() == 0 && output == null) {
            content = null;
            temperature = ambientKelvin;
            return List.of();
        }
        var material = profiles.apply(content.materialId());
        if (temperature > material.boilingPointKelvin() || temperature > vessel.maximumTemperatureKelvin()) {
            var event = new Event(Kind.MELTDOWN, content, temperature);
            content = null;
            output = null;
            destroyed = true;
            return List.of(event);
        }
        if (temperature < material.meltingPointKelvin() && output == null) {
            output = new MoltenMaterialState(material.solidifying().materialId(), content.amount());
            content = new MoltenMaterialState(output.materialId(), MaterialAmount.ZERO);
            return List.of(new Event(Kind.SOLIDIFIED, output, temperature));
        }
        return List.of();
    }
    public Optional<MoltenMaterialState> takeOutput() {
        return takeOutput(new MaterialAmount(Long.MAX_VALUE));
    }
    public Optional<MoltenMaterialState> takeOutput(MaterialAmount maximum) {
        Objects.requireNonNull(maximum);
        if (output == null || maximum.units() == 0) return Optional.empty();
        long taken = Math.min(maximum.units(), output.amount().units());
        var result = new MoltenMaterialState(output.materialId(), new MaterialAmount(taken));
        long remaining = output.amount().units() - taken;
        output = remaining == 0 ? null : new MoltenMaterialState(output.materialId(), new MaterialAmount(remaining));
        return Optional.of(result);
    }
    public long temperatureKelvin() { return temperature; }
    public void cool(long coolingUnits) {
        if (coolingUnits < 0) throw new IllegalArgumentException("Cooling units must not be negative");
        if (!destroyed) temperature = coolingUnits >= temperature ? 1 : temperature - coolingUnits;
    }
    public Snapshot snapshot() { return new Snapshot(1, temperature, Optional.ofNullable(content), Optional.ofNullable(output), destroyed); }
    public void restore(Snapshot snapshot) {
        Objects.requireNonNull(snapshot);
        if (snapshot.version() != 1 || snapshot.temperatureKelvin() < 1) throw new IllegalArgumentException("Invalid mold snapshot");
        var restoredContent = snapshot.content().orElse(null);
        var restoredOutput = snapshot.output().orElse(null);
        if (snapshot.destroyed() && (restoredContent != null || restoredOutput != null)) throw new IllegalArgumentException("Destroyed mold retains content");
        if (restoredContent != null) {
            if (profiles.apply(restoredContent.materialId()) == null) throw new IllegalArgumentException("Unknown mold material");
            if (restoredContent.amount().units() != 0 && !restoredContent.amount().equals(required)) throw new IllegalArgumentException("Mold content does not match shape");
        }
        if (restoredOutput != null && (restoredContent == null || restoredContent.amount().units() != 0
                || !restoredContent.materialId().equals(restoredOutput.materialId()) || restoredOutput.amount().units() <= 0
                || restoredOutput.amount().units() > required.units())) {
            throw new IllegalArgumentException("Mold output does not match cast");
        }
        temperature = snapshot.temperatureKelvin();
        content = restoredContent;
        output = restoredOutput;
        destroyed = snapshot.destroyed();
    }
}
