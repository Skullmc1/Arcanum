package space.qclid.arcanum.skills.perk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Shovel speed, bonus drops and area digging for the Excavation skill. */
public final class ExcavationPerks {

    private final MiningPerks efficiency;
    private final int bonusDropLevel;
    private final double bonusDropChance;
    private final int area3Level;
    private final int area5Level;
    private final TreeMap<Integer, List<String>> milestones = new TreeMap<>();

    public ExcavationPerks(int efficiencyEvery, int maxEfficiency, int bonusDropLevel, double bonusDropChance,
                           int area3Level, int area5Level) {
        this.efficiency = new MiningPerks(efficiencyEvery, maxEfficiency, new int[0], Integer.MAX_VALUE);
        this.bonusDropLevel = bonusDropLevel;
        this.bonusDropChance = Math.min(1.0, Math.max(0.0, bonusDropChance));
        this.area3Level = area3Level;
        this.area5Level = area5Level;
        int every = Math.max(1, efficiencyEvery);
        for (int k = 1; k <= Math.max(0, maxEfficiency); k++) add(k * every, "Efficiency +" + k);
        add(bonusDropLevel, Math.round(this.bonusDropChance * 100) + "% bonus drops on gravel, sand and clay");
        add(area3Level, "3x3 dig (sneak to dig one block)");
        add(area5Level, "5x5 dig");
    }

    public static ExcavationPerks defaults() {
        return new ExcavationPerks(25, 6, 50, 0.2, 100, 150);
    }

    private void add(int level, String text) {
        milestones.computeIfAbsent(level, k -> new ArrayList<>()).add(text);
    }

    public double breakSpeedBonus(int level) {
        return efficiency.breakSpeedBonus(level);
    }

    public double bonusDropChance(int level) {
        return level >= bonusDropLevel ? bonusDropChance : 0.0;
    }

    /** 0 = one block, 1 = 3x3, 2 = 5x5. */
    public int digRadius(int level) {
        if (level >= area5Level) return 2;
        if (level >= area3Level) return 1;
        return 0;
    }

    /** Text for the GUI, or {@code null} when everything is unlocked. */
    public String nextPerk(int level) {
        Map.Entry<Integer, List<String>> e = milestones.higherEntry(level);
        if (e == null) return null;
        return "Level " + e.getKey() + ": " + String.join(", ", e.getValue());
    }
}
