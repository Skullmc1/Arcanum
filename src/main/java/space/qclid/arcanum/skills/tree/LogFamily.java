package space.qclid.arcanum.skills.tree;

/** Groups natural log blocks by wood type (by Material name, so it works on every version). */
public final class LogFamily {

    private static final String[] SUFFIXES = {"_LOG", "_WOOD", "_STEM", "_HYPHAE"};

    private LogFamily() {}

    /** Wood type of a natural log/wood/stem/hyphae block (e.g. {@code OAK}), or {@code null} if it is not one. */
    public static String of(String material) {
        if (material == null || material.startsWith("STRIPPED_") || material.equals("MUSHROOM_STEM")) return null;
        for (String suffix : SUFFIXES) {
            if (material.endsWith(suffix) && material.length() > suffix.length()) {
                return material.substring(0, material.length() - suffix.length());
            }
        }
        return null;
    }

    private static final java.util.Set<String> SOIL = java.util.Set.of(
        "DIRT", "GRASS_BLOCK", "PODZOL", "COARSE_DIRT", "ROOTED_DIRT", "MYCELIUM",
        "MOSS_BLOCK", "PALE_MOSS_BLOCK", "MUD", "MUDDY_MANGROVE_ROOTS");

    /** Whether a sapling (or fungus) can be planted on this block. Uses names: block tags differ between versions. */
    public static boolean canGrowOn(String sapling, String soil) {
        if (sapling.endsWith("_FUNGUS")) return soil.endsWith("_NYLIUM");
        return SOIL.contains(soil);
    }

    /** Leaves, or the wart blocks and shroomlights that crown nether "trees". */
    public static boolean isLeafLike(String block) {
        return block.endsWith("_LEAVES") || block.endsWith("_WART_BLOCK") || block.equals("SHROOMLIGHT");
    }

    /**
     * Whether a tool can take one more point of damage without breaking, keeping {@code pending}
     * points in reserve for damage the game will still apply (e.g. for the block being broken now).
     */
    public static boolean safeToDamage(int damage, int maxDurability, int pending) {
        if (maxDurability <= 0) return true;
        return damage + pending + 1 < maxDurability;
    }

    /** Material name of the sapling (or fungus/propagule) that grows this wood type. */
    public static String sapling(String family) {
        return switch (family) {
            case "MANGROVE" -> "MANGROVE_PROPAGULE";
            case "CRIMSON" -> "CRIMSON_FUNGUS";
            case "WARPED" -> "WARPED_FUNGUS";
            default -> family + "_SAPLING";
        };
    }
}
