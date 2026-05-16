package org.natth.octopusLobby.utils;

import org.bukkit.entity.Player;

public class SoundUtils {

    public static void playOrbPickupSound(Player p) {
        for (org.bukkit.Sound sound : org.bukkit.Sound.values()) {
            if (sound.name().equals("ORB_PICKUP") || sound.name().equals("ENTITY_EXPERIENCE_ORB_PICKUP")) {
                p.playSound(p.getLocation(), sound, 1.0f, 1.0f);
                return;
            }
        }
    }
}
