package space.qclid.arcanum.skills.perk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Right-click harvesting, extra crops, hoe area harvest, double yield and twins for the Farming skill. */
public final class FarmingPerks {

    private final int harvestLevel;
    private final int extraDropLevel;
    private final double extraDropChance;
    private final int area3Level;
    private final int area5Level;
    private final int doubleYieldLevel;
    private final int twinsLevel;
    private final double twinsChance;
    private final TreeMap<Integer, List<String>> milestones = new TreeMap<>();

    public FarmingPerks(int harvestLevel, int extraDropLevel, double extraDropChance, int area3Level,
                        int area5Level, int doubleYieldLevel, int twinsLevel, double twinsChance) {
        this.harvestLevel = harvestLevel;
        this.extraDropLevel = extraDropLevel;
        this.extraDropChance = clamp(extraDropChance);
        this.area3Level = area3Level;
        this.area5Level = area5Level;
        this.doubleYieldLevel = doubleYieldLevel;
        this.twinsLevel = twinsLevel;
        this.twinsChance = clamp(twinsChance);
        add(harvestLevel, "Right-click harvest and replant");
        add(extraDropLevel, percent(this.extraDropChance) + " extra crops");
        add(area3Level, "Hoe harvests 3x3");
        add(twinsLevel, percent(this.twinsChance) + " twins when breeding");
        add(area5Level, "Hoe harvests 5x5");
        add(doubleYieldLevel, "Double crop yield");
    }

    public static FarmingPerks defaults() {
        return new FarmingPerks(25, 50, 0.25, 75, 150, 150, 100, 0.15);
    }

    private static double clamp(double v) {
        return Math.min(1.0, Math.max(0.0, v));
    }

    private static String percent(double v) {
        return Math.round(v * 100) + "%";
    }

    private void add(int level, String text) {
        milestones.computeIfAbsent(level, k -> new ArrayList<>()).add(text);
    }

    public boolean rightClickHarvest(int level) {
        return level >= harvestLevel;
    }

    public double extraDropChance(int level) {
        return level >= extraDropLevel ? extraDropChance : 0.0;
    }

    /** Blocks harvested around the clicked crop with a hoe: 0 = just the crop, 1 = 3x3, 2 = 5x5. */
    public int hoeRadius(int level) {
        if (level >= area5Level) return 2;
        if (level >= area3Level) return 1;
        return 0;
    }

    public boolean doubleYield(int level) {
        return level >= doubleYieldLevel;
    }

    public double twinsChance(int level) {
        return level >= twinsLevel ? twinsChance : 0.0;
    }

    /** Text for the GUI, or {@code null} when everything is unlocked. */
    public String nextPerk(int level) {
        Map.Entry<Integer, List<String>> e = milestones.higherEntry(level);
        if (e == null) return null;
        return "Level " + e.getKey() + ": " + String.join(", ", e.getValue());
    }
}
