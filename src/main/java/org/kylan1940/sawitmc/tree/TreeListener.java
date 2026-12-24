package org.kylan1940.sawitmc.tree;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.kylan1940.sawitmc.item.SawitItems;
import org.kylan1940.sawitmc.message.MessageUtil;

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class TreeListener implements Listener {

    private static final Set<Material> SOILS = EnumSet.of(
            Material.GRASS_BLOCK, Material.DIRT, Material.COARSE_DIRT, Material.ROOTED_DIRT,
            Material.PODZOL, Material.FARMLAND, Material.MUD);

    private final SawitItems items;
    private final TreeManager trees;

    public TreeListener(SawitItems items, TreeManager trees) {
        this.items = items;
        this.trees = trees;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlant(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || !items.isSapling(item)) {
            return;
        }

        /* jangan biarkan jadi jungle sapling biasa */
        boolean denied = event.useItemInHand() == org.bukkit.event.Event.Result.DENY;
        event.setCancelled(true);
        if (denied) {
            return;
        }

        Player player = event.getPlayer();
        Block soil = event.getClickedBlock();
        Block space = soil.getRelative(BlockFace.UP);

        if (event.getBlockFace() != BlockFace.UP
                || !SOILS.contains(soil.getType())
                || !space.getType().isAir()
                || trees.treeAt(space) != null) {
            MessageUtil.send(player, "messages.bad-spot");
            return;
        }

        /* hormati proteksi area (WorldGuard, claim, spawn protection) */
        BlockPlaceEvent place = new BlockPlaceEvent(space, space.getState(), soil, item, player, true, event.getHand());
        if (!place.callEvent() || !place.canBuild()) {
            return;
        }

        trees.plant(space, player);
        if (player.getGameMode() != GameMode.CREATIVE) {
            item.setAmount(item.getAmount() - 1);
        }
        MessageUtil.send(player, "messages.planted");
    }

    @EventHandler(ignoreCancelled = true)
    public void onCheck(PlayerInteractEntityEvent event) {
        Entity entity = event.getRightClicked();
        if (event.getHand() != EquipmentSlot.HAND || !trees.isTree(entity)) {
            return;
        }

        TreeStage stage = trees.stageOf(entity);
        if (stage.isLast()) {
            if (!trees.isFruitReady(entity)) {
                MessageUtil.send(event.getPlayer(), "messages.mature",
                        "%time%", String.valueOf(trees.fruitSecondsLeft(entity)));
                return;
            }
            if (!trees.canUse(event.getPlayer(), entity)) {
                deny(event.getPlayer(), entity);
                return;
            }
            int amount = ThreadLocalRandom.current().nextInt(1, 4);
            trees.harvest((Interaction) entity);
            entity.getWorld().dropItemNaturally(entity.getLocation().add(0, 0.5, 0), items.tbs(amount));
            MessageUtil.send(event.getPlayer(), "messages.harvest", "%amount%", String.valueOf(amount));
            return;
        }

        MessageUtil.send(event.getPlayer(), "messages.status",
                "%stage%", stage.label,
                "%time%", String.valueOf(trees.secondsLeft(entity)));
    }

    @EventHandler(ignoreCancelled = true)
    public void onChop(PrePlayerAttackEntityEvent event) {
        Entity entity = event.getAttacked();
        if (!trees.isTree(entity)) {
            return;
        }
        event.setCancelled(true);

        Player player = event.getPlayer();
        if (!trees.canUse(player, entity)) {
            deny(player, entity);
            return;
        }
        Block base = entity.getLocation().getBlock();
        if (player.getGameMode() == GameMode.ADVENTURE
                || !new BlockBreakEvent(base, player).callEvent()) {
            return;
        }

        fell((Interaction) entity, player.getGameMode() != GameMode.CREATIVE);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onProtectSoil(BlockBreakEvent event) {
        Interaction tree = trees.treeAt(event.getBlock().getRelative(BlockFace.UP));
        if (tree != null && !trees.canUse(event.getPlayer(), tree)) {
            event.setCancelled(true);
            deny(event.getPlayer(), tree);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSoilBreak(BlockBreakEvent event) {
        if (event.getBlock().getType() == Material.AIR) {
            return;
        }
        Interaction tree = trees.treeAt(event.getBlock().getRelative(BlockFace.UP));
        if (tree != null) {
            fell(tree, true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBuildOnTree(BlockPlaceEvent event) {
        /* TBS berbahan sapling, jangan sampai bisa ditanam */
        if (items.isTbs(event.getItemInHand()) || trees.treeAt(event.getBlockPlaced()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        event.getEntities().forEach(trees::track);
    }

    private void deny(Player player, Entity tree) {
        MessageUtil.send(player, "messages.not-owner", "%owner%", trees.ownerName(tree));
    }

    private void fell(Interaction tree, boolean drop) {
        if (drop) {
            tree.getWorld().dropItemNaturally(tree.getLocation().add(0, 0.5, 0), items.sapling(1));
        }
        trees.remove(tree);
    }
}