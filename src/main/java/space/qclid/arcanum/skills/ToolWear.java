package space.qclid.arcanum.skills;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import space.qclid.arcanum.skills.tree.LogFamily;

/** Durability checks for perks that break extra blocks with the player's tool. */
public final class ToolWear {

    private ToolWear() {}

    /** One more point of damage is safe, keeping a point for the game's own damage for the block being broken. */
    public static boolean canTakeOneMore(ItemStack tool) {
        ItemMeta meta = tool.getItemMeta();
        if (meta == null || meta.isUnbreakable() || !(meta instanceof Damageable d)) return true;
        return LogFamily.safeToDamage(d.getDamage(), tool.getType().getMaxDurability(), 1);
    }
}
