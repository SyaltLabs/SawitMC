package org.kylan1940.sawitmc.pack;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.kylan1940.sawitmc.SawitMC;
import org.kylan1940.sawitmc.message.MessageUtil;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PackManager implements Listener {

    private static final UUID PACK_ID =
            UUID.nameUUIDFromBytes("sawitmc:resourcepack".getBytes(StandardCharsets.UTF_8));

    private final SawitMC plugin;
    private final Map<UUID, PlayerResourcePackStatusEvent.Status> status = new HashMap<>();
    private final Set<UUID> reminded = new HashSet<>();

    public PackManager(SawitMC plugin) {
        this.plugin = plugin;
    }

    public String url() {
        return plugin.getConfig().getString("resource-pack.url", "").trim();
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("resource-pack.enabled", true) && !url().isEmpty();
    }

    public void send(Player player) {
        if (!isEnabled()) {
            return;
        }

        byte[] hash = null;
        String sha1 = plugin.getConfig().getString("resource-pack.sha1", "").trim();
        if (sha1.matches("[0-9a-fA-F]{40}")) {
            hash = HexFormat.of().parseHex(sha1);
        } else if (!sha1.isEmpty()) {
            plugin.getLogger().warning("resource-pack.sha1 harus 40 karakter hex, diabaikan.");
        }

        status.remove(player.getUniqueId());
        player.addResourcePack(PACK_ID, url(), hash,
                plugin.getConfig().getString("resource-pack.prompt", ""),
                plugin.getConfig().getBoolean("resource-pack.force", false));
    }

    /* true kalau pack ditolak atau gagal; yang masih proses download tidak dihitung */
    public boolean hasProblem(Player player) {
        PlayerResourcePackStatusEvent.Status current = status.get(player.getUniqueId());
        if (current == null) {
            return false;
        }
        switch (current) {
            case SUCCESSFULLY_LOADED:
            case ACCEPTED:
            case DOWNLOADED:
                return false;
            default:
                return true;
        }
    }

    /* sekali per sesi login */
    public boolean shouldRemind(Player player) {
        return isEnabled() && hasProblem(player) && reminded.add(player.getUniqueId());
    }

    public void sendLink(Player player) {
        MessageUtil.send(player, "messages.pack-link", "%url%", url());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        send(event.getPlayer());
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent event) {
        if (PACK_ID.equals(event.getID())) {
            status.put(event.getPlayer().getUniqueId(), event.getStatus());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        status.remove(event.getPlayer().getUniqueId());
        reminded.remove(event.getPlayer().getUniqueId());
    }
}
