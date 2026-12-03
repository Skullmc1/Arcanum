package space.qclid.arcanum.skills.skill;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import space.qclid.arcanum.compat.Compat;
import space.qclid.arcanum.skills.Skill;
import space.qclid.arcanum.skills.SkillManager;
import space.qclid.arcanum.skills.SkillType;
import space.qclid.arcanum.skills.SkillsConfig;
import space.qclid.arcanum.skills.perk.MonsterHuntingPerks;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Monster Hunting: XP for hostile mobs a player kills (not spawner mobs or the Codex training dummy),
 * virtual Looting on common drops and bonus vanilla XP.
 */
public final class MonsterHuntingSkill implements Skill {

    /** Entity tag for mobs that came from a spawner or trial spawner. */
    public static final NamespacedKey SPAWNER_MOB = Compat.key("skills_spawner_mob");
    private static final String DUMMY_METADATA = "codex_dummy";

    private final SkillManager manager;
    private final SkillsConfig config;

    public MonsterHuntingSkill(SkillManager manager, SkillsConfig config) {
        this.manager = manager;
        this.config = config;
    }

    @Override
    public SkillType type() {
        return SkillType.MONSTER_HUNTING;
    }

    @Override
    public String nextPerk(int level) {
        return config.monsterHunting.nextPerk(level);
    }

    /** True for a mob that must not give skill XP: spawned by a spawner or trial spawner, or a Codex training dummy. */
    public static boolean isExcluded(LivingEntity entity) {
        return entity.getPersistentDataContainer().has(SPAWNER_MOB, PersistentDataType.BYTE)
            || entity.hasMetadata(DUMMY_METADATA);
    }

    private Player eligibleKiller(LivingEntity victim) {
        Player killer = victim.getKiller();
        if (killer == null || !(victim instanceof Enemy) || isExcluded(victim)) return null;
        if (!manager.isEnabled(SkillType.MONSTER_HUNTING) || !manager.canEarn(killer)) return null;
        return killer;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        String reason = event.getSpawnReason().name();
        if (!reason.equals("SPAWNER") && !reason.equals("TRIAL_SPAWNER")) return;
        manager.guard(SkillType.MONSTER_HUNTING, () ->
            event.getEntity().getPersistentDataContainer().set(SPAWNER_MOB, PersistentDataType.BYTE, (byte) 1));
    }

    /** Perks change the drops, so they run before MONITOR. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeathPerks(EntityDeathEvent event) {
        manager.guard(SkillType.MONSTER_HUNTING, () -> {
            LivingEntity victim = event.getEntity();
            Player killer = eligibleKiller(victim);
            if (killer == null) return;
            int level = manager.level(killer.getUniqueId(), SkillType.MONSTER_HUNTING);

            int looting = config.monsterHunting.virtualLooting(level);
            if (looting > 0) addLooting(event.getDrops(), equipment(victim), looting);

            double mult = config.monsterHunting.xpMultiplier(level);
            if (mult > 1.0 && event.getDroppedExp() > 0) {
                event.setDroppedExp((int) Math.round(event.getDroppedExp() * mult));
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        manager.guard(SkillType.MONSTER_HUNTING, () -> {
            LivingEntity victim = event.getEntity();
            Player killer = eligibleKiller(victim);
            if (killer == null) return;
            AttributeInstance max = victim.getAttribute(Compat.MAX_HEALTH);
            if (max == null) return;
            manager.addXp(killer, SkillType.MONSTER_HUNTING,
                MonsterHuntingPerks.killXp(config.monsterXpPerHealth, max.getValue()));
        });
    }

    private static List<ItemStack> equipment(LivingEntity victim) {
        List<ItemStack> out = new ArrayList<>();
        EntityEquipment eq = victim.getEquipment();
        if (eq == null) return out;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HAND, EquipmentSlot.OFF_HAND,
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack item = eq.getItem(slot);
            if (item != null && !item.getType().isAir()) out.add(item);
        }
        return out;
    }

    /** Adds 0..looting extra items to each common drop; drops that match the mob's equipment are left alone. */
    private static void addLooting(List<ItemStack> drops, List<ItemStack> equipment, int looting) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (ItemStack drop : drops) {
            if (drop == null || drop.getType().isAir()) continue;
            if (drop.getMaxStackSize() <= 1) continue;
            boolean worn = false;
            for (ItemStack e : equipment) {
                if (e.isSimilar(drop)) { worn = true; break; }
            }
            if (worn) continue;
            int extra = MonsterHuntingPerks.extraDrops(looting, random);
            if (extra > 0) drop.setAmount(Math.min(drop.getMaxStackSize(), drop.getAmount() + extra));
        }
    }
}
