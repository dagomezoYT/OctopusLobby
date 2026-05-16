package org.natth.octopusLobby.listeners;

import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.natth.octopusLobby.OctopusLobby;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.UUID;

public class BungeeSyncListener implements PluginMessageListener {

    private final OctopusLobby plugin;

    public BungeeSyncListener(OctopusLobby plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals("BungeeCord") && !channel.equals("bungeecord:main")) {
            return;
        }

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
            String subchannel = in.readUTF();

            if (subchannel.equals("OctopusSync")) {
                short len = in.readShort();
                byte[] msgbytes = new byte[len];
                in.readFully(msgbytes);

                DataInputStream msgin = new DataInputStream(new ByteArrayInputStream(msgbytes));
                String uuidString = msgin.readUTF();
                UUID uuid = UUID.fromString(uuidString);

                // Recargar las preferencias asincrónicamente ya que otra instancia lo acaba de
                // guardar en la DB
                if (plugin.getServer().getPlayer(uuid) != null) {
                    plugin.getPreferencesManager().reloadFromDatabase(uuid);
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            // Ignorar errores de paquetes malformados
        }
    }
}
