// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.content.CompleteContentCatalog;

public final class RuleMaterialProfiles {
    private RuleMaterialProfiles() {}
    private static final class Holder {
        static final RuleMaterialEvaluator EVALUATOR = new RuleMaterialEvaluator(MaterialCatalog.loadDefault());
        static final Map<MaterialId, RuleMaterialProfile> PROFILES = EVALUATOR.profiles();
        static final Map<String, List<MaterialId>> MEMBERS = EVALUATOR.memberships();
    }
    private static final class FormByproductsHolder {
        static final Map<String, List<RuleMaterialTarget>> BYPRODUCTS = Holder.EVALUATOR.formByproducts();
    }
    public static Map<MaterialId, RuleMaterialProfile> all() { return Holder.PROFILES; }
    public static Map<MaterialId, String> unresolved() { return Holder.EVALUATOR.unresolved(); }
    public static MaterialAmount formAmount(String modernFormPath) {
        if (modernFormPath == null || modernFormPath.isBlank())
            throw new IllegalArgumentException("Missing modern form path");
        var form = CompleteContentCatalog.loadDefault().form(modernFormPath)
            .orElseThrow(() -> new IllegalArgumentException("Unknown modern form: " + modernFormPath));
        return RuleMaterialEvaluator.formAmount(form.materialAmountExpression(), modernFormPath);
    }
    public static MaterialAmount formWeight(String modernFormPath) {
        if (modernFormPath == null || modernFormPath.isBlank())
            throw new IllegalArgumentException("Missing modern form path");
        var form = CompleteContentCatalog.loadDefault().form(modernFormPath)
            .orElseThrow(() -> new IllegalArgumentException("Unknown modern form: " + modernFormPath));
        return RuleMaterialEvaluator.formWeight(form.materialWeightExpression(), modernFormPath);
    }
    public static List<RuleMaterialTarget> formByproducts(String modernFormPath) {
        if (modernFormPath == null || modernFormPath.isBlank())
            throw new IllegalArgumentException("Missing modern form path");
        var result = FormByproductsHolder.BYPRODUCTS.get(modernFormPath);
        if (result == null) throw new IllegalArgumentException("Unknown modern form: " + modernFormPath);
        return result;
    }
    public static long oreMultiplier(MaterialId id) {
        require(id);
        return Holder.EVALUATOR.oreMultiplier(id);
    }
    public static MaterialId generifying(MaterialId id) {
        require(id);
        return Holder.EVALUATOR.generifying(id);
    }
    public static long toolDurability(MaterialId id) {
        require(id);
        return Holder.EVALUATOR.toolDurability(id);
    }
    public static RuleMaterialProfile require(MaterialId id) {
        RuleMaterialProfile profile = all().get(id);
        if (profile == null) profile = Holder.EVALUATOR.virtualProfile(id);
        if (profile == null) throw new IllegalArgumentException("Unresolved rule material: " + id
            + ": " + unresolved().getOrDefault(id, "unknown material identity"));
        return profile;
    }
    public static List<RuleMaterialProfile> members(String legacyAnySymbol) {
        String unresolved = Holder.EVALUATOR.unresolvedGroups().get(legacyAnySymbol);
        if (unresolved != null) throw new IllegalArgumentException("Unresolved legacy ANY group: " + legacyAnySymbol + ": " + unresolved);
        List<MaterialId> ids = Holder.MEMBERS.get(legacyAnySymbol);
        if (ids == null) throw new IllegalArgumentException("Unknown legacy ANY group: " + legacyAnySymbol);
        return ids.stream().map(RuleMaterialProfiles::require).toList();
    }
}
