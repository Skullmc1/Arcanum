package space.qclid.arcanum.skills.perk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** Virtual Looting and bonus vanilla XP for the Monster Hunting skill. */
public final class MonsterHuntingPerks {

    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};

    private final int[] lootingLevels;
    private final double xpBonusPerStep;
    private final int xpBonusStep;
    private final TreeMap<Integer, List<String>> milestones = new TreeMap<>();

    /**
     * @param lootingLevels  levels at which virtual Looting I, II, III … unlock (ascending)
     * @param xpBonusPerStep extra vanilla XP per step, e.g. 0.10
     * @param xpBonusStep    levels per step, e.g. 25
     */
    public MonsterHuntingPerks(int[] lootingLevels, double xpBonusPerStep, int xpBonusStep, int maxLevel) {
        this.lootingLevels = lootingLevels.clone();
        this.xpBonusPerStep = Math.max(0.0, xpBonusPerStep);
        this.xpBonusStep = Math.max(1, xpBonusStep);
        for (int i = 0; i < this.lootingLevels.length; i++) {
            add(this.lootingLevels[i], "Looting " + (i + 1 < ROMAN.length ? ROMAN[i + 1] : String.valueOf(i + 1)));
        }
        if (this.xpBonusPerStep > 0) {
            for (int l = this.xpBonusStep; l <= maxLevel; l += this.xpBonusStep) {
                add(l, "+" + Math.round(xpMultiplierRaw(l) * 100 - 100) + "% mob XP");
            }
        }
    }

    public static MonsterHuntingPerks defaults() {
        return new MonsterHuntingPerks(new int[]{25, 75, 125}, 0.10, 25, 150);
    }

    private void add(int level, String text) {
        milestones.computeIfAbsent(level, k -> new ArrayList<>()).add(text);
    }

    /** Looting levels added on top of the weapon's own Looting. */
    public int virtualLooting(int level) {
        int n = 0;
        for (int l : lootingLevels) if (level >= l) n++;
        return n;
    }

    private double xpMultiplierRaw(int level) {
        return 1.0 + xpBonusPerStep * (level / xpBonusStep);
    }

    /** Multiplier for the vanilla XP orbs a killed mob drops. */
    public double xpMultiplier(int level) {
        return xpMultiplierRaw(level);
    }

    /** Vanilla-like Looting roll: 0..looting extra items for one common drop. */
    public static int extraDrops(int looting, Random random) {
        return looting <= 0 ? 0 : random.nextInt(looting + 1);
    }

    public static double killXp(double perHealth, double maxHealth) {
        return Math.max(0.0, perHealth * maxHealth);
    }

    /** Text for the GUI, or {@code null} when everything is unlocked. */
    public String nextPerk(int level) {
        Map.Entry<Integer, List<String>> e = milestones.higherEntry(level);
        if (e == null) return null;
        return "Level " + e.getKey() + ": " + String.join(", ", e.getValue());
    }
}
