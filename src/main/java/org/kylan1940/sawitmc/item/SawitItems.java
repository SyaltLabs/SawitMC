package org.kylan1940.sawitmc.item;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;

public final class SawitItems {

    /* Harus sama dengan angka di resourcepack */
    public static final int SAPLING_MODEL = 7001;
    public static final int TBS_MODEL = 7002;
    public static final int EMPTY_MATURE_MODEL = 7105;
    public static final int FIRST_STAGE_MODEL = 7101;

    private final NamespacedKey saplingKey;
    private final NamespacedKey tbsKey;

    public SawitItems(JavaPlugin plugin) {
        this.saplingKey = new NamespacedKey(plugin, "sapling");
        this.tbsKey = new NamespacedKey(plugin, "tbs");
    }

    public ItemStack sapling(int amount) {
        ItemStack item = model(SAPLING_MODEL);
        item.setAmount(amount);

        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§aBibit Sawit");
        meta.setLore(Arrays.asList("§7Klik kanan di rumput atau tanah"));
        meta.getPersistentDataContainer().set(saplingKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack tbs(int amount) {
        ItemStack item = model(TBS_MODEL);
        item.setAmount(amount);

        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6Tandan Buah Segar");
        meta.setLore(Arrays.asList("§7Jual lewat /sawit jual"));
        meta.getPersistentDataContainer().set(tbsKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isTbs(ItemStack item) {
        return item != null
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(tbsKey, PersistentDataType.BYTE);
    }

    public ItemStack emptyMatureModel() {
        return model(EMPTY_MATURE_MODEL);
    }

    public ItemStack stageModel(int stage) {
        return model(FIRST_STAGE_MODEL + stage);
    }

    public boolean isSapling(ItemStack item) {
        return item != null
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(saplingKey, PersistentDataType.BYTE);
    }

    private static ItemStack model(int customModelData) {
        ItemStack item = new ItemStack(Material.JUNGLE_SAPLING);
        ItemMeta meta = item.getItemMeta();
        meta.setCustomModelData(customModelData);
        item.setItemMeta(meta);
        return item;
    }
}
