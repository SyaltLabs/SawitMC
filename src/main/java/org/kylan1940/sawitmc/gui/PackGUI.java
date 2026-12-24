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
import org.kylan1940.sawitmc.pack.PackManager;

import java.util.Arrays;

public final class PackGUI implements Listener {

    private static final int DOWNLOAD = 11;
    private static final int LINK = 13;
    private static final int CLOSE = 15;

    private final PackManager pack;

    public PackGUI(PackManager pack) {
        this.pack = pack;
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
        Inventory inventory = Bukkit.createInventory(holder, 27, "§8Resource Pack SawitMC");
        holder.inventory = inventory;

        inventory.setItem(DOWNLOAD, item(Material.LIME_DYE, "§aDownload ulang", "§7Pasang pack secara otomatis"));
        inventory.setItem(LINK, item(Material.PAPER, "§eKirim link", "§7Download manual lewat browser"));
        inventory.setItem(CLOSE, item(Material.BARRIER, "§cNanti saja", "§7Sawit akan terlihat seperti sapling"));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder)) {
            return;
        }
        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        if (slot != DOWNLOAD && slot != LINK && slot != CLOSE) {
            return;
        }

        player.closeInventory();
        if (slot == DOWNLOAD) {
            pack.send(player);
        } else if (slot == LINK) {
            pack.sendLink(player);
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
