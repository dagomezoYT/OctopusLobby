package org.natth.octopusLobby.listeners;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.natth.octopusLobby.OctopusLobby;
import org.natth.octopusLobby.managers.PlayerPreferences;

import java.util.List;

public class LobbySettingsListener implements Listener {

    private final OctopusLobby plugin;

    public LobbySettingsListener(OctopusLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player joined = event.getPlayer();
        applySettings(joined);

        // Update visibility for existing players who might have "NADIE" selected
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(joined))
                continue;
            org.natth.octopusLobby.managers.PlayerPreferences prefs = plugin.getPreferencesManager()
                    .getPreferences(online);
            if (prefs != null) {
                String vis = prefs.getVisibilidadJugadores();
                if ("NADIE".equals(vis)) {
                    List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
                    if (lobbyWorlds.contains(online.getWorld().getName())) {
                        if (!joined.hasPermission("octopuslobby.bypass.visibility")) {
                            hidePlayer(online, joined);
                        }
                    }
                } else if ("AMIGOS".equals(vis)) {
                    List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
                    if (lobbyWorlds.contains(online.getWorld().getName())) {
                        org.bukkit.plugin.Plugin partysPlugin = Bukkit.getPluginManager().getPlugin("OctopusPartys");
                        boolean isFriend = false;
                        if (partysPlugin != null && partysPlugin.isEnabled()) {
                            try {
                                Object api = partysPlugin.getClass().getMethod("getApi").invoke(partysPlugin);
                                isFriend = (boolean) api.getClass()
                                        .getMethod("areFriends", java.util.UUID.class, java.util.UUID.class)
                                        .invoke(api, online.getUniqueId(), joined.getUniqueId());
                            } catch (Exception ignored) {
                            }
                        }
                        if (!isFriend && !joined.hasPermission("octopuslobby.bypass.visibility")) {
                            hidePlayer(online, joined);
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        applySettings(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Dismount any passenger on the leaving player
        Player leaving = event.getPlayer();
        if (leaving.getPassenger() != null) {
            leaving.eject();
        }
        // Also dismount if the leaving player was riding someone
        if (leaving.getVehicle() instanceof Player) {
            leaving.getVehicle().eject();
        }
    }

    /**
     * Right-click a player to ride on their head — only if:
     * 1. The target has monturaEnabled = true
     * 2. Both players are in a lobby world
     * 3. The clicker is not already riding someone
     */
    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Player))
            return;
        Player rider = event.getPlayer();
        Player target = (Player) event.getRightClicked();
        if (rider.equals(target))
            return;

        List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
        if (!lobbyWorlds.contains(rider.getWorld().getName()))
            return;

        PlayerPreferences targetPrefs = plugin.getPreferencesManager().getPreferences(target);
        if (targetPrefs == null || !targetPrefs.isMonturaEnabled()) {
            // Target has not allowed mounts — do nothing (no message, silent)
            return;
        }

        // If the rider is already on a vehicle, eject first
        if (rider.getVehicle() != null) {
            rider.getVehicle().eject();
            return; // first click ejects, second click mounts (intuitive)
        }

        event.setCancelled(true);
        // Add rider as passenger on the target player
        target.setPassenger(rider);
        rider.sendMessage(org.natth.octopusLobby.utils.ColorUtils.color(
                "&aEstás montado en §f" + target.getName() + "&a. Haz clic de nuevo en él para bajar."));
    }

    public void applySettings(Player player) {
        List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
        if (lobbyWorlds.isEmpty() || !lobbyWorlds.contains(player.getWorld().getName())) {
            // Not in a lobby world, disable flight and show everyone
            player.setAllowFlight(false);
            for (Player target : Bukkit.getOnlinePlayers()) {
                showPlayer(player, target);
            }
            return;
        }

        // In a lobby world, apply preferences
        PlayerPreferences prefs = plugin.getPreferencesManager().getPreferences(player);
        if (prefs == null)
            return;

        // Flight
        if (prefs.isVueloLobby() && player.hasPermission("octopuslobby.vuelo")) {
            player.setAllowFlight(true);
        } else {
            player.setAllowFlight(false);
        }

        // Visibility
        String vis = prefs.getVisibilidadJugadores();
        if ("NADIE".equals(vis)) {
            for (Player target : Bukkit.getOnlinePlayers()) {
                if (!target.hasPermission("octopuslobby.bypass.visibility") && !target.equals(player)) {
                    hidePlayer(player, target);
                }
            }
        } else if ("AMIGOS".equals(vis)) {
            org.bukkit.plugin.Plugin partysPlugin = Bukkit.getPluginManager().getPlugin("OctopusPartys");
            Object api = null;
            if (partysPlugin != null && partysPlugin.isEnabled()) {
                try {
                    api = partysPlugin.getClass().getMethod("getApi").invoke(partysPlugin);
                } catch (Exception ignored) {
                }
            }

            for (Player target : Bukkit.getOnlinePlayers()) {
                if (target.equals(player))
                    continue;

                boolean isFriend = false;
                if (api != null) {
                    try {
                        isFriend = (boolean) api.getClass()
                                .getMethod("areFriends", java.util.UUID.class, java.util.UUID.class)
                                .invoke(api, player.getUniqueId(), target.getUniqueId());
                    } catch (Exception ignored) {
                    }
                }

                if (isFriend || target.hasPermission("octopuslobby.bypass.visibility")) {
                    showPlayer(player, target);
                } else {
                    hidePlayer(player, target);
                }
            }
        } else {
            // TODOS
            for (Player target : Bukkit.getOnlinePlayers()) {
                if (!target.equals(player)) {
                    showPlayer(player, target);
                }
            }
        }
    }

    private void hidePlayer(Player viewer, Player target) {
        try {
            // Try 1.12+ signature: hidePlayer(Plugin, Player)
            viewer.getClass().getMethod("hidePlayer", org.bukkit.plugin.Plugin.class, Player.class).invoke(viewer,
                    plugin, target);
        } catch (Exception e) {
            try {
                // Fallback to older signature: hidePlayer(Player)
                viewer.getClass().getMethod("hidePlayer", Player.class).invoke(viewer, target);
            } catch (Exception ignored) {
            }
        }
    }

    private void showPlayer(Player viewer, Player target) {
        try {
            // Try 1.12+ signature: showPlayer(Plugin, Player)
            viewer.getClass().getMethod("showPlayer", org.bukkit.plugin.Plugin.class, Player.class).invoke(viewer,
                    plugin, target);
        } catch (Exception e) {
            try {
                // Fallback to older signature: showPlayer(Player)
                viewer.getClass().getMethod("showPlayer", Player.class).invoke(viewer, target);
            } catch (Exception ignored) {
            }
        }
    }
}
