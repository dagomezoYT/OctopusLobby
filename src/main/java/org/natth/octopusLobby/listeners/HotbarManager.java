package org.natth.octopusLobby.listeners;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.natth.octopusLobby.OctopusLobby;
import org.natth.octopusLobby.utils.BungeeUtils;
import org.natth.octopusLobby.utils.ColorUtils;
import org.natth.octopusLobby.utils.HeadUtils;
import org.natth.octopusLobby.utils.MaterialData;
import org.natth.octopusLobby.utils.MaterialUtils;

import java.util.ArrayList;
import java.util.List;

public class HotbarManager implements Listener {

    private final OctopusLobby plugin;

    public HotbarManager(OctopusLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();

        if (plugin.getConfig().getBoolean("protections.clear-inventory-on-join", true)) {
            p.getInventory().clear();
            p.getInventory().setArmorContents(new ItemStack[4]);
        }

        giveHotbarItems(p);
    }

    public void giveHotbarItems(Player p) {
        ConfigurationSection items = plugin.getHotbarConfig().getConfigurationSection("items");
        if (items == null)
            return;

        for (String slotStr : items.getKeys(false)) {
            try {
                int slot = Integer.parseInt(slotStr);
                if (slot < 0 || slot > 8)
                    continue;

                ConfigurationSection itemCfg = items.getConfigurationSection(slotStr);
                if (itemCfg == null || !itemCfg.getBoolean("enabled", true))
                    continue;

                String matName = itemCfg.getString("material", "STONE");
                short data = 0;
                if (matName.contains(":") && !matName.startsWith("TEXTURE:") && !matName.startsWith("HDB:")) {
                    String[] parts = matName.split(":");
                    matName = parts[0];
                    try {
                        data = Short.parseShort(parts[1]);
                    } catch (NumberFormatException ignored) {
                    }
                }

                MaterialData matData = MaterialUtils.parse(matName);
                Material mat = matData.getMaterial();

                ItemStack item;
                if (matName.startsWith("TEXTURE:")) {
                    item = HeadUtils.getCustomTextureHead(matName.replace("TEXTURE:", ""));
                } else if (matName.startsWith("HDB:")) {
                    try {
                        me.arcaniax.hdb.api.HeadDatabaseAPI api = new me.arcaniax.hdb.api.HeadDatabaseAPI();
                        item = api.getItemHead(matName.replace("HDB:", ""));
                        if (item == null) {
                            item = new ItemStack(Material.STONE);
                        }
                    } catch (Exception ex) {
                        item = new ItemStack(Material.STONE);
                    }
                } else if (mat.name().equals("PLAYER_HEAD") || mat.name().equals("SKULL_ITEM")) {
                    if (mat.name().equals("SKULL_ITEM")) {
                        item = new ItemStack(mat, 1, (short) 3);
                    } else {
                        item = new ItemStack(mat);
                    }
                    try {
                        SkullMeta skullMeta = (SkullMeta) item.getItemMeta();
                        if (skullMeta != null) {
                            try {
                                skullMeta.getClass().getMethod("setOwningPlayer", org.bukkit.OfflinePlayer.class).invoke(skullMeta, p);
                            } catch (Exception ex) {
                                skullMeta.setOwner(p.getName());
                            }
                            item.setItemMeta(skullMeta);
                        }
                    } catch (Exception ignored) {
                    }
                } else {
                    item = new ItemStack(mat, 1, matData.getData() > 0 ? matData.getData() : data);
                }

                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    if (itemCfg.contains("name")) {
                        meta.setDisplayName(ColorUtils.color(itemCfg.getString("name")));
                    }
                    if (itemCfg.contains("lore")) {
                        List<String> lore = new ArrayList<>();
                        for (String l : itemCfg.getStringList("lore")) {
                            lore.add(ColorUtils.color(l));
                        }
                        meta.setLore(lore);
                    }

                    String action = itemCfg.getString("action", "");
                    if (action.startsWith("[BOOK] ") && item.getType() == Material.WRITTEN_BOOK) {
                        try {
                            org.bukkit.inventory.meta.BookMeta bMeta = (org.bukkit.inventory.meta.BookMeta) meta;
                            bMeta.setTitle(ColorUtils.color("&6&lReglas e Información"));
                            bMeta.setAuthor(ColorUtils.color("&cStaff"));

                            String page1 = ColorUtils.color(
                                    "&l¡Bienvenido a la red!\n\n" +
                                            "&8Aquí encontrarás la\n" +
                                            "&8información básica.\n\n" +
                                            "&0Pasa a las siguientes\n" +
                                            "&0páginas para leer\n" +
                                            "&0nuestras normativas\n" +
                                            "&0y detalles del servidor.\n");

                            String page2 = ColorUtils.color(
                                    "&c&lREGLAS BÁSICAS\n\n" +
                                            "&41.&r No usar hacks o mods\n" +
                                            "    no permitidos.\n" +
                                            "&42.&r Respetar a todos los\n" +
                                            "    jugadores y staff.\n" +
                                            "&43.&r No hacer spam ni\n" +
                                            "    flood en el chat.\n" +
                                            "&44.&r No abusar de bugs.\n");

                            String page3 = ColorUtils.color(
                                    "&3&lINFORMACIÓN\n\n" +
                                            "&bDiscord:\n" +
                                            "&8discord.gg/red\n\n" +
                                            "&bTienda global:\n" +
                                            "&8tienda.red.com\n\n" +
                                            "&0Contacto directo:\n" +
                                            "&8admin@red.com\n");

                            bMeta.setPages(java.util.Arrays.asList(page1, page2, page3));
                            meta = bMeta;
                        } catch (Exception ignored) {
                        }
                    }

                    item.setItemMeta(meta);
                }

                p.getInventory().setItem(slot, item);
            } catch (NumberFormatException ignored) {
            }
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Player p = e.getPlayer();
            ItemStack item = e.getItem();

            if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName())
                return;

