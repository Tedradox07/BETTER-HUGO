package de.hugoutils.logic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Breaks a crafting goal down into raw materials and subtracts what is already there. */
public final class ShoppingCalculator {
    /** One raw material: total needed with an empty inventory and amount still missing. */
    public record Need(String id, long required, long missing) {
    }

    private ShoppingCalculator() {
    }

    public static List<Need> plan(String target, int amount, Map<String, Integer> inventory) {
        Map<String, Long> required = new LinkedHashMap<>();
        resolve(target, amount, new HashMap<>(), required, new HashSet<>());

        Map<String, Long> pool = new LinkedHashMap<>();
        inventory.forEach((id, count) -> pool.put(id, (long) count));
        Map<String, Long> missing = new LinkedHashMap<>();
        resolve(target, amount, pool, missing, new HashSet<>());

        Set<String> ids = new LinkedHashSet<>(required.keySet());
        ids.addAll(missing.keySet());
        List<Need> needs = new ArrayList<>();
        for (String id : ids) {
            long miss = missing.getOrDefault(id, 0L);
            needs.add(new Need(id, Math.max(required.getOrDefault(id, 0L), miss), miss));
        }
        return needs;
    }

    /** True when nothing is left to gather. */
    public static boolean isComplete(List<Need> needs) {
        return needs.stream().allMatch(n -> n.missing() == 0);
    }

    private static void resolve(String id, long amount, Map<String, Long> pool,
                                Map<String, Long> missing, Set<String> path) {
        long rest = take(id, amount, pool);
        if (rest <= 0) {
            return;
        }
        RecipeBook.Recipe recipe = RecipeBook.get(id);
        if (recipe == null || !path.add(id)) {
            missing.merge(id, rest, Long::sum);
            return;
        }
        long crafts = (rest + recipe.output() - 1) / recipe.output();
        recipe.ingredients().forEach((ingredient, count) ->
                resolve(ingredient, crafts * count, pool, missing, path));
        long surplus = crafts * recipe.output() - rest;
        if (surplus > 0) {
            pool.merge(id, surplus, Long::sum);
        }
        path.remove(id);
    }

    /** Removes up to {@code amount} matching items from the pool and returns what is left to get. */
    private static long take(String id, long amount, Map<String, Long> pool) {
        long rest = amount;
        for (Map.Entry<String, Long> entry : pool.entrySet()) {
            if (rest == 0) {
                break;
            }
            if (entry.getKey().equals(id) || RecipeBook.matchesTag(id, entry.getKey())) {
                long used = Math.min(rest, entry.getValue());
                entry.setValue(entry.getValue() - used);
                rest -= used;
            }
        }
        return rest;
    }
}
