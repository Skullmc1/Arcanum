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
