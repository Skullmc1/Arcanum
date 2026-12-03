package space.qclid.arcanum.skills.skill;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import space.qclid.arcanum.skills.BlockProbe;
import space.qclid.arcanum.skills.PlacedBlockTracker;
import space.qclid.arcanum.skills.Skill;
import space.qclid.arcanum.skills.SkillManager;
import space.qclid.arcanum.skills.SkillType;
import space.qclid.arcanum.skills.SkillsConfig;
import space.qclid.arcanum.skills.tree.LogFamily;
import space.qclid.arcanum.skills.tree.Pos;
import space.qclid.arcanum.skills.tree.TreeScan;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Logging: XP for natural logs cut with an axe, virtual Efficiency (via {@code ToolSpeedService}),
 * tree felling, bonus logs and sapling replanting.
 */
public final class LoggingSkill implements Skill {

    private static final int LEAF_DISTANCE = 2;

    private final JavaPlugin plugin;
    private final SkillManager manager;
    private final SkillsConfig config;
    private final PlacedBlockTracker tracker;

    public LoggingSkill(JavaPlugin plugin, SkillManager manager, SkillsConfig config, PlacedBlockTracker tracker) {
        this.plugin = plugin;
        this.manager = manager;
        this.config = config;
        this.tracker = tracker;
        tracker.trackWhen(LoggingSkill::isLog);
    }

    public static boolean isLog(Material m) {
        return LogFamily.of(m.name()) != null;
    }

    public static boolean isAxe(Material m) {
        return m.name().endsWith("_AXE");
    }

    @Override
    public SkillType type() {
        return SkillType.LOGGING;
    }

    @Override
    public String nextPerk(int level) {
        return config.logging.nextPerk(level);
    }

    /**
     * Awards XP for one natural log cut with an axe; call while the block still has its type.
     * Also used for logs the Timber rune removes itself.
     *
     * @return false if the break earns nothing, in which case it gets no perks either
     */
    public boolean recordBreak(Player player, Block block) {
        if (!manager.isEnabled(SkillType.LOGGING) || !manager.canEarn(player)) return false;
        if (!isLog(block.getType())) return false;
        if (!isAxe(player.getInventory().getItemInMainHand().getType())) return false;
        if (tracker.consumeIfPlaced(block)) return false;
        manager.addXp(player, SkillType.LOGGING, config.loggingXpPerLog);
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!BlockProbe.isPrimary(event)) return;
        manager.guard(SkillType.LOGGING, () -> handle(event));
    }

    private void handle(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        Material type = block.getType();
        String family = LogFamily.of(type.name());
        if (!recordBreak(player, block)) return;

        int level = manager.level(player.getUniqueId(), SkillType.LOGGING);
        double bonusChance = config.logging.bonusLogChance(level);
        if (event.isDropItems()) maybeBonusLog(block.getLocation(), type, bonusChance);
        if (config.logging.canFell(level) && !player.isSneaking()) fell(player, block, family, bonusChance);
        if (config.logging.replant(level)) scheduleReplant(block, family);
    }

    private void fell(Player player, Block start, String family, double bonusChance) {
        World world = start.getWorld();
        Pos origin = new Pos(start.getX(), start.getY(), start.getZ());
        List<Pos> tree = TreeScan.scan(origin,
            p -> isTreeLog(world.getBlockAt(p.x(), p.y(), p.z()), family),
            config.loggingMaxLogs, config.loggingRadius);
        if (tree.size() <= 1) return;
        if (!TreeScan.touchesLeaves(tree, p -> isNaturalLeaf(world.getBlockAt(p.x(), p.y(), p.z())), LEAF_DISTANCE)) return;

        for (Pos p : tree.subList(1, tree.size())) {
            ItemStack tool = player.getInventory().getItemInMainHand();
            if (!isAxe(tool.getType()) || aboutToBreak(tool)) break;
            Block log = world.getBlockAt(p.x(), p.y(), p.z());
            Material logType = log.getType();
            if (!family.equals(LogFamily.of(logType.name()))) continue;
            if (!BlockProbe.canBreak(player, log)) continue;
            log.breakNaturally(tool, true);
            manager.addXp(player, SkillType.LOGGING, config.loggingXpPerLog);
            maybeBonusLog(log.getLocation(), logType, bonusChance);
            player.getInventory().setItemInMainHand(tool.damage(1, player));
        }
    }

    private boolean isTreeLog(Block block, String family) {
        return family.equals(LogFamily.of(block.getType().name())) && !tracker.isPlaced(block);
    }

    private static boolean isNaturalLeaf(Block block) {
        Material type = block.getType();
        if (Tag.LEAVES.isTagged(type)) {
            return !(block.getBlockData() instanceof Leaves leaves) || !leaves.isPersistent();
        }
        return Tag.WART_BLOCKS.isTagged(type) || type == Material.SHROOMLIGHT;
    }

    /** True when one more point of damage would break the tool. */
    private static boolean aboutToBreak(ItemStack tool) {
        int max = tool.getType().getMaxDurability();
        if (max <= 0) return false;
        ItemMeta meta = tool.getItemMeta();
        if (meta == null || meta.isUnbreakable() || !(meta instanceof Damageable d)) return false;
        return d.getDamage() >= max - 1;
    }

    private static void maybeBonusLog(Location at, Material type, double chance) {
        if (chance <= 0 || ThreadLocalRandom.current().nextDouble() >= chance) return;
        at.getWorld().dropItemNaturally(at.clone().add(0.5, 0.5, 0.5), new ItemStack(type));
    }

    private void scheduleReplant(Block stump, String family) {
        Material sapling = Material.matchMaterial(LogFamily.sapling(family));
        if (sapling == null) return;
        plugin.getServer().getRegionScheduler().runDelayed(plugin, stump.getLocation(), task -> {
            if (!stump.getType().isAir()) return;
            Material soil = stump.getRelative(BlockFace.DOWN).getType();
            boolean fungus = sapling.name().endsWith("_FUNGUS");
            boolean ok = fungus ? soil.name().endsWith("_NYLIUM") : Tag.DIRT.isTagged(soil);
            if (ok) stump.setType(sapling);
        }, 2L);
    }
}
