package org.natth.octopusLobby.listeners;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.natth.octopusLobby.OctopusLobby;

public class LobbyProtections implements Listener {

    private final OctopusLobby plugin;

    public LobbyProtections(OctopusLobby plugin) {
        this.plugin = plugin;
    }

    private boolean isInLobby(Player player) {
        java.util.List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
        boolean inLobby = player != null && player.getWorld() != null &&
                (lobbyWorlds.isEmpty() || lobbyWorlds.contains(player.getWorld().getName()));
        return inLobby;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!isInLobby(player))
            return;

        if (plugin.getConfig().getBoolean("protections.teleport-on-join", true)) {
            Location spawn = plugin.getSpawnLocation();
            if (spawn != null) {
                player.teleport(spawn);
            }
        }

        if (plugin.getConfig().getBoolean("protections.join-heal-feed", true)) {
            player.setHealth(player.getMaxHealth());
            player.setFoodLevel(20);
            player.setSaturation(20f);
        }

        String gm = plugin.getConfig().getString("protections.force-gamemode", "");
        if (!gm.isEmpty() && !player.hasPermission("octopuslobby.bypass.gamemode")) {
            try {
                player.setGameMode(GameMode.valueOf(gm.toUpperCase()));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!isInLobby(player))
            return;

        Location spawn = plugin.getSpawnLocation();
        if (spawn == null)
            return;

        // Prevent Void Death (Aplicado a todos, incluso admins)
        if (plugin.getConfig().getBoolean("protections.prevent-void-death", true)) {
            double voidY = plugin.getConfig().getDouble("protections.void-level", 0.0);
            if (event.getTo() != null && event.getTo().getY() < voidY) {
                player.teleport(spawn);
                player.sendMessage(plugin.getMessage("falling-void"));
                return;
            }
        }

        // Max Radius
        if (plugin.getConfig().getBoolean("max-radius.enabled", true)) {
            // Permitir bypass solo si es admin Y está en creativo
            if (player.hasPermission("octopuslobby.bypass.move")
                    && player.getGameMode() == org.bukkit.GameMode.CREATIVE) {
                return;
            }
            double radius = plugin.getConfig().getDouble("max-radius.distance", 100);
            Location to = event.getTo();
            if (to != null && to.getWorld() != null && to.getWorld().equals(spawn.getWorld())) {
                if (spawn.distance(to) > radius) {
                    player.teleport(spawn);
                    player.sendMessage(plugin.getMessage("out-of-bounds"));
                }
            }
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player))
            return;
        Player player = (Player) event.getEntity();
        if (!isInLobby(player))
            return;

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            if (plugin.getConfig().getBoolean("protections.prevent-void-death", true)) {
                Location spawn = plugin.getSpawnLocation();
                if (spawn != null) {
                    player.teleport(spawn);
                    player.setHealth(player.getMaxHealth()); // Cancel void damage
                    player.sendMessage(plugin.getMessage("falling-void"));
                }
            }
            event.setCancelled(true);
            return;
        }

        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
            return;
        }

        if (player.hasPermission("octopuslobby.bypass.damage"))
            return;

        if (plugin.getConfig().getBoolean("protections.prevent-damage", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player))
            return;
        Player player = (Player) event.getEntity();
        if (!isInLobby(player))
            return;

        if (plugin.getConfig().getBoolean("protections.prevent-hunger", true)) {
            event.setCancelled(true);
            player.setFoodLevel(20);
            player.setSaturation(20f);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (!isInLobby(event.getPlayer()))
            return;
        if (plugin.getConfig().getBoolean("protections.prevent-block-break", true)) {
            if (!event.getPlayer().hasPermission("octopuslobby.bypass.build")) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!isInLobby(event.getPlayer()))
            return;
        if (plugin.getConfig().getBoolean("protections.prevent-block-place", true)) {
            if (!event.getPlayer().hasPermission("octopuslobby.bypass.build")) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void onDrop(PlayerDropItemEvent event) {
        if (!isInLobby(event.getPlayer()))
            return;
        if (plugin.getConfig().getBoolean("protections.prevent-item-drop", true)) {
            if (!(event.getPlayer().hasPermission("octopuslobby.bypass.inventory")
                    && event.getPlayer().getGameMode() == org.bukkit.GameMode.CREATIVE)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    @SuppressWarnings("deprecation")
    public void onPickup(PlayerPickupItemEvent event) {
        if (!isInLobby(event.getPlayer()))
            return;
        if (plugin.getConfig().getBoolean("protections.prevent-item-pickup", true)) {
            if (!(event.getPlayer().hasPermission("octopuslobby.bypass.inventory")
                    && event.getPlayer().getGameMode() == org.bukkit.GameMode.CREATIVE)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player))
            return;
        Player player = (Player) event.getWhoClicked();

        if (!isInLobby(player))
            return;

        if (player.hasPermission("octopuslobby.bypass.inventory")
                && player.getGameMode() == org.bukkit.GameMode.CREATIVE)
            return;

        if (plugin.getConfig().getBoolean("protections.prevent-inventory-move", true)) {
            plugin.getLogger().info("[DEBUG] Canceling inventory move for " + player.getName() + " in world "
                    + player.getWorld().getName());
            event.setCancelled(true);
            // Cancel HOTBAR_SWAP action (using number keys)
            if (event.getClick().name().contains("HOTBAR")) {
                event.setCancelled(true);
            }
            org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    player.updateInventory(); // Force update on next tick to prevent ViaVersion client desync
                }
            });
        } else {
            plugin.getLogger().info("[DEBUG] prevent-inventory-move is FALSE in config!");
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player))
            return;
        Player player = (Player) event.getWhoClicked();

        if (!isInLobby(player))
            return;

        if (player.hasPermission("octopuslobby.bypass.inventory")
                && player.getGameMode() == org.bukkit.GameMode.CREATIVE)
            return;

        if (plugin.getConfig().getBoolean("protections.prevent-inventory-move", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.LOWEST)
    public void onInteractEarly(org.bukkit.event.player.PlayerInteractEvent event) {
        if (!isInLobby(event.getPlayer()))
            return;
        if (event.getPlayer().hasPermission("octopuslobby.bypass.interact"))
            return;

        // Block all interaction with items in hand (like WorldEdit compass) in the
        // lobby
        if (event.getItem() != null) {
            if (event.getItem().getType() != org.bukkit.Material.WRITTEN_BOOK) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onWeather(WeatherChangeEvent event) {
        java.util.List<String> lobbyWorlds = plugin.getConfig().getStringList("lobby-worlds");
        if (!lobbyWorlds.contains(event.getWorld().getName()))
            return;
        if (plugin.getConfig().getBoolean("protections.prevent-weather-change", true)) {
            if (event.toWeatherState()) { // trying to rain
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void onPlayerDeath(org.bukkit.event.entity.PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!isInLobby(player))
            return;

        // Si mueren, forzamos reaparicion inmediata si es compatible en versiones
        // nuevas
        try {
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline() && player.isDead()) {
                    try {
                        player.spigot().respawn();
                    } catch (Exception ignored) {
                    }
                }
            }, 2L);
        } catch (Exception ignored) {
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void onPlayerRespawn(org.bukkit.event.player.PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (!isInLobby(player))
            return;

        Location spawn = plugin.getSpawnLocation();
        if (spawn != null) {
            event.setRespawnLocation(spawn);
        }
    }
}
