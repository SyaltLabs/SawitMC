package org.kylan1940.sawitmc.command;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.kylan1940.sawitmc.SawitMC;
import org.kylan1940.sawitmc.concession.Concession;
import org.kylan1940.sawitmc.gui.PackGUI;
import org.kylan1940.sawitmc.gui.ShopGUI;
import org.kylan1940.sawitmc.item.SawitItems;
import org.kylan1940.sawitmc.message.MessageUtil;
import org.kylan1940.sawitmc.pack.PackManager;
import org.kylan1940.sawitmc.rank.Ranks;
import org.kylan1940.sawitmc.tree.TreeManager;

public final class SawitCommand implements CommandExecutor {

    private final SawitItems items;
    private final TreeManager trees;

    private final PackManager pack;
    private final PackGUI packGui;
    private final ShopGUI shopGui;
    private final Concession concession;
    private final Ranks ranks;

    public SawitCommand(SawitItems items, TreeManager trees, PackManager pack, PackGUI packGui, ShopGUI shopGui, Concession concession, Ranks ranks) {
        this.ranks = ranks;
        this.concession = concession;
        this.shopGui = shopGui;
        this.pack = pack;
        this.packGui = packGui;
        this.items = items;
        this.trees = trees;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(java.util.Locale.ROOT);

        if (sender instanceof Player) {
            Player player = (Player) sender;
            /* /sawit pack selalu buka menu; selain itu hanya sekali kalau pack bermasalah */
            if (sub.equals("pack")) {
                if (pack.isEnabled()) {
                    packGui.open(player);
                } else {
                    MessageUtil.send(player, "messages.pack-disabled");
                }
                return true;
            }
            if (pack.shouldRemind(player)) {
                packGui.open(player);
                if (sub.isEmpty()) {
                    return true;
                }
            }
        }

        if (sub.equals("hutan")) {
            int planted = trees.loadedCount();
            int percent = SawitMC.getInstance().getConfig().getInt("environment.forest-percent-per-tree");
            MessageUtil.send(sender, "messages.forest",
                    "%trees%", String.valueOf(planted),
                    "%forest%", String.valueOf(Math.max(0, 100 - planted * percent)));
            return true;
        }

        if (sub.equals("top")) {
            ranks.sendTop(sender);
            return true;
        }

        if (sub.equals("izin")) {
            if (sender instanceof Player) {
                concession.buy((Player) sender);
            } else {
                MessageUtil.send(sender, "messages.player-only");
            }
            return true;
        }

        if (sub.equals("jual")) {
            if (sender instanceof Player) {
                shopGui.open((Player) sender);
            } else {
                MessageUtil.send(sender, "messages.player-only");
            }
            return true;
        }

        if (!sub.equals("give") && !sub.equals("grow") && !sub.equals("reload")) {
            MessageUtil.send(sender, "messages.usage");
            return true;
        }

        if (!sender.hasPermission("sawitmc." + sub)) {
            MessageUtil.send(sender, "messages.no-permission");
            return true;
        }

        switch (sub) {
            case "give":
                give(sender, args);
                break;
            case "grow":
                grow(sender);
                break;
            default:
                SawitMC.getInstance().reloadConfig();
                trees.refreshAll();
                MessageUtil.send(sender, "messages.reloaded");
        }
        return true;
    }

    private void give(CommandSender sender, String[] args) {
        Player target = args.length > 1
                ? Bukkit.getPlayerExact(args[1])
                : sender instanceof Player ? (Player) sender : null;

        if (target == null) {
            MessageUtil.send(sender, args.length > 1 ? "messages.player-not-found" : "messages.player-only");
            return;
        }

        int amount = 1;
        if (args.length > 2) {
            try {
                amount = Math.max(1, Math.min(Integer.parseInt(args[2]), 64));
            } catch (NumberFormatException exception) {
                MessageUtil.send(sender, "messages.usage");
                return;
            }
        }

        target.getInventory().addItem(items.sapling(amount))
                .values()
                .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));

        MessageUtil.send(sender, "messages.give",
                "%amount%", String.valueOf(amount),
                "%player%", target.getName());
    }

    /* Untuk testing: majukan 1 tahap semua sawit dalam radius 5 blok */
    private void grow(CommandSender sender) {
        if (!(sender instanceof Player)) {
            MessageUtil.send(sender, "messages.player-only");
            return;
        }

        int count = 0;
        for (Entity entity : ((Player) sender).getNearbyEntities(5, 5, 5)) {
            if (trees.isTree(entity) && trees.grow((Interaction) entity)) {
                count++;
            }
        }
        MessageUtil.send(sender, "messages.grown", "%amount%", String.valueOf(count));
    }
}
