// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialCatalogEntry;
import org.gt6modern.core.material.MaterialFactoryProfile;
import org.gt6modern.core.material.MaterialId;

/** Evaluates the pinned MT factories and ordered chains into the rule-facing projection.
 * Unknown relevant expressions reject their material; cosmetic methods are explicitly excluded.
 * Semantics: OreDictMaterial 469-492, 749-959, 1101-1148, 1451-1485.
 */
final class RuleMaterialEvaluator {
    static final String SOURCE = "/org/gt6modern/core/recipe/rule/generated/material-rule-source.tsv";
    static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private final MaterialCatalog catalog;
    private final Map<MaterialId, State> states = new LinkedHashMap<>();
    private final Map<MaterialId, String> unresolved = new TreeMap<>();
    private final Set<MaterialId> evaluating = new LinkedHashSet<>();
    private final Map<String, List<String>> tags = new LinkedHashMap<>();
    private final Map<String, LinkedHashSet<MaterialId>> any = new LinkedHashMap<>();
    private final Map<String, State> virtualStates = new LinkedHashMap<>();
    private final Map<MaterialId, State> virtualById = new LinkedHashMap<>();
    private final Map<String, String> unresolvedGroups = new TreeMap<>();
    private final List<String[]> supplemental = new ArrayList<>();

    RuleMaterialEvaluator(MaterialCatalog catalog) {
        this.catalog = catalog;
        loadSupplemental();
        catalog.entries().stream().sorted(Comparator.comparingInt(MaterialCatalogEntry::sourceLine))
            .forEach(entry -> {
                try { evaluate(entry); }
                catch (IllegalArgumentException failure) { unresolved.put(entry.id(), failure.getMessage()); }
            });
        applySupplemental("early");
        applyAny();
        applySupplemental("late");
        applySupplemental("late-glowstone");
    }

    Map<MaterialId, RuleMaterialProfile> profiles() {
        Map<MaterialId, RuleMaterialProfile> result = new TreeMap<>();
        states.forEach((id, state) -> { if (!unresolved.containsKey(id)) result.put(id, state.profile()); });
        return Collections.unmodifiableMap(result);
    }
    Map<MaterialId, String> unresolved() { return Collections.unmodifiableMap(unresolved); }
    Map<String, String> unresolvedGroups() { return Collections.unmodifiableMap(unresolvedGroups); }
    long toolDurability(MaterialId id) {
        State state = states.get(id);
        return (state == null ? virtualById.get(id) : state).toolDurability;
    }
    long oreMultiplier(MaterialId id) {
        State state = states.get(id);
        return (state == null ? virtualById.get(id) : state).oreMultiplier;
    }
    MaterialId generifying(MaterialId id) {
        State state = states.get(id);
        return (state == null ? virtualById.get(id) : state).targets.get("Generifying").materialId();
    }
    Map<String, List<RuleMaterialTarget>> formByproducts() {
        Map<String, FormCatalogEntry> formsByLegacy = new LinkedHashMap<>();
        Map<String, List<RuleMaterialTarget>> result = new LinkedHashMap<>();
        for (var form : CompleteContentCatalog.loadDefault().forms()) {
            formsByLegacy.put(form.legacyId(), form);
            result.put(form.path(), new ArrayList<>());
        }
        // OP639-738 appends to prefix lists; never substitute an ANY group's first member.
        for (String[] row : supplemental) {
            if (!row[0].equals("form-byproduct")) continue;
            var form = formsByLegacy.get(row[1]);
            if (form == null) throw new IllegalArgumentException("Unknown byproduct prefix: " + row[1]);
            var args = RuleMaterialExpressions.split(row[2], ',');
            if (args.size() != 2) throw new IllegalArgumentException("Invalid form byproduct: " + row[2]);
            String symbol = args.getFirst();
            MaterialId material;
            if (symbol.startsWith("ANY.")) {
                material = virtualProfile(virtual(symbol).id).materialId();
            } else {
                material = catalog.resolveLegacySymbol(symbol)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown byproduct material: " + symbol)).id();
                if (unresolved.containsKey(material))
                    throw new IllegalArgumentException("Unresolved byproduct material: " + symbol);
            }
            Number amount = RuleMaterialExpressions.number(args.get(1), token -> {
                Number unit = unitConstant(token);
                if (unit != null) return unit;
                if (token.endsWith(".mAmount")) {
                    var reference = formsByLegacy.get(token.substring(0, token.length() - ".mAmount".length()));
                    if (reference != null)
                        return formAmount(reference.materialAmountExpression(), reference.path()).units();
                }
                throw new IllegalArgumentException("Unknown byproduct amount: " + token);
            });
            if (!(amount instanceof Long)) throw new IllegalArgumentException("Noninteger byproduct amount: " + row[2]);
            result.get(form.path()).add(new RuleMaterialTarget(material, new MaterialAmount(amount.longValue())));
        }
        result.replaceAll((path, targets) -> List.copyOf(targets));
        return Collections.unmodifiableMap(result);
    }
    /**
     * The form structurally has no (positive) fixed material amount: legacy
     * HandlerMaterial130 excludes such prefixes, including the ore_raw=-1
     * sentinel. Distinct from other IllegalArgumentExceptions so data bugs in
     * amount expressions are not silently swallowed (issue #298).
     */
    static final class FixedMaterialAmountUnavailableException extends IllegalArgumentException {
        FixedMaterialAmountUnavailableException(String message) {
            super(message);
        }
    }

