package org.natth.octopusLobby.menus;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.natth.octopusLobby.OctopusLobby;
import org.natth.octopusLobby.managers.PlayerPreferences;
import org.natth.octopusLobby.utils.ColorUtils;
import org.natth.octopusLobby.utils.MaterialData;
import org.natth.octopusLobby.utils.MaterialUtils;
import org.natth.octopusLobby.utils.HeadUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InventoryBuilder {

    private final OctopusLobby plugin;
    private final Map<String, InventoryData> menus = new HashMap<>();

    public InventoryBuilder(OctopusLobby plugin) {
        this.plugin = plugin;
        loadMenus();
    }

    public void loadMenus() {
        menus.clear();
        File menuFolder = new File(plugin.getDataFolder(), "menus");
        if (!menuFolder.exists()) {
            menuFolder.mkdirs();
        }

        String[] defaultMenus = { "server_selector.yml", "global_shop.yml", "profile.yml", "settings_p1.yml",
                "settings_p2.yml", "settings_p3.yml", "settings_p4.yml", "lobbies.yml", "estadisticas.yml",
                "logros.yml" };
        for (String menuFile : defaultMenus) {
            File mFile = new File(menuFolder, menuFile);
            if (!mFile.exists()) {
                try {
                    plugin.saveResource("menus/" + menuFile, false);
                } catch (IllegalArgumentException ignored) {
                    // Resource not found in JAR
                }
            }
        }

        File[] files = menuFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null)
            return;

        for (File file : files) {
            String name = file.getName().replace(".yml", "");
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

            String title = ColorUtils.color(config.getString("title", "Menu"));
            int rows = config.getInt("rows", 3);
            if (rows < 1)
                rows = 3;
            if (rows > 6)
                rows = 6;

            InventoryData data = new InventoryData(title, rows, config);
            menus.put(name, data);
        }
    }

    public InventoryData getMenuData(String name) {
        return menus.get(name);
    }

    public void openMenu(Player player, String menuName) {
        InventoryData data = menus.get(menuName);
        if (data == null) {
            player.sendMessage(ColorUtils.color("&cMenú '" + menuName + "' no fue encontrado."));
            return;
        }

        Inventory inv = Bukkit.createInventory(new MenuHolder(menuName), data.rows * 9, data.title);

        ConfigurationSection items = data.config.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                try {
                    int slot = Integer.parseInt(key);
                    if (slot < 0 || slot >= data.rows * 9)
                        continue;

                    ConfigurationSection itemCfg = items.getConfigurationSection(key);
                    inv.setItem(slot, buildItem(itemCfg, player));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        player.openInventory(inv);
        plugin.getMenuListener().addOpenedMenu(player.getUniqueId(), menuName);
    }

    private ItemStack buildItem(ConfigurationSection cfg, Player p) {
        if (cfg == null)
            return new ItemStack(Material.AIR);

        String matStr = cfg.getString("material", "STONE");
        short data = 0;
        if (matStr.contains(":") && !matStr.startsWith("TEXTURE:") && !matStr.startsWith("HDB:")) {
            String[] parts = matStr.split(":");
            matStr = parts[0];
            try {
                data = Short.parseShort(parts[1]);
            } catch (NumberFormatException ignored) {
            }
        }

        // ── Dynamic material: dye color changes with visibility state ──
        if (matStr.equalsIgnoreCase("VISIBILITY_DYE")) {
            PlayerPreferences prefs = plugin.getPreferencesManager().getPreferences(p);
            String vis = prefs != null ? prefs.getVisibilidadJugadores() : "TODOS";
            switch (vis.toUpperCase()) {
                case "NADIE":
                    matStr = "RED_WOOL";
                    break;
                case "AMIGOS":
                case "AMIGOS Y PARTY":
                    matStr = "ORANGE_WOOL";
                    break;
                default:
                    matStr = "LIME_WOOL";
                    break;
            }
        }

        ItemStack item;
        MaterialData matData;

        if (matStr.startsWith("TEXTURE:")) {
            item = HeadUtils.getCustomTextureHead(matStr.replace("TEXTURE:", ""));
        } else if (matStr.startsWith("HDB:")) {
            try {
                me.arcaniax.hdb.api.HeadDatabaseAPI api = new me.arcaniax.hdb.api.HeadDatabaseAPI();
                item = api.getItemHead(matStr.replace("HDB:", ""));
                if (item == null) {
                    item = new ItemStack(Material.STONE);
                }
            } catch (Exception e) {
                item = new ItemStack(Material.STONE);
            }
        } else {
            matData = MaterialUtils.parse(matStr);
            Material mat = matData.getMaterial();
            
            if (mat.name().equals("PLAYER_HEAD") || mat.name().equals("SKULL_ITEM")) {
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
        }

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String name = cfg.getString("name", "");
            name = replacePlaceholders(name, p);
            meta.setDisplayName(ColorUtils.color(name));

            if (cfg.contains("lore")) {
                List<String> lore = new ArrayList<>();
                for (String l : cfg.getStringList("lore")) {
                    l = replacePlaceholders(l.replace("%player%", p.getName()), p);
                    lore.add(ColorUtils.color(l));
                }
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private String replacePlaceholders(String text, Player p) {
        if (text == null)
            return "";
        text = text.replace("%player%", p.getName());
        if (org.bukkit.Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            text = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(p, text);
        }
        if (!text.contains("%state_"))
            return text;
        PlayerPreferences prefs = plugin.getPreferencesManager().getPreferences(p);
        text = text.replace("%state_vida%", prefs.isVidaJugadores() ? "&aActivado" : "&cDesactivado");
        text = text.replace("%state_vuelo%", prefs.isVueloLobby() ? "&aActivado" : "&cDesactivado");
        text = text.replace("%state_silencio%", prefs.isSilencioEfectos() ? "&aActivado" : "&cDesactivado");
        text = text.replace("%state_notificaciones%", prefs.isNotificaciones() ? "&aActivado" : "&cDesactivado");
        text = text.replace("%state_montura%", prefs.isMonturaEnabled() ? "&aActivado" : "&cDesactivado");

        text = text.replace("%state_solicitudes%", getStateColor(prefs.getSolicitudes()) + prefs.getSolicitudes());
        text = text.replace("%state_party%", getStateColor(prefs.getSolicitudesParty()) + prefs.getSolicitudesParty());
        text = text.replace("%state_privacidad_perfil%",
                getStateColor(prefs.getPrivacidadPerfil()) + prefs.getPrivacidadPerfil());
        text = text.replace("%state_visibilidad%",
                getVisibilidadLabel(prefs.getVisibilidadJugadores()));
        text = text.replace("%state_privacidad_mensajes%",
                getStateColor(prefs.getPrivacidadMensajes()) + prefs.getPrivacidadMensajes());
        text = text.replace("%state_mensajes_privados%",
                getStateColor(prefs.getMensajesPrivados()) + prefs.getMensajesPrivados());

        // Parse Language String specifically
        if (text.contains("%lang%")) {
            String localeName = "en".equals(prefs.getIdioma()) ? "&cEnglish" : "&aEspañol Latino";
            text = text.replace("%lang%", localeName);
        }

        return text;
    }

    private String getStateColor(String state) {
        if (state.equals("TODOS"))
            return "&a";
        if (state.equals("NADIE"))
            return "&c";
        return "&e"; // AMIGOS Y PARTY / AMIGOS
    }

    private String getVisibilidadLabel(String state) {
        if (state == null)
            return "&aTodos";
        switch (state.toUpperCase()) {
            case "TODOS":
                return "&aTodos";
            case "AMIGOS":
            case "AMIGOS Y PARTY":
                return "&6Solo amigos";
            case "NADIE":
                return "&cNadie";
            default:
                return "&e" + state;
        }
    }

    public static class InventoryData {
        public String title;
        public int rows;
        public YamlConfiguration config;

        public InventoryData(String title, int rows, YamlConfiguration config) {
            this.title = title;
            this.rows = rows;
            this.config = config;
        }
    }
}
