package com.economy.plugin.config;

import com.economy.plugin.EconomyPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.ConfigurationSection;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class ConfigManager {
    
    private final EconomyPlugin plugin;
    private FileConfiguration config;
    private final File configFile;
    
    // Cached configuration values
    private Map<String, Object> cachedValues;
    private long lastConfigUpdate;
    
    public ConfigManager(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.configFile = new File(plugin.getDataFolder(), "config.yml");
        this.cachedValues = new ConcurrentHashMap<>();
        this.lastConfigUpdate = 0;
        
        loadConfig();
        validateConfig();
    }
    
    public void loadConfig() {
        if (!configFile.exists()) {
            plugin.saveResource("config.yml", false);
        }
        
        try {
            config = YamlConfiguration.loadConfiguration(configFile);
            
            // Validate and fix configuration
            validateConfig();
            
            // Update cache
            updateCache();
            
            plugin.getLogger().info("Configuration loaded successfully!");
            
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load configuration!", e);
        }
    }
    
    public void saveConfig() {
        try {
            config.save(configFile);
            lastConfigUpdate = System.currentTimeMillis();
            plugin.getLogger().info("Configuration saved successfully!");
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save configuration!", e);
        }
    }
    
    public void reloadConfig() {
        loadConfig();
    }
    
    private void validateConfig() {
        // Validate economy settings
        if (!config.contains("economy.starting_balance")) {
            config.set("economy.starting_balance", 1000.0);
        }
        
        if (!config.contains("economy.currency.symbol")) {
            config.set("economy.currency.symbol", "$");
        }
        
        // Validate tax settings
        if (!config.contains("tax.enabled")) {
            config.set("tax.enabled", true);
        }
        
        // Validate shop settings
        if (!config.contains("shop.enabled")) {
            config.set("shop.enabled", true);
        }
        
        // Ensure all required sections exist
        createMissingSections();
        
        // Validate numeric values
        validateNumericValues();
    }
    
    private void createMissingSections() {
        String[] requiredSections = {
            "economy", "tax", "shop", "auction_house", "bank", "lottery",
            "clans", "achievements", "marketplace", "stock_market", "investments",
            "logging", "gui", "messages", "integrations", "performance", "security"
        };
        
        for (String section : requiredSections) {
            if (!config.contains(section)) {
                config.createSection(section);
            }
        }
    }
    
    private void validateNumericValues() {
        // Validate economy values
        double startingBalance = config.getDouble("economy.starting_balance", 1000.0);
        if (startingBalance < 0) {
            config.set("economy.starting_balance", 1000.0);
        }
        
        double maxBalance = config.getDouble("economy.max_balance", 10000000.0);
        if (maxBalance < startingBalance) {
            config.set("economy.max_balance", 10000000.0);
        }
        
        // Validate tax rates
        validateTaxRate("tax.transaction_tax.rate", 0.02);
        validateTaxRate("tax.sell_tax.rate", 0.03);
        validateTaxRate("tax.buy_tax.rate", 0.02);
        validateTaxRate("tax.transfer_tax.rate", 0.05);
        validateTaxRate("tax.wealth_tax.rate", 0.01);
        validateTaxRate("shop.tax_rate", 0.05);
    }
    
    private void validateTaxRate(String path, double defaultValue) {
        double rate = config.getDouble(path, defaultValue);
        if (rate < 0 || rate > 1.0) {
            config.set(path, defaultValue);
        }
    }
    
    private void updateCache() {
        cachedValues.clear();
        
        // Cache frequently accessed values
        cachedValues.put("economy.starting_balance", config.getDouble("economy.starting_balance"));
        cachedValues.put("economy.currency.symbol", config.getString("economy.currency.symbol"));
        cachedValues.put("economy.max_balance", config.getDouble("economy.max_balance"));
        cachedValues.put("tax.enabled", config.getBoolean("tax.enabled"));
        cachedValues.put("shop.enabled", config.getBoolean("shop.enabled"));
        
        lastConfigUpdate = System.currentTimeMillis();
    }
    
    // ===== ECONOMY CONFIG =====
    
    public double getStartingBalance() {
        return getCachedDouble("economy.starting_balance", 1000.0);
    }
    
    public String getCurrencySymbol() {
        return getCachedString("economy.currency.symbol", "$");
    }
    
    public String getCurrencyNameSingular() {
        return config.getString("economy.currency.name_singular", "Dollar");
    }
    
    public String getCurrencyNamePlural() {
        return config.getString("economy.currency.name_plural", "Dollars");
    }
    
    public String getCurrencyFormat() {
        return config.getString("economy.currency.format", "#,##0.00");
    }
    
    public double getMaxBalance() {
        return getCachedDouble("economy.max_balance", 10000000.0);
    }
    
    public double getMinBalance() {
        return config.getDouble("economy.min_balance", -10000.0);
    }
    
    public boolean isAutoSaveEnabled() {
        return config.getBoolean("economy.auto_save.enabled", true);
    }
    
    public int getAutoSaveInterval() {
        return config.getInt("economy.auto_save.interval_minutes", 5) * 60 * 20; // Convert to ticks
    }
    
    // ===== TAX CONFIG =====
    
    public boolean isTaxEnabled() {
        return getCachedBoolean("tax.enabled", true);
    }
    
    public double getTransactionTaxRate() {
        return config.getDouble("tax.transaction_tax.rate", 0.02);
    }
    
    public double getSellTaxRate() {
        return config.getDouble("tax.sell_tax.rate", 0.03);
    }
    
    public double getBuyTaxRate() {
        return config.getDouble("tax.buy_tax.rate", 0.02);
    }
    
    public double getTransferTaxRate() {
        return config.getDouble("tax.transfer_tax.rate", 0.05);
    }
    
    public double getWealthTaxRate() {
        return config.getDouble("tax.wealth_tax.rate", 0.01);
    }
    
    public double getWealthTaxThreshold() {
        return config.getDouble("tax.wealth_tax.threshold", 10000.0);
    }
    
    public boolean isProgressiveTaxEnabled() {
        return config.getBoolean("tax.progressive_tax.enabled", false);
    }
    
    public Map<String, Double> getProgressiveTaxBrackets() {
        Map<String, Double> brackets = new HashMap<>();
        if (config.contains("tax.progressive_tax.brackets")) {
            ConfigurationSection bracketSection = config.getConfigurationSection("tax.progressive_tax.brackets");
            for (String key : bracketSection.getKeys(false)) {
                brackets.put(key, bracketSection.getDouble(key));
            }
        }
        return brackets;
    }
    
    public boolean areVipPlayersTaxExempt() {
        return config.getBoolean("tax.exemptions.vip_players", true);
    }
    
    public boolean areStaffMembersTaxExempt() {
        return config.getBoolean("tax.exemptions.staff_members", true);
    }
    
    public List<String> getCustomTaxExemptPlayers() {
        return config.getStringList("tax.exemptions.custom_exempt_players");
    }
    
    // ===== SHOP CONFIG =====
    
    public boolean isShopEnabled() {
        return getCachedBoolean("shop.enabled", true);
    }
    
    public double getShopTaxRate() {
        return config.getDouble("shop.tax_rate", 0.05);
    }
    
    public boolean isDynamicPricingEnabled() {
        return config.getBoolean("shop.dynamic_pricing.enabled", true);
    }
    
    public int getDynamicPricingInterval() {
        return config.getInt("shop.dynamic_pricing.update_interval_minutes", 10) * 60 * 20;
    }
    
    public double getPriceFluctuation() {
        return config.getDouble("shop.dynamic_pricing.price_fluctuation", 0.2);
    }
    
    public boolean areBulkDiscountsEnabled() {
        return config.getBoolean("shop.bulk_discounts.enabled", true);
    }
    
    public Map<String, Double> getBulkDiscountTiers() {
        Map<String, Double> tiers = new HashMap<>();
        if (config.contains("shop.bulk_discounts.tiers")) {
            ConfigurationSection tierSection = config.getConfigurationSection("shop.bulk_discounts.tiers");
            for (String key : tierSection.getKeys(false)) {
                tiers.put(key, tierSection.getDouble(key));
            }
        }
        return tiers;
    }
    
    public boolean arePlayerShopsEnabled() {
        return config.getBoolean("shop.player_shops.enabled", true);
    }
    
    public int getMaxShopsPerPlayer() {
        return config.getInt("shop.player_shops.max_shops_per_player", 3);
    }
    
    public int getMaxItemsPerShop() {
        return config.getInt("shop.player_shops.max_items_per_shop", 27);
    }
    
    public double getShopCreationFee() {
        return config.getDouble("shop.player_shops.shop_fee", 1000.0);
    }
    
    // ===== AUCTION HOUSE CONFIG =====
    
    public boolean isAuctionHouseEnabled() {
        return config.getBoolean("auction_house.enabled", false);
    }
    
    public int getMaxAuctionsPerPlayer() {
        return config.getInt("auction_house.max_auctions_per_player", 10);
    }
    
    public int getAuctionDuration() {
        return config.getInt("auction_house.auction_duration_hours", 24) * 60 * 60 * 20; // Convert to ticks
    }
    
    public double getAuctionListingFee() {
        return config.getDouble("auction_house.listing_fee", 50.0);
    }
    
    public double getAuctionSaleFee() {
        return config.getDouble("auction_house.sale_fee", 0.05);
    }
    
    // ===== BANK CONFIG =====
    
    public boolean isBankEnabled() {
        return config.getBoolean("bank.enabled", false);
    }
    
    public boolean isInterestEnabled() {
        return config.getBoolean("bank.interest.enabled", true);
    }
    
    public double getInterestRate() {
        return config.getDouble("bank.interest.rate", 0.001);
    }
    
    public double getMinInterestBalance() {
        return config.getDouble("bank.interest.min_balance", 1000.0);
    }
    
    public double getMaxDailyInterest() {
        return config.getDouble("bank.interest.max_interest", 1000.0);
    }
    
    public boolean areLoansEnabled() {
        return config.getBoolean("bank.loans.enabled", false);
    }
    
    public double getMaxLoanAmount() {
        return config.getDouble("bank.loans.max_loan_amount", 10000.0);
    }
    
    public double getLoanInterestRate() {
        return config.getDouble("bank.loans.interest_rate", 0.05);
    }
    
    // ===== LOTTERY CONFIG =====
    
    public boolean isLotteryEnabled() {
        return config.getBoolean("lottery.enabled", false);
    }
    
    public double getBasicLotteryTicketPrice() {
        return config.getDouble("lottery.basic.ticket_price", 100.0);
    }
    
    public int getLotteryDrawingInterval() {
        return config.getInt("lottery.basic.drawing_interval_hours", 6) * 60 * 60 * 20;
    }
    
    public int getMaxTicketsPerPlayer() {
        return config.getInt("lottery.basic.max_tickets_per_player", 10);
    }
    
    // ===== CLAN CONFIG =====
    
    public boolean areClansEnabled() {
        return config.getBoolean("clans.enabled", false);
    }
    
    public double getClanCreationCost() {
        return config.getDouble("clans.creation.cost", 5000.0);
    }
    
    public int getMinClanMembers() {
        return config.getInt("clans.creation.min_members", 2);
    }
    
    public int getMaxClanMembers() {
        return config.getInt("clans.creation.max_members", 20);
    }
    
    // ===== GUI CONFIG =====
    
    public boolean isScoreboardEnabled() {
        return config.getBoolean("gui.scoreboard.enabled", true);
    }
    
    public String getScoreboardTitle() {
        return config.getString("gui.scoreboard.title", "&6&lEconomy Stats");
    }
    
    public int getScoreboardUpdateInterval() {
        return config.getInt("gui.scoreboard.update_interval_seconds", 5) * 20;
    }
    
    public List<String> getScoreboardLines() {
        return config.getStringList("gui.scoreboard.lines");
    }
    
    public boolean isTabListEnabled() {
        return config.getBoolean("gui.tab_list.enabled", true);
    }
    
    public String getTabListHeader() {
        return config.getString("gui.tab_list.header", "&6&lEconomy Server");
    }
    
    public String getTabListFooter() {
        return config.getString("gui.tab_list.footer", "&7Online: {online} | Top: {top_player}");
    }
    
    public String getTabListFormat() {
        return config.getString("gui.tab_list.format", "[{balance_short}] {player_name}");
    }
    
    // ===== MESSAGE CONFIG =====
    
    public String getMessagePrefix() {
        return config.getString("messages.prefix", "&6[Economy] &r");
    }
    
    public String getSuccessColor() {
        return config.getString("messages.success_color", "&a");
    }
    
    public String getErrorColor() {
        return config.getString("messages.error_color", "&c");
    }
    
    public String getInfoColor() {
        return config.getString("messages.info_color", "&7");
    }
    
    public boolean areNotificationsEnabled() {
        return config.getBoolean("messages.notifications.enabled", true);
    }
    
    // ===== PERFORMANCE CONFIG =====
    
    public boolean isCachingEnabled() {
        return config.getBoolean("performance.cache.enabled", true);
    }
    
    public int getPlayerDataCacheTTL() {
        return config.getInt("performance.cache.player_data_ttl", 300);
    }
    
    public boolean isAsyncProcessingEnabled() {
        return config.getBoolean("performance.async.enabled", true);
    }
    
    public int getAsyncThreadPoolSize() {
        return config.getInt("performance.async.thread_pool_size", 4);
    }
    
    // ===== SECURITY CONFIG =====
    
    public boolean isAntiCheatEnabled() {
        return config.getBoolean("security.anti_cheat.enabled", true);
    }
    
    public int getMaxTransactionsPerMinute() {
        return config.getInt("security.anti_cheat.max_transactions_per_minute", 10);
    }
    
    public double getMaxAmountPerTransaction() {
        return config.getDouble("security.anti_cheat.max_amount_per_transaction", 1000000.0);
    }
    
    public boolean isAuditLogEnabled() {
        return config.getBoolean("security.audit_log.enabled", true);
    }
    
    // ===== UTILITY METHODS =====
    
    private boolean getCachedBoolean(String path, boolean defaultValue) {
        if (System.currentTimeMillis() - lastConfigUpdate > 60000) { // Cache expired after 1 minute
            updateCache();
        }
        return (Boolean) cachedValues.getOrDefault(path, defaultValue);
    }
    
    private double getCachedDouble(String path, double defaultValue) {
        if (System.currentTimeMillis() - lastConfigUpdate > 60000) { // Cache expired after 1 minute
            updateCache();
        }
        return (Double) cachedValues.getOrDefault(path, defaultValue);
    }
    
    private String getCachedString(String path, String defaultValue) {
        if (System.currentTimeMillis() - lastConfigUpdate > 60000) { // Cache expired after 1 minute
            updateCache();
        }
        return (String) cachedValues.getOrDefault(path, defaultValue);
    }
    
    public FileConfiguration getConfig() {
        return config;
    }
    
    public void set(String path, Object value) {
        config.set(path, value);
        updateCache();
    }
    
    public boolean contains(String path) {
        return config.contains(path);
    }
    
    public ConfigurationSection getConfigurationSection(String path) {
        return config.getConfigurationSection(path);
    }
    
    public List<String> getStringList(String path) {
        return config.getStringList(path);
    }
    
    public Map<String, Object> getConfigurationSummary() {
        Map<String, Object> summary = new HashMap<>();
        
        summary.put("economy_enabled", isShopEnabled());
        summary.put("tax_enabled", isTaxEnabled());
        summary.put("shop_enabled", isShopEnabled());
        summary.put("auction_house_enabled", isAuctionHouseEnabled());
        summary.put("bank_enabled", isBankEnabled());
        summary.put("lottery_enabled", isLotteryEnabled());
        summary.put("clans_enabled", areClansEnabled());
        summary.put("starting_balance", getStartingBalance());
        summary.put("currency_symbol", getCurrencySymbol());
        summary.put("transaction_tax_rate", getTransactionTaxRate());
        summary.put("shop_tax_rate", getShopTaxRate());
        
        return summary;
    }
    
    public void printConfigurationSummary() {
        Map<String, Object> summary = getConfigurationSummary();
        
        plugin.getLogger().info("=== Economy Configuration Summary ===");
        for (Map.Entry<String, Object> entry : summary.entrySet()) {
            plugin.getLogger().info(entry.getKey() + ": " + entry.getValue());
        }
        plugin.getLogger().info("=====================================");
    }
}