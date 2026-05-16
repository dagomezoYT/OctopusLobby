package org.natth.octopusLobby;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.natth.octopusLobby.listeners.HotbarManager;
import org.natth.octopusLobby.listeners.LobbyProtections;
import org.natth.octopusLobby.menus.InventoryBuilder;
import org.natth.octopusLobby.menus.ScoreboardManager;
import org.natth.octopusLobby.managers.DatabaseManager;
import org.natth.octopusLobby.managers.PlayerPreferencesManager;
import org.natth.octopusLobby.managers.EconomyManager;
import org.natth.octopusLobby.menus.MenuListener;
import org.natth.octopusLobby.utils.ColorUtils;

import java.io.File;

public class OctopusLobby extends JavaPlugin implements CommandExecutor {

    private FileConfiguration optionsConfig;
    private File optionsFile;

    private FileConfiguration hotbarConfig;
    private File hotbarFile;

    private FileConfiguration messagesConfig;
    private File messagesFile;
    private EconomyManager economyManager; // Added

    private Location spawnLocation;
    private InventoryBuilder inventoryBuilder;
    private ScoreboardManager scoreboardManager;
    private DatabaseManager databaseManager;
    private PlayerPreferencesManager preferencesManager;
    private MenuListener menuListener;

    @Override
    public void onEnable() {
        // Load configurations
        loadConfigs();

        // Register BungeeCord & Velocity channels
        if (getConfig().getBoolean("bungeecord.enabled", true)) {
            // Legacy BungeeCord
            getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
            getServer().getMessenger().registerIncomingPluginChannel(this, "BungeeCord",
                    new org.natth.octopusLobby.listeners.BungeeSyncListener(this));

            // Modern Velocity / Paper
            getServer().getMessenger().registerOutgoingPluginChannel(this, "bungeecord:main");
            getServer().getMessenger().registerIncomingPluginChannel(this, "bungeecord:main",
                    new org.natth.octopusLobby.listeners.BungeeSyncListener(this));
        }

        // Initialize Managers
        this.databaseManager = new DatabaseManager(this);
        this.preferencesManager = new PlayerPreferencesManager(this, databaseManager);
        this.economyManager = new EconomyManager(this);

        // Initialize API
        org.natth.octopusLobby.api.OctopusLobbyAPI.init(this);

        inventoryBuilder = new InventoryBuilder(this);
        scoreboardManager = new ScoreboardManager(this);

        // Register Commands
        getCommand("octopuslobby").setExecutor(this);
        getCommand("spawn").setExecutor(this);

        // Register listeners
        getServer().getPluginManager().registerEvents(new LobbyProtections(this), this);
        try {
            Class.forName("org.bukkit.event.player.PlayerSwapHandItemsEvent");
            getServer().getPluginManager()
                    .registerEvents(new org.natth.octopusLobby.listeners.LobbyProtections1_9(this), this);
        } catch (ClassNotFoundException ignored) {
            // Not 1.9+
        }
        getServer().getPluginManager().registerEvents(new HotbarManager(this), this);
        getServer().getPluginManager().registerEvents(scoreboardManager, this);
        getServer().getPluginManager().registerEvents(preferencesManager, this);
        getServer().getPluginManager().registerEvents(new org.natth.octopusLobby.listeners.LobbySettingsListener(this),
                this);
        getServer().getPluginManager().registerEvents(new org.natth.octopusLobby.listeners.JoinMessagesListener(this),
                this);

        MenuListener menuListener = new MenuListener(this);
        getServer().getPluginManager().registerEvents(menuListener, this);
        this.menuListener = menuListener;

        getServer().getPluginManager().registerEvents(new org.natth.octopusLobby.listeners.LobbyProtections(this),
                this);
        try {
            Class.forName("org.bukkit.event.player.PlayerSwapHandItemsEvent");
            getServer().getPluginManager()
                    .registerEvents(new org.natth.octopusLobby.listeners.LobbyProtections1_9(this), this);
        } catch (ClassNotFoundException ignored) {
        }

        getLogger().info("OctopusLobby ha sido activado correctamente!");
    }

