package space.qclid.arcanum.skills.perk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArcheryPerksTest {

    private final ArcheryPerks perks = ArcheryPerks.defaults();

    @Test
    void damageGrowsHalfAPercentPerLevel() {
        assertEquals(1.005, perks.damageMultiplier(1), 1e-9);
        assertEquals(1.5, perks.damageMultiplier(100), 1e-9);
        assertEquals(1.75, perks.damageMultiplier(150), 1e-9);
    }

    @Test
    void recoverAndFreeShotUnlockAt100And150() {
        assertEquals(0.0, perks.recoverChance(99));
        assertEquals(0.2, perks.recoverChance(100), 1e-9);
        assertEquals(0.0, perks.freeShotChance(149));
        assertEquals(0.1, perks.freeShotChance(150), 1e-9);
    }

    @Test
    void hitXpAddsOnePerTenBlocksUpToTen() {
        assertEquals(10.0, ArcheryPerks.hitXp(10, 1, 10, 9.9), 1e-9);
        assertEquals(11.0, ArcheryPerks.hitXp(10, 1, 10, 10.0), 1e-9);
        assertEquals(14.0, ArcheryPerks.hitXp(10, 1, 10, 47.0), 1e-9);
        assertEquals(20.0, ArcheryPerks.hitXp(10, 1, 10, 500.0), 1e-9);
    }

    @Test
    void nextPerk() {
        assertTrue(perks.nextPerk(1).startsWith("Level 100"));
        assertTrue(perks.nextPerk(100).startsWith("Level 150"));
        assertNull(perks.nextPerk(150));
    }
}
