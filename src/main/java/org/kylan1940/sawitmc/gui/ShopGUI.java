package org.kylan1940.sawitmc.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.kylan1940.sawitmc.shop.Market;

import java.util.Arrays;

public final class ShopGUI implements Listener {

    private static final int PRICE = 11;
    private static final int SELL = 15;

    private final Market market;

    public ShopGUI(Market market) {
        this.market = market;
    }

    private static final class Holder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    public void open(Player player) {
        Holder holder = new Holder();
        Inventory inventory = Bukkit.createInventory(holder, 27, "§8Pengepul Sawit");
        holder.inventory = inventory;

        inventory.setItem(PRICE, item(Material.PAPER, "§eHarga hari ini",
                "§7" + market.price() + " per TBS", "§7Makin banyak dijual, makin anjlok"));
        inventory.setItem(SELL, item(Material.EMERALD, "§aJual semua TBS", "§7Dari inventory kamu"));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder)) {
            return;
        }
        event.setCancelled(true);

        if (event.getRawSlot() == SELL) {
            Player player = (Player) event.getWhoClicked();
            player.closeInventory();
            market.sellAll(player);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Holder) {
            event.setCancelled(true);
        }
    }

    private static ItemStack item(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }
}
