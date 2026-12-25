package org.kylan1940.sawitmc.concession;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.kylan1940.sawitmc.SawitMC;
import org.kylan1940.sawitmc.gui.KonsesiGUI;
import org.kylan1940.sawitmc.message.MessageUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/* Buka lahan: tebang atau bakar hutan alami di satu area */
public final class Concession implements Listener {

    private static final BlockFace[] FACES = {
            BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private final SawitMC plugin;
    private final Smoke smoke;
    private final NamespacedKey permitKey;
    private final Set<UUID> working = new HashSet<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    /* lahan bekas konsesi: "world;x;z;radius" */
    private final List<String> lands = new ArrayList<>();
    private KonsesiGUI gui;

    public Concession(SawitMC plugin, Smoke smoke) {
        this.plugin = plugin;
        this.smoke = smoke;
        this.permitKey = new NamespacedKey(plugin, "izin_konsesi");
        lands.addAll(YamlConfiguration.loadConfiguration(file()).getStringList("lands"));
    }

    public void setGui(KonsesiGUI gui) {
        this.gui = gui;
    }

    public boolean isEnabled(World world) {
        return plugin.getConfig().getBoolean("konsesi.enabled")
                && !plugin.getConfig().getStringList("environment.disabled-worlds").contains(world.getName());
    }

    /* /sawit izin */
    public void buy(Player player) {
        if (!isEnabled(player.getWorld())) {
            MessageUtil.send(player, "messages.konsesi-disabled");
            return;
        }

        int price = Math.max(plugin.getConfig().getInt("konsesi.price"), 0);
        if (price > 0 && !player.getInventory().containsAtLeast(new ItemStack(Material.EMERALD), price)) {
            MessageUtil.send(player, "messages.konsesi-poor", "%price%", String.valueOf(price));
            return;
        }
        if (price > 0) {
            player.getInventory().removeItem(new ItemStack(Material.EMERALD, price));
        }

        ItemStack permit = new ItemStack(Material.PAPER);
        ItemMeta meta = permit.getItemMeta();
        meta.setDisplayName("§6Izin Konsesi");
        meta.setLore(Arrays.asList("§7Klik kanan tanah di hutan", "§8Didapat lewat jalur dalam"));
        meta.getPersistentDataContainer().set(permitKey, PersistentDataType.BYTE, (byte) 1);
        permit.setItemMeta(meta);

        give(player, permit);
        MessageUtil.send(player, "messages.konsesi-bought");
    }

    private boolean isPermit(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(permitKey, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || !isPermit(event.getItem())) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!isEnabled(player.getWorld())) {
            MessageUtil.send(player, "messages.konsesi-disabled");
            return;
        }
        gui.open(player, event.getClickedBlock());
    }

