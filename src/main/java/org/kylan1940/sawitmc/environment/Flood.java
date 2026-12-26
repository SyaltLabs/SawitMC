package org.kylan1940.sawitmc.environment;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.kylan1940.sawitmc.SawitMC;
import org.kylan1940.sawitmc.tree.TreeManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/*
 * Banjir saat hujan. Airnya hanya tampilan yang dikirim ke client,
 * blok world tidak pernah diubah.
 */
public final class Flood {

    private final SawitMC plugin;
    private final TreeManager trees;
    private final BlockData water = Material.WATER.createBlockData();
    /* tinggi banjir per world: radius genangan saat ini */
    private final Map<UUID, Integer> levels = new HashMap<>();
    private Set<Location> flooded = new HashSet<>();
    /* banjir sementara di satu titik: lokasi -> waktu selesai */
    private final Map<Location, Long> spots = new HashMap<>();

    public Flood(SawitMC plugin, TreeManager trees) {
        this.plugin = plugin;
        this.trees = trees;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, 40L);
    }

    public void drown(Location location, int seconds) {
        spots.put(location, System.currentTimeMillis() + seconds * 1000L);
    }

    private void tick() {
        Set<Location> next = new HashSet<>();

        if (plugin.getConfig().getBoolean("environment.flood.enabled")) {
            Map<World, List<Interaction>> byWorld = new HashMap<>();
            for (Interaction tree : trees.matureTrees()) {
                byWorld.computeIfAbsent(tree.getWorld(), key -> new ArrayList<>()).add(tree);
            }
            List<String> disabled = plugin.getConfig().getStringList("environment.disabled-worlds");
            for (World world : Bukkit.getWorlds()) {
                if (!disabled.contains(world.getName())) {
                    collect(world, byWorld.getOrDefault(world, List.of()), next);
                }
            }
        } else {
            levels.clear();
        }

        spots.values().removeIf(until -> until < System.currentTimeMillis());
        for (Location spot : spots.keySet()) {
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    if (x * x + z * z <= 25
                            && spot.getWorld().isChunkLoaded((spot.getBlockX() + x) >> 4, (spot.getBlockZ() + z) >> 4)) {
                        addSurface(spot.getBlock().getRelative(x, 0, z), next);
                    }
                }
            }
        }

        /* kembalikan tampilan blok yang sudah surut */
        for (Location location : flooded) {
            if (!next.contains(location)) {
                show(location, location.getBlock().getBlockData());
            }
        }
        /* dikirim ulang tiap siklus karena client bisa menimpanya */
        next.forEach(location -> show(location, water));
        flooded = next;
        slow();
    }

    /* naik pelan-pelan saat hujan, surut pelan-pelan saat reda */
    private void collect(World world, List<Interaction> mature, Set<Location> out) {
        int minTrees = Math.max(plugin.getConfig().getInt("environment.flood.min-trees"), 1);
        int start = Math.max(plugin.getConfig().getInt("environment.flood.radius"), 1);
        int max = Math.min(plugin.getConfig().getInt("environment.flood.max-radius"), 12);
        /* makin banyak sawit, makin luas */
        int target = Math.min(max, start + (mature.size() - minTrees) / 3);
        boolean raining = world.hasStorm() && mature.size() >= minTrees;

        int level = levels.getOrDefault(world.getUID(), 0);
        level = raining ? Math.min(level + 1, target) : Math.max(level - 1, 0);
        levels.put(world.getUID(), level);
        if (level <= 0) {
            return;
        }

        int limit = Math.max(plugin.getConfig().getInt("environment.flood.max-blocks"), 0);
        for (Interaction tree : mature) {
            Block base = tree.getLocation().getBlock();
            for (int x = -level; x <= level; x++) {
                for (int z = -level; z <= level; z++) {
                    if (out.size() >= limit) {
                        return;
                    }
                    if (x * x + z * z > level * level
                            || !world.isChunkLoaded((base.getX() + x) >> 4, (base.getZ() + z) >> 4)) {
                        continue;
                    }
                    addSurface(base.getRelative(x, 0, z), out);
                }
            }
        }
    }

    /* satu lapis air di atas permukaan padat, mengikuti naik turunnya tanah */
    private void addSurface(Block column, Set<Location> out) {
        for (int dy = 1; dy >= -2; dy--) {
            Block block = column.getRelative(0, dy, 0);
            if (block.isPassable() && !block.isLiquid()
                    && block.getRelative(0, -1, 0).getType().isSolid()) {
                out.add(block.getLocation());
                return;
            }
        }
    }

    private void show(Location location, BlockData data) {
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) <= 64 * 64) {
                player.sendBlockChange(location, data);
            }
        }
    }

    private void slow() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (flooded.contains(player.getLocation().getBlock().getLocation())) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0, true, false));
            }
        }
    }

    public void clear() {
        flooded.forEach(location -> show(location, location.getBlock().getBlockData()));
        flooded.clear();
        levels.clear();
        spots.clear();
    }
}
