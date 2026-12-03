package space.qclid.arcanum.skills.perk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Virtual Efficiency, tree felling, bonus logs and auto-replanting for the Logging skill. */
public final class LoggingPerks {

    private final MiningPerks efficiency;
    private final int efficiencyEvery;
    private final int maxEfficiency;
    private final int fellLevel;
    private final int bonusLogLevel;
    private final double bonusLogChance;
    private final int replantLevel;
    private final TreeMap<Integer, List<String>> milestones = new TreeMap<>();

    public LoggingPerks(int efficiencyEvery, int maxEfficiency, int fellLevel,
                        int bonusLogLevel, double bonusLogChance, int replantLevel) {
        this.efficiency = new MiningPerks(efficiencyEvery, maxEfficiency, new int[0], Integer.MAX_VALUE);
        this.efficiencyEvery = Math.max(1, efficiencyEvery);
        this.maxEfficiency = Math.max(0, maxEfficiency);
        this.fellLevel = fellLevel;
        this.bonusLogLevel = bonusLogLevel;
        this.bonusLogChance = Math.min(1.0, Math.max(0.0, bonusLogChance));
        this.replantLevel = replantLevel;
        for (int k = 1; k <= this.maxEfficiency; k++) add(k * this.efficiencyEvery, "Efficiency +" + k);
        add(fellLevel, "Tree felling");
        add(bonusLogLevel, Math.round(this.bonusLogChance * 100) + "% bonus logs");
        add(replantLevel, "Auto-replant saplings");
    }

    public static LoggingPerks defaults() {
        return new LoggingPerks(25, 6, 50, 100, 0.25, 150);
    }

    private void add(int level, String text) {
        milestones.computeIfAbsent(level, k -> new ArrayList<>()).add(text);
    }

    public double breakSpeedBonus(int level) {
        return efficiency.breakSpeedBonus(level);
    }

    public boolean canFell(int level) {
        return level >= fellLevel;
    }

    public double bonusLogChance(int level) {
        return level >= bonusLogLevel ? bonusLogChance : 0.0;
    }

    public boolean replant(int level) {
        return level >= replantLevel;
    }

    /** Text for the GUI, or {@code null} when everything is unlocked. */
    public String nextPerk(int level) {
        Map.Entry<Integer, List<String>> e = milestones.higherEntry(level);
        if (e == null) return null;
        return "Level " + e.getKey() + ": " + String.join(", ", e.getValue());
    }
}
