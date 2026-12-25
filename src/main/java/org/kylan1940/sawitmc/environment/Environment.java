package org.kylan1940.sawitmc.environment;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.util.Vector;
import org.kylan1940.sawitmc.SawitMC;
import org.kylan1940.sawitmc.message.MessageUtil;
import org.kylan1940.sawitmc.tree.TreeManager;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/* Efek nyindir: hanya sawit DEWASA di chunk yang ter-load */
public final class Environment {

    private final SawitMC plugin;
    private final TreeManager trees;
    private int effectTimer;
    private int broadcastTimer;

    public Environment(SawitMC plugin, TreeManager trees) {
        this.plugin = plugin;
        this.trees = trees;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    private void tick() {
        List<Interaction> mature = trees.matureTrees();
        if (mature.isEmpty()) {
            return;
        }

        if (++broadcastTimer >= Math.max(plugin.getConfig().getInt("environment.broadcast.interval-seconds"), 30)) {
            broadcastTimer = 0;
            broadcast();
        }

        if (++effectTimer < Math.max(plugin.getConfig().getInt("environment.interval-seconds"), 1)) {
            return;
        }
        effectTimer = 0;

        List<String> disabled = plugin.getConfig().getStringList("environment.disabled-worlds");
        for (Interaction tree : mature) {
            if (disabled.contains(tree.getWorld().getName())) {
                continue;
            }
            damageBlocks(tree.getLocation());
            if (enabled("animals-flee")) {
                scareAnimals(tree);
            }
        }
    }

    private boolean enabled(String key) {
        return plugin.getConfig().getBoolean("environment." + key);
    }

    private int radius() {
        return Math.max(1, Math.min(plugin.getConfig().getInt("environment.radius"), 16));
    }

    /* Beberapa blok acak per siklus, jadi rusaknya pelan-pelan dan ringan untuk server */
    private void damageBlocks(Location center) {
        boolean soil = enabled("soil-damage");
        boolean plants = enabled("plants-die");
        boolean water = enabled("water-dries");
        if (!soil && !plants && !water) {
            return;
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        int radius = radius();
        int attempts = Math.max(0, Math.min(plugin.getConfig().getInt("environment.blocks-per-cycle"), 64));

        for (int i = 0; i < attempts; i++) {
            int x = center.getBlockX() + random.nextInt(-radius, radius + 1);
            int y = center.getBlockY() + random.nextInt(-2, 7);
            int z = center.getBlockZ() + random.nextInt(-radius, radius + 1);
            if (!center.getWorld().isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }

            Block block = center.getWorld().getBlockAt(x, y, z);
            Material type = block.getType();

            if (soil && type == Material.GRASS_BLOCK) {
                change(block, Material.COARSE_DIRT);
            } else if (plants && isPlant(block)) {
                change(block, Material.AIR);
            } else if (water && !block.getWorld().hasStorm() && isWaterSource(block)) {
                change(block, Material.AIR);
            }
        }
    }

    private boolean isPlant(Block block) {
        Material type = block.getType();
        if (Tag.LEAVES.isTagged(type)) {
            /* daun yang dipasang player dibiarkan */
            BlockData data = block.getBlockData();
            return data instanceof Leaves && !((Leaves) data).isPersistent();
        }
        return type == Material.SHORT_GRASS || type == Material.TALL_GRASS
                || type == Material.FERN || type == Material.LARGE_FERN
                || Tag.SMALL_FLOWERS.isTagged(type);
    }

    private boolean isWaterSource(Block block) {
        return block.getType() == Material.WATER
                && block.getBlockData() instanceof Levelled
                && ((Levelled) block.getBlockData()).getLevel() == 0;
    }

    /* Lewat BlockFadeEvent supaya plugin proteksi bisa membatalkan */
    private void change(Block block, Material to) {
        org.bukkit.block.BlockState state = block.getState();
        state.setType(to);
        if (new BlockFadeEvent(block, state).callEvent()) {
            block.setType(to);
        }
    }

    private void scareAnimals(Interaction tree) {
        double radius = radius();
        for (Entity entity : tree.getNearbyEntities(radius, 4, radius)) {
            if (!(entity instanceof Animals) || entity.getCustomName() != null) {
                continue;
            }
            if (entity instanceof Tameable && ((Tameable) entity).isTamed()) {
                continue;
            }

            Vector away = entity.getLocation().toVector().subtract(tree.getLocation().toVector()).setY(0);
            if (away.lengthSquared() < 0.01) {
                away = new Vector(1, 0, 0);
            }
            Location target = entity.getLocation().add(away.normalize().multiply(8));
            ((Animals) entity).getPathfinder().moveTo(target, 1.4);
        }
    }

    private void broadcast() {
        if (!plugin.getConfig().getBoolean("environment.broadcast.enabled")) {
            return;
        }
        List<String> messages = plugin.getConfig().getStringList("environment.broadcast.messages");
        if (messages.isEmpty()) {
            return;
        }
        String message = messages.get(ThreadLocalRandom.current().nextInt(messages.size()));
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(MessageUtil.format(message));
        }
    }
}
