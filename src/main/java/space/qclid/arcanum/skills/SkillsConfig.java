package space.qclid.arcanum.skills;

import org.bukkit.configuration.ConfigurationSection;
import space.qclid.arcanum.skills.perk.ArcheryPerks;
import space.qclid.arcanum.skills.perk.ExcavationPerks;
import space.qclid.arcanum.skills.perk.FarmingPerks;
import space.qclid.arcanum.skills.perk.FishingPerks;
import space.qclid.arcanum.skills.perk.MonsterHuntingPerks;
import space.qclid.arcanum.skills.perk.LoggingPerks;
import space.qclid.arcanum.skills.perk.MiningPerks;
import space.qclid.arcanum.skills.perk.RunningPerks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/** Values read from {@code skills.yml}; every field falls back to a safe default. */
public final class SkillsConfig {

    private static final Map<String, Double> DEFAULT_MINING_XP = defaultMiningXp();

    public final double curveA;
    public final double curveP;
    public final int maxLevel;
    public final double runningXpPerBlock;
    public final Map<String, Double> miningXp;
    public final RunningPerks running;
    public final MiningPerks mining;
    public final double loggingXpPerLog;
    public final LoggingPerks logging;
    public final int loggingMaxLogs;
    public final int loggingRadius;
    public final double farmingXpPerCrop;
    public final double farmingXpPerBreed;
    public final FarmingPerks farming;
    public final double monsterXpPerHealth;
    public final MonsterHuntingPerks monsterHunting;
    public final double archeryXpPerHit;
    public final double archeryXpPer10Blocks;
    public final double archeryXpDistanceMax;
    public final ArcheryPerks archery;
    public final double excavationXpPerBlock;
    public final ExcavationPerks excavation;
    public final double fishingXpFish;
    public final double fishingXpJunk;
    public final double fishingXpTreasure;
    public final FishingPerks fishing;
    public final Set<String> disabledWorlds;
    public final Set<SkillType> disabledSkills;

    private SkillsConfig(double curveA, double curveP, int maxLevel, double runningXpPerBlock,
                         Map<String, Double> miningXp, RunningPerks running, MiningPerks mining,
                         double loggingXpPerLog, LoggingPerks logging, int loggingMaxLogs, int loggingRadius,
                         double farmingXpPerCrop, double farmingXpPerBreed, FarmingPerks farming,
                         double monsterXpPerHealth, MonsterHuntingPerks monsterHunting,
                         double archeryXpPerHit, double archeryXpPer10Blocks, double archeryXpDistanceMax, ArcheryPerks archery,
                         double excavationXpPerBlock, ExcavationPerks excavation,
                         double fishingXpFish, double fishingXpJunk, double fishingXpTreasure, FishingPerks fishing,
                         Set<String> disabledWorlds, Set<SkillType> disabledSkills) {
        this.curveA = curveA;
        this.curveP = curveP;
        this.maxLevel = maxLevel;
        this.runningXpPerBlock = runningXpPerBlock;
        this.miningXp = miningXp;
        this.running = running;
        this.mining = mining;
        this.loggingXpPerLog = loggingXpPerLog;
        this.logging = logging;
        this.loggingMaxLogs = loggingMaxLogs;
        this.loggingRadius = loggingRadius;
        this.farmingXpPerCrop = farmingXpPerCrop;
        this.farmingXpPerBreed = farmingXpPerBreed;
        this.farming = farming;
        this.monsterXpPerHealth = monsterXpPerHealth;
        this.monsterHunting = monsterHunting;
        this.archeryXpPerHit = archeryXpPerHit;
        this.archeryXpPer10Blocks = archeryXpPer10Blocks;
        this.archeryXpDistanceMax = archeryXpDistanceMax;
        this.archery = archery;
        this.excavationXpPerBlock = excavationXpPerBlock;
        this.excavation = excavation;
        this.fishingXpFish = fishingXpFish;
        this.fishingXpJunk = fishingXpJunk;
        this.fishingXpTreasure = fishingXpTreasure;
        this.fishing = fishing;
        this.disabledWorlds = disabledWorlds;
        this.disabledSkills = disabledSkills;
    }

