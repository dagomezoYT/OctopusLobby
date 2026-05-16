package org.natth.octopusLobby.menus;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.natth.octopusLobby.OctopusLobby;
import org.natth.octopusLobby.utils.ColorUtils;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ScoreboardManager implements Listener {

    private final OctopusLobby plugin;
    private FileConfiguration config;
    private boolean enabled;
    private int updateTicks;
    private List<String> titleFrames;
    private int currentTitleFrame = 0;
    private List<String> lines;

    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private final boolean isLegacy;

    public ScoreboardManager(OctopusLobby plugin) {
        this.plugin = plugin;
        String v = Bukkit.getVersion();
        this.isLegacy = v.contains("1.8") || v.contains("1.9") || v.contains("1.10") ||
                (v.contains("1.11") && !v.contains("1.21")) ||
                (v.contains("1.12") && !v.contains("1.21"));

        loadConfig();
        startTask();
    }

    public void loadConfig() {
        File file = new File(plugin.getDataFolder(), "scoreboard.yml");
        if (!file.exists()) {
            plugin.saveResource("scoreboard.yml", false);
        }

        Map<String, String> emojiMap = new HashMap<>();
        try {
            String content = new String(java.nio.file.Files.readAllBytes(file.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8);
            StringBuilder safeContent = new StringBuilder();
            int emojiId = 0;
            for (int i = 0; i < content.length(); i++) {
                int codePoint = content.codePointAt(i);
                if (codePoint > 0xFFFF) {
                    String emoji = new String(Character.toChars(codePoint));
                    String placeholder = "<emoji_" + (emojiId++) + ">";
                    emojiMap.put(placeholder, emoji);
                    safeContent.append(placeholder);
                    i++; // skip the low surrogate
                } else {
                    safeContent.append((char) codePoint);
                }
            }

            config = new YamlConfiguration();
            config.loadFromString(safeContent.toString());

            enabled = config.getBoolean("enabled", true);
            updateTicks = config.getInt("update-ticks", 20);

            titleFrames = new java.util.ArrayList<>();
            if (config.isList("title")) {
                for (String t : config.getStringList("title")) {
                    for (Map.Entry<String, String> entry : emojiMap.entrySet()) {
                        t = t.replace(entry.getKey(), entry.getValue());
                    }
                    titleFrames.add(t);
                }
            } else {
                String t = config.getString("title", "&bLobby");
                for (Map.Entry<String, String> entry : emojiMap.entrySet()) {
                    t = t.replace(entry.getKey(), entry.getValue());
                }
                titleFrames.add(t);
            }

            lines = new java.util.ArrayList<>();
            for (String line : config.getStringList("lines")) {
                for (Map.Entry<String, String> entry : emojiMap.entrySet()) {
                    line = line.replace(entry.getKey(), entry.getValue());
                }
                lines.add(line);
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Could not read scoreboard.yml: " + e.getMessage());
            e.printStackTrace();
        }

        // Limpiar para evitar duplicados en recarga
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (boards.containsKey(p.getUniqueId())) {
                p.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
            }
        }
        boards.clear();
    }

    private void startTask() {
        if (!enabled)
            return;
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (titleFrames != null && !titleFrames.isEmpty()) {
                currentTitleFrame = (currentTitleFrame + 1) % titleFrames.size();
            }

            List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (lobbyWorlds.isEmpty() || !lobbyWorlds.contains(p.getWorld().getName())) {
                    if (boards.containsKey(p.getUniqueId())) {
                        p.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard()); // Clear it
                        boards.remove(p.getUniqueId());
                    }
                    continue;
                }
                if (!boards.containsKey(p.getUniqueId())) {
                    createScoreboard(p);
                } else {
                    updateScoreboard(p);
                }
            }
        }, updateTicks, updateTicks);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (!enabled)
            return;
        List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
        if (lobbyWorlds.isEmpty() || lobbyWorlds.contains(e.getPlayer().getWorld().getName())) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (e.getPlayer().isOnline()) {
                    createScoreboard(e.getPlayer());
                }
            }, 20L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        boards.remove(e.getPlayer().getUniqueId());
    }

    private Objective registerObjective(Scoreboard board, String name, Player player) {
        try {
            return board.registerNewObjective(name, "dummy");
        } catch (NoSuchMethodError e) {
            try {
                Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
                Object emptyComponent = componentClass.getMethod("empty").invoke(null);

                for (java.lang.reflect.Method m : board.getClass().getMethods()) {
                    if (m.getName().equals("registerNewObjective") && m.getParameterCount() >= 2) {
                        Class<?>[] params = m.getParameterTypes();
                        if (params[0] == String.class
                                && (params[1] == String.class || params[1].getSimpleName().equals("Criteria"))) {

                            Object criteriaArg = "dummy";
                            if (!params[1].equals(String.class)) {
                                criteriaArg = params[1].getField("DUMMY").get(null);
                            }

                            if (params.length == 2) {
                                return (Objective) m.invoke(board, name, criteriaArg);
                            } else if (params.length == 3 && params[2] == componentClass) {
                                return (Objective) m.invoke(board, name, criteriaArg, emptyComponent);
                            } else if (params.length == 3 && params[2] == String.class) {
                                return (Objective) m.invoke(board, name, criteriaArg, "");
                            }

                            // Optional RenderType loading
                            Class<?> renderTypeClass = null;
                            try {
                                renderTypeClass = Class.forName("org.bukkit.scoreboard.RenderType");
                            } catch (Exception ignored) {
                            }

                            if (renderTypeClass != null) {
                                Object renderTypeInt = renderTypeClass.getField("INTEGER").get(null);
                                if (params.length == 4 && params[2] == componentClass && params[3] == renderTypeClass) {
                                    return (Objective) m.invoke(board, name, criteriaArg, emptyComponent, renderTypeInt);
                                } else if (params.length == 4 && params[2] == String.class && params[3] == renderTypeClass) {
                                    return (Objective) m.invoke(board, name, criteriaArg, "", renderTypeInt);
                                }
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private void createScoreboard(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = registerObjective(board, "olobby", player);
        if (obj == null) {
            return;
        }

        String currentTitle = "&bLobby";
        if (titleFrames != null && !titleFrames.isEmpty()) {
            currentTitle = titleFrames.get(currentTitleFrame);
            if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                currentTitle = PlaceholderAPI.setPlaceholders(player, currentTitle);
            }
        }
        currentTitle = ColorUtils.color(currentTitle);
        setSafeDisplayName(obj, currentTitle);
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        for (int i = 0; i < lines.size(); i++) {
            String teamName = "line_" + i;
            Team team = board.registerNewTeam(teamName);
            team.addEntry(getEntry(i));
            obj.getScore(getEntry(i)).setScore(lines.size() - i);
        }

        player.setScoreboard(board);
        boards.put(player.getUniqueId(), board);
        updateScoreboard(player);
    }

    private void updateScoreboard(Player player) {
        Scoreboard board = boards.get(player.getUniqueId());
        if (board == null)
            return;

        Objective obj = board.getObjective("olobby");
        if (obj == null)
            return;

        if (titleFrames != null && !titleFrames.isEmpty()) {
            String currentTitle = titleFrames.get(currentTitleFrame);
            if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                currentTitle = PlaceholderAPI.setPlaceholders(player, currentTitle);
            }
            currentTitle = ColorUtils.color(currentTitle);
            setSafeDisplayName(obj, currentTitle);
        }

        for (int i = 0; i < lines.size(); i++) {
            Team team = board.getTeam("line_" + i);
            if (team != null) {
                String formatted = lines.get(i).replace("%player%", player.getName());

                if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                    formatted = PlaceholderAPI.setPlaceholders(player, formatted);
                }

                if (formatted.isEmpty()) {
                    formatted = " "; // Prevent ViaVersion from dropping blank components
                }

                String coloredFormatted = ColorUtils.color(formatted);

                if (isLegacy) {
                    // Solo en 1.12 e inferiores (servidor nativo), hay que limitarlo a 16
                    int limit = 16;
                    if (coloredFormatted.length() > limit) {
                        String prefix = coloredFormatted.substring(0, limit);
                        boolean cutColor = prefix.endsWith("§");
                        if (cutColor) {
                            prefix = prefix.substring(0, limit - 1);
                        }
                        String lastColor = ChatColor.getLastColors(prefix);

                        String suffixText = coloredFormatted.substring(prefix.length());
                        String suffix = lastColor + suffixText;

                        if (suffix.length() > limit) {
                            suffix = suffix.substring(0, limit);
                        }
                        setSafePrefixAndSuffix(team, prefix, suffix);
                    } else {
                        setSafePrefixAndSuffix(team, coloredFormatted, "");
                    }
                } else {
                    // En 1.13+, NO recortar manualmente. Pasamos el string entero.
                    // ViaVersion y el cliente moderno se encargan de manejar longitudes infinitas
                    // sin corromper colores.
                    setSafePrefixAndSuffix(team, coloredFormatted, "");
                }
            }
        }
    }

    private String getEntry(int iter) {
        String[] colors = { "&0", "&1", "&2", "&3", "&4", "&5", "&6", "&7", "&8", "&9", "&a", "&b", "&c", "&d", "&e",
                "&f" };
        if (iter < colors.length) {
            return ColorUtils.color(colors[iter] + "&r");
        }
        return ColorUtils.color(colors[0] + "&r" + iter);
    }

    private void setSafeDisplayName(Objective obj, String name) {
        try {
            Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
            Class<?> legacySerializerClass = Class
                    .forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer");
            Object serializer = legacySerializerClass.getMethod("legacySection").invoke(null);

            try {
                Object builder = serializer.getClass().getMethod("toBuilder").invoke(serializer);
                builder = builder.getClass().getMethod("hexColors").invoke(builder);
                builder = builder.getClass().getMethod("useUnusualXRepeatedCharacterHexFormat").invoke(builder);
                serializer = builder.getClass().getMethod("build").invoke(builder);
            } catch (Exception ignored) {
            }

            Object component = serializer.getClass().getMethod("deserialize", String.class).invoke(serializer, name);

            boolean success = false;
            try {
                obj.getClass().getMethod("displayName", componentClass).invoke(obj, component);
                success = true;
            } catch (NoSuchMethodException ex) {
                for (java.lang.reflect.Method m : obj.getClass().getMethods()) {
                    if (m.getName().toLowerCase().contains("displayname") && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == componentClass) {
                        m.invoke(obj, component);
                        success = true;
                        break;
                    }
                }
            }
            if (success)
                return;
        } catch (Throwable ignored) {
        }

        try {
            obj.setDisplayName(name);
        } catch (Throwable ignored) {
        }
    }

    private void setSafePrefixAndSuffix(Team team, String prefix, String suffix) {
        try {
            Class<?> componentClass = Class.forName("net.kyori.adventure.text.Component");
            Class<?> legacySerializerClass = Class
                    .forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer");
            Object serializer = legacySerializerClass.getMethod("legacySection").invoke(null);

            try {
                Object builder = serializer.getClass().getMethod("toBuilder").invoke(serializer);
                builder = builder.getClass().getMethod("hexColors").invoke(builder);
                builder = builder.getClass().getMethod("useUnusualXRepeatedCharacterHexFormat").invoke(builder);
                serializer = builder.getClass().getMethod("build").invoke(builder);
            } catch (Exception ignored) {
            }

            Object prefixComp = serializer.getClass().getMethod("deserialize", String.class).invoke(serializer, prefix);
            Object suffixComp = serializer.getClass().getMethod("deserialize", String.class).invoke(serializer, suffix);

            boolean success = false;
            try {
                team.getClass().getMethod("prefix", componentClass).invoke(team, prefixComp);
                team.getClass().getMethod("suffix", componentClass).invoke(team, suffixComp);
                success = true;
            } catch (NoSuchMethodException ex) {
                for (java.lang.reflect.Method m : team.getClass().getMethods()) {
                    if (m.getName().equals("prefix") && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == componentClass) {
                        m.invoke(team, prefixComp);
                        success = true;
                    } else if (m.getName().equals("suffix") && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == componentClass) {
                        m.invoke(team, suffixComp);
                        success = true;
                    }
                }
            }
            if (success)
                return;
        } catch (Throwable ignored) {
        }

        try {
            team.setPrefix(prefix);
            team.setSuffix(suffix);
        } catch (Throwable ignored) {
        }
    }
}
