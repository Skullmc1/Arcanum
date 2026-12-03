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

    @Test
    void saplingsGrowOnDirtTypesAndFungiOnNylium() {
        assertTrue(LogFamily.canGrowOn("OAK_SAPLING", "GRASS_BLOCK"));
        assertTrue(LogFamily.canGrowOn("OAK_SAPLING", "DIRT"));
        assertTrue(LogFamily.canGrowOn("SPRUCE_SAPLING", "PODZOL"));
        assertTrue(LogFamily.canGrowOn("MANGROVE_PROPAGULE", "MUD"));
        assertTrue(LogFamily.canGrowOn("CRIMSON_FUNGUS", "CRIMSON_NYLIUM"));
        assertFalse(LogFamily.canGrowOn("OAK_SAPLING", "STONE"));
        assertFalse(LogFamily.canGrowOn("OAK_SAPLING", "OAK_LOG"));
        assertFalse(LogFamily.canGrowOn("CRIMSON_FUNGUS", "GRASS_BLOCK"));
    }

    @Test
    void leafLikeBlocksIncludeNetherTreeCanopies() {
        assertTrue(LogFamily.isLeafLike("OAK_LEAVES"));
        assertTrue(LogFamily.isLeafLike("AZALEA_LEAVES"));
        assertTrue(LogFamily.isLeafLike("NETHER_WART_BLOCK"));
        assertTrue(LogFamily.isLeafLike("WARPED_WART_BLOCK"));
        assertTrue(LogFamily.isLeafLike("SHROOMLIGHT"));
        assertFalse(LogFamily.isLeafLike("OAK_LOG"));
    }

    @Test
    void toolWearLeavesRoomForTheHitStillPending() {
        assertTrue(LogFamily.safeToDamage(247, 250, 1));
        assertFalse(LogFamily.safeToDamage(248, 250, 1));
        assertFalse(LogFamily.safeToDamage(249, 250, 0));
        assertTrue(LogFamily.safeToDamage(0, 0, 1));
    }
}