    public static SkillsConfig load(ConfigurationSection s, Logger log) {
        double a = s.getDouble("curve.a", 12.0);
        double p = s.getDouble("curve.p", 1.3);
        int max = s.getInt("curve.max-level", 150);
        if (a <= 0 || p < 0 || max < 1) {
            log.warning("Invalid curve in skills.yml, using defaults.");
            a = 12.0;
            p = 1.3;
            max = 150;
        }

        Map<String, Double> miningXp = new HashMap<>();
        ConfigurationSection mx = s.getConfigurationSection("xp.mining");
        if (mx != null) {
            for (String key : mx.getKeys(false)) {
                miningXp.put(key.toUpperCase(), Math.max(0.0, mx.getDouble(key)));
            }
        }
        if (miningXp.isEmpty()) miningXp.putAll(DEFAULT_MINING_XP);

        Set<SkillType> disabled = new HashSet<>();
        for (String id : s.getStringList("disabled-skills")) {
            SkillType.fromId(id).ifPresentOrElse(disabled::add,
                () -> log.warning("Unknown skill id in disabled-skills: " + id));
        }

        int[] fortune = s.getIntegerList("perks.mining.fortune-levels").stream().mapToInt(Integer::intValue).toArray();
        if (fortune.length == 0) fortune = new int[] {50, 100, 150};

        return new SkillsConfig(
            a, p, max,
            Math.max(0.0, s.getDouble("xp.running-per-block", 0.3)),
            Map.copyOf(miningXp),
            new RunningPerks(readTiers(s, log)),
            new MiningPerks(
                s.getInt("perks.mining.efficiency-every", 25),
                s.getInt("perks.mining.max-efficiency", 6),
                fortune,
                s.getInt("perks.mining.smelt-level", 150)),
            Math.max(0.0, s.getDouble("xp.logging-per-log", 6.0)),
            new LoggingPerks(
                s.getInt("perks.logging.efficiency-every", 25),
                s.getInt("perks.logging.max-efficiency", 6),
                s.getInt("perks.logging.fell-level", 50),
                s.getInt("perks.logging.bonus-log-level", 100),
                s.getDouble("perks.logging.bonus-log-chance", 0.25),
                s.getInt("perks.logging.replant-level", 150)),
            Math.max(1, Math.min(1024, s.getInt("perks.logging.max-logs", 256))),
            Math.max(1, Math.min(32, s.getInt("perks.logging.radius", 8))),
            Math.max(0.0, s.getDouble("xp.farming-per-crop", 8.0)),
            Math.max(0.0, s.getDouble("xp.farming-per-breed", 25.0)),
            new FarmingPerks(
                s.getInt("perks.farming.harvest-level", 25),
                s.getInt("perks.farming.extra-drop-level", 50),
                s.getDouble("perks.farming.extra-drop-chance", 0.25),
                s.getInt("perks.farming.area-3x3-level", 75),
                s.getInt("perks.farming.area-5x5-level", 150),
                s.getInt("perks.farming.double-yield-level", 150),
                s.getInt("perks.farming.twins-level", 100),
                s.getDouble("perks.farming.twins-chance", 0.15)),
            Math.max(0.0, s.getDouble("xp.monster-hunting-per-health", 2.0)),
            new MonsterHuntingPerks(
                new int[]{
                    s.getInt("perks.monster-hunting.looting-1-level", 25),
                    s.getInt("perks.monster-hunting.looting-2-level", 75),
                    s.getInt("perks.monster-hunting.looting-3-level", 125)},
                s.getDouble("perks.monster-hunting.xp-bonus-per-step", 0.10),
                s.getInt("perks.monster-hunting.xp-bonus-step", 25),
                max),
            Math.max(0.0, s.getDouble("xp.archery-per-hit", 10.0)),
            Math.max(0.0, s.getDouble("xp.archery-per-10-blocks", 1.0)),
            Math.max(0.0, s.getDouble("xp.archery-distance-max", 10.0)),
            new ArcheryPerks(
                s.getDouble("perks.archery.damage-per-level", 0.005),
                s.getInt("perks.archery.recover-level", 100),
                s.getDouble("perks.archery.recover-chance", 0.2),
                s.getInt("perks.archery.free-shot-level", 150),
                s.getDouble("perks.archery.free-shot-chance", 0.1)),
            Math.max(0.0, s.getDouble("xp.excavation-per-block", 2.0)),
            new ExcavationPerks(
                s.getInt("perks.excavation.efficiency-every", 25),
                s.getInt("perks.excavation.max-efficiency", 6),
                s.getInt("perks.excavation.bonus-drop-level", 50),
                s.getDouble("perks.excavation.bonus-drop-chance", 0.2),
                s.getInt("perks.excavation.area-3x3-level", 100),
                s.getInt("perks.excavation.area-5x5-level", 150)),
            Math.max(0.0, s.getDouble("xp.fishing-fish", 40.0)),
            Math.max(0.0, s.getDouble("xp.fishing-junk", 10.0)),
            Math.max(0.0, s.getDouble("xp.fishing-treasure", 120.0)),
            new FishingPerks(
                new int[]{
                    s.getInt("perks.fishing.bite-1-level", 25),
                    s.getInt("perks.fishing.bite-2-level", 75),
                    s.getInt("perks.fishing.bite-3-level", 125)},
                new double[]{
                    s.getDouble("perks.fishing.bite-1-faster", 0.10),
                    s.getDouble("perks.fishing.bite-2-faster", 0.20),
                    s.getDouble("perks.fishing.bite-3-faster", 0.30)},
                new int[]{
                    s.getInt("perks.fishing.treasure-1-level", 50),
                    s.getInt("perks.fishing.treasure-2-level", 100)},
                new double[]{
                    s.getDouble("perks.fishing.treasure-1-chance", 0.05),
                    s.getDouble("perks.fishing.treasure-2-chance", 0.10)},
                s.getInt("perks.fishing.second-catch-level", 150),
                s.getDouble("perks.fishing.second-catch-chance", 0.2)),
            new HashSet<>(s.getStringList("disabled-worlds")),
            disabled);
    }

