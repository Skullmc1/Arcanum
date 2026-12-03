package space.qclid.arcanum.skills.tree;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TreeScanTest {

    private static Set<Pos> column(int x, int z, int from, int to) {
        Set<Pos> s = new HashSet<>();
        for (int y = from; y <= to; y++) s.add(new Pos(x, y, z));
        return s;
    }

    @Test
    void findsTheWholeTrunkStartingWithTheBrokenLog() {
        Set<Pos> logs = column(0, 0, 0, 5);
        List<Pos> tree = TreeScan.scan(new Pos(0, 0, 0), logs::contains, 256, 8);
        assertEquals(6, tree.size());
        assertEquals(new Pos(0, 0, 0), tree.get(0));
    }

    @Test
    void followsDiagonalBranches() {
        Set<Pos> logs = column(0, 0, 0, 3);
        logs.add(new Pos(1, 4, 1));
        logs.add(new Pos(2, 5, 2));
        assertEquals(6, TreeScan.scan(new Pos(0, 0, 0), logs::contains, 256, 8).size());
    }

    @Test
    void stopsAtTheLogCap() {
        Set<Pos> logs = column(0, 0, 0, 99);
        assertEquals(10, TreeScan.scan(new Pos(0, 0, 0), logs::contains, 10, 8).size());
    }

    @Test
    void staysWithinTheHorizontalRadius() {
        Set<Pos> logs = new HashSet<>();
        for (int x = 0; x <= 20; x++) logs.add(new Pos(x, 0, 0));
        List<Pos> tree = TreeScan.scan(new Pos(0, 0, 0), logs::contains, 256, 8);
        assertEquals(9, tree.size());
        assertTrue(tree.stream().allMatch(p -> p.x() <= 8));
    }

    @Test
    void skipsBlocksThePredicateRejects() {
        Set<Pos> logs = column(0, 0, 0, 5);
        logs.remove(new Pos(0, 3, 0)); // e.g. a player-placed log
        assertEquals(3, TreeScan.scan(new Pos(0, 0, 0), logs::contains, 256, 8).size());
    }

    @Test
    void touchesLeavesWithinTwoBlocks() {
        List<Pos> tree = List.of(new Pos(0, 0, 0), new Pos(0, 1, 0));
        assertTrue(TreeScan.touchesLeaves(tree, p -> p.equals(new Pos(2, 1, 0)), 2));
        assertFalse(TreeScan.touchesLeaves(tree, p -> p.equals(new Pos(3, 1, 0)), 2));
        assertFalse(TreeScan.touchesLeaves(tree, p -> false, 2));
    }
}
