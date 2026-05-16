package org.natth.octopusLobby.menus;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.configuration.ConfigurationSection;
import org.natth.octopusLobby.OctopusLobby;
import org.natth.octopusLobby.utils.BungeeUtils;
import org.natth.octopusLobby.managers.PlayerPreferences;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MenuListener implements Listener {

    private final OctopusLobby plugin;
    private final Map<UUID, String> openMenus = new HashMap<>();

    public MenuListener(OctopusLobby plugin) {
        this.plugin = plugin;
    }

    public void addOpenedMenu(UUID uuid, String menuName) {
        plugin.getLogger().info("[DEBUG] Menu registered for " + uuid + " : " + menuName);
        openMenus.put(uuid, menuName);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player))
            return;
        Player p = (Player) event.getWhoClicked();

        String menuName = openMenus.get(p.getUniqueId());

        if (menuName != null) {
            plugin.getLogger().info("[DEBUG] " + p.getName() + " clicked in tracked menu: " + menuName);
            event.setCancelled(true);

            if (event.getClickedInventory() != null
                    && event.getClickedInventory().equals(event.getView().getTopInventory())) {
                int slot = event.getSlot();
                InventoryBuilder.InventoryData data = plugin.getInventoryBuilder().getMenuData(menuName);
                if (data == null) {
                    plugin.getLogger().info("[DEBUG] Data for menu " + menuName + " is null!");
                    return;
                }

                ConfigurationSection items = data.config.getConfigurationSection("items");
                if (items != null && items.contains(String.valueOf(slot))) {
                    ConfigurationSection itemCfg = items.getConfigurationSection(String.valueOf(slot));
                    if (itemCfg != null) {
                        if (itemCfg.isList("action")) {
                            for (String action : itemCfg.getStringList("action")) {
                                executeAction(p, action, menuName);
                            }
                        } else if (itemCfg.contains("action")) {
                            executeAction(p, itemCfg.getString("action"), menuName);
                        }
                    }
                }
            }
        }
    }

    private void executeAction(Player p, String action, String menuName) {
        if (action == null || action.isEmpty())
            return;

        if (action.startsWith("[COMMAND] ")) {
            String cmd = action.replace("[COMMAND] ", "").trim();
            if (!cmd.isEmpty()) {
                p.performCommand(cmd);
            }
        } else if (action.startsWith("[BUNGEE] ")) {
            if (plugin.getConfig().getBoolean("bungeecord.enabled", true)) {
                p.sendMessage(plugin.getMessage("bungee-connecting").replace("%server%",
                        action.replace("[BUNGEE] ", "").trim()));
                BungeeUtils.sendToServer(plugin, p, action.replace("[BUNGEE] ", "").trim());
            } else {
                p.sendMessage("§cBungeeCord está desactivado en la configuración.");
            }
        } else if (action.startsWith("[CLOSE]")) {
            p.closeInventory();
        } else if (action.startsWith("[MESSAGE] ")) {
            String msg = action.replace("[MESSAGE] ", "").trim();
            if (org.bukkit.Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                msg = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(p, msg);
            }
            p.sendMessage(org.natth.octopusLobby.utils.ColorUtils.color(msg));
        } else if (action.startsWith("[CONSOLE] ")) {
            String cmd = action.replace("[CONSOLE] ", "").trim();
            if (!cmd.isEmpty()) {
                if (org.bukkit.Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                    cmd = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(p, cmd);
                }
                org.bukkit.Bukkit.dispatchCommand(org.bukkit.Bukkit.getConsoleSender(), cmd);
            }
        } else if (action.startsWith("[PAGE] ")) {
            plugin.getInventoryBuilder().openMenu(p, action.replace("[PAGE] ", "").trim());
        } else if (action.startsWith("[MENU] ")) {
            plugin.getInventoryBuilder().openMenu(p, action.replace("[MENU] ", "").trim());
        } else if (action.equals("[FRIENDS]")) {
            if (!plugin.getConfig().getBoolean("octopuspartys.enabled", true))
                return;
            org.bukkit.plugin.Plugin partys = org.bukkit.Bukkit.getPluginManager().getPlugin("OctopusPartys");
            if (partys != null && partys.isEnabled()) {
                p.closeInventory();
                p.performCommand("friends menu");
            } else {
                String msg = plugin.getConfig().getString("octopuspartys.plugin-missing-message",
                        "&cEl sistema de Amigos/Party no está disponible.");
                p.sendMessage(org.natth.octopusLobby.utils.ColorUtils.color(msg));
            }
        } else if (action.startsWith("[PARTY]")) {
            if (!plugin.getConfig().getBoolean("octopuspartys.enabled", true))
                return;
            org.bukkit.plugin.Plugin partys = org.bukkit.Bukkit.getPluginManager().getPlugin("OctopusPartys");
            if (partys != null && partys.isEnabled()) {
                String sub = action.replace("[PARTY]", "").trim();
                p.closeInventory();
                p.performCommand(sub.isEmpty() ? "party" : "party " + sub);
            } else {
                String msg = plugin.getConfig().getString("octopuspartys.plugin-missing-message",
                        "&cEl sistema de Amigos/Party no está disponible.");
                p.sendMessage(org.natth.octopusLobby.utils.ColorUtils.color(msg));
            }
        } else if (action.startsWith("[TOGGLE] ")) {
            String setting = action.replace("[TOGGLE] ", "").trim();
            PlayerPreferences prefs = plugin.getPreferencesManager().getPreferences(p);
            switch (setting) {
                case "vida":
                    prefs.setVidaJugadores(!prefs.isVidaJugadores());
                    break;
                case "vuelo":
                    prefs.setVueloLobby(!prefs.isVueloLobby());
                    if (plugin.getConfig().getStringList("lobby-worlds")
                            .contains(p.getWorld().getName())) {
                        p.setAllowFlight(prefs.isVueloLobby() && p.hasPermission("octopuslobby.vuelo"));
                    }
                    break;
                case "silencio":
                    prefs.setSilencioEfectos(!prefs.isSilencioEfectos());
                    break;
                case "notificaciones":
                    prefs.setNotificaciones(!prefs.isNotificaciones());
                    break;
                case "montura":
                    boolean newState = !prefs.isMonturaEnabled();
                    prefs.setMonturaEnabled(newState);
                    if (!newState) {
                        // Si se desactiva, expulsar a cualquier pasajero actual
                        if (p.getPassenger() != null) {
                            p.eject();
                        }
                    }
                    p.sendMessage(org.natth.octopusLobby.utils.ColorUtils.color(
                            newState ? "&aMontura activada. Otros jugadores pueden subirse a ti."
                                    : "&cMontura desactivada."));
                    break;
            }
            plugin.getPreferencesManager().savePreferences(p.getUniqueId());
            plugin.getPreferencesManager().broadcastSync(p);
            plugin.getInventoryBuilder().openMenu(p, menuName);
        } else if (action.startsWith("[CYCLE] ")) {
            String setting = action.replace("[CYCLE] ", "").trim();
            PlayerPreferences prefs = plugin.getPreferencesManager().getPreferences(p);
            switch (setting) {
                case "solicitudes":
                    prefs.setSolicitudes(nextState(prefs.getSolicitudes()));
                    break;
                case "party":
                    prefs.setSolicitudesParty(nextState(prefs.getSolicitudesParty()));
                    break;
                case "perfil":
                    prefs.setPrivacidadPerfil(nextState(prefs.getPrivacidadPerfil()));
                    break;
                case "visibilidad":
                    String currentVis = prefs.getVisibilidadJugadores();
                    String newVis = "TODOS".equals(currentVis) ? "AMIGOS"
                            : ("AMIGOS".equals(currentVis) ? "NADIE" : "TODOS");
                    prefs.setVisibilidadJugadores(newVis);
                    if (plugin.getConfig().getStringList("lobby-worlds")
                            .contains(p.getWorld().getName())) {
                        if ("NADIE".equals(newVis)) {
                            for (Player target : org.bukkit.Bukkit.getOnlinePlayers()) {
                                if (!target.hasPermission("octopuslobby.bypass.visibility") && !target.equals(p)) {
                                    hidePlayer(p, target);
                                }
                            }
                        } else if ("AMIGOS".equals(newVis)) {
                            org.bukkit.plugin.Plugin partysPlugin = org.bukkit.Bukkit.getPluginManager()
                                    .getPlugin("OctopusPartys");
                            Object api = null;
                            if (partysPlugin != null && partysPlugin.isEnabled()) {
                                try {
                                    api = partysPlugin.getClass().getMethod("getApi").invoke(partysPlugin);
                                } catch (Exception ignored) {
                                }
                            }

                            for (Player target : org.bukkit.Bukkit.getOnlinePlayers()) {
                                if (target.equals(p))
                                    continue;
                                boolean isFriend = false;
                                if (api != null) {
                                    try {
                                        isFriend = (boolean) api.getClass()
                                                .getMethod("areFriends", java.util.UUID.class, java.util.UUID.class)
                                                .invoke(api, p.getUniqueId(), target.getUniqueId());
                                    } catch (Exception ignored) {
                                    }
                                }

                                if (isFriend || target.hasPermission("octopuslobby.bypass.visibility")) {
                                    showPlayer(p, target);
                                } else {
                                    hidePlayer(p, target);
                                }
                            }
                        } else {
                            for (Player target : org.bukkit.Bukkit.getOnlinePlayers()) {
                                if (!target.equals(p)) {
                                    showPlayer(p, target);
                                }
                            }
                        }
                    }
                    break;
                case "privacidad_mensajes":
                    prefs.setPrivacidadMensajes(nextState(prefs.getPrivacidadMensajes()));
                    break;
                case "mensajes_privados":
                    prefs.setMensajesPrivados(nextState(prefs.getMensajesPrivados()));
                    break;
            }
            plugin.getPreferencesManager().savePreferences(p.getUniqueId());
            plugin.getPreferencesManager().broadcastSync(p);
            plugin.getInventoryBuilder().openMenu(p, menuName);
        } else if (action.startsWith("[SET_LANG] ")) {
            String langCode = action.replace("[SET_LANG] ", "").trim();
            PlayerPreferences prefs = plugin.getPreferencesManager().getPreferences(p);

            // Apply language preference and save to MySQL implicitly via prefs cache
            prefs.setIdioma(langCode);
            plugin.getPreferencesManager().savePreferences(p.getUniqueId());
            plugin.getPreferencesManager().broadcastSync(p);

            // Re-open the menu instantly to update the %lang% visual placeholder
            plugin.getInventoryBuilder().openMenu(p, menuName);

            // Notify the player
            String notifyMsg = langCode.equals("en") ? "&aYou have successfully switched to &eEnglish!"
                    : "&a¡Has cambiado de idioma a &eEspañol Latino!";
            p.sendMessage(org.natth.octopusLobby.utils.ColorUtils.color(notifyMsg));
            org.natth.octopusLobby.utils.SoundUtils.playOrbPickupSound(p);
        } else if (action.startsWith("[SET_VIS] ")) {
            String vis = action.replace("[SET_VIS] ", "").trim().toUpperCase();
            PlayerPreferences prefs = plugin.getPreferencesManager().getPreferences(p);
            prefs.setVisibilidadJugadores(vis);
            plugin.getPreferencesManager().savePreferences(p.getUniqueId());
            plugin.getPreferencesManager().broadcastSync(p);

            // Apply immediately
            List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
            if (lobbyWorlds.contains(p.getWorld().getName())) {
                if ("NADIE".equals(vis)) {
                    for (Player target : org.bukkit.Bukkit.getOnlinePlayers()) {
                        if (!target.equals(p) && !target.hasPermission("octopuslobby.bypass.visibility")) {
                            hidePlayer(p, target);
                        }
                    }
                } else if ("AMIGOS".equals(vis)) {
                    org.bukkit.plugin.Plugin partysPlugin = org.bukkit.Bukkit.getPluginManager()
                            .getPlugin("OctopusPartys");
                    Object api = null;
                    if (partysPlugin != null && partysPlugin.isEnabled()) {
                        try {
                            api = partysPlugin.getClass().getMethod("getApi").invoke(partysPlugin);
                        } catch (Exception ignored) {
                        }
                    }

                    for (Player target : org.bukkit.Bukkit.getOnlinePlayers()) {
                        if (target.equals(p))
                            continue;
                        boolean isFriend = false;
                        if (api != null) {
                            try {
                                isFriend = (boolean) api.getClass()
                                        .getMethod("areFriends", java.util.UUID.class, java.util.UUID.class)
                                        .invoke(api, p.getUniqueId(), target.getUniqueId());
                            } catch (Exception ignored) {
                            }
                        }

                        if (isFriend || target.hasPermission("octopuslobby.bypass.visibility")) {
                            showPlayer(p, target);
                        } else {
                            hidePlayer(p, target);
                        }
                    }
                } else {
                    // TODOS — show everyone
                    for (Player target : org.bukkit.Bukkit.getOnlinePlayers()) {
                        if (!target.equals(p)) {
                            showPlayer(p, target);
                        }
                    }
                }
            }

            String label = "TODOS".equals(vis) ? "&aTodos" : "AMIGOS".equals(vis) ? "&6Solo amigos" : "&cNadie";
            p.sendMessage(org.natth.octopusLobby.utils.ColorUtils.color("&7Visibilidad: " + label));
            plugin.getInventoryBuilder().openMenu(p, menuName);
        }
    }

    private String nextState(String current) {
        if ("TODOS".equals(current))
            return "AMIGOS Y PARTY";
        if ("AMIGOS Y PARTY".equals(current))
            return "NADIE";
        return "TODOS";
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player) {
            String menuName = openMenus.get(event.getWhoClicked().getUniqueId());
            if (menuName != null) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        openMenus.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        openMenus.remove(event.getPlayer().getUniqueId());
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
