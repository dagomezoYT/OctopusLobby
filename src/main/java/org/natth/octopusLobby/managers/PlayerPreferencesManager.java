package org.natth.octopusLobby.managers;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.natth.octopusLobby.OctopusLobby;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerPreferencesManager implements Listener {
    private final OctopusLobby plugin;
    private final DatabaseManager databaseManager;
    private final Map<UUID, PlayerPreferences> cache = new HashMap<>();

    public PlayerPreferencesManager(OctopusLobby plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    public PlayerPreferences getPreferences(Player player) {
        return getPreferences(player.getUniqueId());
    }

    public PlayerPreferences getPreferences(UUID uuid) {
        if (!cache.containsKey(uuid)) {
            cache.put(uuid, databaseManager.loadPreferences(uuid));
        }
        return cache.get(uuid);
    }

    public void savePreferences(UUID uuid) {
        PlayerPreferences prefs = cache.get(uuid);
        if (prefs != null) {
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
                databaseManager.savePreferences(uuid, prefs);
            });
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            PlayerPreferences prefs = databaseManager.loadPreferences(uuid);
            plugin.getServer().getScheduler().runTask(plugin, () -> cache.put(uuid, prefs));
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        savePreferences(uuid);
        cache.remove(uuid);
    }

    // Save all on shutdown
    public void saveAll() {
        for (UUID uuid : cache.keySet()) {
            databaseManager.savePreferences(uuid, cache.get(uuid));
        }
    }

    public void reloadFromDatabase(UUID uuid) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            PlayerPreferences prefs = databaseManager.loadPreferences(uuid);
            plugin.getServer().getScheduler().runTask(plugin, () -> cache.put(uuid, prefs));
        });
    }

    public void broadcastSync(Player player) {
        if (!plugin.getConfig().getBoolean("bungeecord.enabled", true)) {
            return;
        }

        try {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(b);
            out.writeUTF("Forward");
            out.writeUTF("ALL");
            out.writeUTF("OctopusSync");

            java.io.ByteArrayOutputStream msgbytes = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream msgout = new java.io.DataOutputStream(msgbytes);
            msgout.writeUTF(player.getUniqueId().toString());

            byte[] payload = msgbytes.toByteArray();
            out.writeShort(payload.length);
            out.write(payload);

            player.sendPluginMessage(plugin, "BungeeCord", b.toByteArray());
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Could not broadcast preference sync for " + player.getName());
        }
    }
}
