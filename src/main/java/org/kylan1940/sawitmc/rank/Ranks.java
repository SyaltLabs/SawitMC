package org.kylan1940.sawitmc.rank;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.kylan1940.sawitmc.SawitMC;
import org.kylan1940.sawitmc.message.MessageUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/* Pangkat dari total TBS terjual, disimpan di pangkat.yml */
public final class Ranks {

    private static final String[] KEYS = {"petani", "juragan", "cukong", "pahlawan"};
    private static final String[] NAMES = {"Petani", "Juragan", "Cukong", "Pahlawan Devisa"};

    private final SawitMC plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Consumer<Player> heroReward;

    public Ranks(SawitMC plugin, Consumer<Player> heroReward) {
        this.plugin = plugin;
        this.heroReward = heroReward;
        this.file = new File(plugin.getDataFolder(), "pangkat.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public void addSold(Player player, int amount) {
        String path = "players." + player.getUniqueId();
        int before = data.getInt(path + ".sold");
        int after = before + amount;
        data.set(path + ".name", player.getName());
        data.set(path + ".sold", after);
        save();

        /* kalau lompat beberapa pangkat sekaligus, umumkan yang tertinggi saja */
        for (int i = KEYS.length - 1; i >= 0; i--) {
            int need = plugin.getConfig().getInt("ranks." + KEYS[i]);
            if (before < need && after >= need) {
                promote(player, i);
                return;
            }
        }
    }

    private void promote(Player player, int index) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            MessageUtil.send(online, "messages.rank-up", "%player%", player.getName(), "%rank%", NAMES[index]);
        }
        player.sendTitle("§6§l" + NAMES[index], "§7Devisa negara berterima kasih", 10, 60, 20);
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);

        if (index == KEYS.length - 1) {
            MessageUtil.send(player, "messages.hero-reward");
            heroReward.accept(player);
        }
    }

    public void sendTop(CommandSender sender) {
        ConfigurationSection players = data.getConfigurationSection("players");
        if (players == null) {
            MessageUtil.send(sender, "messages.top-empty");
            return;
        }

        List<String> ids = new ArrayList<>(players.getKeys(false));
        ids.sort(Comparator.comparingInt((String id) -> players.getInt(id + ".sold")).reversed());

        MessageUtil.send(sender, "messages.top-header");
        for (int i = 0; i < Math.min(10, ids.size()); i++) {
            int sold = players.getInt(ids.get(i) + ".sold");
            MessageUtil.send(sender, "messages.top-line",
                    "%rank%", title(sold),
                    "%position%", String.valueOf(i + 1),
                    "%player%", players.getString(ids.get(i) + ".name", "?"),
                    "%sold%", String.valueOf(sold));
        }
    }

    private String title(int sold) {
        for (int i = KEYS.length - 1; i >= 0; i--) {
            if (sold >= plugin.getConfig().getInt("ranks." + KEYS[i])) {
                return NAMES[i];
            }
        }
        return "Warga";
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Gagal menyimpan pangkat.yml: " + exception.getMessage());
        }
    }
}
