package com.economy.plugin.logging;

import com.economy.plugin.EconomyPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Level;
import java.util.Date;

public class TransactionLogger {
    
    private final EconomyPlugin plugin;
    private final File logFile;
    private final Queue<Transaction> transactionQueue;
    private final SimpleDateFormat dateFormat;
    private final SimpleDateFormat fileNameFormat;
    private boolean enabled;
    private int maxEntries;
    
    public TransactionLogger(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.logFile = new File(plugin.getDataFolder(), "transactions.yml");
        this.transactionQueue = new ConcurrentLinkedQueue<>();
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        this.fileNameFormat = new SimpleDateFormat("yyyy-MM-dd");
        this.enabled = true;
        this.maxEntries = 10000;
        
        loadConfig();
        startAsyncLogging();
        
        plugin.getLogger().info("TransactionLogger initialized with " + maxEntries + " max entries");
    }
    
    private void loadConfig() {
        FileConfiguration config = plugin.getConfig();
        this.enabled = config.getBoolean("debug.enabled", true);
        this.maxEntries = config.getInt("logging.max_transactions", 10000);
    }
    
    private void startAsyncLogging() {
        // Start async logging thread if enabled
        if (enabled) {
            plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::processQueue, 20L, 20L);
        }
    }
    
    private void processQueue() {
        while (!transactionQueue.isEmpty()) {
            Transaction transaction = transactionQueue.poll();
            if (transaction != null) {
                writeTransaction(transaction);
            }
        }
    }
    
    private void writeTransaction(Transaction transaction) {
        try {
            if (!logFile.exists()) {
                logFile.createNewFile();
            }
            
            FileConfiguration data = YamlConfiguration.loadConfiguration(logFile);
            List<Map<String, Object>> transactions = (List<Map<String, Object>>) data.getList("transactions");
            if (transactions == null) {
                transactions = new ArrayList<>();
            }
            
            if (transactions.size() >= maxEntries) {
                // Remove oldest entries if limit reached
                transactions = transactions.subList(transactions.size() - maxEntries + 100, transactions.size());
            }
            
            Map<String, Object> transactionMap = new HashMap<>();
            transactionMap.put("timestamp", transaction.timestamp);
            transactionMap.put("player_id", transaction.playerId.toString());
            transactionMap.put("player_name", transaction.playerName);
            transactionMap.put("type", transaction.type.name());
            transactionMap.put("amount", transaction.amount);
            transactionMap.put("reason", transaction.reason);
            
            if (transaction.targetId != null) {
                transactionMap.put("target_id", transaction.targetId.toString());
                transactionMap.put("target_name", transaction.targetName);
            }
            
            transactions.add(transactionMap);
            data.set("transactions", transactions);
            data.save(logFile);
            
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to write transaction to log file", e);
        }
    }
    
    public void logDebug(String message) {
        if (enabled) {
            plugin.getLogger().info("[DEBUG] " + message);
        }
    }
    
    public void logEconomyEvent(String event, String details) {
        if (enabled) {
            plugin.getLogger().info("[ECONOMY] " + event + ": " + details);
        }
    }
    
    public void logTransaction(UUID playerId, String playerName, TransactionType type, 
                              double amount, String reason, UUID targetId, String targetName) {
        if (!enabled) return;
        
        Transaction transaction = new Transaction(playerId, playerName, type, amount, reason, targetId, targetName);
        transactionQueue.offer(transaction);
    }
    
    // Convenience methods for different transaction types
    public void logDeposit(UUID playerId, String playerName, double amount, String reason) {
        logTransaction(playerId, playerName, TransactionType.DEPOSIT, amount, reason, null, "Server");
    }
    
    public void logWithdraw(UUID playerId, String playerName, double amount, String reason) {
        logTransaction(playerId, playerName, TransactionType.WITHDRAW, amount, reason, null, "Server");
    }
    
    public void logBuy(UUID playerId, String playerName, double amount, String reason) {
        logTransaction(playerId, playerName, TransactionType.BUY, amount, reason, null, "Server");
    }
    
    public void logSell(UUID playerId, String playerName, double amount, String reason) {
        logTransaction(playerId, playerName, TransactionType.SELL, amount, reason, null, "Server");
    }
    
    // Additional query methods
    public List<Map<String, Object>> getPlayerTransactions(UUID playerId, int limit) {
        List<Map<String, Object>> allTransactions = getTransactions(playerId);
        if (limit > 0 && allTransactions.size() > limit) {
            return allTransactions.subList(0, limit);
        }
        return allTransactions;
    }
    
    public List<Map<String, Object>> getRecentTransactions(int limit) {
        try {
            if (!logFile.exists()) {
                return new ArrayList<>();
            }
            
            FileConfiguration data = YamlConfiguration.loadConfiguration(logFile);
            List<Map<String, Object>> transactions = (List<Map<String, Object>>) data.getList("transactions");
            if (transactions == null) {
                return new ArrayList<>();
            }
            
            if (limit > 0 && transactions.size() > limit) {
                return transactions.subList(0, limit);
            }
            
            return transactions;
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to retrieve recent transactions", e);
            return new ArrayList<>();
        }
    }
    
    public List<Map<String, Object>> getTransactionsByType(TransactionType type, int limit) {
        try {
            if (!logFile.exists()) {
                return new ArrayList<>();
            }
            
            FileConfiguration data = YamlConfiguration.loadConfiguration(logFile);
            List<Map<String, Object>> transactions = (List<Map<String, Object>>) data.getList("transactions");
            if (transactions == null) {
                return new ArrayList<>();
            }
            
            List<Map<String, Object>> filteredTransactions = new ArrayList<>();
            for (Map<String, Object> transaction : transactions) {
                String transactionType = (String) transaction.get("type");
                if (type.name().equals(transactionType)) {
                    filteredTransactions.add(transaction);
                }
            }
            
            if (limit > 0 && filteredTransactions.size() > limit) {
                return filteredTransactions.subList(0, limit);
            }
            
            return filteredTransactions;
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to retrieve transactions by type", e);
            return new ArrayList<>();
        }
    }
    
    public int getTransactionCount() {
        try {
            if (!logFile.exists()) {
                return 0;
            }
            
            FileConfiguration data = YamlConfiguration.loadConfiguration(logFile);
            List<Map<String, Object>> transactions = (List<Map<String, Object>>) data.getList("transactions");
            return transactions != null ? transactions.size() : 0;
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to get transaction count", e);
            return 0;
        }
    }
    
    public void saveData() {
        processQueue();
    }
    
    public void clearTransactions() {
        transactionQueue.clear();
        try {
            if (logFile.exists()) {
                logFile.delete();
            }
            plugin.getLogger().info("Transaction logs cleared");
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to clear transaction logs", e);
        }
    }
    
    public List<Map<String, Object>> getTransactions(UUID playerId) {
        try {
            if (!logFile.exists()) {
                return new ArrayList<>();
            }
            
            FileConfiguration data = YamlConfiguration.loadConfiguration(logFile);
            List<?> transactions = data.getList("transactions");
            if (transactions == null) {
                return new ArrayList<>();
            }
            
            List<Map<String, Object>> playerTransactions = new ArrayList<>();
            for (Object transactionObj : transactions) {
                if (transactionObj instanceof Map) {
                    Map<?, ?> transactionMap = (Map<?, ?>) transactionObj;
                    String playerIdStr = (String) transactionMap.get("player_id");
                    if (playerIdStr != null && playerIdStr.equals(playerId.toString())) {
                        playerTransactions.add((Map<String, Object>) transactionMap);
                    }
                }
            }
            
            return playerTransactions;
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to retrieve transactions", e);
            return new ArrayList<>();
        }
    }
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    // Transaction types enum
    public enum TransactionType {
        SELL, BUY, TRANSFER, TAX, INTEREST, LOAN, INVESTMENT, REFUND, DEPOSIT, WITHDRAW, ADMIN_TAKE
    }
    
    // Transaction record
    public static class Transaction {
        public final long timestamp;
        public final UUID playerId;
        public final String playerName;
        public final TransactionType type;
        public final double amount;
        public final String reason;
        public final UUID targetId;
        public final String targetName;
        
        public Transaction(UUID playerId, String playerName, TransactionType type, double amount, 
                          String reason, UUID targetId, String targetName) {
            this.timestamp = System.currentTimeMillis();
            this.playerId = playerId;
            this.playerName = playerName;
            this.type = type;
            this.amount = amount;
            this.reason = reason;
            this.targetId = targetId;
            this.targetName = targetName;
        }
        
        public String getFormattedTimestamp() {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            return sdf.format(new Date(timestamp));
        }
        
        public String getFormattedAmount() {
            DecimalFormat df = new DecimalFormat("#,##0.00");
            return "$" + df.format(amount);
        }
    }
}