    static MaterialAmount formAmount(String expression, String path) {
        if (expression.isBlank()) throw new FixedMaterialAmountUnavailableException("No fixed material amount for form: " + path);
        // OreDictPrefix158-170: the first argument is amount; a second is only weight.
        String amountExpression = RuleMaterialExpressions.split(expression, ',').getFirst();
        Number amount = RuleMaterialExpressions.number(amountExpression, token -> {
            Number unit = unitConstant(token);
            if (unit == null) throw new IllegalArgumentException("Unknown form amount constant: " + token);
            return unit;
        });
        if (!(amount instanceof Long) || amount.longValue() <= 0)
            throw new FixedMaterialAmountUnavailableException("No positive fixed material amount for form: " + path);
        return new MaterialAmount(amount.longValue());
    }

    static MaterialAmount formWeight(String expression, String path) {
        if (expression == null || expression.isBlank())
            throw new IllegalArgumentException("Unknown weight for form: " + path);
        Number weight = RuleMaterialExpressions.number(expression, token -> {
            Number unit = unitConstant(token);
            if (unit == null) throw new IllegalArgumentException("Unknown weight constant: " + token);
            return unit;
        });
        if (!(weight instanceof Long) || weight.longValue() < 0)
            throw new IllegalArgumentException("Unknown weight for form: " + path);
        return new MaterialAmount(weight.longValue());
    }
    RuleMaterialProfile virtualProfile(MaterialId id) {
        State state = virtualById.get(id);
        if (state == null) return null;
        String failure = unresolvedGroups.get(state.symbol.substring(4));
        if (failure != null) throw new IllegalArgumentException("Unresolved virtual material " + id + ": " + failure);
        return state.profile();
    }
    Map<String, List<MaterialId>> memberships() {
        Map<String, List<MaterialId>> result = new TreeMap<>();
        any.forEach((name, ids) -> result.put(name, List.copyOf(ids)));
        return Collections.unmodifiableMap(result);
    }

    private State evaluate(MaterialCatalogEntry entry) {
        if (unresolved.containsKey(entry.id())) throw new IllegalArgumentException(
            entry.legacySymbol() + ": " + unresolved.get(entry.id()));
        if (states.containsKey(entry.id())) return states.get(entry.id());
        if (!evaluating.add(entry.id())) throw new IllegalArgumentException("Cyclic material stats: " + entry.legacySymbol());
        State state = new State(entry);
        try {
            state.factoryBody = true;
            factory(state, entry.factory(), entry.factoryArgumentExpressions(), 0);
            state.factoryBody = false;
            for (String expression : entry.propertyCallExpressions()) chain(state, expression);
            states.put(entry.id(), state);
            return state;
        } catch (IllegalArgumentException failure) {
            unresolved.put(entry.id(), entry.legacySymbol() + ": " + failure.getMessage());
            throw failure;
        } finally { evaluating.remove(entry.id()); }
    }