    private static List<RunningPerks.Tier> readTiers(ConfigurationSection s, Logger log) {
        List<RunningPerks.Tier> tiers = new ArrayList<>();
        for (Map<?, ?> m : s.getMapList("perks.running.tiers")) {
            try {
                tiers.add(new RunningPerks.Tier(num(m, "level"), num(m, "amplifier"), num(m, "blocks")));
            } catch (RuntimeException e) {
                log.warning("Invalid running tier in skills.yml: " + m);
            }
        }
        return tiers.isEmpty() ? RunningPerks.DEFAULT_TIERS : tiers;
    }

    private static int num(Map<?, ?> m, String key) {
        return ((Number) m.get(key)).intValue();
    }

    private static Map<String, Double> defaultMiningXp() {
        Map<String, Double> m = new HashMap<>();
        for (String n : new String[] {"STONE", "DEEPSLATE", "GRANITE", "DIORITE", "ANDESITE", "TUFF",
                "NETHERRACK", "BASALT", "BLACKSTONE", "END_STONE"}) m.put(n, 1.0);
        m.put("COAL_ORE", 8.0);        m.put("DEEPSLATE_COAL_ORE", 8.0);
        m.put("COPPER_ORE", 10.0);     m.put("DEEPSLATE_COPPER_ORE", 10.0);
        m.put("IRON_ORE", 15.0);       m.put("DEEPSLATE_IRON_ORE", 15.0);
        m.put("REDSTONE_ORE", 12.0);   m.put("DEEPSLATE_REDSTONE_ORE", 12.0);
        m.put("LAPIS_ORE", 12.0);      m.put("DEEPSLATE_LAPIS_ORE", 12.0);
        m.put("GOLD_ORE", 25.0);       m.put("DEEPSLATE_GOLD_ORE", 25.0);
        m.put("NETHER_GOLD_ORE", 10.0); m.put("NETHER_QUARTZ_ORE", 10.0);
        m.put("EMERALD_ORE", 40.0);    m.put("DEEPSLATE_EMERALD_ORE", 40.0);
        m.put("DIAMOND_ORE", 60.0);    m.put("DEEPSLATE_DIAMOND_ORE", 60.0);
        m.put("ANCIENT_DEBRIS", 100.0);
        return m;
    }
}
