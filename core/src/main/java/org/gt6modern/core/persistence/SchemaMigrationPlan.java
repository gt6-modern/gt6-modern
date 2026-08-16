// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.persistence;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;

/**
 * Immutable, one-version-at-a-time migration plan for semantic persistent state.
 *
 * <p>Each hook must return state at exactly {@code sourceVersion + 1}. Missing,
 * skipped, future and invalid versions fail closed instead of being guessed.</p>
 */
public final class SchemaMigrationPlan<T> {
    private final int currentVersion;
    private final ToIntFunction<T> versionReader;
    private final Map<Integer, UnaryOperator<T>> steps;

    private SchemaMigrationPlan(
        int currentVersion,
        ToIntFunction<T> versionReader,
        Map<Integer, UnaryOperator<T>> steps
    ) {
        if (currentVersion < 1) {
            throw new IllegalArgumentException("Current schema version must be positive");
        }
        this.currentVersion = currentVersion;
        this.versionReader = Objects.requireNonNull(versionReader, "versionReader");
        this.steps = Collections.unmodifiableMap(new LinkedHashMap<>(steps));
    }

    public static <T> Builder<T> builder(
        int currentVersion,
        ToIntFunction<T> versionReader
    ) {
        return new Builder<>(currentVersion, versionReader);
    }

    public int currentVersion() {
        return currentVersion;
    }

    public T migrate(T original) {
        T state = Objects.requireNonNull(original, "original");
        int version = versionReader.applyAsInt(state);
        requireSupported(version);
        while (version < currentVersion) {
            UnaryOperator<T> step = steps.get(version);
            if (step == null) {
                throw new IllegalArgumentException(
                    "No migration hook from schema " + version + " to " + (version + 1)
                );
            }
            state = Objects.requireNonNull(
                step.apply(state),
                "Migration hook returned null for schema " + version
            );
            int migratedVersion = versionReader.applyAsInt(state);
            if (migratedVersion != version + 1) {
                throw new IllegalStateException(
                    "Migration hook from schema " + version
                        + " produced schema " + migratedVersion
                        + " instead of " + (version + 1)
                );
            }
            version = migratedVersion;
        }
        return state;
    }

    private void requireSupported(int version) {
        if (version < 1 || version > currentVersion) {
            throw new IllegalArgumentException(
                "Unsupported persistent schema " + version
                    + "; current schema is " + currentVersion
            );
        }
    }

    public static final class Builder<T> {
        private final int currentVersion;
        private final ToIntFunction<T> versionReader;
        private final Map<Integer, UnaryOperator<T>> steps = new LinkedHashMap<>();

        private Builder(int currentVersion, ToIntFunction<T> versionReader) {
            if (currentVersion < 1) {
                throw new IllegalArgumentException("Current schema version must be positive");
            }
            this.currentVersion = currentVersion;
            this.versionReader = Objects.requireNonNull(versionReader, "versionReader");
        }

        public Builder<T> step(int sourceVersion, UnaryOperator<T> migration) {
            if (sourceVersion < 1 || sourceVersion >= currentVersion) {
                throw new IllegalArgumentException(
                    "Migration source must be between 1 and " + (currentVersion - 1)
                );
            }
            UnaryOperator<T> duplicate = steps.putIfAbsent(
                sourceVersion,
                Objects.requireNonNull(migration, "migration")
            );
            if (duplicate != null) {
                throw new IllegalArgumentException(
                    "Duplicate migration hook for schema " + sourceVersion
                );
            }
            return this;
        }

        public SchemaMigrationPlan<T> build() {
            return new SchemaMigrationPlan<>(currentVersion, versionReader, steps);
        }
    }
}
