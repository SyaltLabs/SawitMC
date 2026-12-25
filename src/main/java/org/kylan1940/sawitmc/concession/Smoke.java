package org.kylan1940.sawitmc.concession;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.kylan1940.sawitmc.SawitMC;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/* Kabut asap: hanya partikel dan efek, tidak ada blok api */
public final class Smoke {

    private static final class Zone {
        private final Location center;
        private int ticks;

        private Zone(Location center, int ticks) {
            this.center = center;
            this.ticks = ticks;
        }
    }

    private final SawitMC plugin;
    private final List<Zone> zones = new ArrayList<>();

    public Smoke(SawitMC plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
    }

    public void add(Location center) {
        int seconds = Math.max(plugin.getConfig().getInt("konsesi.smoke.seconds"), 1);
        zones.add(new Zone(center, seconds * 2));
    }

    private double radius(Zone zone) {
        /* makin banyak bakaran berdekatan, makin luas */
        long neighbors = zones.stream()
                .filter(other -> other != zone
                        && other.center.getWorld().equals(zone.center.getWorld())
                        && other.center.distanceSquared(zone.center) < 48 * 48)
                .count();
        double base = plugin.getConfig().getInt("konsesi.smoke.radius");
        return Math.min(base + neighbors * 4, 32);
    }

    private void tick() {
        Iterator<Zone> iterator = zones.iterator();
        while (iterator.hasNext()) {
            Zone zone = iterator.next();
            /* hujan bikin asap 4x lebih cepat hilang */
            zone.ticks -= zone.center.getWorld().hasStorm() ? 4 : 1;
            if (zone.ticks <= 0) {
                iterator.remove();
                continue;
            }

            double radius = radius(zone);
            int density = Math.max(1, Math.min(plugin.getConfig().getInt("konsesi.smoke.density"), 10));
            zone.center.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE,
                    zone.center.clone().add(0, 3, 0), 20 * density, radius / 2, 3, radius / 2, 0.01);

            for (Player player : zone.center.getWorld().getPlayers()) {
                double distance = player.getLocation().distanceSquared(zone.center);
                if (distance > radius * radius) {
                    continue;
                }
                player.spawnParticle(Particle.LARGE_SMOKE, player.getEyeLocation(), 30 * density, 4, 2, 4, 0.01);
                if (plugin.getConfig().getBoolean("konsesi.smoke.darkness") && distance < radius * radius / 4) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0, true, false));
                }
            }
        }
    }
}
