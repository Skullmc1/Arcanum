package space.qclid.arcanum.codex.listeners;

import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Grappling hook mechanic: a visible rope flies to the crosshair, and if it hits a
 * block within range the player is reeled in quickly. Afterwards the player is
 * protected from fall damage for a few seconds (feather-falling style).
 *
 * Web Slinger mode: unlimited range, can be recast at any time (mid-flight or
 * mid-pull), keeps momentum on arrival.
 *
 * The rope is drawn with particles: vanilla leashes cannot attach to armor stands
 * and snap at ~12 blocks, so a real lead can't show a long hook.
 */
public final class GrappleHook {

    public static final double IRON_RANGE = 30.0;
    public static final double DIAMOND_RANGE = 45.0;
    public static final double NETHERITE_RANGE = 60.0;
    public static final double SLINGER_RANGE = 320.0; // effectively unlimited (loaded-chunk view distance)

    private static final double HOOK_SPEED = 5.0;     // blocks per tick the hook flies
    private static final double PULL_SPEED = 1.9;     // blocks per tick the player is pulled
    private static final long FALL_PROTECTION_MS = 5000L;

    private static final Particle.DustOptions ROPE =
            new Particle.DustOptions(Color.fromRGB(176, 124, 66), 1.1f);
    private static final Particle.DustOptions HOOK_TIP =
            new Particle.DustOptions(Color.fromRGB(200, 200, 210), 1.8f);

    private static final Map<UUID, Long> fallProtectedUntil = new ConcurrentHashMap<>();
    private static final Map<UUID, Hook> active = new ConcurrentHashMap<>();

    private static final class Hook {
        volatile boolean cancelled;
    }

    private GrappleHook() {}

    public static double rangeFor(String itemId) {
        if (itemId.startsWith("explorer.tools.web_slinger")) return SLINGER_RANGE;
        if (itemId.endsWith("netherite")) return NETHERITE_RANGE;
        if (itemId.endsWith("diamond")) return DIAMOND_RANGE;
        return IRON_RANGE;
    }

    public static boolean hasFallProtection(Player player) {
        Long until = fallProtectedUntil.get(player.getUniqueId());
        if (until == null) return false;
        if (System.currentTimeMillis() > until) {
            fallProtectedUntil.remove(player.getUniqueId());
            return false;
        }
        return true;
    }

