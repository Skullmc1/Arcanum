package space.qclid.arcanum.skills.perk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Faster bites, extra treasure and a second catch for the Fishing skill. */
public final class FishingPerks {

    private final int[] biteLevels;
    private final double[] biteReductions;
    private final int[] treasureLevels;
    private final double[] treasureChances;
    private final int secondCatchLevel;
    private final double secondCatchChance;
    private final TreeMap<Integer, List<String>> milestones = new TreeMap<>();

    public FishingPerks(int[] biteLevels, double[] biteReductions, int[] treasureLevels, double[] treasureChances,
                        int secondCatchLevel, double secondCatchChance) {
        if (biteLevels.length != biteReductions.length || treasureLevels.length != treasureChances.length) {
            throw new IllegalArgumentException("levels and values must match");
        }
        this.biteLevels = biteLevels.clone();
        this.biteReductions = biteReductions.clone();
        this.treasureLevels = treasureLevels.clone();
        this.treasureChances = treasureChances.clone();
        this.secondCatchLevel = secondCatchLevel;
        this.secondCatchChance = clamp(secondCatchChance);
        for (int i = 0; i < biteLevels.length; i++) {
            this.biteReductions[i] = Math.min(0.95, Math.max(0.0, biteReductions[i]));
            add(biteLevels[i], "Bites " + percent(this.biteReductions[i]) + " faster");
        }
        for (int i = 0; i < treasureLevels.length; i++) {
            this.treasureChances[i] = clamp(treasureChances[i]);
            add(treasureLevels[i], "+" + percent(this.treasureChances[i]) + " treasure");
        }
        add(secondCatchLevel, percent(this.secondCatchChance) + " chance of a second catch");
    }

    public static FishingPerks defaults() {
        return new FishingPerks(new int[]{25, 75, 125}, new double[]{0.10, 0.20, 0.30},
            new int[]{50, 100}, new double[]{0.05, 0.10}, 150, 0.2);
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

    /** Multiplier for the hook's wait time (1.0 = vanilla). */
    public double biteMultiplier(int level) {
        double r = 0.0;
        for (int i = 0; i < biteLevels.length; i++) if (level >= biteLevels[i]) r = Math.max(r, biteReductions[i]);
        return 1.0 - r;
    }

    /** Chance to turn a non-treasure catch into treasure. */
    public double treasureChance(int level) {
        double c = 0.0;
        for (int i = 0; i < treasureLevels.length; i++) if (level >= treasureLevels[i]) c = Math.max(c, treasureChances[i]);
        return c;
    }

    public double secondCatchChance(int level) {
        return level >= secondCatchLevel ? secondCatchChance : 0.0;
    }

    /** Scaled {min, max} wait ticks, at least 1 and with min <= max. */
    public static int[] scaledWait(int min, int max, double multiplier) {
        int lo = Math.max(1, (int) Math.round(min * multiplier));
        int hi = Math.max(lo, (int) Math.round(max * multiplier));
        return new int[]{lo, hi};
    }

    /** Text for the GUI, or {@code null} when everything is unlocked. */
    public String nextPerk(int level) {
        Map.Entry<Integer, List<String>> e = milestones.higherEntry(level);
        if (e == null) return null;
        return "Level " + e.getKey() + ": " + String.join(", ", e.getValue());
    }
}
