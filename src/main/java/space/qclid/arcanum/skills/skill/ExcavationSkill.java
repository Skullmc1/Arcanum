package space.qclid.arcanum.skills.skill;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import space.qclid.arcanum.skills.BlockProbe;
import space.qclid.arcanum.skills.PlacedBlockTracker;
import space.qclid.arcanum.skills.Skill;
import space.qclid.arcanum.skills.SkillManager;
import space.qclid.arcanum.skills.SkillType;
import space.qclid.arcanum.skills.SkillsConfig;
import space.qclid.arcanum.skills.ToolWear;
import space.qclid.arcanum.skills.perk.DigArea;
import space.qclid.arcanum.skills.perk.Diggables;

import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Excavation: XP for natural dirt, sand, gravel and similar blocks dug with a shovel; bonus drops on
 * gravel/sand/clay and 3x3/5x5 area digging. Virtual Efficiency is applied by {@code ToolSpeedService}.
 */
public final class ExcavationSkill implements Skill {

    private final SkillManager manager;
    private final SkillsConfig config;
    private final PlacedBlockTracker tracker;

    public ExcavationSkill(SkillManager manager, SkillsConfig config, PlacedBlockTracker tracker) {
        this.manager = manager;
        this.config = config;
        this.tracker = tracker;
        tracker.trackWhen(m -> Diggables.isDiggable(m.name()));
    }

    public static boolean isShovel(Material m) {
        return m.name().endsWith("_SHOVEL");
    }

    @Override
    public SkillType type() {
        return SkillType.EXCAVATION;
    }

    @Override
    public String nextPerk(int level) {
        return config.excavation.nextPerk(level);
    }

    /**
     * Awards XP for one block dug with a shovel; call while the block still has its type.
     *
     * @return false if the dig earns nothing, in which case it gets no perks either
     */
    public boolean recordBreak(Player player, Block block) {
        if (!manager.isEnabled(SkillType.EXCAVATION) || !manager.canEarn(player)) return false;
        if (!Diggables.isDiggable(block.getType().name())) return false;
        if (!isShovel(player.getInventory().getItemInMainHand().getType())) return false;
        if (tracker.consumeIfPlaced(block)) return false;
        manager.addXp(player, SkillType.EXCAVATION, config.excavationXpPerBlock);
        return true;
    }

    // MONITOR: area digging breaks more blocks, so it only runs once no plugin can cancel this break.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!BlockProbe.isPrimary(event)) return;
        manager.guard(SkillType.EXCAVATION, () -> handle(event));
    }

    private void handle(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        if (!recordBreak(player, block)) return;

        int level = manager.level(player.getUniqueId(), SkillType.EXCAVATION);
        double bonus = config.excavation.bonusDropChance(level);
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (event.isDropItems()) maybeBonus(block, tool, player, bonus);

        int radius = config.excavation.digRadius(level);
        if (radius <= 0 || player.isSneaking()) return;
        Location eye = player.getLocation();
        for (int[] o : DigArea.offsets(radius, eye.getPitch(), eye.getYaw())) {
            tool = player.getInventory().getItemInMainHand();
            if (!isShovel(tool.getType()) || !ToolWear.canTakeOneMore(tool)) break;
            Block extra = block.getRelative(o[0], o[1], o[2]);
            // Player-placed blocks are left alone: they are usually part of something built.
            if (!Diggables.isDiggable(extra.getType().name()) || tracker.isPlaced(extra)) continue;
            if (!BlockProbe.canBreak(player, extra)) continue;
            maybeBonus(extra, tool, player, bonus);
            extra.breakNaturally(tool, true);
            manager.addXp(player, SkillType.EXCAVATION, config.excavationXpPerBlock);
            player.getInventory().setItemInMainHand(tool.damage(1, player));
        }
    }

    /** Drops one more set of the block's drops; call before the block is broken. */
    private static void maybeBonus(Block block, ItemStack tool, Player player, double chance) {
        if (chance <= 0 || !Diggables.hasBonusDrop(block.getType().name())) return;
        if (ThreadLocalRandom.current().nextDouble() >= chance) return;
        Collection<ItemStack> drops = block.getDrops(tool, player);
        Location at = block.getLocation().add(0.5, 0.5, 0.5);
        for (ItemStack d : drops) block.getWorld().dropItemNaturally(at, d);
    }
}
