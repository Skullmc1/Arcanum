package space.qclid.arcanum.skills.perk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FarmingPerksTest {

    private final FarmingPerks perks = FarmingPerks.defaults();

    @Test
    void rightClickHarvestFrom25() {
        assertFalse(perks.rightClickHarvest(24));
        assertTrue(perks.rightClickHarvest(25));
    }

    @Test
    void extraDropChanceFrom50() {
        assertEquals(0.0, perks.extraDropChance(49), 1e-9);
        assertEquals(0.25, perks.extraDropChance(50), 1e-9);
    }

    @Test
    void hoeAreaRadiusGrowsAt75And150() {
        assertEquals(0, perks.hoeRadius(74));
        assertEquals(1, perks.hoeRadius(75));
        assertEquals(1, perks.hoeRadius(149));
        assertEquals(2, perks.hoeRadius(150));
    }

    @Test
    void doubleYieldAndTwins() {
        assertFalse(perks.doubleYield(149));
        assertTrue(perks.doubleYield(150));
        assertEquals(0.0, perks.twinsChance(99), 1e-9);
        assertEquals(0.15, perks.twinsChance(100), 1e-9);
    }

    @Test
    void nextPerkNamesTheNextMilestone() {
        assertEquals("Level 25: Right-click harvest and replant", perks.nextPerk(1));
        assertEquals("Level 50: 25% extra crops", perks.nextPerk(25));
        assertEquals("Level 75: Hoe harvests 3x3", perks.nextPerk(50));
        assertEquals("Level 100: 15% twins when breeding", perks.nextPerk(75));
        assertEquals("Level 150: Hoe harvests 5x5, Double crop yield", perks.nextPerk(100));
        assertNull(perks.nextPerk(150));
    }
}
