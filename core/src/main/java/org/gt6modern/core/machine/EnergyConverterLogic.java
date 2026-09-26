// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/**
 * P12-E06 slice S2: pure-core port of the legacy
 * {@code TileEntityBase10EnergyConverter} + {@code TE_Behavior_Energy_Converter}
 * family-conversion semantics.
 *
 * <p>Legacy carried over: the stored energy converts from the input family's
 * recommended packet size to the output family's recommended packet size
 * ({@code UT.Code.units(storage, inRec, outRec, F)} — floor division); an
 * emission mode 1-15 caps the per-tick output via
 * {@code units(outMax, 16, 16-mode)}; output below the output minimum cannot
 * emit; output above the output maximum either clamps (limit-consumption
 * inputs like RU/steam) or overloads on chunk-load timer &gt; 2 (dumping the
 * storage); the multiplier scales the emitted packet count/size; waste-energy
 * mode drains the input maximum per pass.</p>
 */
public final class EnergyConverterLogic {
    private final long inputRecommended;
    private final long inputMaximum;
    private final long outputRecommended;
    private final long outputMinimum;
    private final long outputMaximum;
    private final long multiplier;
    private final boolean limitConsumption;
    private final boolean wasteEnergy;

    /** Outcome of one conversion pass. */
    public record ConversionResult(
        long outputUnits,
        long storageEnergy,
        boolean canEmit,
        boolean overloaded
    ) {
    }

    public EnergyConverterLogic(
        long inputRecommended,
        long outputRecommended,
        long outputMinimum,
        long outputMaximum,
        long multiplier,
        boolean limitConsumption,
        boolean wasteEnergy
    ) {
        this.inputRecommended = inputRecommended;
        this.inputMaximum = inputRecommended * 2;
        this.outputRecommended = outputRecommended;
        this.outputMinimum = outputMinimum;
        this.outputMaximum = outputMaximum;
        this.multiplier = multiplier;
        this.limitConsumption = limitConsumption;
        this.wasteEnergy = wasteEnergy;
    }

    /** Legacy {@code UT.Code.units(x, from, to, F)}: floor division. */
    public static long units(long value, long from, long to) {
        return value * to / from;
    }

    /** Legacy {@code UT.Code.units(x, from, to, T)}: ceil division (conservative up-rounding). */
    public static long unitsCeil(long value, long from, long to) {
        if (from <= 0 || to <= 0) return 0;
        return (value * to + from - 1) / from;
    }

    /**
     * One conversion pass over the storage energy. Faithful to legacy
     * {@code TE_Behavior_Energy_Converter.doConversion}.
     *
     * @param storageEnergy the energy currently in the internal capacitor
     * @param mode          emission mode 0 = as much as possible, 1-15 = capped
     * @param timer         the block's timer (chunk-load overload gate)
     */
    public ConversionResult convert(long storageEnergy, int mode, long timer) {
        // Legacy: tOutput = UT.Code.units(mStorage.mEnergy, inRec, outRec, F).
        long output = units(storageEnergy, inputRecommended, outputRecommended);
        // Legacy: if aMode > 0, cap by units(outMax, 16, 16-aMode, F).
        if (mode > 0) {
            output = Math.min(output, units(outputMaximum, 16, 16 - mode));
        }
        // Legacy: mCanEmitEnergy = (tOutput >= mEnergyOUT.mMin).
        boolean canEmit = output >= outputMinimum;
        // Legacy: if tOutput > mEnergyOUT.mMax → limit or overload.
        if (canEmit && output > outputMaximum) {
            if (limitConsumption) {
                output = outputMaximum;
            } else if (timer > 2) {
                return new ConversionResult(output, storageEnergy, true, true);
            } else {
                // Legacy startup dump: storage = 0. canEmit was already true
                // (set before the max check); NOT overloaded.
                return new ConversionResult(output, 0, true, false);
            }
        }
        // Legacy: if mWasteEnergy → drain the input maximum per pass
        // (unitsCeil(inMax, 16, 16-aMode)) — ceil per legacy T flag.
        // This runs after the emit gate, outside the canEmit check.
        long storage = storageEnergy;
        if (wasteEnergy) {
            storage = Math.max(0, storage - unitsCeil(inputMaximum, 16, 16 - mode));
        }
        return new ConversionResult(
            canEmit ? output : 0, storage, canEmit, false
        );
    }

    /**
     * Storage deduction after {@code packets} were emitted at {@code output}
     * units each. Legacy:
     * {@code units(emittedPackets * tOutput, outRec * mult, inRec, T)} — the
     * {@code T} flag means conservative ceil rounding to prevent sub-unit
     * residual energy gain per pass.
     */
    public long storageDeduction(long packets, long output) {
        return unitsCeil(packets * output, outputRecommended * multiplier, inputRecommended);
    }

    public long multiplier() {
        return multiplier;
    }
}
