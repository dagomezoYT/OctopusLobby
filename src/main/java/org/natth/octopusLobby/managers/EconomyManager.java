package org.natth.octopusLobby.managers;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.natth.octopusLobby.OctopusLobby;

public class EconomyManager {

    private final OctopusLobby plugin;
    private Economy econ = null;

    public EconomyManager(OctopusLobby plugin) {
        this.plugin = plugin;
        setupEconomy();
    }

    private boolean setupEconomy() {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        econ = rsp.getProvider();
        return econ != null;
    }

    public boolean hasEconomy() {
        return econ != null;
    }

    public boolean hasEnough(Player player, double amount) {
        if (!hasEconomy())
            return false;
        return econ.has(player, amount);
    }

    public boolean withdrawPlayer(Player player, double amount) {
        if (!hasEconomy())
            return false;
        return econ.withdrawPlayer(player, amount).transactionSuccess();
    }

    public Economy getEconomy() {
        return econ;
    }
}