    private void factory(State state, String name, List<String> arguments, int depth) {
        if (depth > 64) throw new IllegalArgumentException("Recursive material factory: " + name);
        // MT.create(int,String) constructs exactly the source defaults in State.
        if (name.equals("create") && arguments.size() == 2) return;
        List<Factory> candidates = catalog.factoryProfiles(name).stream().map(Factory::new)
            .filter(f -> f.accepts(arguments)).sorted(Comparator.comparingInt(Factory::specificity).reversed()).toList();
        if (candidates.isEmpty()) throw new IllegalArgumentException("Unresolved factory overload: " + name + arguments);
        Factory selected = candidates.getFirst();
        String body = selected.body(arguments);
        if (Set.of("wood", "woodnormal", "stone").contains(name)
                && body.startsWith("OreDictMaterial rMaterial = ")) {
            // MT299-330: following statements register ore names/items, not material stats.
            body = "return " + body.substring("OreDictMaterial rMaterial = ".length(), body.indexOf(';') + 1);
        }
        if (name.equals("unknown") && body.startsWith("int aProtonsAndElectrons = ")) {
            // MT337-382: switches construct only the name and chemical symbol.
            body = body.substring(body.lastIndexOf("return "))
                .replace("aProtonsAndElectrons", "(" + arguments.getFirst() + "/10)")
                .replace("aNameOreDict", "\"" + state.entry.oreDictionaryName() + "\"")
                .replace("aSymbol", "\"\"");
        }
        if (!body.startsWith("return ") || !body.endsWith(";")) {
            throw new IllegalArgumentException("Unresolved factory body: " + name + " at " + selected.sourceLine);
        }
        List<RuleMaterialExpressions.Call> calls = RuleMaterialExpressions.calls(body.substring(7));
        if (calls.isEmpty()) throw new IllegalArgumentException("Empty factory " + name);
        var first = calls.getFirst();
        factory(state, first.name(), first.arguments(), depth + 1);
        for (int i = 1; i < calls.size(); i++) apply(state, calls.get(i));
    }

    private void chain(State state, String expression) {
        for (var call : RuleMaterialExpressions.calls(expression)) apply(state, call);
    }

