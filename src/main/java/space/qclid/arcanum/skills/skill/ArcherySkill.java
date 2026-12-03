package space.qclid.arcanum.skills.skill;

import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.ItemStack;
import space.qclid.arcanum.skills.Skill;
import space.qclid.arcanum.skills.SkillManager;
import space.qclid.arcanum.skills.SkillType;
import space.qclid.arcanum.skills.SkillsConfig;
import space.qclid.arcanum.skills.perk.ArcheryPerks;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Archery: XP for arrow hits on mobs (more from far away), more arrow damage per level,
 * arrow recovery on hit and free shots.
 */
public final class ArcherySkill implements Skill {

    private final SkillManager manager;
    private final SkillsConfig config;

    public ArcherySkill(SkillManager manager, SkillsConfig config) {
        this.manager = manager;
        this.config = config;
    }

    @Override
    public SkillType type() {
        return SkillType.ARCHERY;
    }

    @Override
    public String nextPerk(int level) {
        return config.archery.nextPerk(level);
    }

    private boolean active(Player player) {
        return manager.isEnabled(SkillType.ARCHERY) && manager.canEarn(player);
    }

    private static boolean chance(double p) {
        return p > 0 && ThreadLocalRandom.current().nextDouble() < p;
    }

    /** An arrow (not a trident) shot by a player, or null. */
    private static Player shooter(Entity damager) {
        if (!(damager instanceof AbstractArrow arrow) || damager instanceof Trident) return null;
        return arrow.getShooter() instanceof Player p ? p : null;
    }

    // ── Shooting ──────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!(event.getProjectile() instanceof AbstractArrow arrow) || arrow instanceof Trident) return;
        manager.guard(SkillType.ARCHERY, () -> {
            if (!active(player) || event.getBow() == null) return;
            // Infinity, creative and multishot side arrows cost nothing already.
            if (arrow.getPickupStatus() != AbstractArrow.PickupStatus.ALLOWED) return;
            int level = manager.level(player.getUniqueId(), SkillType.ARCHERY);
            if (!chance(config.archery.freeShotChance(level))) return;

            // The shot arrow can't be picked up, and the ammo it used is handed back. setConsumeItem(false)
            // is not used: newer servers take bow ammo before this event, and crossbows take it when loading.
            arrow.setPickupStatus(AbstractArrow.PickupStatus.CREATIVE_ONLY);
            ItemStack ammo = event.getConsumable();
            if (ammo != null && !ammo.getType().isAir()) giveOne(player, ammo);
        });
    }

    // ── Hitting ───────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHitDamage(EntityDamageByEntityEvent event) {
        Player player = shooter(event.getDamager());
        if (player == null || !(event.getEntity() instanceof LivingEntity) || event.getEntity() instanceof ArmorStand) return;
        manager.guard(SkillType.ARCHERY, () -> {
            if (!active(player)) return;
            int level = manager.level(player.getUniqueId(), SkillType.ARCHERY);
            event.setDamage(event.getDamage() * config.archery.damageMultiplier(level));
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        Player player = shooter(event.getDamager());
        if (player == null || !(event.getEntity() instanceof LivingEntity target)) return;
        if (target instanceof Player || target instanceof ArmorStand || MonsterHuntingSkill.isExcluded(target)) return;
        manager.guard(SkillType.ARCHERY, () -> {
            if (!active(player)) return;
            AbstractArrow arrow = (AbstractArrow) event.getDamager();
            double distance = player.getWorld() == target.getWorld()
                ? player.getLocation().distance(target.getLocation()) : 0;
            manager.addXp(player, SkillType.ARCHERY, ArcheryPerks.hitXp(
                config.archeryXpPerHit, config.archeryXpPer10Blocks, config.archeryXpDistanceMax, distance));

            int level = manager.level(player.getUniqueId(), SkillType.ARCHERY);
            // A piercing arrow flies on and can still be picked up, so only stopped arrows are recovered.
            if (arrow.getPickupStatus() == AbstractArrow.PickupStatus.ALLOWED && arrow.getPierceLevel() == 0
                    && chance(config.archery.recoverChance(level))) {
                giveOne(player, arrow.getItemStack());
            }
        });
    }

    private static void giveOne(Player player, ItemStack item) {
        ItemStack one = item.clone();
        one.setAmount(1);
        for (ItemStack left : player.getInventory().addItem(one).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }
}
