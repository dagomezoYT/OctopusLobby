package org.natth.octopusLobby.utils;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.lang.reflect.Field;
import java.util.UUID;

public class HeadUtils {

    public static ItemStack getCustomTextureHead(String base64) {
        ItemStack head;
        // Check version to use correct material
        try {
            head = new ItemStack(org.bukkit.Material.valueOf("PLAYER_HEAD"));
        } catch (IllegalArgumentException e) {
            head = new ItemStack(org.bukkit.Material.valueOf("SKULL_ITEM"), 1, (short) 3);
        }

        if (base64 == null || base64.isEmpty())
            return head;

        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta != null) {
            // Using reflection to avoid version mismatches and avoid GameProfile missing
            // classes in some NMS setups
            try {
                // We use mojang authlib Profile
                Object profile = Class.forName("com.mojang.authlib.GameProfile")
                        .getConstructor(UUID.class, String.class).newInstance(UUID.randomUUID(), null);
                Object propertyMap = profile.getClass().getMethod("getProperties").invoke(profile);

                Object property = Class.forName("com.mojang.authlib.properties.Property")
                        .getConstructor(String.class, String.class).newInstance("textures", base64);
                propertyMap.getClass().getMethod("put", Object.class, Object.class).invoke(propertyMap, "textures",
                        property);

                Field profileField;
                try {
                    profileField = meta.getClass().getDeclaredField("profile");
                } catch (NoSuchFieldException e) {
                    profileField = meta.getClass().getDeclaredField("gameProfile");
                }

                profileField.setAccessible(true);
                profileField.set(meta, profile);
                head.setItemMeta(meta);

            } catch (Exception e) {
                // If authlib is somehow not found directly, or security manager blocks it, fail
                // silently and return normal skull
            }
        }
        return head;
    }
}
