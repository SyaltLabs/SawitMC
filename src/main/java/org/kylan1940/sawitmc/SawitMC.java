package org.kylan1940.sawitmc;

import org.bukkit.plugin.java.JavaPlugin;
import org.kylan1940.sawitmc.command.SawitCommand;
import org.kylan1940.sawitmc.concession.Concession;
import org.kylan1940.sawitmc.concession.Smoke;
import org.kylan1940.sawitmc.gui.KonsesiGUI;
import org.kylan1940.sawitmc.environment.Environment;
import org.kylan1940.sawitmc.environment.Flood;
import org.kylan1940.sawitmc.gui.PackGUI;
import org.kylan1940.sawitmc.gui.ShopGUI;
import org.kylan1940.sawitmc.item.SawitItems;
import org.kylan1940.sawitmc.pack.PackManager;
import org.kylan1940.sawitmc.rank.Ranks;
import org.kylan1940.sawitmc.shop.Market;
import org.kylan1940.sawitmc.tree.TreeListener;
import org.kylan1940.sawitmc.tree.TreeManager;
import org.kylan1940.sawitmc.utils.ConfigUpdater;

public final class SawitMC extends JavaPlugin {

    private static SawitMC instance;
    private Flood flood;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        ConfigUpdater.update(this);

        SawitItems items = new SawitItems(this);
        TreeManager trees = new TreeManager(this, items);

        PackManager pack = new PackManager(this);
        PackGUI packGui = new PackGUI(pack);

        Market market = new Market(this, items);
        ShopGUI shopGui = new ShopGUI(market);

        flood = new Flood(this, trees);
        /* hadiah Pahlawan Devisa: rumahnya kebanjiran */
        Ranks ranks = new Ranks(this, player -> flood.drown(
                player.getRespawnLocation() != null ? player.getRespawnLocation() : player.getLocation(), 60));
        market.setRanks(ranks);

        Smoke smoke = new Smoke(this);
        Concession concession = new Concession(this, smoke);
        KonsesiGUI konsesiGui = new KonsesiGUI(concession);
        concession.setGui(konsesiGui);
        trees.setFastLand(concession::isLand);

        getCommand("sawit").setExecutor(new SawitCommand(items, trees, pack, packGui, shopGui, concession, ranks));
        getServer().getPluginManager().registerEvents(new TreeListener(items, trees), this);

        getServer().getPluginManager().registerEvents(pack, this);
        getServer().getPluginManager().registerEvents(packGui, this);

        getServer().getPluginManager().registerEvents(shopGui, this);

        getServer().getPluginManager().registerEvents(concession, this);
        getServer().getPluginManager().registerEvents(konsesiGui, this);

        trees.start();
        smoke.start();
        market.start();
        new Environment(this, trees).start();
        flood.start();
        getLogger().info("SawitMC enabled.");
    }

    @Override
    public void onDisable() {
        if (flood != null) {
            flood.clear();
        }
    }

    public static SawitMC getInstance() {
        return instance;
    }
}
