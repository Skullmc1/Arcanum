package space.qclid.arcanum.skills.perk;

import java.util.Set;

/** What a fishing catch counts as for XP. */
public enum FishCatch {
    FISH, JUNK, TREASURE;

    private static final Set<String> FISHES = Set.of("COD", "SALMON", "TROPICAL_FISH", "PUFFERFISH");
    private static final Set<String> ALWAYS_TREASURE = Set.of("NAME_TAG", "NAUTILUS_SHELL", "SADDLE", "ENCHANTED_BOOK");
    private static final Set<String> TREASURE_IF_ENCHANTED = Set.of("BOW", "FISHING_ROD");

    /** Bows and rods are treasure when enchanted and junk otherwise, as in vanilla. */
    public static FishCatch classify(String material, boolean enchanted) {
        if (FISHES.contains(material)) return FISH;
        if (ALWAYS_TREASURE.contains(material)) return TREASURE;
        if (TREASURE_IF_ENCHANTED.contains(material)) return enchanted ? TREASURE : JUNK;
        return JUNK;
    }
}