    @Override
    public void onDisable() {
        if (preferencesManager != null) {
            preferencesManager.saveAll();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().info("OctopusLobby ha sido desactivado.");
    }

    public void loadConfigs() {
        // Save default config
        saveDefaultConfig();
        reloadConfig();

        // Load specific files
        optionsFile = new File(getDataFolder(), "config.yml");
        optionsConfig = YamlConfiguration.loadConfiguration(optionsFile);

        hotbarFile = new File(getDataFolder(), "hotbar.yml");
        if (!hotbarFile.exists())
            saveResource("hotbar.yml", false);
        hotbarConfig = YamlConfiguration.loadConfiguration(hotbarFile);

        messagesFile = new File(getDataFolder(), "messages.yml");
        if (!messagesFile.exists())
            saveResource("messages.yml", false); // Kept as is, no specific change requested for this line
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);

        if (inventoryBuilder != null) {
            inventoryBuilder.loadMenus();
        }
        if (scoreboardManager != null) {
            scoreboardManager.loadConfig();
        }

        // Parse spawn
        if (getConfig().contains("spawn.world")) {
            World w = Bukkit.getWorld(getConfig().getString("spawn.world"));
            if (w != null) {
                double x = getConfig().getDouble("spawn.x");
                double y = getConfig().getDouble("spawn.y");
                double z = getConfig().getDouble("spawn.z");
                float yaw = (float) getConfig().getDouble("spawn.yaw");
                float pitch = (float) getConfig().getDouble("spawn.pitch");
                spawnLocation = new Location(w, x, y, z, yaw, pitch);
            }
        }

        // Disable achievements in lobby worlds
        if (getConfig().getBoolean("protections.prevent-achievements", true)) {
            for (String worldName : getConfig().getStringList("lobby-worlds")) {
                World w = Bukkit.getWorld(worldName);
                if (w != null) {
                    try {
                        // 1.13+ Compatibility using reflection to avoid API deprecation warnings
                        Class<?> gameRuleClass = Class.forName("org.bukkit.GameRule");
                        Object announceAdvancements = gameRuleClass.getField("ANNOUNCE_ADVANCEMENTS").get(null);
                        w.getClass().getMethod("setGameRule", gameRuleClass, Object.class).invoke(w,
                                announceAdvancements, false);
                    } catch (Exception e1) {
                        try {
                            // 1.12.2 and older compatibility
                            w.getClass().getMethod("setGameRuleValue", String.class, String.class).invoke(w,
                                    "announceAdvancements", "false");
                            w.getClass().getMethod("setGameRuleValue", String.class, String.class).invoke(w,
                                    "announceAchievements", "false");
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
        }
    }

    public String getMessage(String path) {
        String prefix = messagesConfig.getString("prefix", "");
        String msg = messagesConfig.getString(path, "&cMessage not found: " + path);
        return ColorUtils.color(prefix + msg);
    }

    public Location getSpawnLocation() {
        return spawnLocation;
    }

    public FileConfiguration getHotbarConfig() {
        return hotbarConfig;
    }

    public FileConfiguration getMessagesConfig() {
        return messagesConfig;
    }

    public MenuListener getMenuListener() { // Changed type
        return menuListener;
    }

    public InventoryBuilder getInventoryBuilder() {
        return inventoryBuilder;
    }

    public PlayerPreferencesManager getPreferencesManager() {
        return preferencesManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public EconomyManager getEconomyManager() {
        return economyManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("octopuslobby")) {
            if (!sender.hasPermission("octopuslobby.admin")) {
                sender.sendMessage(getMessage("no-permission"));
                return true;
            }

            if (args.length == 0) {
                sender.sendMessage(ColorUtils.color("&bOctopusLobby &7v" + getDescription().getVersion() + " &fpor "
                        + getDescription().getAuthors().get(0)));
                sender.sendMessage(ColorUtils.color("&7Comandos:"));
                sender.sendMessage(ColorUtils.color("&f/olobby reload &7- Recarga las configuraciones"));
                sender.sendMessage(ColorUtils.color("&f/olobby setspawn &7- Establece el punto de spawn principal"));
                sender.sendMessage(ColorUtils.color(
                        "&f/olobby setgamemode <modo> &7- Establece el modo de juego (o 'none' para desactivar)"));
                sender.sendMessage(
                        ColorUtils.color("&f/olobby setradius <bloques> &7- Establece el radio máximo del lobby"));
                sender.sendMessage(ColorUtils.color("&f/olobby menu <nombre> &7- Abre un menú"));
                return true;
            }

            if (args[0].equalsIgnoreCase("reload")) {
                loadConfigs();
                sender.sendMessage(getMessage("reloaded"));
                return true;
            }

            if (args[0].equalsIgnoreCase("menu")) {
                if (args.length > 1 && sender instanceof Player) {
                    inventoryBuilder.openMenu((Player) sender, args[1]);
                }
                return true;
            }

            if (args[0].equalsIgnoreCase("setspawn")) {
                if (!(sender instanceof Player)) {
                    sender.sendMessage("Solo jugadores pueden ejecutar este comando.");
                    return true;
                }
                Player p = (Player) sender;
                Location loc = p.getLocation();
                getConfig().set("spawn.world", loc.getWorld().getName());
                getConfig().set("spawn.x", loc.getX());
                getConfig().set("spawn.y", loc.getY());
                getConfig().set("spawn.z", loc.getZ());
                getConfig().set("spawn.yaw", loc.getYaw());
                getConfig().set("spawn.pitch", loc.getPitch());
                saveConfig();
                spawnLocation = loc;
                sender.sendMessage(getMessage("spawn-set"));
                return true;
            }

            if (args[0].equalsIgnoreCase("setgamemode")) {
                if (args.length < 2) {
                    sender.sendMessage(getMessage("invalid-args"));
                    return true;
                }
                String gm = args[1].toUpperCase();
                if (gm.equals("NONE") || gm.equals("CLEAR")) {
                    getConfig().set("protections.force-gamemode", "");
                    saveConfig();
                    sender.sendMessage(getMessage("gamemode-set").replace("%gamemode%", "Ninguno"));
                    return true;
                }
                try {
                    org.bukkit.GameMode.valueOf(gm);
                    getConfig().set("protections.force-gamemode", gm);
                    saveConfig();
                    sender.sendMessage(getMessage("gamemode-set").replace("%gamemode%", gm));
                } catch (IllegalArgumentException e) {
                    sender.sendMessage(getMessage("invalid-gamemode"));
                }
                return true;
            }

            if (args[0].equalsIgnoreCase("setradius")) {
                if (args.length < 2) {
                    sender.sendMessage(getMessage("invalid-args"));
                    return true;
                }
                try {
                    double radius = Double.parseDouble(args[1]);
                    getConfig().set("max-radius.enabled", true);
                    getConfig().set("max-radius.distance", radius);
                    saveConfig();
                    sender.sendMessage(getMessage("radius-set").replace("%radius%", String.valueOf(radius)));
                } catch (NumberFormatException e) {
                    sender.sendMessage(getMessage("invalid-number"));
                }
                return true;
            }

            sender.sendMessage(getMessage("unknown-command"));
            return true;
        }

        if (command.getName().equalsIgnoreCase("spawn")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("Solo jugadores.");
                return true;
            }
            Player p = (Player) sender;
            if (spawnLocation != null) {
                p.teleport(spawnLocation);
                p.sendMessage(getMessage("teleported-spawn"));
            } else {
                p.sendMessage(ColorUtils.color("&cEl spawn no ha sido configurado."));
            }
            return true;
        }

        return true;
    }
}