            ConfigurationSection items = plugin.getHotbarConfig().getConfigurationSection("items");
            if (items == null)
                return;

            for (String key : items.getKeys(false)) {
                ConfigurationSection itemCfg = items.getConfigurationSection(key);
                if (itemCfg != null && itemCfg.getBoolean("enabled", true)) {
                    String cfgName = ColorUtils.color(itemCfg.getString("name"));
                    if (org.bukkit.ChatColor.stripColor(item.getItemMeta().getDisplayName())
                            .equals(org.bukkit.ChatColor.stripColor(cfgName))) {
                        e.setCancelled(true);

                        String action = itemCfg.getString("action", "");
                        if (action.isEmpty())
                            return;

                        if (action.startsWith("[BOOK]")) {
                            // If it's a book, let the client open it natively by not cancelling it
                            if (e.getAction().name().contains("RIGHT")) {
                                e.setCancelled(false);
                                e.setUseItemInHand(org.bukkit.event.Event.Result.ALLOW);
                            }
                            return;
                        }

                        if (action.equals("[COMMAND] rules")) {
                            sendInteractiveRules(p);
                            return;
                        }

                        if (action.startsWith("[COMMAND] ")) {
                            String cmd = action.replace("[COMMAND] ", "").trim();
                            p.performCommand(cmd);
                        } else if (action.startsWith("[BUNGEE] ")
                                && plugin.getConfig().getBoolean("bungeecord.enabled", true)) {
                            String server = action.replace("[BUNGEE] ", "").trim();
                            p.sendMessage(plugin.getMessage("bungee-connecting").replace("%server%", server));
                            BungeeUtils.sendToServer(plugin, p, server);
                        } else if (action.startsWith("[MENU] ")) {
                            plugin.getInventoryBuilder().openMenu(p, action.replace("[MENU] ", "").trim());
                        } else if (action.equals("[FRIENDS]")) {
                            org.bukkit.plugin.Plugin partys = org.bukkit.Bukkit.getPluginManager()
                                    .getPlugin("OctopusPartys");
                            if (partys != null && partys.isEnabled()) {
                                p.performCommand("friends");
                            } else {
                                p.sendMessage(ColorUtils.color("&cEl plugin de Amigos no está activo."));
                            }
                        } else if (action.startsWith("[PARTY]")) {
                            org.bukkit.plugin.Plugin partys = org.bukkit.Bukkit.getPluginManager()
                                    .getPlugin("OctopusPartys");
                            if (partys != null && partys.isEnabled()) {
                                String sub = action.replace("[PARTY]", "").trim();
                                p.performCommand(sub.isEmpty() ? "party" : "party " + sub);
                            } else {
                                p.sendMessage(ColorUtils.color("&cEl plugin de Party no está activo."));
                            }
                        }
                        return;
                    }
                }
            }
        }
    }

    private void sendInteractiveRules(Player p) {
        p.sendMessage("");
        p.sendMessage(ColorUtils.color("        &e&lMenú de Información        "));
        p.sendMessage("");

        net.md_5.bungee.api.chat.TextComponent txtRules = new net.md_5.bungee.api.chat.TextComponent(
                ColorUtils.color(" &8» &a&nReglas&r &7(Haz clic aquí)"));
        txtRules.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(
                net.md_5.bungee.api.chat.ClickEvent.Action.OPEN_URL, "https://tus-reglas.com/"));
        txtRules.setHoverEvent(new net.md_5.bungee.api.chat.HoverEvent(
                net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT,
                new net.md_5.bungee.api.chat.ComponentBuilder(ColorUtils.color("&eClick para ver las reglas")).create()));

        net.md_5.bungee.api.chat.TextComponent txtUpdates = new net.md_5.bungee.api.chat.TextComponent(
                ColorUtils.color(" &8» &b&nActualizaciones&r &7(Haz clic aquí)"));
        txtUpdates.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(
                net.md_5.bungee.api.chat.ClickEvent.Action.OPEN_URL, "https://discord.gg/tu-servidor"));
        txtUpdates.setHoverEvent(new net.md_5.bungee.api.chat.HoverEvent(
                net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT,
                new net.md_5.bungee.api.chat.ComponentBuilder(ColorUtils.color("&eClick para ver actualizaciones")).create()));

        net.md_5.bungee.api.chat.TextComponent txtInfo = new net.md_5.bungee.api.chat.TextComponent(
                ColorUtils.color(" &8» &d&nInformación&r &7(Haz clic aquí)"));
        txtInfo.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(
                net.md_5.bungee.api.chat.ClickEvent.Action.OPEN_URL, "https://tu-tienda.com/info"));
        txtInfo.setHoverEvent(new net.md_5.bungee.api.chat.HoverEvent(
                net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT,
                new net.md_5.bungee.api.chat.ComponentBuilder(ColorUtils.color("&eClick para ver información")).create()));

        net.md_5.bungee.api.chat.TextComponent txtReturn = new net.md_5.bungee.api.chat.TextComponent(
                ColorUtils.color(" &8» &c&nCerrar/Regresar&r"));
        // El botón regresar simplemente no hace nada externo, funciona como indicador
        // decorativo para ignorar el menú
        txtReturn.setHoverEvent(
                new net.md_5.bungee.api.chat.HoverEvent(net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT,
                        new net.md_5.bungee.api.chat.ComponentBuilder(ColorUtils.color("&cYa has leído todo!")).create()));

        p.spigot().sendMessage(txtRules);
        p.spigot().sendMessage(txtUpdates);
        p.spigot().sendMessage(txtInfo);
        p.sendMessage("");
        p.spigot().sendMessage(txtReturn);
        p.sendMessage("");
    }
}
