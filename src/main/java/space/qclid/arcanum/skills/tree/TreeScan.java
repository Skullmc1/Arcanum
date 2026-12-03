package space.qclid.arcanum.skills.tree;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Finds the logs of one tree by breadth-first search over the 26 neighbours of each log. */
public final class TreeScan {

    private TreeScan() {}

    /**
     * @param start   the log being broken; always the first element of the result
     * @param isLog   whether a position holds a log of the same tree (and may be felled)
     * @param maxLogs most logs returned, including the start
     * @param radius  largest horizontal distance from the start on either axis
     */
    public static List<Pos> scan(Pos start, Predicate<Pos> isLog, int maxLogs, int radius) {
        List<Pos> found = new ArrayList<>();
        Set<Pos> seen = new HashSet<>();
        ArrayDeque<Pos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && found.size() < maxLogs) {
            Pos p = queue.poll();
            found.add(p);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Pos n = p.offset(dx, dy, dz);
                        if (Math.abs(n.x() - start.x()) > radius || Math.abs(n.z() - start.z()) > radius) continue;
                        if (seen.add(n) && isLog.test(n)) queue.add(n);
                    }
                }
            }
        }
        return found;
    }

    /** Whether any log has a natural leaf block within {@code distance} blocks on every axis. */
    public static boolean touchesLeaves(Collection<Pos> logs, Predicate<Pos> isNaturalLeaf, int distance) {
        for (Pos log : logs) {
            for (int dx = -distance; dx <= distance; dx++) {
                for (int dy = -distance; dy <= distance; dy++) {
                    for (int dz = -distance; dz <= distance; dz++) {
                        if (isNaturalLeaf.test(log.offset(dx, dy, dz))) return true;
                    }
                }
            }
        }
        return false;
    }
}
