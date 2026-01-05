package com.economy.plugin.storage;

import com.economy.plugin.EconomyPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class EconomyStorage {
    
    private final EconomyPlugin plugin;
    private final File dataFile;
    private final Map<UUID, Double> balances;
    private final Map<UUID, String> playerNames;
    private boolean autoSave;
    private long lastSaveTime;
    
    public EconomyStorage(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "balances.yml");
        this.balances = new ConcurrentHashMap<>();
        this.playerNames = new ConcurrentHashMap<>();
        this.autoSave = true;
        this.lastSaveTime = System.currentTimeMillis();
        
        loadData();
    }
    
    public void loadData() {
        if (!dataFile.exists()) {
            plugin.saveResource("balances.yml", false);
        }
        
        try {
            FileConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
            
            // Load balances
            if (config.contains("balances")) {
                Map<String, Object> balanceData = config.getConfigurationSection("balances").getValues(false);
                for (Map.Entry<String, Object> entry : balanceData.entrySet()) {
                    try {
                        UUID uuid = UUID.fromString(entry.getKey());
                        double balance = Double.parseDouble(entry.getValue().toString());
                        balances.put(uuid, balance);
                    } catch (Exception e) {
                        plugin.getLogger().warning("Invalid balance data for UUID: " + entry.getKey());
                    }
                }
            }
            
            // Load player names
            if (config.contains("playerNames")) {
                Map<String, Object> nameData = config.getConfigurationSection("playerNames").getValues(false);
                for (Map.Entry<String, Object> entry : nameData.entrySet()) {
                    try {
                        UUID uuid = UUID.fromString(entry.getKey());
                        String playerName = entry.getValue().toString();
                        playerNames.put(uuid, playerName);
                    } catch (Exception e) {
                        plugin.getLogger().warning("Invalid name data for UUID: " + entry.getKey());
                    }
                }
            }
            
            plugin.getLogger().info("Loaded " + balances.size() + " player balances from storage.");
            
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load economy data!", e);
        }
    }
    
    public void saveData() {
        try {
            FileConfiguration config = new YamlConfiguration();
            
            // Save balances
            Map<String, Double> balanceMap = new HashMap<>();
            for (Map.Entry<UUID, Double> entry : balances.entrySet()) {
                balanceMap.put(entry.getKey().toString(), entry.getValue());
            }
            config.set("balances", balanceMap);
            
            // Save player names
            config.set("playerNames", playerNames);
            
            // Save metadata
            config.set("lastSave", System.currentTimeMillis());
            config.set("totalPlayers", balances.size());
            
            config.save(dataFile);
            lastSaveTime = System.currentTimeMillis();
            
            plugin.getLogger().info("Saved " + balances.size() + " player balances to storage.");
            
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save economy data!", e);
        }
    }
    
    public void saveDataAsync() {
        if (!autoSave) return;
        
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::saveData);
    }
    
    public double getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, 1000.0);
    }
    
    public void setBalance(UUID uuid, double balance) {
        balances.put(uuid, Math.max(0, balance));
        saveDataAsync();
    }
    
    public boolean hasEnough(UUID uuid, double amount) {
        return getBalance(uuid) >= amount;
    }
    
    public boolean withdraw(UUID uuid, double amount) {
        if (!hasEnough(uuid, amount)) {
            return false;
        }
        
        double newBalance = getBalance(uuid) - amount;
        setBalance(uuid, newBalance);
        return true;
    }
    
    public void deposit(UUID uuid, double amount) {
        double newBalance = getBalance(uuid) + amount;
        setBalance(uuid, newBalance);
    }
    
    public boolean hasAccount(UUID uuid) {
        return balances.containsKey(uuid);
    }
    
    public void createAccount(UUID uuid, String playerName) {
        if (!balances.containsKey(uuid)) {
            balances.put(uuid, 1000.0);
            playerNames.put(uuid, playerName);
            saveDataAsync();
        }
    }
    
    public String getPlayerName(UUID uuid) {
        // First try to get from our storage
        String storedName = playerNames.get(uuid);
        if (storedName != null && !storedName.trim().isEmpty()) {
            return storedName;
        }
        
        // Fallback: try to get from Bukkit's OfflinePlayer
        try {
            String bukkitName = plugin.getServer().getOfflinePlayer(uuid).getName();
            if (bukkitName != null && !bukkitName.trim().isEmpty()) {
                // Update our storage with the found name
                playerNames.put(uuid, bukkitName);
                saveDataAsync();
                return bukkitName;
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to get player name from Bukkit for UUID: " + uuid);
        }
        
        // Last resort: return UUID prefix instead of "Unknown"
        return uuid.toString().substring(0, 8) + "...";
    }
    
    public void updatePlayerName(UUID uuid, String playerName) {
        playerNames.put(uuid, playerName);
        saveDataAsync();
    }
    
    public Map<UUID, Double> getTopBalances(int limit) {
        return balances.entrySet().stream()
                .sorted((e1, e2) -> Double.compare(e2.getValue(), e1.getValue()))
                .limit(limit)
                .collect(HashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), HashMap::putAll);
    }
    
    public Set<UUID> getAllPlayerUUIDs() {
        return balances.keySet();
    }
    
    public int getTotalPlayers() {
        return balances.size();
    }
    
    public double getTotalMoney() {
        return balances.values().stream().mapToDouble(Double::doubleValue).sum();
    }
    
    public void setAutoSave(boolean autoSave) {
        this.autoSave = autoSave;
    }
    
    public boolean isAutoSave() {
        return autoSave;
    }
    
    public long getLastSaveTime() {
        return lastSaveTime;
    }
    
    public void shutdown() {
        saveData();
    }
}
