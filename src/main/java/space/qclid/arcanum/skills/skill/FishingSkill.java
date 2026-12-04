package space.qclid.arcanum.skills.skill;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import space.qclid.arcanum.skills.Skill;
import space.qclid.arcanum.skills.SkillManager;
import space.qclid.arcanum.skills.SkillType;
import space.qclid.arcanum.skills.SkillsConfig;
import space.qclid.arcanum.skills.perk.FishCatch;
import space.qclid.arcanum.skills.perk.FishingPerks;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/** Fishing: XP per catch (fish, junk, treasure), faster bites, extra treasure and a second catch. */
public final class FishingSkill implements Skill {

    private static final Material[] TREASURE = {
        Material.NAME_TAG, Material.SADDLE, Material.NAUTILUS_SHELL, Material.BOW, Material.FISHING_ROD, Material.BOOK};

    private final SkillManager manager;
    private final SkillsConfig config;

    public FishingSkill(SkillManager manager, SkillsConfig config) {
        this.manager = manager;
        this.config = config;
    }

    @Override
    public SkillType type() {
        return SkillType.FISHING;
    }

    @Override
    public String nextPerk(int level) {
        return config.fishing.nextPerk(level);
    }

    private boolean active(Player player) {
        return manager.isEnabled(SkillType.FISHING) && manager.canEarn(player);
    }

    private static boolean chance(double p) {
        return p > 0 && ThreadLocalRandom.current().nextDouble() < p;
    }

    static FishCatch classify(ItemStack item) {
        boolean enchanted = !item.getEnchantments().isEmpty();
        return FishCatch.classify(item.getType().name(), enchanted);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFishPerks(PlayerFishEvent event) {
        Player player = event.getPlayer();
        manager.guard(SkillType.FISHING, () -> {
            if (!active(player)) return;
            int level = manager.level(player.getUniqueId(), SkillType.FISHING);
            if (event.getState() == PlayerFishEvent.State.FISHING) {
                double mult = config.fishing.biteMultiplier(level);
                if (mult >= 1.0) return;
                FishHook hook = event.getHook();
                int[] wait = FishingPerks.scaledWait(hook.getMinWaitTime(), hook.getMaxWaitTime(), mult);
                hook.setWaitTime(wait[0], wait[1]);
                return;
            }
            if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item item)) return;
            if (classify(item.getItemStack()) != FishCatch.TREASURE && chance(config.fishing.treasureChance(level))) {
                item.setItemStack(randomTreasure(ThreadLocalRandom.current()));
            }
            if (chance(config.fishing.secondCatchChance(level))) {
                ItemStack copy = item.getItemStack().clone();
                for (ItemStack left : player.getInventory().addItem(copy).values()) {
                    player.getWorld().dropItem(player.getLocation(), left);
                }
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCatch(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item item)) return;
        Player player = event.getPlayer();
        manager.guard(SkillType.FISHING, () -> {
            if (!active(player)) return;
            double xp = switch (classify(item.getItemStack())) {
                case FISH -> config.fishingXpFish;
                case JUNK -> config.fishingXpJunk;
                case TREASURE -> config.fishingXpTreasure;
            };
            manager.addXp(player, SkillType.FISHING, xp);
        });
    }

    /** One of vanilla's treasure catches; bows, rods and books are enchanted like vanilla treasure. */
    private static ItemStack randomTreasure(Random random) {
        Material type = TREASURE[random.nextInt(TREASURE.length)];
        ItemStack item = new ItemStack(type);
        if (type == Material.BOW || type == Material.FISHING_ROD || type == Material.BOOK) {
            item = Bukkit.getItemFactory().enchantWithLevels(item, 30, true, random);
        }
        return item;
    }
}
