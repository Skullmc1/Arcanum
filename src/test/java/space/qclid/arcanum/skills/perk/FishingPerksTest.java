package space.qclid.arcanum.skills.perk;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FishingPerksTest {

    private final FishingPerks perks = FishingPerks.defaults();

    @Test
    void biteTimeShortensAt25_75_125() {
        assertEquals(1.0, perks.biteMultiplier(24), 1e-9);
        assertEquals(0.9, perks.biteMultiplier(25), 1e-9);
        assertEquals(0.8, perks.biteMultiplier(75), 1e-9);
        assertEquals(0.7, perks.biteMultiplier(150), 1e-9);
    }

    @Test
    void treasureAndSecondCatch() {
        assertEquals(0.0, perks.treasureChance(49));
        assertEquals(0.05, perks.treasureChance(50), 1e-9);
        assertEquals(0.10, perks.treasureChance(100), 1e-9);
        assertEquals(0.0, perks.secondCatchChance(149));
        assertEquals(0.2, perks.secondCatchChance(150), 1e-9);
    }

    @Test
    void scaledWaitTimesStayValid() {
        assertArrayEquals(new int[]{70, 420}, FishingPerks.scaledWait(100, 600, 0.7));
        assertArrayEquals(new int[]{1, 1}, FishingPerks.scaledWait(0, 0, 0.5));
    }

    @Test
    void nextPerk() {
        assertEquals("Level 25: Bites 10% faster", perks.nextPerk(1));
        assertEquals("Level 50: +5% treasure", perks.nextPerk(25));
        assertNull(perks.nextPerk(150));
    }

    @Test
    void catchClassification() {
        assertEquals(FishCatch.FISH, FishCatch.classify("COD", false));
        assertEquals(FishCatch.FISH, FishCatch.classify("PUFFERFISH", false));
        assertEquals(FishCatch.TREASURE, FishCatch.classify("NAME_TAG", false));
        assertEquals(FishCatch.TREASURE, FishCatch.classify("ENCHANTED_BOOK", true));
        assertEquals(FishCatch.TREASURE, FishCatch.classify("BOW", true));
        assertEquals(FishCatch.JUNK, FishCatch.classify("BOW", false));
        assertEquals(FishCatch.JUNK, FishCatch.classify("FISHING_ROD", false));
        assertEquals(FishCatch.TREASURE, FishCatch.classify("FISHING_ROD", true));
        assertEquals(FishCatch.JUNK, FishCatch.classify("LEATHER_BOOTS", false));
        assertEquals(FishCatch.JUNK, FishCatch.classify("LILY_PAD", false));
    }
}