    private void apply(State s, RuleMaterialExpressions.Call call) {
        List<String> a = call.arguments();
        switch (call.name()) {
            case "put", "add" -> a.forEach(value -> put(s, value));
            // OreDictMaterial418-419 enables the lens prefix as well as a platform ore alias.
            case "lens" -> s.properties.add("LENSES");
            // OreDictMaterial1193-1195 retains the original int/max/byte operation order.
            case "setOreMultiplier" -> s.oreMultiplier = (byte) Math.max(1, (int) integer(s, a.getFirst()));
            // OreDictMaterial880-885: null means self; this target is direct, always one U.
            case "setGenerifying" -> s.targets.put("Generifying",
                new RuleMaterialTarget(targetId(s, choose(s, a.getFirst())), MaterialAmount.ONE_WHOLE));
            case "remove" -> s.properties.remove(shortName(a.getFirst()));
            case "setStats" -> {
                s.melt = integer(s, a.get(2)); s.boil = integer(s, a.get(3));
                s.density = number(s, a.get(4)).doubleValue();
            }
            case "setStatsElement" -> s.density = number(s, a.getLast()).doubleValue();
            case "setDensity" -> s.density = number(s, a.getFirst()).doubleValue();
            case "heat", "setMeltingPoint", "setStatsEnergetic" -> heat(s, a);
            case "qual", "setQuality" -> quality(s, a);
            case "steal" -> {
                State other = reference(s, a.getFirst());
                s.melt = other.melt; s.boil = other.boil; s.density = other.density;
                copyQuality(s, other);
            }
            case "stealStatsElement" -> s.density = reference(s, a.getFirst()).density;
            case "setMcfg", "uumMcfg", "setAloy", "uumAloy" -> {
                if (call.name().startsWith("uum")) {
                    boolean synthesisable = true;
                    for (int i = 1; i < a.size(); i += 2)
                        synthesisable &= reference(s, a.get(i)).properties.contains("UUM");
                    if (synthesisable) s.properties.add("UUM");
                }
                composition(s, a);
                if (call.name().endsWith("Aloy")) alloy(s, "alloyCentrifuge", List.of());
            }
            case "alloySimple", "alloyCentrifuge", "alloyElectrolyzer" -> alloy(s, call.name(), a);
            case "setForging", "setPulver", "setSmelting", "setSolidifying", "setCrushing" -> {
                String name = call.name().substring(3);
                MaterialId id = targetId(s, choose(s, a.getFirst()));
                long amount = integer(s, a.get(1));
                s.targets.put(name, new RuleMaterialTarget(id, new MaterialAmount(amount)));
                if (name.equals("Smelting") && amount > 0) s.properties.add("MELTING");
            }
            case "setAllToTheOutputOf" -> {
                State other = a.getFirst().equals("null") ? s : reference(s, a.getFirst());
                long mul = a.size() == 3 ? integer(s, a.get(1)) : 1;
                long div = a.size() == 3 ? integer(s, a.get(2)) : 1;
                for (String target : List.of("Forging", "Pulver", "Smelting", "Solidifying", "Crushing")) {
                    if (a.size() == 1 && target.equals("Crushing")) continue;
                    RuleMaterialTarget value = other.targets.get(target);
                    long amount = value.amount().units() * mul / div;
                    s.targets.put(target, new RuleMaterialTarget(value.materialId(), new MaterialAmount(amount)));
                    if (target.equals("Smelting") && amount > 0) s.properties.add("MELTING");
                }
            }
            case "addReRegistrations" -> a.forEach(value -> register(s, value));
            case "addReRegistrationToThis" -> {
                if (s.symbol.startsWith("ANY.")) {
                    var members = any.get(s.symbol.substring(4));
                    for (String value : a) {
                        if (value.endsWith(".mToThis.toArray(ZL_MT)")) {
                            String name = value.substring(4, value.indexOf(".mToThis"));
                            members.addAll(any.get(name));
                        } else members.add(targetId(s, value));
                    }
                } else {
                    // Concrete destination re-registrations do not imply transitive ANY membership.
                    for (String value : a) targetId(s, value);
                }
            }
            case "addAlloyingRecipe" -> alloyRecipe(s, a.getFirst());
            // These methods were checked against OreDictMaterial and do not mutate this projection.
            case "aspects", "aspects_met_rad", "addAspects", "tooltip", "setTooltip", "setLocal",
                "setOriginalMod", "setTextures", "setRGBa", "setRGBaSolid", "setRGBaLiquid",
                "setRGBaGas", "setRGBaPlasma", "stealLooks", "hide", "handle",
                "setPriorityPrefix", "setFurnaceBurnTime", "addSourceOf",
                "visDefault", "visName", "visPrefix", "setRegistration",
                "setBending", "setBurning", "setCompressing", "setCutting", "setSmashing",
                "setWorking", "liquid", "gas", "plasma", "ores", "addIdenticalNames" -> { }
            default -> throw new IllegalArgumentException("Unresolved property call: " + call.name());
        }
    }

