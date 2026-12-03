package space.qclid.arcanum.skills.perk;

import java.util.Map;

/** Crop blocks the Farming skill knows, by Material name: what to replant and what the harvest yields. */
public final class Crops {

    /** crop block → {seed item, main product item} */
    private static final Map<String, String[]> REPLANTABLE = Map.of(
        "WHEAT", new String[] {"WHEAT_SEEDS", "WHEAT"},
        "CARROTS", new String[] {"CARROT", "CARROT"},
        "POTATOES", new String[] {"POTATO", "POTATO"},
        "BEETROOTS", new String[] {"BEETROOT_SEEDS", "BEETROOT"},
        "NETHER_WART", new String[] {"NETHER_WART", "NETHER_WART"},
        "COCOA", new String[] {"COCOA_BEANS", "COCOA_BEANS"});

    private static final Map<String, String> GOURDS = Map.of(
        "MELON", "MELON_SLICE",
        "PUMPKIN", "PUMPKIN");

    private Crops() {}

    /** An ageable crop that is harvested when fully grown and can be replanted. */
    public static boolean isReplantable(String block) {
        return REPLANTABLE.containsKey(block);
    }

    /** A melon or pumpkin block (grown from a stem; tracked when placed). */
    public static boolean isGourd(String block) {
        return GOURDS.containsKey(block);
    }

    /** A sweet berry bush: XP when picked or broken fully ripe; vanilla already handles picking. */
    public static boolean isBerryBush(String block) {
        return "SWEET_BERRY_BUSH".equals(block);
    }

    public static String seed(String block) {
        String[] v = REPLANTABLE.get(block);
        return v == null ? null : v[0];
    }

    /** The crop's main item, used for bonus drops; {@code null} for other blocks. */
    public static String product(String block) {
        String[] v = REPLANTABLE.get(block);
        if (v != null) return v[1];
        return GOURDS.get(block);
    }
}
