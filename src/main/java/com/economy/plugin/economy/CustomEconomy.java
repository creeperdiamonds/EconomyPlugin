package com.economy.plugin.economy;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.storage.EconomyStorage;
import org.bukkit.OfflinePlayer;

import java.util.UUID;

public class CustomEconomy {
    
    private final EconomyPlugin plugin;
    private final EconomyStorage storage;
    private final String currencySymbol;
    private final double maxBalance;
    private final double minBalance;
    
    public CustomEconomy(EconomyPlugin plugin, double maxBalance, double minBalance) {
        this.plugin = plugin;
        this.storage = plugin.getStorage();
        this.currencySymbol = "$";
        this.maxBalance = maxBalance;
        this.minBalance = minBalance;
    }
    
    public double getBalance(OfflinePlayer player) {
        return storage.getBalance(player.getUniqueId());
    }
    
    public boolean has(OfflinePlayer player, double amount) {
        return getBalance(player) >= amount;
    }
    
    public boolean hasEnough(OfflinePlayer player, double amount) {
        return has(player, amount);
    }
    
    public boolean withdrawPlayer(OfflinePlayer player, double amount) {
        UUID uuid = player.getUniqueId();
        double currentBalance = getBalance(player);
        
        if (currentBalance < amount) {
            return false;
        }
        
        double newBalance = currentBalance - amount;
        
        // Check min balance limit
        if (newBalance < minBalance) {
            return false; // Withdrawal would go below min balance
        }
        
        storage.setBalance(uuid, newBalance);
        return true;
    }
    
    public boolean depositPlayer(OfflinePlayer player, double amount) {
        UUID uuid = player.getUniqueId();
        double currentBalance = getBalance(player);
        double newBalance = currentBalance + amount;
        
        // Check max balance limit
        if (newBalance > maxBalance) {
            return false; // Deposit would exceed max balance
        }
        
        storage.setBalance(uuid, newBalance);
        return true;
    }
    
    public boolean createPlayerAccount(OfflinePlayer player) {
        UUID uuid = player.getUniqueId();
        if (!storage.hasAccount(uuid)) {
            storage.createAccount(uuid, player.getName());
            return true;
        }
        return false;
    }
    
    public boolean hasAccount(OfflinePlayer player) {
        return storage.hasAccount(player.getUniqueId());
    }
    
    public boolean hasAccount(String playerName) {
        // Note: This is a simplified approach. In a real implementation,
        // you might want to maintain a name-to-UUID mapping.
        return true;
    }
    
    public String getCurrencySymbol() {
        return currencySymbol;
    }
    
    public String format(double amount) {
        return currencySymbol + String.format("%,.2f", amount);
    }
    
    public String currencyNamePlural() {
        return "Dollars";
    }
    
    public String currencyNameSingular() {
        return "Dollar";
    }
    
    public boolean hasAccountSupport() {
        return true;
    }
    
    public int fractionalDigits() {
        return 2;
    }
    
    // ===== BALANCE LIMIT METHODS =====
    
    public double getMaxBalance() {
        return maxBalance;
    }
    
    public double getMinBalance() {
        return minBalance;
    }
    
    public boolean wouldExceedMaxBalance(OfflinePlayer player, double amount) {
        double currentBalance = getBalance(player);
        return (currentBalance + amount) > maxBalance;
    }
    
    public boolean wouldGoBelowMinBalance(OfflinePlayer player, double amount) {
        double currentBalance = getBalance(player);
        return (currentBalance - amount) < minBalance;
    }
    
    public String getBalanceStatus(OfflinePlayer player) {
        double balance = getBalance(player);
        double percentage = (balance / maxBalance) * 100;
        
        if (percentage >= 90) {
            return "§cNear max balance (" + String.format("%.1f", percentage) + "%)";
        } else if (percentage >= 75) {
            return "§eHigh balance (" + String.format("%.1f", percentage) + "%)";
        } else if (percentage <= 10) {
            return "§cLow balance (" + String.format("%.1f", percentage) + "%)";
        } else {
            return "§aNormal balance (" + String.format("%.1f", percentage) + "%)";
        }
    }
}
