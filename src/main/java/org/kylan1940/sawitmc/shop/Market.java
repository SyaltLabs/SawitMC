package org.kylan1940.sawitmc.shop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.kylan1940.sawitmc.SawitMC;
import org.kylan1940.sawitmc.item.SawitItems;
import org.kylan1940.sawitmc.message.MessageUtil;
import org.kylan1940.sawitmc.rank.Ranks;

/*
 * Harga TBS berlaku se-server: makin banyak yang jual, makin anjlok.
 * Pasokan disimpan di memori, jadi reset saat restart.
 */
public final class Market {

    private final SawitMC plugin;
    private final SawitItems items;
    private int supply;
    private Ranks ranks;

    public void setRanks(Ranks ranks) {
        this.ranks = ranks;
    }

    public Market(SawitMC plugin, SawitItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin,
                () -> supply = Math.max(0, supply - plugin.getConfig().getInt("market.recovery-per-minute", 8)),
                1200L, 1200L);
    }

    public int price() {
        int base = plugin.getConfig().getInt("market.base-price", 5);
        int min = plugin.getConfig().getInt("market.min-price", 1);
        int step = Math.max(plugin.getConfig().getInt("market.drop-every", 16), 1);
        return Math.max(min, base - supply / step);
    }

    public void sellAll(Player player) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        int amount = 0;
        for (int i = 0; i < contents.length; i++) {
            if (items.isTbs(contents[i])) {
                amount += contents[i].getAmount();
                contents[i] = null;
            }
        }

        if (amount == 0) {
            MessageUtil.send(player, "messages.no-tbs");
            return;
        }

        player.getInventory().setStorageContents(contents);
        int total = amount * price();
        supply += amount;
        pay(player, total);

        MessageUtil.send(player, "messages.sold",
                "%amount%", String.valueOf(amount),
                "%total%", String.valueOf(total),
                "%price%", String.valueOf(price()));
        ranks.addSold(player, amount);
    }

    private void pay(Player player, int total) {
        String command = plugin.getConfig().getString("market.payout-command", "").trim();
        if (!command.isEmpty()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command
                    .replace("%player%", player.getName())
                    .replace("%amount%", String.valueOf(total)));
            return;
        }

        int left = total;
        while (left > 0) {
            int size = Math.min(left, 64);
            player.getInventory().addItem(new ItemStack(Material.EMERALD, size))
                    .values()
                    .forEach(rest -> player.getWorld().dropItemNaturally(player.getLocation(), rest));
            left -= size;
        }
    }
}
