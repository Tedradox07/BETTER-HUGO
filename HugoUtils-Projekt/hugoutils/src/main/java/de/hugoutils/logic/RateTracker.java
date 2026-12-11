package de.hugoutils.logic;

import java.util.HashMap;
import java.util.Map;

/** Counts items that newly arrive in the inventory, based on one snapshot per tick. */
public final class RateTracker {
    private Map<String, Integer> baseline;
    private boolean running;
    private long items;
    private long activeTicks;

    public void start() {
        running = true;
        baseline = null;
    }

    public void stop() {
        running = false;
        baseline = null;
    }

    public void reset() {
        items = 0;
        activeTicks = 0;
        baseline = null;
    }

    /**
     * @param counts    total amount per item currently in the inventory
     * @param countable false while changes must not count (open container, just joined)
     */
    public void tick(Map<String, Integer> counts, boolean countable) {
        if (!running) {
            return;
        }
        if (countable && baseline != null) {
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                int delta = entry.getValue() - baseline.getOrDefault(entry.getKey(), 0);
                if (delta > 0) {
                    items += delta;
                }
            }
            activeTicks++;
        }
        baseline = new HashMap<>(counts);
    }

    public boolean isRunning() {
        return running;
    }

    public long items() {
        return items;
    }

    public double seconds() {
        return activeTicks / 20.0;
    }

    public double perMinute() {
        return activeTicks == 0 ? 0 : items * 1200.0 / activeTicks;
    }

    public double perHour() {
        return perMinute() * 60;
    }
}
