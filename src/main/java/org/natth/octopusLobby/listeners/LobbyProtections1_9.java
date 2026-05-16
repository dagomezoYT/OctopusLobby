package org.natth.octopusLobby.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.natth.octopusLobby.OctopusLobby;

public class LobbyProtections1_9 implements Listener {

    private final OctopusLobby plugin;

    public LobbyProtections1_9(OctopusLobby plugin) {
        this.plugin = plugin;
    }

    private boolean isInLobby(org.bukkit.entity.Player player) {
        java.util.List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
        return player != null && player.getWorld() != null && lobbyWorlds.contains(player.getWorld().getName());
    }

    /* Event doesn't exist in 1.8.8
    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void onSwapItems(org.bukkit.event.player.PlayerSwapHandItemsEvent event) {
        if (!isInLobby(event.getPlayer()))
            return;
        if (plugin.getConfig().getBoolean("protections.prevent-inventory-move", true)) {
            if (!(event.getPlayer().hasPermission("octopuslobby.bypass.inventory")
                    && event.getPlayer().getGameMode() == org.bukkit.GameMode.CREATIVE)) {
                event.setCancelled(true);
            }
        }
    }
    */
}
