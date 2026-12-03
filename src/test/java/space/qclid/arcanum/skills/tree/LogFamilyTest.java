package space.qclid.arcanum.skills.tree;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogFamilyTest {

    @Test
    void naturalLogsAndWoodShareAFamily() {
        assertEquals("OAK", LogFamily.of("OAK_LOG"));
        assertEquals("OAK", LogFamily.of("OAK_WOOD"));
        assertEquals("DARK_OAK", LogFamily.of("DARK_OAK_LOG"));
        assertEquals("CRIMSON", LogFamily.of("CRIMSON_STEM"));
        assertEquals("WARPED", LogFamily.of("WARPED_HYPHAE"));
    }

    @Test
    void strippedLogsMushroomStemsAndOtherBlocksAreNotLogs() {
        assertNull(LogFamily.of("STRIPPED_OAK_LOG"));
        assertNull(LogFamily.of("MUSHROOM_STEM"));
        assertNull(LogFamily.of("BAMBOO_BLOCK"));
        assertNull(LogFamily.of("OAK_PLANKS"));
        assertNull(LogFamily.of(null));
    }

    @Test
    void saplingForEachFamily() {
        assertEquals("OAK_SAPLING", LogFamily.sapling("OAK"));
        assertEquals("MANGROVE_PROPAGULE", LogFamily.sapling("MANGROVE"));
        assertEquals("CRIMSON_FUNGUS", LogFamily.sapling("CRIMSON"));
        assertEquals("WARPED_FUNGUS", LogFamily.sapling("WARPED"));
        assertEquals("PALE_OAK_SAPLING", LogFamily.sapling("PALE_OAK"));
    }
}
