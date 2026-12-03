package space.qclid.arcanum.skills.perk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CropsTest {

    @Test
    void replantableCropsKnowTheirSeedAndProduct() {
        assertTrue(Crops.isReplantable("WHEAT"));
        assertEquals("WHEAT_SEEDS", Crops.seed("WHEAT"));
        assertEquals("WHEAT", Crops.product("WHEAT"));
        assertEquals("CARROT", Crops.seed("CARROTS"));
        assertEquals("POTATO", Crops.product("POTATOES"));
        assertEquals("BEETROOT_SEEDS", Crops.seed("BEETROOTS"));
        assertEquals("NETHER_WART", Crops.seed("NETHER_WART"));
        assertEquals("COCOA_BEANS", Crops.product("COCOA"));
    }

    @Test
    void gourdsGiveXpButAreNotReplanted() {
        assertTrue(Crops.isGourd("MELON"));
        assertTrue(Crops.isGourd("PUMPKIN"));
        assertFalse(Crops.isReplantable("MELON"));
        assertEquals("MELON_SLICE", Crops.product("MELON"));
        assertEquals("PUMPKIN", Crops.product("PUMPKIN"));
    }

    @Test
    void berryBushGivesXpButIsNotReplantedOrBoosted() {
        assertTrue(Crops.isBerryBush("SWEET_BERRY_BUSH"));
        assertFalse(Crops.isReplantable("SWEET_BERRY_BUSH"));
        assertFalse(Crops.isGourd("SWEET_BERRY_BUSH"));
        assertNull(Crops.product("SWEET_BERRY_BUSH"));
        assertFalse(Crops.isBerryBush("WHEAT"));
    }

    @Test
    void otherBlocksAreNotCrops() {
        assertFalse(Crops.isReplantable("CARVED_PUMPKIN"));
        assertFalse(Crops.isGourd("CARVED_PUMPKIN"));
        assertFalse(Crops.isReplantable("GRASS_BLOCK"));
        assertNull(Crops.product("STONE"));
    }
}
