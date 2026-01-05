package com.economy.plugin.economy;

import com.economy.plugin.EconomyPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages VIP economy buffs for players
 */
public class VipBuffManager {
    
    private final EconomyPlugin plugin;
    private final Map<String, Double> vipPlayers;
    private boolean enabled;
    private double defaultMultiplier;
    private boolean showBuffMessages;
    private String buffMessage;
    private boolean autoSave;
    
    public VipBuffManager(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.vipPlayers = new ConcurrentHashMap<>();
        loadConfig();
    }
    
    /**
     * Load configuration from config.yml
     */
    private void loadConfig() {
        ConfigurationSection vipSection = plugin.getConfig().getConfigurationSection("vip_buffs");
        if (vipSection == null) {
            this.enabled = false;
            return;
        }
        
        this.enabled = vipSection.getBoolean("enabled", true);
        this.defaultMultiplier = vipSection.getDouble("default_multiplier", 1.5);
        this.showBuffMessages = vipSection.getBoolean("show_buff_messages", true);
        this.buffMessage = vipSection.getString("buff_message", "§6[VIP] §aYou received a %bonus%% bonus on this sale!");
        this.autoSave = vipSection.getBoolean("auto_save", true);
        
        // Load VIP players
        ConfigurationSection playersSection = vipSection.getConfigurationSection("vip_players");
        if (playersSection != null) {
            for (String key : playersSection.getKeys(false)) {
                double multiplier = playersSection.getDouble(key);
                vipPlayers.put(key.toLowerCase(), multiplier);
            }
        }
        
        plugin.getLogger().info("VipBuffManager loaded with " + vipPlayers.size() + " VIP players");
    }
    
    /**
     * Get the sell price multiplier for a player
     */
    public double getSellMultiplier(Player player) {
        if (!enabled) return 1.0;
        
        // Check by UUID first
        String uuid = player.getUniqueId().toString();
        if (vipPlayers.containsKey(uuid)) {
            return vipPlayers.get(uuid);
        }
        
        // Check by username
        String username = player.getName().toLowerCase();
        if (vipPlayers.containsKey(username)) {
            return vipPlayers.get(username);
        }
        
        return 1.0;
    }
    
    /**
     * Check if a player is VIP
     */
    public boolean isVip(Player player) {
        return getSellMultiplier(player) > 1.0;
    }
    
    /**
     * Add a VIP player
     */
    public void addVipPlayer(String identifier, double multiplier) {
        String key = identifier.toLowerCase();
        vipPlayers.put(key, multiplier);
        
        plugin.getLogger().info("Added VIP player: " + identifier + " with multiplier: " + multiplier);
        plugin.getLogger().info("Current VIP players count: " + vipPlayers.size());
        
        if (autoSave) {
            plugin.getLogger().info("Auto-saving VIP players to config...");
            saveToConfig();
        } else {
            plugin.getLogger().info("Auto-save is disabled, not saving to config");
        }
    }
    
    /**
     * Remove a VIP player
     */
    public boolean removeVipPlayer(String identifier) {
        String key = identifier.toLowerCase();
        Double removed = vipPlayers.remove(key);
        
        if (removed != null) {
            if (autoSave) {
                saveToConfig();
            }
            plugin.getLogger().info("Removed VIP player: " + identifier);
            return true;
        }
        
        return false;
    }
    
    /**
     * Get VIP multiplier for identifier
     */
    public double getVipMultiplier(String identifier) {
        return vipPlayers.getOrDefault(identifier.toLowerCase(), 1.0);
    }
    
    /**
     * List all VIP players
     */
    public Map<String, Double> getVipPlayers() {
        return new HashMap<>(vipPlayers);
    }
    
    /**
     * Apply buff to price and show message if applicable
     */
    public double applyBuff(Player player, double originalPrice) {
        double multiplier = getSellMultiplier(player);
        
        if (multiplier > 1.0) {
            double buffedPrice = originalPrice * multiplier;
            
            if (showBuffMessages) {
                double bonus = (buffedPrice - originalPrice);
                double bonusPercent = (multiplier - 1.0) * 100;
                
                String message = buffMessage
                    .replace("%bonus%", String.format("%.1f", bonusPercent))
                    .replace("%amount%", String.format("%.2f", bonus));
                
                player.sendMessage(message);
            }
            
            return buffedPrice;
        }
        
        return originalPrice;
    }
    
    /**
     * Save VIP players to config
     */
    private void saveToConfig() {
        ConfigurationSection vipSection = plugin.getConfig().getConfigurationSection("vip_buffs");
        if (vipSection == null) {
            plugin.getLogger().warning("VIP buffs section not found in config!");
            return;
        }
        
        ConfigurationSection playersSection = vipSection.getConfigurationSection("vip_players");
        if (playersSection == null) {
            playersSection = vipSection.createSection("vip_players");
        }
        
        // Clear existing entries
        for (String key : playersSection.getKeys(false)) {
            playersSection.set(key, null);
        }
        
        // Save current VIP players
        int savedCount = 0;
        for (Map.Entry<String, Double> entry : vipPlayers.entrySet()) {
            playersSection.set(entry.getKey(), entry.getValue());
            savedCount++;
        }
        
        plugin.saveConfig();
        plugin.getLogger().info("Saved " + savedCount + " VIP players to config");
    }
    
    /**
     * Reload configuration
     */
    public void reloadConfig() {
        vipPlayers.clear();
        loadConfig();
    }
    
    /**
     * Get formatted VIP info for a player
     */
    public String getVipInfo(Player player) {
        if (!enabled) {
            return "§cVIP system is disabled";
        }
        
        double multiplier = getSellMultiplier(player);
        if (multiplier > 1.0) {
            double bonusPercent = (multiplier - 1.0) * 100;
            return "§6VIP Status: §aActive §7(§e+" + String.format("%.1f", bonusPercent) + "%§7 bonus)";
        } else {
            return "§7VIP Status: §cNot VIP";
        }
    }
    
    // Getters
    public boolean isEnabled() {
        return enabled;
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        plugin.getConfig().set("vip_buffs.enabled", enabled);
        plugin.saveConfig();
    }
    
    public double getDefaultMultiplier() {
        return defaultMultiplier;
    }
    
    public void setDefaultMultiplier(double defaultMultiplier) {
        this.defaultMultiplier = defaultMultiplier;
        plugin.getConfig().set("vip_buffs.default_multiplier", defaultMultiplier);
        plugin.saveConfig();
    }
}
