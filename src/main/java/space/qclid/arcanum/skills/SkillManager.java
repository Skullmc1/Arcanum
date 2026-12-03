package space.qclid.arcanum.skills;

import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static space.qclid.arcanum.util.TextUtil.*;

/**
 * Owns every player's skill XP: awards it, detects level-ups, shows the XP popup and persists to
 * {@code skill-data.yml}. All calls happen on the server thread.
 */
public final class SkillManager {

    private static final long POPUP_MILLIS = 2000;

    private record Popup(SkillType type, long gained, long expiresAt) {}

    private final JavaPlugin plugin;
    private final SkillsConfig config;
    private final SkillCurve curve;
    private final Map<UUID, PlayerSkills> players = new HashMap<>();
    private final Set<UUID> dirty = new HashSet<>();
    private final Map<UUID, Map<SkillType, Double>> carry = new HashMap<>();
    private final Map<UUID, Popup> popups = new HashMap<>();
    private final ErrorLimiter errors = new ErrorLimiter(60_000, System::currentTimeMillis);

    public SkillManager(JavaPlugin plugin, SkillsConfig config, SkillCurve curve) {
        this.plugin = plugin;
        this.config = config;
        this.curve = curve;
        load();
    }

    public SkillCurve curve() { return curve; }

    /** Runs a perk handler; a failure is logged (at most once a minute per skill) instead of breaking the event. */
    public void guard(SkillType type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (errors.shouldLog(type.id())) {
                plugin.getLogger().log(java.util.logging.Level.WARNING, "Skill " + type.id() + " failed", e);
            }
        }
    }

    public boolean isEnabled(SkillType type) {
        return !config.disabledSkills.contains(type);
    }

    /** Creative/spectator players and disabled worlds never earn XP or perks. */
    public boolean canEarn(Player player) {
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) return false;
        return !config.disabledWorlds.contains(player.getWorld().getName());
    }

    private PlayerSkills skills(UUID id) {
        return players.computeIfAbsent(id, k -> new PlayerSkills());
    }

    public int level(UUID id, SkillType type) {
        return skills(id).level(type, curve);
    }

    public long xp(UUID id, SkillType type) {
        return skills(id).getXp(type);
    }

    /** Awards (possibly fractional) XP. Whole XP is applied; the remainder is carried over. */
    public void addXp(Player player, SkillType type, double amount) {
        if (amount <= 0 || !isEnabled(type) || !canEarn(player)) return;
        UUID id = player.getUniqueId();

        Map<SkillType, Double> c = carry.computeIfAbsent(id, k -> new java.util.EnumMap<>(SkillType.class));
        double total = c.getOrDefault(type, 0.0) + amount;
        long whole = (long) Math.floor(total);
        c.put(type, total - whole);
        if (whole <= 0) return;

        PlayerSkills s = skills(id);
        int before = s.level(type, curve);
        long next = Math.min(curve.maxTotalXp(), s.getXp(type) + whole);
        if (next == s.getXp(type)) return;
        s.setXp(type, next);
        dirty.add(id);

        int after = s.level(type, curve);
        pushPopup(id, type, whole);
        if (after > before) onLevelUp(player, type, after);
    }

    /** Admin: sets total XP directly (clamped to the cap). */
    public void setXp(UUID id, SkillType type, long totalXp) {
        skills(id).setXp(type, Math.min(Math.max(0, totalXp), curve.maxTotalXp()));
        dirty.add(id);
    }

    private void pushPopup(UUID id, SkillType type, long gained) {
        long now = System.currentTimeMillis();
        Popup old = popups.get(id);
        long sum = (old != null && old.type() == type && old.expiresAt() > now) ? old.gained() + gained : gained;
        popups.put(id, new Popup(type, sum, now + POPUP_MILLIS));
    }

    /** MiniMessage text for the action bar while a recent XP gain is showing, otherwise {@code null}. */
    public String popupFor(UUID id) {
        Popup p = popups.get(id);
        if (p == null) return null;
        if (p.expiresAt() < System.currentTimeMillis()) {
            popups.remove(id);
            return null;
        }
        PlayerSkills s = skills(id);
        long xp = s.getXp(p.type());
        int level = curve.levelForXp(xp);
        String progress = level >= curve.maxLevel()
            ? "MAX"
            : curve.xpIntoLevel(xp) + "/" + curve.xpToNext(level);
        return C_GREEN + "+" + p.gained() + " " + toSmallCaps(p.type().displayName())
            + " " + C_GRAY + "(" + progress + ")";
    }

    private void onLevelUp(Player player, SkillType type, int level) {
        player.sendMessage(MM.deserialize(
            C_GOLD + toSmallCaps(type.displayName() + " leveled up to ") + C_YELLOW + level + C_GOLD + "!"));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
    }

    // ── Persistence ───────────────────────────────────────────────────────────

    private File dataFile() {
        return new File(plugin.getDataFolder(), "skill-data.yml");
    }

    private void load() {
        File file = dataFile();
        if (!file.exists()) return;

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            File backup = new File(plugin.getDataFolder(), "skill-data.yml.corrupt-" + System.currentTimeMillis());
            plugin.getLogger().severe("Could not read skill-data.yml (" + e.getMessage()
                + "). Moved it to " + backup.getName() + " and starting empty.");
            if (!file.renameTo(backup)) {
                plugin.getLogger().severe("Could not back up the corrupt skill-data.yml.");
            }
            return;
        }

        ConfigurationSection root = yaml.getConfigurationSection("players");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("skill-data.yml: skipping invalid player id '" + key + "'");
                continue;
            }
            ConfigurationSection ps = root.getConfigurationSection(key);
            if (ps == null) continue;
            PlayerSkills s = new PlayerSkills();
            for (String skillId : ps.getKeys(false)) {
                Optional<SkillType> type = SkillType.fromId(skillId);
                if (type.isEmpty()) {
                    plugin.getLogger().warning("skill-data.yml: skipping unknown skill '" + skillId + "'");
                    continue;
                }
                s.setXp(type.get(), Math.min(Math.max(0, ps.getLong(skillId)), curve.maxTotalXp()));
            }
            players.put(id, s);
        }
    }

    /** Writes all progress to disk if anything changed. */
    public void save() {
        if (dirty.isEmpty()) return;
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, PlayerSkills> e : players.entrySet()) {
            for (SkillType t : SkillType.values()) {
                long xp = e.getValue().getXp(t);
                if (xp > 0) yaml.set("players." + e.getKey() + "." + t.id(), xp);
            }
        }
        File file = dataFile();
        File tmp = new File(plugin.getDataFolder(), "skill-data.yml.tmp");
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(tmp);
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            dirty.clear();
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save skill-data.yml: " + e.getMessage());
        }
    }
}
