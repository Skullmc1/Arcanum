package space.qclid.arcanum.skills.perk;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MonsterHuntingPerksTest {

    private final MonsterHuntingPerks perks = MonsterHuntingPerks.defaults();

    @Test
    void virtualLootingUnlocksAt25_75_125() {
        assertEquals(0, perks.virtualLooting(24));
        assertEquals(1, perks.virtualLooting(25));
        assertEquals(1, perks.virtualLooting(74));
        assertEquals(2, perks.virtualLooting(75));
        assertEquals(3, perks.virtualLooting(125));
        assertEquals(3, perks.virtualLooting(150));
    }

    @Test
    void vanillaXpBonusIsTenPercentPer25Levels() {
        assertEquals(1.0, perks.xpMultiplier(24), 1e-9);
        assertEquals(1.1, perks.xpMultiplier(25), 1e-9);
        assertEquals(1.3, perks.xpMultiplier(80), 1e-9);
        assertEquals(1.6, perks.xpMultiplier(150), 1e-9);
    }

    @Test
    void extraDropsStayWithinZeroToLooting() {
        Random r = new Random(1);
        int max = 0;
        for (int i = 0; i < 500; i++) {
            int n = MonsterHuntingPerks.extraDrops(2, r);
            assertTrue(n >= 0 && n <= 2);
            max = Math.max(max, n);
        }
        assertEquals(2, max);
        assertEquals(0, MonsterHuntingPerks.extraDrops(0, r));
    }

    @Test
    void killXpIsPerHealthTimesMaxHealth() {
        assertEquals(40.0, MonsterHuntingPerks.killXp(2.0, 20.0), 1e-9);
        assertEquals(0.0, MonsterHuntingPerks.killXp(2.0, -5.0), 1e-9);
    }

    @Test
    void nextPerkNamesTheNextLootingStep() {
        assertTrue(perks.nextPerk(1).startsWith("Level 25"));
        assertEquals("Level 50: +20% mob XP", perks.nextPerk(25));
        assertEquals("Level 75: Looting II, +30% mob XP", perks.nextPerk(50));
        assertTrue(perks.nextPerk(130).startsWith("Level 150"));
        assertNull(perks.nextPerk(150));
    }
}
