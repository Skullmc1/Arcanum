package space.qclid.arcanum.skills.perk;

import java.util.ArrayList;
import java.util.List;

/** Offsets of the extra blocks in a square dig area, in the plane facing the player. */
public final class DigArea {

    private DigArea() {}

    /**
     * @param radius 1 for 3x3, 2 for 5x5; 0 for none
     * @param pitch  player pitch (positive = looking down)
     * @param yaw    player yaw (0 = south, 90 = west)
     * @return {dx, dy, dz} for every block of the square except the centre
     */
    public static List<int[]> offsets(int radius, float pitch, float yaw) {
        List<int[]> out = new ArrayList<>();
        if (radius <= 0) return out;
        boolean vertical = Math.abs(pitch) >= 45f;
        double y = ((yaw % 360) + 360) % 360;
        boolean alongZ = y < 45 || y >= 315 || (y >= 135 && y < 225);
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (a == 0 && b == 0) continue;
                if (vertical) out.add(new int[]{a, 0, b});
                else if (alongZ) out.add(new int[]{a, b, 0});
                else out.add(new int[]{0, b, a});
            }
        }
        return out;
    }
}