    /**
     * @param slinger Web Slinger mode: can be recast at any time, keeps momentum on arrival
     */
    public static void fire(JavaPlugin plugin, Player player, double range, boolean slinger) {
        UUID uuid = player.getUniqueId();
        Hook previous = active.get(uuid);
        if (previous != null) {
            if (!slinger) return;
            previous.cancelled = true; // recast: drop the old hook and fire a new one immediately
        }

        World world = player.getWorld();
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        RayTraceResult ray = world.rayTraceBlocks(eye, dir, range, FluidCollisionMode.NEVER, true);
        boolean hit = ray != null && ray.getHitPosition() != null;
        Vector endPos = hit ? ray.getHitPosition() : eye.toVector().add(dir.clone().multiply(range));
        Vector target = endPos.clone();
        if (hit && ray.getHitBlockFace() != null) {
            // Aim slightly in front of the surface so the player isn't pulled into the wall
            target = endPos.clone().add(ray.getHitBlockFace().getDirection().multiply(0.6));
        }
        final Vector pullTarget = target;
        final Vector hookEnd = endPos;
        final double flightDistance = hit ? hookEnd.distance(eye.toVector()) : range;

        final Hook hookState = new Hook();
        active.put(uuid, hookState);
        world.playSound(eye, Sound.ENTITY_ARROW_SHOOT, 1f, 1.2f);

        final int[] state = {0}; // 0 = hook flying, 1 = pulling, 2 = missed
        final double[] travelled = {0};
        final int[] ticks = {0};
        final Vector hookDir = dir.clone();
        final Vector origin = eye.toVector();

        player.getScheduler().runAtFixedRate(plugin, task -> {
            if (hookState.cancelled) {
                task.cancel();
                return;
            }
            if (!player.isOnline() || player.isDead() || !player.getWorld().equals(world)) {
                finish(player, hookState, false, false);
                task.cancel();
                return;
            }

            Vector hand = player.getLocation().toVector().add(new Vector(0, 1.0, 0));

            if (state[0] == 0) {
                travelled[0] = Math.min(flightDistance, travelled[0] + HOOK_SPEED);
                Vector tip = hit && travelled[0] >= flightDistance
                        ? hookEnd.clone()
                        : origin.clone().add(hookDir.clone().multiply(travelled[0]));
                drawRope(world, hand, tip);
                if (travelled[0] >= flightDistance) {
                    if (hit) {
                        state[0] = 1;
                        world.playSound(tip.toLocation(world), Sound.BLOCK_CHAIN_PLACE, 1f, 1f);
                        player.playSound(player.getLocation(), Sound.ENTITY_WIND_CHARGE_THROW, 0.8f, 1.3f);
                    } else {
                        state[0] = 2;
                        player.sendActionBar(net.kyori.adventure.text.Component.text("No anchor in range"));
                        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.5f, 1.5f);
                    }
                }
                return;
            }

            if (state[0] == 2) {
                finish(player, hookState, false, false);
                task.cancel();
                return;
            }

            // Pulling
            ticks[0]++;
            drawRope(world, hand, hookEnd);
            Vector toTarget = pullTarget.clone().subtract(player.getBoundingBox().getCenter());
            double dist = toTarget.length();
            boolean timedOut = ticks[0] > (int) (flightDistance / (PULL_SPEED * 0.6)) + 20;
            if (dist < 1.6 || timedOut) {
                // Arrive: shed most momentum (non-slinger) to avoid overshooting
                double keep = slinger ? 0.7 : 0.25;
                player.setVelocity(toTarget.lengthSquared() > 0
                        ? toTarget.normalize().multiply(keep) : new Vector(0, 0.1, 0));
                finish(player, hookState, true, slinger);
                task.cancel();
                return;
            }
            player.setVelocity(toTarget.normalize().multiply(Math.min(PULL_SPEED, Math.max(0.5, dist / 2.0))));
            player.setFallDistance(0f);
            fallProtectedUntil.put(uuid, System.currentTimeMillis() + FALL_PROTECTION_MS + 2000L);
        }, () -> active.remove(uuid, hookState), 1L, 1L);
    }

    /** Draws the rope from the player's hand to the hook tip with dust particles. */
    private static void drawRope(World world, Vector from, Vector to) {
        Vector line = to.clone().subtract(from);
        double length = line.length();
        if (length < 0.1) return;
        double step = Math.max(0.35, length / 90.0); // cap particle count on very long ropes
        Vector stepVec = line.clone().normalize().multiply(step);
        Vector pos = from.clone();
        for (double d = 0; d < length; d += step) {
            world.spawnParticle(Particle.DUST, pos.getX(), pos.getY(), pos.getZ(), 1, 0, 0, 0, 0, ROPE, true);
            pos.add(stepVec);
        }
        world.spawnParticle(Particle.DUST, to.getX(), to.getY(), to.getZ(), 2, 0.05, 0.05, 0.05, 0, HOOK_TIP, true);
    }

    private static void finish(Player player, Hook hook, boolean pulled, boolean slinger) {
        active.remove(player.getUniqueId(), hook);
        if (pulled) {
            player.setFallDistance(0f);
            // 5 seconds of fall protection from the moment the pull ends
            fallProtectedUntil.put(player.getUniqueId(), System.currentTimeMillis() + FALL_PROTECTION_MS);
            if (!slinger) {
                player.sendActionBar(net.kyori.adventure.text.Component.text("Feather Falling (5s)"));
            }
            player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_CHAIN, 0.8f, 1.4f);
        }
    }
}
