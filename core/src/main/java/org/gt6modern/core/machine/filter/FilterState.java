// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.filter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.gt6modern.core.registry.NamespacedId;

/** Source rule semantics only. Ghost render stacks and persistent codecs belong to the platform. */
public final class FilterState {
    public static final int SLOT_COUNT = 54;

    public enum Mode { EMPTY, EXACT, RELAXED, WILDCARD, FLUID }

    /** Reviewed old Item carrier, metadata-equivalent variant, and optional old-NBT equivalent. */
    public record ItemIdentity(String carrier, String variant, Map<String, String> optionalData) {
        public ItemIdentity {
            if (carrier == null || carrier.isBlank() || variant == null || variant.isBlank()) {
                throw new IllegalArgumentException("Missing filter item identity");
            }
            optionalData = Collections.unmodifiableMap(new TreeMap<>(Objects.requireNonNull(optionalData)));
            optionalData.forEach((key, value) -> {
                if (key == null || key.isBlank() || value == null) {
                    throw new IllegalArgumentException("Invalid optional item data");
                }
            });
        }
    }

    public record Rule(Mode mode, ItemIdentity identity, String fluidId) {
        public Rule {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(fluidId, "fluidId");
            if (mode == Mode.EMPTY) {
                if (identity != null || !fluidId.isEmpty()) throw new IllegalArgumentException("Nonempty empty rule");
            } else if (mode == Mode.FLUID) {
                if (identity != null) throw new IllegalArgumentException("Fluid rule has item identity");
                NamespacedId.parse(fluidId);
            } else {
                Objects.requireNonNull(identity, "identity");
                if (!fluidId.isEmpty()) throw new IllegalArgumentException("Item rule has fluid identity");
            }
        }

        public static Rule empty() { return new Rule(Mode.EMPTY, null, ""); }
        public static Rule item(ItemIdentity identity) {
            return new Rule(identity.optionalData().isEmpty() ? Mode.RELAXED : Mode.EXACT, identity, "");
        }
        public static Rule fluid(String fluid) { return new Rule(Mode.FLUID, null, fluid); }
        public Rule relaxed() {
            return switch (mode) {
                case EXACT -> new Rule(Mode.RELAXED, identity, "");
                case RELAXED -> new Rule(Mode.WILDCARD, identity, "");
                default -> this;
            };
        }
        public boolean matches(ItemIdentity candidate) {
            if (candidate == null || identity == null || !identity.carrier().equals(candidate.carrier())) return false;
            return mode == Mode.WILDCARD || identity.variant().equals(candidate.variant())
                && (mode == Mode.RELAXED || mode == Mode.EXACT && identity.optionalData().equals(candidate.optionalData()));
        }
    }

    private final FilterProfile profile;
    private List<Rule> rules = Collections.nCopies(SLOT_COUNT, Rule.empty());
    private boolean inverted;
    private String prefix = "";

    public FilterState(FilterProfile profile) { this.profile = Objects.requireNonNull(profile); }
    public FilterProfile profile() { return profile; }
    public boolean inverted() { return inverted; }
    public String prefix() { return prefix; }
    public Rule rule(int slot) { return rules.get(slot); }
    public List<Rule> rules() { return rules; }

    public boolean setRule(int slot, Rule rule) {
        if (profile.prefix()) throw new IllegalStateException("Prefix filters have no list rules");
        Objects.checkIndex(slot, SLOT_COUNT);
        Objects.requireNonNull(rule);
        if (rule.mode() == Mode.FLUID && !profile.fluid()
                || rule.identity() != null && !profile.inventory()) {
            throw new IllegalArgumentException("Rule medium is not supported by this filter");
        }
        if (rules.get(slot).equals(rule)) return false;
        List<Rule> next = new ArrayList<>(rules);
        next.set(slot, rule);
        rules = List.copyOf(next);
        return true;
    }

    public boolean setPrefix(String value) {
        if (!profile.prefix()) throw new IllegalStateException("Slot filter has no prefix");
        requirePrefix(value);
        if (prefix.equals(value)) return false;
        prefix = value;
        return true;
    }

    public boolean setInverted(boolean value) {
        if (inverted == value) return false;
        inverted = value;
        return true;
    }

    public boolean toggleInverted() { inverted = !inverted; return true; }

    public boolean clear() {
        boolean changed = inverted || !prefix.isEmpty() || rules.stream().anyMatch(r -> r.mode() != Mode.EMPTY);
        inverted = false;
        prefix = "";
        rules = Collections.nCopies(SLOT_COUNT, Rule.empty());
        return changed;
    }

    /** Duplicate suppression ignores inversion, as the source compares allowInput to mInverted. */
    public boolean matchesAny(ItemIdentity candidate) { return rules.stream().anyMatch(rule -> rule.matches(candidate)); }
    public boolean matchesFluid(String fluid) {
        return rules.stream().anyMatch(rule -> rule.mode() == Mode.FLUID && rule.fluidId().equals(fluid));
    }
    public int firstEmpty() {
        for (int i = 0; i < SLOT_COUNT; i++) if (rules.get(i).mode() == Mode.EMPTY) return i;
        return -1;
    }

    public boolean allowsItem(ItemIdentity candidate, List<String> memberships) {
        if (!profile.inventory() || candidate == null) return false;
        if (profile.prefix()) return !prefix.isEmpty() && (memberships.contains(prefix) != inverted);
        return matchesAny(candidate) != inverted;
    }
    public boolean allowsFluid(String fluid) {
        if (!profile.fluid() || fluid == null || fluid.isEmpty()) return false;
        return profile.prefix() || matchesFluid(fluid) != inverted;
    }

    /** Commit an entirely validated source snapshot; no partially applied state on failure. */
    public void replace(boolean inverted, String prefix, List<Rule> rules) {
        Objects.requireNonNull(rules);
        if (rules.size() != SLOT_COUNT) throw new IllegalArgumentException("Expected 54 rules");
        requirePrefix(prefix);
        FilterState staged = new FilterState(profile);
        if (profile.prefix()) {
            if (rules.stream().anyMatch(rule -> rule.mode() != Mode.EMPTY)) throw new IllegalArgumentException("Prefix list payload");
            staged.setPrefix(prefix);
        } else {
            if (!prefix.isEmpty()) throw new IllegalArgumentException("Unexpected prefix");
            for (int i = 0; i < SLOT_COUNT; i++) staged.setRule(i, rules.get(i));
        }
        this.inverted = inverted;
        this.prefix = staged.prefix;
        this.rules = List.copyOf(staged.rules);
    }

    private static void requirePrefix(String prefix) {
        if (prefix == null || !prefix.isEmpty() && !prefix.matches("[a-z0-9_./-]+")) {
            throw new IllegalArgumentException("Invalid prefix identity");
        }
    }
}
