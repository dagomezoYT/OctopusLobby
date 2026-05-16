package org.natth.octopusLobby.listeners;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.natth.octopusLobby.OctopusLobby;
import org.natth.octopusLobby.utils.ColorUtils;

import java.util.List;

public class JoinMessagesListener implements Listener {

    private final OctopusLobby plugin;

    public JoinMessagesListener(OctopusLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        // Cancel the default minecraft join message
        event.setJoinMessage(null);

        Player player = event.getPlayer();

        // Broadcast custom global join message
        String globalJoinMsg = plugin.getMessagesConfig().getString("global-join-message");
        if (globalJoinMsg != null && !globalJoinMsg.trim().isEmpty()) {
            String formattedGlobal = globalJoinMsg.replace("%player%", player.getName());
            if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                formattedGlobal = PlaceholderAPI.setPlaceholders(player, formattedGlobal);
            }
            Bukkit.broadcastMessage(ColorUtils.color(formattedGlobal));
        }

        if (!plugin.getConfig().getBoolean("join-messages.enabled", true)) {
            return;
        }

        int delayTicks = plugin.getConfig().getInt("join-messages.delay-ticks", 15);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline())
                return;

            List<String> messages = plugin.getMessagesConfig().getStringList("welcome-message");
            if (messages == null || messages.isEmpty())
                return;

            for (String line : messages) {
                String formatted = line.replace("%player%", player.getName());
                if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                    formatted = PlaceholderAPI.setPlaceholders(player, formatted);
                }

                if (formatted.isEmpty() || formatted.trim().isEmpty()) {
                    player.sendMessage(" ");
                } else {
                    player.sendMessage(ColorUtils.color(formatted));
                }
            }
        }, delayTicks);
    }

    @EventHandler
    public void onPlayerQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        // Cancel the default minecraft quit message to avoid spam
        event.setQuitMessage(null);

        Player player = event.getPlayer();

        // Broadcast custom global quit message
        String globalQuitMsg = plugin.getMessagesConfig().getString("global-quit-message");
        if (globalQuitMsg != null && !globalQuitMsg.trim().isEmpty()) {
            String formattedGlobal = globalQuitMsg.replace("%player%", player.getName());
            if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                formattedGlobal = PlaceholderAPI.setPlaceholders(player, formattedGlobal);
            }
            Bukkit.broadcastMessage(ColorUtils.color(formattedGlobal));
        }
    }
}
