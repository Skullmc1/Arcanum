package space.qclid.arcanum.skills.tree;

/** A block position, independent of Bukkit so tree logic can be unit tested. */
public record Pos(int x, int y, int z) {
    public Pos offset(int dx, int dy, int dz) {
        return new Pos(x + dx, y + dy, z + dz);
    }
}