    private void heat(State s, List<String> a) {
        if (a.size() == 1 && isMaterial(s, a.getFirst())) {
            State other = reference(s, a.getFirst()); s.melt = other.melt; s.boil = other.boil;
        } else {
            s.melt = integer(s, a.getFirst());
            s.boil = a.size() == 1 ? s.melt * 2 : integer(s, a.get(1));
        }
    }
    private void quality(State s, List<String> a) {
        if (a.size() == 1 && isMaterial(s, a.getFirst())) { copyQuality(s, reference(s, a.getFirst())); return; }
        int type = a.size() == 1 ? s.toolType : a.size() == 4 ? (int) integer(s, a.getFirst()) : 3;
        s.quality = (int) Math.max(0, Math.min(15, integer(s, a.getLast())));
        s.toolDurability = Math.max(1, a.size() == 1 ? s.toolDurability : integer(s, a.get(a.size() - 2)));
        setToolType(s, type);
    }
    private void copyQuality(State s, State other) {
        s.quality = other.quality;
        s.toolDurability = Math.max(1, other.toolDurability);
        setToolType(s, other.toolType);
    }
    private void setToolType(State s, int type) {
        s.toolType = Math.max(0, Math.min(3, type));
        if (type > 0) s.properties.addAll(List.of("HAS_TOOL_STATS", "PARTS", "STICKS", "PLATES"));
        if (type < 3) s.properties.add("NO_ADVANCED_TOOLS");
    }
    private void alloy(State s, String method, List<String> heat) {
        s.properties.addAll(List.of("ALLOY", "DECOMPOSABLE", "CRUCIBLE_ALLOY"));
        if (method.equals("alloyCentrifuge")) s.properties.add("CENTRIFUGE");
        if (method.equals("alloyElectrolyzer")) s.properties.add("ELECTROLYSER");
        if (!heat.isEmpty()) heat(s, heat);
    }
    private void composition(State s, List<String> a) {
        long common = integer(s, a.getFirst()), sum = 0;
        List<State> components = new ArrayList<>();
        List<Long> amounts = new ArrayList<>();
        for (int i = 1; i < a.size(); i += 2) {
            components.add(reference(s, a.get(i)));
            long amount = integer(s, a.get(i + 1)); amounts.add(amount); sum += amount;
        }
        if (common == 0) common = sum / U;
        if (common <= 0) throw new IllegalArgumentException("Invalid composition divider");
        double divisor = 0;
        for (int i = 0; i < amounts.size(); i++) { amounts.set(i, amounts.get(i) / common); divisor += amounts.get(i); }
        if (divisor == 0) throw new IllegalArgumentException("Empty divided composition");
        double melt = 0, boil = 0, density = 0;
        for (int i = 0; i < amounts.size(); i++) {
            State c = components.get(i); long units = amounts.get(i);
            melt += (c.melt * units) / divisor;
            boil += (c.boil * units) / divisor;
            density += (c.density * units) / (double) U;
        }
        s.melt = Math.max(1, (long) melt); s.boil = Math.max(s.melt + 1, (long) boil); s.density = density;
    }
    private void alloyRecipe(State s, String expression) {
        var stacks = Pattern.compile("OM\\.stack\\(\\s*([\\w.]+)\\s*,").matcher(expression);
        boolean found = false;
        while (stacks.find()) {
            found = true;
            if (stacks.group(1).equals("Air")) continue;
            State component = reference(s, stacks.group(1));
            if (s.melt >= component.boil && !s.properties.contains("ELEMENT")) s.melt = Math.max(293, component.boil - 20);
        }
        if (!found) throw new IllegalArgumentException("Unresolved alloy configuration: " + expression);
    }

