package space.qclid.arcanum.skills.skill;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import space.qclid.arcanum.skills.BlockProbe;
import space.qclid.arcanum.skills.PlacedBlockTracker;
import space.qclid.arcanum.skills.Skill;
import space.qclid.arcanum.skills.SkillManager;
import space.qclid.arcanum.skills.SkillType;
import space.qclid.arcanum.skills.SkillsConfig;
import space.qclid.arcanum.skills.perk.Crops;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Farming: XP for fully grown crops and natural melons/pumpkins, and for breeding animals;
 * right-click harvest + replant, hoe area harvest, extra/double yield and twins.
 */
public final class FarmingSkill implements Skill {

    private final SkillManager manager;
    private final SkillsConfig config;
    private final PlacedBlockTracker tracker;

    public FarmingSkill(SkillManager manager, SkillsConfig config, PlacedBlockTracker tracker) {
        this.manager = manager;
        this.config = config;
        this.tracker = tracker;
        tracker.trackWhen(m -> Crops.isGourd(m.name()));
    }

    public static boolean isHoe(Material m) {
        return m.name().endsWith("_HOE");
    }

    private static boolean isMature(Block block) {
        return block.getBlockData() instanceof Ageable a && a.getAge() >= a.getMaximumAge();
    }

    @Override
    public SkillType type() {
        return SkillType.FARMING;
    }

    @Override
    public String nextPerk(int level) {
        return config.farming.nextPerk(level);
    }

    private boolean active(Player player) {
        return manager.isEnabled(SkillType.FARMING) && manager.canEarn(player);
    }

    // ── Breaking crops ────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!BlockProbe.isPrimary(event)) return;
        manager.guard(SkillType.FARMING, () -> handleBreak(event));
    }

    private void handleBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!active(player)) return;
        Block block = event.getBlock();
        String name = block.getType().name();
        if (Crops.isBerryBush(name)) {
            if (isMature(block)) manager.addXp(player, SkillType.FARMING, config.farmingXpPerCrop);
            return;
        }
        if (Crops.isGourd(name)) {
            if (tracker.consumeIfPlaced(block)) return;
        } else if (!Crops.isReplantable(name) || !isMature(block)) {
            return;
        }
        manager.addXp(player, SkillType.FARMING, config.farmingXpPerCrop);
        if (!event.isDropItems()) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        int level = manager.level(player.getUniqueId(), SkillType.FARMING);
        List<ItemStack> extra = new ArrayList<>();
        if (config.farming.doubleYield(level)) extra.addAll(block.getDrops(tool, player));
        addBonusProduct(extra, name, level);
        drop(block, extra);
    }

    // ── Right-click / hoe harvesting ──────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.useInteractedBlock() == Event.Result.DENY || event.getClickedBlock() == null) return;
        manager.guard(SkillType.FARMING, () -> handleInteract(event));
    }

    private void handleInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Block center = event.getClickedBlock();
        if (!Crops.isReplantable(center.getType().name()) || !isMature(center) || !active(player)) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        boolean hoe = isHoe(tool.getType());
        if (!hoe && !tool.getType().isAir()) return;
        int level = manager.level(player.getUniqueId(), SkillType.FARMING);
        if (!config.farming.rightClickHarvest(level)) return;

        event.setCancelled(true);
        int radius = hoe ? config.farming.hoeRadius(level) : 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                Block crop = center.getRelative(dx, 0, dz);
                if (Crops.isReplantable(crop.getType().name()) && isMature(crop)) harvest(player, crop, tool, level);
            }
        }
    }

    private void harvest(Player player, Block crop, ItemStack tool, int level) {
        if (!BlockProbe.canBreak(player, crop)) return;
        String name = crop.getType().name();
        Collection<ItemStack> drops = crop.getDrops(tool, player);

        List<ItemStack> out = new ArrayList<>();
        for (ItemStack d : drops) out.add(d.clone());
        Material seed = Material.matchMaterial(Crops.seed(name));
        if (seed != null) takeOne(out, seed);
        if (config.farming.doubleYield(level)) {
            for (ItemStack d : drops) out.add(d.clone());
        }
        addBonusProduct(out, name, level);

        Ageable data = (Ageable) crop.getBlockData();
        data.setAge(0);
        crop.setBlockData(data);
        drop(crop, out);
        manager.addXp(player, SkillType.FARMING, config.farmingXpPerCrop);
    }

    private static void takeOne(List<ItemStack> items, Material type) {
        for (ItemStack item : items) {
            if (item.getType() == type && item.getAmount() > 0) {
                item.setAmount(item.getAmount() - 1);
                return;
            }
        }
    }

    private void addBonusProduct(List<ItemStack> out, String crop, int level) {
        double chance = config.farming.extraDropChance(level);
        if (chance <= 0 || ThreadLocalRandom.current().nextDouble() >= chance) return;
        Material product = Material.matchMaterial(Crops.product(crop));
        if (product != null) out.add(new ItemStack(product));
    }

    private static void drop(Block block, List<ItemStack> items) {
        Location at = block.getLocation().add(0.5, 0.5, 0.5);
        for (ItemStack item : items) {
            if (item.getAmount() > 0 && !item.getType().isAir()) block.getWorld().dropItemNaturally(at, item);
        }
    }

    /** Vanilla right-click picking of a ripe sweet berry bush (fired before the bush is set back to age 1). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHarvest(PlayerHarvestBlockEvent event) {
        manager.guard(SkillType.FARMING, () -> {
            Block block = event.getHarvestedBlock();
            if (Crops.isBerryBush(block.getType().name()) && isMature(block) && active(event.getPlayer())) {
                manager.addXp(event.getPlayer(), SkillType.FARMING, config.farmingXpPerCrop);
            }
        });
    }

    // ── Breeding ──────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        if (!(event.getBreeder() instanceof Player player)) return;
        manager.guard(SkillType.FARMING, () -> {
            if (!active(player)) return;
            manager.addXp(player, SkillType.FARMING, config.farmingXpPerBreed);
            int level = manager.level(player.getUniqueId(), SkillType.FARMING);
            double chance = config.farming.twinsChance(level);
            if (chance <= 0 || ThreadLocalRandom.current().nextDouble() >= chance) return;
            LivingEntity child = event.getEntity();
            Entity twin = child.getWorld().spawnEntity(child.getLocation(), child.getType());
            if (twin instanceof org.bukkit.entity.Ageable baby) baby.setBaby();
        });
    }
}
