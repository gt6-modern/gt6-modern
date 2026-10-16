// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.gt6modern.core.machine.filter.FilterState.ItemIdentity;

/** Strict1031 envelope. The opaque display sample is never interpreted as an empty filter. */
public final class RetrieverCoverState {
    private static final Set<String> OLD = Set.of("signal", "mode", "slot");
    private static final Set<String> STATE = Set.of("signal", "mode", "slot", "retriever_schema", "pending");
    private static final Set<String> CONFIG = Set.of("inverted", "outward");
    private static final Set<String> SAMPLED = Set.of("inverted", "outward", "sample_carrier", "sample_variant", "sample_raw");
    private RetrieverCoverState() { }
    public static boolean isRetriever(AttachmentId id) { return RetrieverCoverProfile.find(id).isPresent(); }
    public static SideAttachment validate(SideAttachment input) {
        if (!isRetriever(input.id())) throw new IllegalArgumentException("Not Retriever1031");
        var config = input.configuration().values();
        if (!config.keySet().equals(CONFIG) && !config.keySet().equals(SAMPLED))
            throw new IllegalArgumentException("Invalid Retriever configuration");
        binary(config.get("inverted")); binary(config.get("outward"));
        var state = input.state().values();
        boolean old = state.keySet().equals(OLD);
        if (!old && !state.keySet().equals(STATE)) throw new IllegalArgumentException("Invalid Retriever state");
        integer(state.get("signal"), 0, 15); integer(state.get("mode"), 0, 15);
        integer(state.get("slot"), Short.MIN_VALUE, Short.MAX_VALUE);
        if (old) {
            if (!config.keySet().equals(CONFIG)) throw new IllegalArgumentException("Unversioned Retriever sample");
            return input.withState(input.state().with("retriever_schema", "1").with("pending", "0"));
        }
        if (!"1".equals(state.get("retriever_schema"))) throw new IllegalArgumentException("Unsupported Retriever schema");
        int pending = integer(state.get("pending"), Short.MIN_VALUE, Short.MAX_VALUE);
        if (!Integer.toString(pending).equals(state.get("pending"))) throw new IllegalArgumentException("Invalid Retriever pending");
        if (config.containsKey("sample_raw")) {
            // Payload interpretation is registry-aware and belongs to the platform. Preserve
            // unknown/malformed display bytes so paid covers and future data remain recoverable.
            new ItemIdentity(config.get("sample_carrier"), config.get("sample_variant"), Map.of());
        }
        return input;
    }
    public static SideAttachment fresh(AttachmentId id) {
        return validate(new SideAttachment(id, new AttachmentFields(Map.of("inverted", "0", "outward", "1")),
            new AttachmentFields(Map.of("signal", "0", "mode", "0", "slot", "-1"))));
    }
    public static short pending(SideAttachment value) { return Short.parseShort(validate(value).state().require("pending")); }
    public static boolean inverted(SideAttachment value) { return binary(validate(value).configuration().require("inverted")); }
    public static String rawSample(SideAttachment value) { return validate(value).configuration().values().get("sample_raw"); }
    public static ItemIdentity sample(SideAttachment value) {
        var fields = validate(value).configuration().values();
        return fields.containsKey("sample_raw") ? new ItemIdentity(fields.get("sample_carrier"), fields.get("sample_variant"), Map.of()) : null;
    }
    public static SideAttachment pending(SideAttachment value, short pending) {
        var checked = validate(value); return checked.withState(checked.state().with("pending", Short.toString(pending)));
    }
    public static SideAttachment toggle(SideAttachment value) {
        var checked = validate(value); return checked.withConfiguration(checked.configuration().with("inverted", inverted(checked) ? "0" : "1"));
    }
    public static SideAttachment clear(SideAttachment value) {
        var checked = validate(value); return checked.withConfiguration(new AttachmentFields(Map.of(
            "inverted", checked.configuration().require("inverted"), "outward", checked.configuration().require("outward"))));
    }
    public static SideAttachment capture(SideAttachment value, ItemIdentity sample, String raw) {
        var checked = validate(value);
        if (rawSample(checked) != null) return checked;
        var config = new TreeMap<>(checked.configuration().values());
        config.put("sample_carrier", sample.carrier()); config.put("sample_variant", sample.variant()); config.put("sample_raw", raw);
        return validate(checked.withConfiguration(new AttachmentFields(config)));
    }
    public static void validateVisual(AttachmentFields fields) {
        if (!fields.values().keySet().equals(Set.of("inverted"))) throw new IllegalArgumentException("Invalid Retriever visual");
        binary(fields.require("inverted"));
    }
    private static boolean binary(String text) {
        if (!"0".equals(text) && !"1".equals(text)) throw new IllegalArgumentException("Invalid Retriever boolean");
        return "1".equals(text);
    }
    private static int integer(String text, int min, int max) {
        int result = Integer.parseInt(text);
        if (result < min || result > max) throw new IllegalArgumentException("Invalid Retriever integer");
        return result;
    }
}
