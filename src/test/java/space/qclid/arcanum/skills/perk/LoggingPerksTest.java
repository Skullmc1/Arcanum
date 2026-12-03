package space.qclid.arcanum.skills.perk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoggingPerksTest {

    private final LoggingPerks perks = LoggingPerks.defaults();

    @Test
    void efficiencyMatchesMiningCurve() {
        assertEquals(0.0, perks.breakSpeedBonus(24), 1e-9);
        assertEquals(0.2, perks.breakSpeedBonus(25), 1e-9);
        assertEquals(1.2, perks.breakSpeedBonus(150), 1e-9);
    }

    @Test
    void fellingUnlocksAt50() {
        assertFalse(perks.canFell(49));
        assertTrue(perks.canFell(50));
    }

    @Test
    void bonusLogChanceOnlyFrom100() {
        assertEquals(0.0, perks.bonusLogChance(99), 1e-9);
        assertEquals(0.25, perks.bonusLogChance(100), 1e-9);
    }

    @Test
    void replantAtMaxLevel() {
        assertFalse(perks.replant(149));
        assertTrue(perks.replant(150));
    }

    @Test
    void nextPerkNamesTheNextMilestone() {
        assertEquals("Level 25: Efficiency +1", perks.nextPerk(1));
        assertEquals("Level 50: Efficiency +2, Tree felling", perks.nextPerk(49));
        assertEquals("Level 100: Efficiency +4, 25% bonus logs", perks.nextPerk(99));
        assertEquals("Level 150: Efficiency +6, Auto-replant saplings", perks.nextPerk(149));
        assertNull(perks.nextPerk(150));
    }
}
