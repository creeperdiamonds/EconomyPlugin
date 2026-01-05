package com.economy.plugin.economy;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.config.ConfigManager;
import com.economy.plugin.storage.EconomyStorage;
import com.economy.plugin.logging.TransactionLogger;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PriceManager {
    
    private final EconomyPlugin plugin;
    private final DecimalFormat decimalFormat;
    
    // Price maps
    private final Map<Material, Double> buyPrices;  // Shop prices (higher)
    private final Map<Material, Double> sellPrices; // Market prices (lower)
    private final Map<Material, Double> marketPrices; // Dynamic market prices
    
    // Price multipliers
    private double shopMarkup;        // How much shop marks up items
    private double sellDiscount;     // How much discount players get
    private double priceFluctuation; // Market price fluctuation
    
    // Playtime tracking
    private final Map<UUID, Long> playerPlaytime;
    private FileConfiguration pricesConfig;
    private FileConfiguration sellPricesConfig;
    
    public PriceManager(EconomyPlugin plugin, ConfigManager config, EconomyStorage storage, TransactionLogger logger) {
        this.plugin = plugin;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        
        this.buyPrices = new HashMap<>();
        this.sellPrices = new HashMap<>();
        this.marketPrices = new HashMap<>();
        this.playerPlaytime = new ConcurrentHashMap<>();
        
        this.shopMarkup = 1.5;        // 50% markup in shop
        this.sellDiscount = 0.8;     // 20% discount when selling
        this.priceFluctuation = 0.2; // 20% market fluctuation
        
        // Load price configurations
        this.pricesConfig = loadConfigFile("prices.yml");
        this.sellPricesConfig = loadConfigFile("sellprices.yml");
        
        loadPrices();
        startPriceUpdater();
        startPlaytimeTracker();
    }
    
    private FileConfiguration loadConfigFile(String filename) {
        File configFile = new File(plugin.getDataFolder(), filename);
        if (!configFile.exists()) {
            plugin.saveResource(filename, false);
        }
        return YamlConfiguration.loadConfiguration(configFile);
    }
    
    private void loadPrices() {
        // Load base prices from prices.yml
        loadBasePrices();
        
        // Calculate shop prices (marked up)
        calculateShopPrices();
        
        // Load sell prices from sellprices.yml
        loadSellPrices();
        
        // Initialize market prices
        initializeMarketPrices();
        
        plugin.getLogger().info("Price system loaded with " + buyPrices.size() + " items");
        plugin.getLogger().info("Shop markup: " + (shopMarkup * 100 - 100) + "%");
        plugin.getLogger().info("Sell discount: " + (100 - sellDiscount * 100) + "%");
    }
    
    private void loadBasePrices() {
        // Load from prices.yml - these are the base reference prices
        if (pricesConfig.contains("prices")) {
            Map<String, Object> priceMap = pricesConfig.getConfigurationSection("prices").getValues(false);
            
            for (Map.Entry<String, Object> entry : priceMap.entrySet()) {
                try {
                    Material material = Material.valueOf(entry.getKey().toUpperCase());
                    double price = Double.parseDouble(entry.getValue().toString());
                    
                    // Store as base price
                    marketPrices.put(material, price);
                    
                } catch (Exception e) {
                    plugin.getLogger().warning("Invalid price entry: " + entry.getKey());
                }
            }
        }
    }
    
    private void loadSellPrices() {
        // Load from sellprices.yml - these are the market sell prices
        if (sellPricesConfig.contains("sell_prices")) {
            Map<String, Object> priceMap = sellPricesConfig.getConfigurationSection("sell_prices").getValues(false);
            
            for (Map.Entry<String, Object> entry : priceMap.entrySet()) {
                try {
                    Material material = Material.valueOf(entry.getKey().toUpperCase());
                    double price = Double.parseDouble(entry.getValue().toString());
                    
                    // Store as sell price
                    sellPrices.put(material, price);
                    
                } catch (Exception e) {
                    plugin.getLogger().warning("Invalid sell price entry: " + entry.getKey());
                }
            }
        }
        
        // If sellprices.yml is empty or missing, use calculated prices
        if (sellPrices.isEmpty()) {
            calculateSellPrices();
        }
    }
    
    private void calculateShopPrices() {
        // Shop prices are marked up from base prices
        for (Map.Entry<Material, Double> entry : marketPrices.entrySet()) {
            double basePrice = entry.getValue();
            double shopPrice = basePrice * shopMarkup;
            buyPrices.put(entry.getKey(), shopPrice);
        }
    }
    
    private void calculateSellPrices() {
        // Sell prices are discounted from base prices
        for (Map.Entry<Material, Double> entry : marketPrices.entrySet()) {
            double basePrice = entry.getValue();
            double sellPrice = basePrice * sellDiscount;
            sellPrices.put(entry.getKey(), sellPrice);
        }
    }
    
    private void initializeMarketPrices() {
        // Market prices start at base prices and fluctuate
        for (Map.Entry<Material, Double> entry : marketPrices.entrySet()) {
            // Add some random fluctuation to start
            double fluctuation = 1.0 + (Math.random() - 0.5) * priceFluctuation;
            marketPrices.put(entry.getKey(), entry.getValue() * fluctuation);
        }
    }
    
    private void startPriceUpdater() {
        // Update market prices every 10 minutes based on player activity
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::updateMarketPrices, 
            20L * 60 * 10, 20L * 60 * 10);
    }
    
    private void startPlaytimeTracker() {
        // Update playtime every minute
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::updatePlaytime, 
            20L * 60, 20L * 60);
    }
    
    private void updatePlaytime() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            long currentPlaytime = playerPlaytime.getOrDefault(playerId, 0L);
            playerPlaytime.put(playerId, currentPlaytime + 20L * 60); // Add 1 minute
        }
    }
    
    private void updateMarketPrices() {
        // Simulate market price fluctuations based on supply/demand
        for (Material material : marketPrices.keySet()) {
            double currentPrice = marketPrices.get(material);
            
            // Random fluctuation
            double change = 1.0 + (Math.random() - 0.5) * priceFluctuation * 0.1; // 2% max change per update
            
            // Bias towards base price (mean reversion)
            double basePrice = buyPrices.get(material) / shopMarkup;
            double meanReversion = 0.05; // 5% pull towards base price
            
            double newPrice = currentPrice * change;
            newPrice = newPrice + (basePrice - newPrice) * meanReversion;
            
            // Ensure prices stay within reasonable bounds
            double minPrice = basePrice * 0.5;
            double maxPrice = basePrice * 2.0;
            newPrice = Math.max(minPrice, Math.min(maxPrice, newPrice));
            
            marketPrices.put(material, newPrice);
        }
    }
    
    // ===== BUY PRICES (SHOP) =====
    
    public double getBuyPrice(Material material) {
        return buyPrices.getOrDefault(material, 0.0);
    }
    
    public double getBuyPrice(Material material, int amount) {
        double basePrice = getBuyPrice(material);
        return calculateBulkPrice(basePrice, amount, true);
    }
    
    public boolean isBuyable(Material material) {
        return buyPrices.containsKey(material) && buyPrices.get(material) > 0;
    }
    
    // ===== SELL PRICES (MARKET) =====
    
    public double getSellPrice(Material material) {
        return sellPrices.getOrDefault(material, 0.0);
    }
    
    public double getSellPrice(Material material, int amount) {
        double basePrice = getSellPrice(material);
        return calculateBulkPrice(basePrice, amount, false);
    }
    
    public boolean isSellable(Material material) {
        return sellPrices.containsKey(material) && sellPrices.get(material) > 0;
    }
    
    public boolean hasBuyPrice(Material material) {
        return buyPrices.containsKey(material) && buyPrices.get(material) > 0;
    }
    
    public boolean hasSellPrice(Material material) {
        return sellPrices.containsKey(material) && sellPrices.get(material) > 0;
    }
    
    public void setBuyPrice(Material material, double price) {
        buyPrices.put(material, price);
    }
    
    public void setSellPrice(Material material, double price) {
        sellPrices.put(material, price);
    }
    
    public void savePrices() {
        // Save buy prices to prices.yml
        try {
            FileConfiguration pricesConfig = new YamlConfiguration();
            pricesConfig.set("prices", new HashMap<>());
            
            for (Map.Entry<Material, Double> entry : buyPrices.entrySet()) {
                pricesConfig.set("prices." + entry.getKey().name(), entry.getValue());
            }
            
            pricesConfig.save(new File(plugin.getDataFolder(), "prices.yml"));
            
        } catch (Exception e) {
            plugin.getLogger().severe("Error saving prices: " + e.getMessage());
        }
        
        // Save sell prices to sellprices.yml
        try {
            FileConfiguration sellPricesConfig = new YamlConfiguration();
            sellPricesConfig.set("sell_prices", new HashMap<>());
            
            for (Map.Entry<Material, Double> entry : sellPrices.entrySet()) {
                sellPricesConfig.set("sell_prices." + entry.getKey().name(), entry.getValue());
            }
            
            sellPricesConfig.save(new File(plugin.getDataFolder(), "sellprices.yml"));
            
        } catch (Exception e) {
            plugin.getLogger().severe("Error saving sell prices: " + e.getMessage());
        }
        
        plugin.getLogger().info("Prices saved successfully!");
    }
    
    // ===== MARKET PRICES (DYNAMIC) =====
    
    public double getMarketPrice(Material material) {
        return marketPrices.getOrDefault(material, 0.0);
    }
    
    public double getMarketPrice(Material material, int amount) {
        double basePrice = getMarketPrice(material);
        return calculateBulkPrice(basePrice, amount, false);
    }
    
    // ===== PRICE CALCULATIONS =====
    
    private double calculateBulkPrice(double basePrice, int amount, boolean isBuying) {
        if (amount <= 1) {
            return basePrice * amount;
        }
        
        // Bulk discounts for buying
        if (isBuying) {
            double discount = 0.0;
            if (amount >= 64) discount = 0.15;      // 15% off for 64+
            else if (amount >= 32) discount = 0.10;  // 10% off for 32+
            else if (amount >= 10) discount = 0.05;   // 5% off for 10+
            
            return basePrice * amount * (1.0 - discount);
        } else {
            // No bulk discounts for selling
            return basePrice * amount;
        }
    }
    
    // ===== PLAYTIME TRACKING =====
    
    public long getPlayerPlaytime(UUID playerId) {
        return playerPlaytime.getOrDefault(playerId, 0L);
    }
    
    public long getPlayerPlaytime(Player player) {
        return getPlayerPlaytime(player.getUniqueId());
    }
    
    public String formatPlaytime(long ticks) {
        long seconds = ticks / 20;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours % 24, minutes % 60);
        } else if (hours > 0) {
            return String.format("%dh %dm", hours, minutes % 60);
        } else if (minutes > 0) {
            return String.format("%dm %ds", minutes, seconds % 60);
        } else {
            return String.format("%ds", seconds);
        }
    }
    
    public String getPlaytimeFormatted(Player player) {
        return formatPlaytime(getPlayerPlaytime(player));
    }
    
    public String getPlaytimeFormatted(UUID playerId) {
        return formatPlaytime(getPlayerPlaytime(playerId));
    }
    
    public String getPlaytimeShort(Player player) {
        long ticks = getPlayerPlaytime(player);
        long hours = ticks / (20L * 60 * 60);
        
        if (hours >= 24) {
            long days = hours / 24;
            return String.format("%dd", days);
        } else if (hours >= 1) {
            return String.format("%dh", hours);
        } else {
            long minutes = ticks / (20L * 60);
            return String.format("%dm", minutes);
        }
    }
    
    // ===== PRICE COMPARISON =====
    
    public double getPriceDifference(Material material) {
        double buyPrice = getBuyPrice(material);
        double sellPrice = getSellPrice(material);
        return buyPrice - sellPrice;
    }
    
    public double getProfitMargin(Material material) {
        double buyPrice = getBuyPrice(material);
        double sellPrice = getSellPrice(material);
        if (buyPrice <= 0) return 0.0;
        return ((sellPrice - buyPrice) / buyPrice) * 100;
    }
    
    public String getPriceComparison(Material material) {
        double buyPrice = getBuyPrice(material);
        double sellPrice = getSellPrice(material);
        
        if (buyPrice <= 0 || sellPrice <= 0) {
            return "Not available";
        }
        
        double margin = getProfitMargin(material);
        
        return "Buy: $" + decimalFormat.format(buyPrice) + 
               " | Sell: $" + decimalFormat.format(sellPrice) + 
               " | Margin: " + decimalFormat.format(margin) + "%";
    }
    
    // ===== DYNAMIC PRICING =====
    
    public void updateMarketPrice(Material material, double newPrice) {
        if (marketPrices.containsKey(material)) {
            double oldPrice = marketPrices.get(material);
            marketPrices.put(material, newPrice);
            
            // Update sell prices based on new market price
            double newSellPrice = newPrice * sellDiscount;
            sellPrices.put(material, newSellPrice);
            
            plugin.getLogger().info("Updated market price for " + material + ": $" + 
                               decimalFormat.format(oldPrice) + " → $" + decimalFormat.format(newPrice));
        }
    }
    
    public void adjustMarketPrice(Material material, double percentage) {
        double currentPrice = getMarketPrice(material);
        double newPrice = currentPrice * (1.0 + percentage);
        updateMarketPrice(material, newPrice);
    }
    
    // ===== PRICE ANALYSIS =====
    
    public Map<Material, Double> getMostProfitableItems(int limit) {
        Map<Material, Double> profits = new HashMap<>();
        
        for (Material material : buyPrices.keySet()) {
            if (isSellable(material)) {
                profits.put(material, getProfitMargin(material));
            }
        }
        
        return profits.entrySet().stream()
                .sorted((e1, e2) -> Double.compare(e2.getValue(), e1.getValue()))
                .limit(limit)
                .collect(HashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), HashMap::putAll);
    }
    
    public Map<Material, Double> getHighestVolumeItems(int limit) {
        // This would integrate with transaction history to calculate volume
        // For now, return items with highest price difference
        Map<Material, Double> volumes = new HashMap<>();
        
        for (Material material : buyPrices.keySet()) {
            if (isSellable(material)) {
                volumes.put(material, getPriceDifference(material));
            }
        }
        
        return volumes.entrySet().stream()
                .sorted((e1, e2) -> Double.compare(e2.getValue(), e1.getValue()))
                .limit(limit)
                .collect(HashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), HashMap::putAll);
    }
    
    // ===== UTILITY METHODS =====
    
    public Map<Material, Double> getAllBuyPrices() {
        return new HashMap<>(buyPrices);
    }
    
    public Map<Material, Double> getAllSellPrices() {
        return new HashMap<>(sellPrices);
    }
    
    public Map<Material, Double> getAllMarketPrices() {
        return new HashMap<>(marketPrices);
    }
    
    public boolean hasPrice(Material material) {
        return buyPrices.containsKey(material) || sellPrices.containsKey(material);
    }
    
    public String formatPrice(double price) {
        return "$" + decimalFormat.format(price);
    }
    
    public String formatPriceComparison(Material material) {
        if (!hasPrice(material)) {
            return "Not available";
        }
        
        double buyPrice = getBuyPrice(material);
        double sellPrice = getSellPrice(material);
        
        StringBuilder sb = new StringBuilder();
        sb.append("Buy: ").append(formatPrice(buyPrice));
        
        if (sellPrice > 0) {
            sb.append(" | Sell: ").append(formatPrice(sellPrice));
            double profit = sellPrice - buyPrice;
            if (profit > 0) {
                sb.append(" | Profit: ").append(formatPrice(profit));
            } else {
                sb.append(" | Loss: ").append(formatPrice(-profit));
            }
        }
        
        return sb.toString();
    }
    
    // ===== CONFIGURATION =====
    
    public void setShopMarkup(double markup) {
        this.shopMarkup = markup;
        calculateShopPrices();
        plugin.getLogger().info("Shop markup updated to " + (markup * 100 - 100) + "%");
    }
    
    public void setSellDiscount(double discount) {
        this.sellDiscount = discount;
        calculateSellPrices();
        plugin.getLogger().info("Sell discount updated to " + (100 - discount * 100) + "%");
    }
    
    public void setPriceFluctuation(double fluctuation) {
        this.priceFluctuation = fluctuation;
        plugin.getLogger().info("Price fluctuation updated to " + (fluctuation * 100) + "%");
    }
    
    public double getShopMarkup() {
        return shopMarkup;
    }
    
    public double getSellDiscount() {
        return sellDiscount;
    }
    
    public double getPriceFluctuation() {
        return priceFluctuation;
    }
    
    // ===== STATISTICS =====
    
    public Map<String, Object> getPriceStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        stats.put("total_items", buyPrices.size());
        stats.put("shop_markup", shopMarkup);
        stats.put("sell_discount", sellDiscount);
        stats.put("price_fluctuation", priceFluctuation);
        stats.put("avg_buy_price", buyPrices.values().stream().mapToDouble(Double::doubleValue).average());
        stats.put("avg_sell_price", sellPrices.values().stream().mapToDouble(Double::doubleValue).average());
        stats.put("avg_market_price", marketPrices.values().stream().mapToDouble(Double::doubleValue).average());
        
        return stats;
    }
    
    public void printPriceStatistics() {
        Map<String, Object> stats = getPriceStatistics();
        
        plugin.getLogger().info("=== Price System Statistics ===");
        for (Map.Entry<String, Object> entry : stats.entrySet()) {
            plugin.getLogger().info(entry.getKey() + ": " + entry.getValue());
        }
        plugin.getLogger().info("==============================");
    }
    
    // ===== CONFIG RELOAD =====
    
    public void reloadPrices() {
        // Reload configuration files
        File pricesFile = new File(plugin.getDataFolder(), "prices.yml");
        File sellPricesFile = new File(plugin.getDataFolder(), "sellprices.yml");
        
        this.pricesConfig = YamlConfiguration.loadConfiguration(pricesFile);
        this.sellPricesConfig = YamlConfiguration.loadConfiguration(sellPricesFile);
        
        // Recalculate prices
        loadPrices();
        
        plugin.getLogger().info("Price configurations reloaded successfully!");
    }
}