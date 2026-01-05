package com.economy.plugin.economy;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.storage.EconomyStorage;
import com.economy.plugin.logging.TransactionLogger;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TaxSystem {
    
    private final EconomyPlugin plugin;
    private final EconomyStorage storage;
    private final TransactionLogger logger;
    private final DecimalFormat decimalFormat;
    private final Map<UUID, Double> taxExemptions;
    private final Map<String, Double> taxRates;
    
    // Tax configuration
    private boolean enabled;
    private double defaultTaxRate;
    private double transactionTax;
    private double sellTax;
    private double buyTax;
    private double transferTax;
    private double maxTaxAmount;
    private double minTaxAmount;
    private boolean taxExemptVips;
    private boolean progressiveTax;
    
    public TaxSystem(EconomyPlugin plugin, EconomyStorage storage, TransactionLogger logger) {
        this.plugin = plugin;
        this.storage = storage;
        this.logger = logger;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        this.taxExemptions = new ConcurrentHashMap<>();
        this.taxRates = new HashMap<>();
        
        loadDefaultConfig();
        startTaxCollection();
    }
    
    private void loadDefaultConfig() {
        this.enabled = true;
        this.defaultTaxRate = 0.05; // 5%
        this.transactionTax = 0.02; // 2%
        this.sellTax = 0.03; // 3%
        this.buyTax = 0.02; // 2%
        this.transferTax = 0.05; // 5%
        this.maxTaxAmount = 10000.0;
        this.minTaxAmount = 1.0;
        this.taxExemptVips = true;
        this.progressiveTax = false;
        
        // Progressive tax brackets
        taxRates.put("0-1000", 0.01); // 1% for transactions up to 1000
        taxRates.put("1000-10000", 0.03); // 3% for 1000-10000
        taxRates.put("10000-50000", 0.05); // 5% for 10000-50000
        taxRates.put("50000+", 0.08); // 8% for 50000+
    }
    
    private void startTaxCollection() {
        // Collect taxes every hour
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::collectHourlyTaxes, 
            20L * 60 * 60, 20L * 60 * 60);
    }
    
    public double calculateTax(UUID playerId, double amount, TaxType taxType) {
        if (!enabled) return 0.0;
        
        // Check tax exemption
        if (isTaxExempt(playerId)) return 0.0;
        
        double taxRate = getTaxRate(playerId, amount, taxType);
        double tax = amount * taxRate;
        
        // Apply min/max limits
        tax = Math.max(minTaxAmount, Math.min(maxTaxAmount, tax));
        
        return tax;
    }
    
    private double getTaxRate(UUID playerId, double amount, TaxType taxType) {
        // VIP tax reduction
        if (taxExemptVips && isVipPlayer(playerId)) {
            return 0.0;
        }
        
        // Progressive tax
        if (progressiveTax && taxType == TaxType.TRANSACTION) {
            return getProgressiveTaxRate(amount);
        }
        
        // Custom tax rates
        switch (taxType) {
            case SELL: return sellTax;
            case BUY: return buyTax;
            case TRANSFER: return transferTax;
            case TRANSACTION: return transactionTax;
            case WEALTH: return defaultTaxRate;
            case ADMIN_TAKE: return defaultTaxRate;
            default: return defaultTaxRate;
        }
    }
    
    private double getProgressiveTaxRate(double amount) {
        if (amount <= 1000) return taxRates.getOrDefault("0-1000", 0.01);
        if (amount <= 10000) return taxRates.getOrDefault("1000-10000", 0.03);
        if (amount <= 50000) return taxRates.getOrDefault("10000-50000", 0.05);
        return taxRates.getOrDefault("50000+", 0.08);
    }
    
    public boolean processTax(UUID playerId, double amount, TaxType taxType, String reason) {
        double tax = calculateTax(playerId, amount, taxType);
        
        if (tax <= 0) return true;
        
        if (storage.withdraw(playerId, tax)) {
            // Log tax collection
            logger.logTransaction(playerId, storage.getPlayerName(playerId), 
                TransactionLogger.TransactionType.ADMIN_TAKE, tax, "Tax: " + reason, null, null);
            
            // Add to server tax account
            addToServerTaxAccount(tax);
            
            return true;
        }
        
        return false;
    }
    
    private void addToServerTaxAccount(double amount) {
        // This would integrate with a server tax account system
        // For now, we'll just log it
        plugin.getLogger().info("Collected $" + decimalFormat.format(amount) + " in taxes");
    }
    
    private void collectHourlyTaxes() {
        if (!enabled) return;
        
        // Collect taxes from all online players (wealth tax, etc.)
        double totalCollected = 0.0;
        
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            double balance = storage.getBalance(playerId);
            
            // Wealth tax (1% of balance over 10000)
            if (balance > 10000) {
                double wealthTax = (balance - 10000) * 0.01;
                if (processTax(playerId, wealthTax, TaxType.WEALTH, "Hourly wealth tax")) {
                    totalCollected += wealthTax;
                }
            }
        }
        
        if (totalCollected > 0) {
            plugin.getLogger().info("Hourly tax collection: $" + decimalFormat.format(totalCollected));
        }
    }
    
    public boolean isTaxExempt(UUID playerId) {
        return taxExemptions.containsKey(playerId);
    }
    
    public boolean isVipPlayer(UUID playerId) {
        // This would integrate with your permission system
        return plugin.getServer().getPlayer(playerId).hasPermission("economy.vip");
    }
    
    public void setTaxExempt(UUID playerId, boolean exempt) {
        if (exempt) {
            taxExemptions.put(playerId, 0.0);
        } else {
            taxExemptions.remove(playerId);
        }
    }
    
    public void setTaxRate(TaxType taxType, double rate) {
        switch (taxType) {
            case SELL: this.sellTax = rate; break;
            case BUY: this.buyTax = rate; break;
            case TRANSFER: this.transferTax = rate; break;
            case TRANSACTION: this.transactionTax = rate; break;
            case WEALTH: this.defaultTaxRate = rate; break;
            case ADMIN_TAKE: this.defaultTaxRate = rate; break;
        }
    }
    
    public double getTaxRate(TaxType taxType) {
        switch (taxType) {
            case SELL: return sellTax;
            case BUY: return buyTax;
            case TRANSFER: return transferTax;
            case TRANSACTION: return transactionTax;
            case WEALTH: return defaultTaxRate;
            case ADMIN_TAKE: return defaultTaxRate;
            default: return defaultTaxRate;
        }
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public double getTotalTaxesCollected() {
        // This would integrate with your tax accounting system
        return 0.0;
    }
    
    public Map<String, Double> getTaxStatistics() {
        Map<String, Double> stats = new HashMap<>();
        stats.put("sell_tax_rate", sellTax);
        stats.put("buy_tax_rate", buyTax);
        stats.put("transfer_tax_rate", transferTax);
        stats.put("transaction_tax_rate", transactionTax);
        stats.put("wealth_tax_rate", defaultTaxRate);
        stats.put("total_collected", getTotalTaxesCollected());
        stats.put("exempt_players", (double) taxExemptions.size());
        return stats;
    }
    
    public void resetTaxExemptions() {
        taxExemptions.clear();
    }
    
    public enum TaxType {
        SELL("Sell Tax"),
        BUY("Buy Tax"),
        TRANSFER("Transfer Tax"),
        TRANSACTION("Transaction Tax"),
        WEALTH("Wealth Tax"),
        ADMIN_TAKE("Admin Tax");
        
        private final String displayName;
        
        TaxType(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
}
