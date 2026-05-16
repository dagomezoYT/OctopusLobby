package org.natth.octopusLobby.utils;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class BungeeUtils {

    public static void sendToServer(Plugin plugin, Player player, String serverName) {
        if (serverName == null || serverName.isEmpty())
            return;

        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(b);

            out.writeUTF("Connect");
            out.writeUTF(serverName);

            // Send to both Legacy Bungee and Modern Velocity Channels
            player.sendPluginMessage(plugin, "BungeeCord", b.toByteArray());
            player.sendPluginMessage(plugin, "bungeecord:main", b.toByteArray());
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to construct BungeeCord message for player " + player.getName());
        }
    }
}