    /* dipanggil dari menu */
    public void begin(Player player, Block center, boolean burn) {
        UUID id = player.getUniqueId();
        long wait = (cooldowns.getOrDefault(id, 0L) - System.currentTimeMillis()) / 1000L;
        if (working.contains(id) || wait > 0) {
            MessageUtil.send(player, "messages.konsesi-wait", "%time%", String.valueOf(Math.max(wait, 1)));
            return;
        }

        int radius = Math.max(1, Math.min(plugin.getConfig().getInt("konsesi.radius"), 16));
        Deque<Block> queue = scan(center, radius);
        if (queue.isEmpty()) {
            MessageUtil.send(player, "messages.konsesi-empty");
            return;
        }

        if (!takePermit(player)) {
            return;
        }

        working.add(id);
        cooldowns.put(id, System.currentTimeMillis() + plugin.getConfig().getInt("konsesi.cooldown") * 1000L);
        if (burn) {
            smoke.add(center.getLocation().add(0.5, 1, 0.5));
        }
        for (Player online : Bukkit.getOnlinePlayers()) {
            MessageUtil.send(online, burn ? "messages.konsesi-burn" : "messages.konsesi-cut",
                    "%player%", player.getName());
        }

        if (burn) {
            burn(player, center, radius, queue);
            return;
        }

        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (!player.isOnline()) {
                working.remove(id);
                task.cancel();
                return;
            }
            for (int i = 0; i < 4 && !queue.isEmpty(); i++) {
                clear(player, queue.poll(), false);
            }
            if (queue.isEmpty()) {
                finish(player, center, radius, "messages.konsesi-done");
                task.cancel();
            }
        }, 5L, 5L);
    }

    private void finish(Player player, Block center, int radius, String message) {
        working.remove(player.getUniqueId());
        addLand(center, radius);
        MessageUtil.send(player, message);
    }

    /*
     * Kebakaran: api hanya tampilan, penyebarannya diatur plugin,
     * jadi yang habis cuma pohon alami (tidak merambat ke bangunan).
     */
    private void burn(Player player, Block center, int radius, Deque<Block> area) {
        boolean spread = plugin.getConfig().getBoolean("konsesi.fire.spread");
        int maxRadius = Math.max(radius, Math.min(plugin.getConfig().getInt("konsesi.fire.max-radius"), 48));
        int maxBlocks = Math.max(plugin.getConfig().getInt("konsesi.fire.max-blocks"), area.size());
        double chance = plugin.getConfig().getDouble("konsesi.fire.chance");

        /* mulai dari tengah lalu melebar */
        List<Block> start = new ArrayList<>(area);
        start.sort(Comparator.comparingDouble(block -> block.getLocation().distanceSquared(center.getLocation())));
        Deque<Block> queue = new ArrayDeque<>(start);
        Set<Block> known = new HashSet<>(start);
        Set<Block> logs = new HashSet<>(start);
        Deque<Flame> flames = new ArrayDeque<>();
        BlockData fire = Material.FIRE.createBlockData();
        int[] step = {0};
        int[] burned = {0};

        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            boolean rain = center.getWorld().hasStorm();
            if (!player.isOnline() || rain) {
                flames.forEach(flame -> show(flame.block, flame.block.getBlockData()));
                if (player.isOnline()) {
                    finish(player, center, radius, "messages.konsesi-rain");
                } else {
                    working.remove(player.getUniqueId());
                }
                task.cancel();
                return;
            }
            step[0]++;

            for (int i = 0; i < 12 && !queue.isEmpty(); i++) {
                Block block = queue.poll();
                flames.add(new Flame(block, step[0] + 8));
                if (spread) {
                    ignite(block, center, maxRadius, maxBlocks, chance, queue, known, logs);
                }
            }

            while (!flames.isEmpty() && flames.peek().until <= step[0]) {
                Block block = flames.poll().block;
                clear(player, block, true);
                show(block, block.getBlockData());
                if (++burned[0] % 150 == 0) {
                    smoke.add(block.getLocation());
                }
            }

            for (Flame flame : flames) {
                show(flame.block, fire);
                for (Player near : flame.block.getWorld().getPlayers()) {
                    if (near.getLocation().distanceSquared(flame.block.getLocation().add(0.5, 0, 0.5)) < 2.5) {
                        near.setFireTicks(40);
                    }
                }
            }

            if (queue.isEmpty() && flames.isEmpty()) {
                finish(player, center, radius, "messages.konsesi-done");
                task.cancel();
            }
        }, 5L, 5L);
    }

    private static final class Flame {
        private final Block block;
        private final int until;

        private Flame(Block block, int until) {
            this.block = block;
            this.until = until;
        }
    }

    /* loncat ke daun/batang alami di sekitar blok yang terbakar */
    private void ignite(Block from, Block center, int maxRadius, int maxBlocks, double chance,
                        Deque<Block> queue, Set<Block> known, Set<Block> logs) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 6 && known.size() < maxBlocks; i++) {
            int x = from.getX() + random.nextInt(-3, 4);
            int z = from.getZ() + random.nextInt(-3, 4);
            if (Math.abs(x - center.getX()) > maxRadius || Math.abs(z - center.getZ()) > maxRadius
                    || !from.getWorld().isChunkLoaded(x >> 4, z >> 4) || random.nextDouble() > chance) {
                continue;
            }
            Block next = from.getWorld().getBlockAt(x, from.getY() + random.nextInt(-2, 3), z);
            if (isNaturalLeaf(next)) {
                if (known.add(next)) {
                    queue.add(next);
                }
            } else if (isLog(next) && !logs.contains(next)) {
                for (Block log : tree(next, center, maxRadius, logs)) {
                    if (known.add(log)) {
                        queue.add(log);
                    }
                }
            }
        }
    }

    private void show(Block block, BlockData data) {
        Location location = block.getLocation();
        for (Player player : block.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) <= 64 * 64) {
                player.sendBlockChange(location, data);
            }
        }
    }

    private boolean takePermit(Player player) {
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (isPermit(item)) {
                item.setAmount(item.getAmount() - 1);
                return true;
            }
        }
        return false;
    }

    private void clear(Player player, Block block, boolean burn) {
        Material type = block.getType();
        boolean log = Tag.LOGS.isTagged(type);
        if ((!log && !Tag.LEAVES.isTagged(type)) || !new BlockBreakEvent(block, player).callEvent()) {
            return;
        }
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        if (burn) {
            block.getWorld().spawnParticle(Particle.FLAME, center, 6, 0.3, 0.3, 0.3, 0.02);
        }
        block.setType(Material.AIR);
        if (log && !burn) {
            give(player, new ItemStack(type));
        }
    }

    private static void give(Player player, ItemStack item) {
        player.getInventory().addItem(item).values()
                .forEach(rest -> player.getWorld().dropItemNaturally(player.getLocation(), rest));
    }

    /* daun alami + batang yang menempel padanya, dari atas ke bawah */
    private Deque<Block> scan(Block center, int radius) {
        List<Block> found = new ArrayList<>();
        Set<Block> visited = new HashSet<>();

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = -2; y <= 24; y++) {
                    Block block = center.getRelative(x, y, z);
                    if (isNaturalLeaf(block)) {
                        found.add(block);
                    } else if (isLog(block) && !visited.contains(block)) {
                        found.addAll(tree(block, center, radius, visited));
                    }
                }
            }
        }

        found.sort(Comparator.comparingInt(Block::getY).reversed());
        return new ArrayDeque<>(found);
    }

    /*
     * Kumpulkan batang yang tersambung. Dibatalkan kalau tidak menyentuh daun alami,
     * menempel ke blok buatan (rumah), atau terlalu besar.
     */
    private List<Block> tree(Block start, Block center, int radius, Set<Block> visited) {
        List<Block> logs = new ArrayList<>();
        Deque<Block> open = new ArrayDeque<>();
        open.add(start);
        visited.add(start);
        boolean leaves = false;
        boolean safe = true;

        while (!open.isEmpty()) {
            Block block = open.poll();
            logs.add(block);
            if (logs.size() > 200) {
                return List.of();
            }
            for (BlockFace face : FACES) {
                Block next = block.getRelative(face);
                if (isNaturalLeaf(next)) {
                    leaves = true;
                } else if (isLog(next)) {
                    boolean inside = Math.abs(next.getX() - center.getX()) <= radius
                            && Math.abs(next.getZ() - center.getZ()) <= radius;
                    if (inside && visited.add(next)) {
                        open.add(next);
                    }
                } else if (!isNature(next)) {
                    safe = false;
                }
            }
        }
        return leaves && safe ? logs : List.of();
    }

    private boolean isLog(Block block) {
        return Tag.LOGS.isTagged(block.getType()) && !block.getType().name().startsWith("STRIPPED_");
    }

    private boolean isNaturalLeaf(Block block) {
        BlockData data = block.getBlockData();
        return data instanceof Leaves && !((Leaves) data).isPersistent();
    }

    private boolean isNature(Block block) {
        Material type = block.getType();
        if (block.isPassable()) {
            return true;
        }
        switch (type) {
            case GRASS_BLOCK: case DIRT: case COARSE_DIRT: case ROOTED_DIRT: case PODZOL:
            case MUD: case MOSS_BLOCK: case MYCELIUM: case SAND: case RED_SAND: case GRAVEL:
            case CLAY: case STONE: case ANDESITE: case DIORITE: case GRANITE:
            case SNOW_BLOCK: case BEE_NEST:
                return true;
            default:
                return false;
        }
    }

    /* sawit di bekas konsesi tumbuh lebih cepat */
    public boolean isLand(Location location) {
        for (String land : lands) {
            String[] part = land.split(";");
            if (part.length == 4 && part[0].equals(location.getWorld().getName())
                    && Math.abs(location.getBlockX() - Integer.parseInt(part[1])) <= Integer.parseInt(part[3])
                    && Math.abs(location.getBlockZ() - Integer.parseInt(part[2])) <= Integer.parseInt(part[3])) {
                return true;
            }
        }
        return false;
    }

    private void addLand(Block center, int radius) {
        lands.add(center.getWorld().getName() + ";" + center.getX() + ";" + center.getZ() + ";" + radius);
        YamlConfiguration data = new YamlConfiguration();
        data.set("lands", lands);
        try {
            data.save(file());
        } catch (IOException exception) {
            plugin.getLogger().warning("Gagal menyimpan lahan.yml: " + exception.getMessage());
        }
    }

    private File file() {
        return new File(plugin.getDataFolder(), "lahan.yml");
    }
}
