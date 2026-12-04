package space.qclid.arcanum.skills.perk;

import java.util.Set;

/** Blocks that give Excavation XP when dug with a shovel. */
public final class Diggables {

    private static final Set<String> DIGGABLE = Set.of(
        "DIRT", "GRASS_BLOCK", "COARSE_DIRT", "PODZOL", "ROOTED_DIRT", "MYCELIUM",
        "SAND", "RED_SAND", "GRAVEL", "CLAY", "SOUL_SAND", "SOUL_SOIL", "MUD");
    private static final Set<String> BONUS = Set.of("GRAVEL", "SAND", "RED_SAND", "CLAY");

    private Diggables() {}

    public static boolean isDiggable(String block) {
        return DIGGABLE.contains(block);
    }

    /** Gravel, sand and clay: eligible for the bonus drop perk. */
    public static boolean hasBonusDrop(String block) {
        return BONUS.contains(block);
    }
}
