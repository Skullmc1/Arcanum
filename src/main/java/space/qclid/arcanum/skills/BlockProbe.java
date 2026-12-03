package space.qclid.arcanum.skills;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;

/**
 * Asks protection plugins whether a player may break a block a perk is about to remove, by firing a
 * {@link SkillBlockBreakEvent}. Skill listeners only react to plain {@link BlockBreakEvent}s, so probes and
 * other plugins' synthetic break events never award XP or perks twice.
 */
public final class BlockProbe {

    private BlockProbe() {}

    /** Marker event for a block a skill perk wants to break. */
    public static final class SkillBlockBreakEvent extends BlockBreakEvent {
        public SkillBlockBreakEvent(Block block, Player player) {
            super(block, player);
        }
    }

    public static boolean canBreak(Player player, Block block) {
        SkillBlockBreakEvent probe = new SkillBlockBreakEvent(block, player);
        Bukkit.getPluginManager().callEvent(probe);
        return !probe.isCancelled();
    }

    /** True for a real player break, false for probes and other plugins' synthetic break events. */
    public static boolean isPrimary(BlockBreakEvent event) {
        return event.getClass() == BlockBreakEvent.class;
    }
}
