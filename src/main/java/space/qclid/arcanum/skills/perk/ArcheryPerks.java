package space.qclid.arcanum.skills.perk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Arrow damage, arrow recovery and free shots for the Archery skill. */
public final class ArcheryPerks {

    private final double damagePerLevel;
    private final int recoverLevel;
    private final double recoverChance;
    private final int freeShotLevel;
    private final double freeShotChance;
    private final TreeMap<Integer, List<String>> milestones = new TreeMap<>();

    public ArcheryPerks(double damagePerLevel, int recoverLevel, double recoverChance, int freeShotLevel, double freeShotChance) {
        this.damagePerLevel = Math.max(0.0, damagePerLevel);
        this.recoverLevel = recoverLevel;
        this.recoverChance = clamp(recoverChance);
        this.freeShotLevel = freeShotLevel;
        this.freeShotChance = clamp(freeShotChance);
        add(recoverLevel, percent(this.recoverChance) + " chance to recover arrows");
        add(freeShotLevel, percent(this.freeShotChance) + " chance of a free shot");
    }

    public static ArcheryPerks defaults() {
        return new ArcheryPerks(0.005, 100, 0.2, 150, 0.1);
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

    public double damageMultiplier(int level) {
        return 1.0 + damagePerLevel * Math.max(0, level);
    }

    public double recoverChance(int level) {
        return level >= recoverLevel ? recoverChance : 0.0;
    }

    public double freeShotChance(int level) {
        return level >= freeShotLevel ? freeShotChance : 0.0;
    }

    /** XP for one arrow hit: base plus {@code perTen} for every full 10 blocks, capped at {@code maxBonus}. */
    public static double hitXp(double base, double perTen, double maxBonus, double distance) {
        return base + Math.min(maxBonus, Math.floor(Math.max(0, distance) / 10.0) * perTen);
    }

    /** Text for the GUI, or {@code null} when everything is unlocked. */
    public String nextPerk(int level) {
        Map.Entry<Integer, List<String>> e = milestones.higherEntry(level);
        if (e == null) return null;
        return "Level " + e.getKey() + ": " + String.join(", ", e.getValue());
    }
}
