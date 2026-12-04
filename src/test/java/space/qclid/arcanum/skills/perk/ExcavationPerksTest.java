package space.qclid.arcanum.skills.perk;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ExcavationPerksTest {

    private final ExcavationPerks perks = ExcavationPerks.defaults();

    @Test
    void bonusDropAndAreaDigUnlock() {
        assertEquals(0.0, perks.bonusDropChance(49));
        assertEquals(0.2, perks.bonusDropChance(50), 1e-9);
        assertEquals(0, perks.digRadius(99));
        assertEquals(1, perks.digRadius(100));
        assertEquals(2, perks.digRadius(150));
    }

    @Test
    void efficiencyFollowsTheMiningCurve() {
        assertEquals(0.0, perks.breakSpeedBonus(24), 1e-9);
        assertEquals(MiningPerks.defaults().breakSpeedBonus(75), perks.breakSpeedBonus(75), 1e-9);
    }

    @Test
    void nextPerk() {
        assertEquals("Level 25: Efficiency +1", perks.nextPerk(1));
        assertEquals("Level 50: Efficiency +2, 20% bonus drops on gravel, sand and clay", perks.nextPerk(25));
        assertNull(perks.nextPerk(150));
    }

    @Test
    void diggableBlocks() {
        for (String b : List.of("DIRT", "GRASS_BLOCK", "COARSE_DIRT", "PODZOL", "ROOTED_DIRT", "MYCELIUM", "SAND", "RED_SAND",
                "GRAVEL", "CLAY", "SOUL_SAND", "SOUL_SOIL", "MUD")) {
            assertTrue(Diggables.isDiggable(b), b);
        }
        assertFalse(Diggables.isDiggable("STONE"));
        assertFalse(Diggables.isDiggable("SANDSTONE"));
        assertTrue(Diggables.hasBonusDrop("GRAVEL"));
        assertTrue(Diggables.hasBonusDrop("RED_SAND"));
        assertFalse(Diggables.hasBonusDrop("DIRT"));
    }

    private static Set<String> keys(List<int[]> offsets) {
        Set<String> s = new HashSet<>();
        for (int[] o : offsets) s.add(o[0] + "," + o[1] + "," + o[2]);
        return s;
    }

    @Test
    void digAreaLooksDownGivesAHorizontalPlane() {
        List<int[]> o = DigArea.offsets(1, 80f, 0f);
        assertEquals(8, o.size());
        for (int[] v : o) assertEquals(0, v[1]);
        assertFalse(keys(o).contains("0,0,0"));
    }

    @Test
    void digAreaLookingNorthOrSouthIsAnXYPlane() {
        for (float yaw : new float[]{0f, 180f, -170f}) {
            List<int[]> o = DigArea.offsets(1, 10f, yaw);
            assertEquals(8, o.size());
            for (int[] v : o) assertEquals(0, v[2]);
        }
    }

    @Test
    void digAreaLookingEastOrWestIsAYZPlane() {
        for (float yaw : new float[]{90f, -90f, 270f}) {
            List<int[]> o = DigArea.offsets(2, -20f, yaw);
            assertEquals(24, o.size());
            for (int[] v : o) assertEquals(0, v[0]);
        }
    }

    @Test
    void radiusZeroIsJustTheBlock() {
        assertTrue(DigArea.offsets(0, 0f, 0f).isEmpty());
    }
}