    private void put(State s, String raw) {
        String value = choose(s, raw).trim().replaceFirst("^\\((?:Object|TagData)\\[\\]\\)\\s*", "");
        if (value.startsWith("new ")) {
            int open = value.indexOf('{');
            if (open < 0 || !value.endsWith("}")) throw new IllegalArgumentException("Unresolved array: " + value);
            RuleMaterialExpressions.split(value.substring(open + 1, value.length() - 1), ',').forEach(v -> put(s, v));
        } else if (value.equals("null") || value.isEmpty() || value.startsWith("\"") || value.startsWith("MD.")) {
            // Null, alias strings, original-mod markers do not change the rule projection.
        } else if (value.startsWith("ANY.")) {
            register(s, value);
        } else if (tags.containsKey(shortName(value))) {
            String name = shortName(value);
            if (tags.get(name).isEmpty()) s.properties.add(name);
            else tags.get(name).forEach(v -> put(s, v));
        } else if (isMaterial(s, value)) {
            // Concrete re-registration is not a property and does not imply transitive ANY membership.
        } else {
            number(s, value); // A source Number sets furnace burn time, outside this projection.
        }
    }
    private void register(State s, String symbol) {
        if (!symbol.startsWith("ANY.")) { targetId(s, symbol); return; }
        String name = symbol.substring(4);
        if (name.equals("CaF2")) name = "Fluorite";
        LinkedHashSet<MaterialId> members = any.get(name);
        if (members == null) throw new IllegalArgumentException("Unknown ANY group " + symbol);
        members.add(s.id);
    }
    private String choose(State s, String value) {
        int question = value.indexOf('?');
        if (question < 0) return value;
        int nesting = 0, colon = -1;
        for (int i = question + 1; i < value.length(); i++) {
            if (value.charAt(i) == '?') nesting++;
            if (value.charAt(i) == ':' && nesting-- == 0) { colon = i; break; }
        }
        if (colon < 0) throw new IllegalArgumentException("Invalid conditional: " + value);
        return choose(s, test(s, value.substring(0, question).trim())
            ? value.substring(question + 1, colon).trim() : value.substring(colon + 1).trim());
    }
    private boolean test(State s, String condition) {
        if (condition.contains("||")) {
            for (String part : condition.split("\\|\\|")) if (test(s, part.trim())) return true;
            return false;
        }
        var equality = Pattern.compile("\"([^\"]*)\"\\.equals\\(\"([^\"]*)\"\\)").matcher(condition);
        if (equality.matches()) return equality.group(1).equals(equality.group(2));
        var comparison = Pattern.compile("(.+?)(<=|>=|==|!=|<|>)(.+)").matcher(condition);
        if (!comparison.matches()) throw new IllegalArgumentException("Unresolved condition: " + condition);
        double left = number(s, comparison.group(1)).doubleValue(), right = number(s, comparison.group(3)).doubleValue();
        return switch (comparison.group(2)) { case "<=" -> left <= right; case ">=" -> left >= right;
            case "==" -> left == right; case "!=" -> left != right; case "<" -> left < right; default -> left > right; };
    }
    private long integer(State s, String value) { return number(s, value).longValue(); }
    private static Number unitConstant(String token) {
        if (token.equals("U")) return U;
        if (token.equals("UD")) return (double) U;
        if (token.matches("U[0-9]+")) return U / Long.parseLong(token.substring(1));
        return null;
    }
    private Number number(State s, String value) {
        return RuleMaterialExpressions.number(choose(s, value), rawToken -> {
            String token = rawToken.startsWith("CS.") ? rawToken.substring(3) : rawToken;
            Number unit = unitConstant(token);
            if (unit != null) return unit;
            if (token.equals("C")) return 273L;
            if (token.equals("TICKS_PER_SMELT")) return 200L;
            if (token.equals("WEIGHT_AIR_G_PER_CUBIC_CENTIMETER")) return 0.0012;
            if (token.startsWith("DYE_INDEX_")) {
                int index = List.of("Black", "Red", "Green", "Brown", "Blue", "Purple", "Cyan", "LightGray",
                    "Gray", "Pink", "Lime", "Yellow", "LightBlue", "Magenta", "Orange", "White")
                    .indexOf(token.substring(10));
                if (index >= 0) return (long) index;
            }
            int dot = token.lastIndexOf('.');
            if (dot > 0) {
                State material = reference(s, token.substring(0, dot));
                return switch (token.substring(dot + 1)) {
                    case "mMeltingPoint" -> material.melt;
                    case "mBoilingPoint" -> material.boil;
                    case "mGramPerCubicCentimeter" -> material.density;
                    case "mToolQuality" -> material.quality;
                    case "mToolDurability" -> material.toolDurability;
                    default -> throw new IllegalArgumentException("Unresolved material field: " + token);
                };
            }
            throw new IllegalArgumentException("Unresolved numeric symbol: " + token);
        });
    }
    private State reference(State context, String symbol) {
        return symbol.startsWith("ANY.") ? virtual(symbol) : evaluate(entry(context, symbol));
    }
    private State virtual(String symbol) {
        String name = symbol.substring(4);
        if (name.equals("CaF2")) name = "Fluorite";
        State result = virtualStates.get(name);
        if (result == null) throw new IllegalArgumentException("Unknown virtual material: " + symbol);
        return result;
    }
    private MaterialId targetId(State context, String symbol) {
        if (symbol.equals("null")) return context.id;
        return symbol.startsWith("ANY.") ? virtual(symbol).id : entry(context, symbol).id();
    }
    private boolean isMaterial(State context, String symbol) {
        if (symbol.startsWith("ANY.")) return virtualStates.containsKey(symbol.substring(4)) || symbol.equals("ANY.CaF2");
        try { entry(context, symbol); return true; } catch (IllegalArgumentException ignored) { return false; }
    }
    private MaterialCatalogEntry entry(State context, String symbol) {
        String value = symbol.trim();
        if (!value.matches("[A-Za-z_][\\w.]*")) throw new IllegalArgumentException("Unresolved material reference: " + value);
        if (!value.startsWith("MT.")) {
            // Helpers are declared in MT, regardless of the nested class constructing a material.
            String parent = context.factoryBody || context.symbol.startsWith("ANY.") ? "MT."
                : context.symbol.substring(0, context.symbol.lastIndexOf('.') + 1);
            var scoped = catalog.resolveLegacySymbol(parent + value);
            if (scoped.isPresent()) return scoped.get();
            value = "MT." + value;
        }
        String exact = value;
        return catalog.resolveLegacySymbol(value).orElseThrow(() -> new IllegalArgumentException("Unknown material: " + exact));
    }
    private static String shortName(String value) { return value.substring(value.lastIndexOf('.') + 1).trim(); }

