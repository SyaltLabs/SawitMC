package org.kylan1940.sawitmc.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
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
import org.kylan1940.sawitmc.concession.Concession;

import java.util.Arrays;

public final class KonsesiGUI implements Listener {

    private static final int CUT = 11;
    private static final int BURN = 13;
    private static final int CANCEL = 15;

    private final Concession concession;

    public KonsesiGUI(Concession concession) {
        this.concession = concession;
    }

    private static final class Holder implements InventoryHolder {
        private final Block target;
        private Inventory inventory;

        private Holder(Block target) {
            this.target = target;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    public void open(Player player, Block target) {
        Holder holder = new Holder(target);
        Inventory inventory = Bukkit.createInventory(holder, 27, "§8Izin Konsesi");
        holder.inventory = inventory;

        inventory.setItem(CUT, item(Material.IRON_AXE, "§aTebang", "§7Lambat, dapat kayu"));
        inventory.setItem(BURN, item(Material.FLINT_AND_STEEL, "§cBakar", "§7Cepat, tanpa kayu, berasap"));
        inventory.setItem(CANCEL, item(Material.BARRIER, "§7Batal", "§7Hutannya selamat... untuk sekarang"));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder)) {
            return;
        }
        event.setCancelled(true);

        Holder holder = (Holder) event.getView().getTopInventory().getHolder();
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        if (slot != CUT && slot != BURN && slot != CANCEL) {
            return;
        }

        player.closeInventory();
        if (slot != CANCEL) {
            concession.begin(player, holder.target, slot == BURN);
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