    private void loadSupplemental() {
        var stream = RuleMaterialEvaluator.class.getResourceAsStream(SOURCE);
        if (stream == null) throw new IllegalStateException("Missing material rule source: " + SOURCE);
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) throw new IllegalStateException("Invalid material rule source schema");
            for (String line; (line = reader.readLine()) != null;) {
                String[] fields = line.split("\\t", -1);
                if (fields.length != 3) throw new IllegalStateException("Invalid material rule source row");
                switch (fields[0]) {
                    case "tag" -> tags.put(fields[1], List.of());
                    case "tags" -> tags.put(fields[1], RuleMaterialExpressions.split(fields[2], ','));
                    case "any-name" -> {
                        any.put(fields[1], new LinkedHashSet<>());
                        State state = new State(fields[1]);
                        virtualStates.put(fields[1], state);
                        virtualById.put(state.id, state);
                    }
                    default -> supplemental.add(fields);
                }
            }
        } catch (java.io.IOException failure) { throw new IllegalStateException("Cannot load material rule source", failure); }
    }
    private void applySupplemental(String phase) {
        for (String[] row : supplemental) {
            if (phase.equals("late") && row[0].equals("late-any")) {
                // MT3395-3408 runs inside the same ordered late pass, never a transitive closure.
                var members = any.get(row[1]);
                if (members == null) throw new IllegalStateException("Unknown supplemental ANY group: " + row[1]);
                for (MaterialId id : members) {
                    State member = states.get(id);
                    if (member == null || unresolved.containsKey(id)) continue;
                    try { chain(member, row[2]); }
                    catch (IllegalArgumentException failure) { unresolved.put(id, failure.getMessage()); }
                }
                continue;
            }
            if (!row[0].equals(phase)) continue;
            var entry = catalog.resolveLegacySymbol("MT." + row[1]);
            if (entry.isEmpty()) entry = catalog.resolveLegacySymbol("MT.TECH." + row[1]);
            if (entry.isEmpty()) throw new IllegalStateException("Unknown supplemental material: " + row[1]);
            State s = states.get(entry.get().id());
            if (s == null || unresolved.containsKey(s.id)) continue;
            try {
                if (phase.equals("late-glowstone")) {
                    for (MaterialId id : any.get("Glowstone")) {
                        var member = catalog.get(id).orElseThrow();
                        if (!member.legacySymbol().equals("MT.Glowstone")) chain(s, row[2].replace("tMat", member.legacySymbol()));
                    }
                } else chain(s, row[2]);
            } catch (IllegalArgumentException failure) { unresolved.put(s.id, failure.getMessage()); }
        }
    }
    private void applyAny() {
        for (String[] row : supplemental) {
            if (!row[0].equals("any-init")) continue;
            State state = virtualStates.get(row[1]);
            for (var call : RuleMaterialExpressions.calls(row[2])) {
                try { apply(state, call); }
                catch (IllegalArgumentException failure) { unresolvedGroups.put(row[1], failure.getMessage()); }
            }
        }
        any.put("CaF2", any.get("Fluorite"));
    }

    private static final class State {
        final MaterialCatalogEntry entry;
        final MaterialId id;
        final String symbol;
        boolean factoryBody;
        int quality, toolType;
        long toolDurability;
        byte oreMultiplier = 1; // OreDictMaterial223 field initializer, not an unresolved fallback.
        long melt = 1000, boil = 3000;
        double density = 1.0;
        final Set<String> properties = new LinkedHashSet<>();
        final Map<String, RuleMaterialTarget> targets = new LinkedHashMap<>();
        State(MaterialCatalogEntry entry) {
            this(entry, entry.id(), entry.legacySymbol());
        }
        State(String anyName) {
            this(null, MaterialId.gt6Modern("any/" + anyName.replaceAll("([a-z])([A-Z])", "$1_$2")
                .toLowerCase(Locale.ROOT)), "ANY." + anyName);
            properties.addAll(List.of("UNUSED_MATERIAL", "INVALID_MATERIAL", "IGNORE_IN_COLOR_LOG"));
        }
        private State(MaterialCatalogEntry entry, MaterialId id, String symbol) {
            this.entry = entry;
            this.id = id;
            this.symbol = symbol;
            // OreDictMaterial295 initializes the generifying target to this material and U.
            for (String name : List.of("Forging", "Pulver", "Smelting", "Solidifying", "Crushing", "Generifying"))
                targets.put(name, new RuleMaterialTarget(id, MaterialAmount.ONE_WHOLE));
        }
        RuleMaterialProfile profile() {
            return new RuleMaterialProfile(id, quality, melt, boil, density, properties,
                targets.get("Forging"), targets.get("Pulver"), targets.get("Smelting"),
                targets.get("Solidifying"), targets.get("Crushing"));
        }
    }

    private static final class Factory {
        final List<String> parameters;
        final String sourceBody;
        final int sourceLine;
        Factory(MaterialFactoryProfile profile) {
            String source = profile.normalizedSource();
            int open = source.indexOf('('), end = RuleMaterialExpressions.close(source, open);
            parameters = RuleMaterialExpressions.split(source.substring(open + 1, end), ',');
            sourceBody = source.substring(source.indexOf('{', end) + 1, source.lastIndexOf('}')).trim();
            sourceLine = profile.sourceLine();
        }
        boolean accepts(List<String> args) {
            boolean variable = !parameters.isEmpty() && parameters.getLast().contains("...");
            int fixed = parameters.size() - (variable ? 1 : 0);
            if (args.size() < fixed || (!variable && args.size() != fixed)) return false;
            for (int i = 0; i < fixed; i++) {
                String type = parameters.get(i).split("\\s+")[0], value = args.get(i).trim();
                if (type.equals("String") && !value.startsWith("\"")) return false;
                if (type.equals("TextureSet[]") && !value.startsWith("SET_") && !value.startsWith("TextureSet.")) return false;
                if (type.equals("TagData[]") && !value.startsWith("G_") && !value.startsWith("new ")) return false;
                if (type.equals("TagData") && (value.startsWith("G_") || value.startsWith("new ") || value.matches("-?\\d.*"))) return false;
                if (Set.of("int", "long", "double", "float", "byte").contains(type)
                        && (value.startsWith("SET_") || value.startsWith("new ") || value.startsWith("\"")
                        || value.startsWith("TD.") || value.startsWith("MD.") || value.startsWith("ANY.")
                        || (value.matches("[A-Z_]+") && !Set.of("C", "U", "UD", "TICKS_PER_SMELT").contains(value)))) return false;
            }
            return true;
        }
        int specificity() { return parameters.size(); }
        String body(List<String> args) {
            Map<String, String> substitutions = new LinkedHashMap<>();
            for (int i = 0; i < parameters.size(); i++) {
                String parameter = parameters.get(i);
                String name = parameter.substring(parameter.lastIndexOf(' ') + 1);
                substitutions.put(name, parameter.contains("...")
                    ? "new Object[] {" + String.join(", ", args.subList(i, args.size())) + "}" : args.get(i));
            }
            StringBuilder result = new StringBuilder();
            var matcher = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|[A-Za-z_][A-Za-z_0-9]*").matcher(sourceBody);
            int position = 0;
            while (matcher.find()) {
                result.append(sourceBody, position, matcher.start());
                result.append(substitutions.getOrDefault(matcher.group(), matcher.group()));
                position = matcher.end();
            }
            return result.append(sourceBody.substring(position)).toString();
        }
    }
}
