package com.economy.plugin.economy;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.storage.EconomyStorage;
import com.economy.plugin.logging.TransactionLogger;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ShopSystem {
    
    private final EconomyPlugin plugin;
    private final EconomyStorage storage;
    private final TransactionLogger logger;
    private final DecimalFormat decimalFormat;
    private final Map<String, ShopItem> shopItems;
    private final Map<UUID, PlayerShop> playerShops;
    private final Map<UUID, ShoppingCart> shoppingCarts;
    
    // Shop configuration
    private boolean enabled;
    private boolean allowPlayerShops;
    private double shopTaxRate;
    private int maxPlayerShops;
    private int maxShopItems;
    private boolean dynamicPricing;
    private boolean bulkDiscounts;
    
    public ShopSystem(EconomyPlugin plugin, EconomyStorage storage, TransactionLogger logger) {
        this.plugin = plugin;
        this.storage = storage;
        this.logger = logger;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        this.shopItems = new ConcurrentHashMap<>();
        this.playerShops = new ConcurrentHashMap<>();
        this.shoppingCarts = new ConcurrentHashMap<>();
        
        loadDefaultConfig();
        loadDefaultShopItems();
        startDynamicPricing();
    }
    
    private void loadDefaultConfig() {
        this.enabled = true;
        this.allowPlayerShops = true;
        this.shopTaxRate = 0.05; // 5% shop tax
        this.maxPlayerShops = 3;
        this.maxShopItems = 27;
        this.dynamicPricing = true;
        this.bulkDiscounts = true;
    }
    
    private void loadDefaultShopItems() {
        // Basic building blocks
        addShopItem(new ShopItem(Material.STONE, 1.0, 2.0, "Basic building block"));
        addShopItem(new ShopItem(Material.COBBLESTONE, 0.8, 1.5, "Common building material"));
        addShopItem(new ShopItem(Material.OAK_PLANKS, 2.0, 4.0, "Wood planks"));
        addShopItem(new ShopItem(Material.GLASS, 3.0, 6.0, "Transparent block"));
        
        // Tools
        addShopItem(new ShopItem(Material.WOODEN_PICKAXE, 5.0, 10.0, "Basic pickaxe"));
        addShopItem(new ShopItem(Material.STONE_PICKAXE, 15.0, 30.0, "Stone pickaxe"));
        addShopItem(new ShopItem(Material.IRON_PICKAXE, 50.0, 100.0, "Iron pickaxe"));
        addShopItem(new ShopItem(Material.DIAMOND_PICKAXE, 300.0, 600.0, "Diamond pickaxe"));
        
        // Food
        addShopItem(new ShopItem(Material.BREAD, 8.0, 16.0, "Basic food"));
        addShopItem(new ShopItem(Material.COOKED_BEEF, 20.0, 40.0, "Restores hunger"));
        addShopItem(new ShopItem(Material.GOLDEN_APPLE, 500.0, 1000.0, "Rare food item"));
        
        // Rare items
        addShopItem(new ShopItem(Material.DIAMOND, 500.0, 1000.0, "Precious gem"));
        addShopItem(new ShopItem(Material.EMERALD, 800.0, 1600.0, "Trading gem"));
        addShopItem(new ShopItem(Material.GOLD_INGOT, 1500.0, 3000.0, "Ultimate material"));
        
        // Redstone
        addShopItem(new ShopItem(Material.REDSTONE_WIRE, 20.0, 40.0, "Redstone dust"));
        addShopItem(new ShopItem(Material.REDSTONE_TORCH, 25.0, 50.0, "Redstone torch"));
        addShopItem(new ShopItem(Material.REPEATER, 30.0, 60.0, "Redstone repeater"));
    }
    
    private void startDynamicPricing() {
        if (!dynamicPricing) return;
        
        // Update prices every 10 minutes based on demand
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::updateDynamicPrices, 
            20L * 60 * 10, 20L * 60 * 10);
    }
    
    private void updateDynamicPrices() {
        for (ShopItem item : shopItems.values()) {
            // Simple supply/demand pricing
            double demandFactor = calculateDemandFactor(item);
            double newBuyPrice = item.getBaseBuyPrice() * demandFactor;
            double newSellPrice = item.getBaseSellPrice() * demandFactor;
            
            // Limit price fluctuations
            newBuyPrice = Math.max(item.getBaseBuyPrice() * 0.5, Math.min(item.getBaseBuyPrice() * 2.0, newBuyPrice));
            newSellPrice = Math.max(item.getBaseSellPrice() * 0.5, Math.min(item.getBaseSellPrice() * 2.0, newSellPrice));
            
            item.setCurrentBuyPrice(newBuyPrice);
            item.setCurrentSellPrice(newSellPrice);
        }
    }
    
    private double calculateDemandFactor(ShopItem item) {
        // This would integrate with your transaction history
        // For now, return a simple random factor
        return 0.8 + (Math.random() * 0.4); // 0.8 to 1.2
    }
    
    public boolean buyItem(Player player, Material material, int amount) {
        if (!enabled) {
            player.sendMessage("§cShop is currently disabled!");
            return false;
        }
        
        ShopItem shopItem = shopItems.get(material.name());
        if (shopItem == null) {
            player.sendMessage("§cThis item is not available in the shop!");
            return false;
        }
        
        double totalPrice = calculateBulkPrice(shopItem.getCurrentBuyPrice(), amount);
        
        if (!storage.hasEnough(player.getUniqueId(), totalPrice)) {
            player.sendMessage("§cYou don't have enough money! Need: §6$" + decimalFormat.format(totalPrice));
            return false;
        }
        
        // Check inventory space
        if (!hasInventorySpace(player, material, amount)) {
            player.sendMessage("§cYou don't have enough inventory space!");
            return false;
        }
        
        // Process transaction
        if (storage.withdraw(player.getUniqueId(), totalPrice)) {
            // Apply shop tax
            double tax = totalPrice * shopTaxRate;
            addToServerRevenue(tax);
            
            // Give items to player
            ItemStack itemStack = new ItemStack(material, amount);
            player.getInventory().addItem(itemStack);
            
            // Log transaction
            logger.logBuy(player.getUniqueId(), player.getName(), totalPrice, material.name());
            
            // Update demand
            updateDemand(material, amount);
            
            player.sendMessage("§aPurchased §6" + amount + " " + formatMaterialName(material) + 
                             " §afor §6$" + decimalFormat.format(totalPrice));
            
            if (tax > 0) {
                player.sendMessage("§7(Shop tax: §6$" + decimalFormat.format(tax) + "§7)");
            }
            
            return true;
        }
        
        return false;
    }
    
    public boolean sellItem(Player player, Material material, int amount) {
        if (!enabled) {
            player.sendMessage("§cShop is currently disabled!");
            return false;
        }
        
        ShopItem shopItem = shopItems.get(material.name());
        if (shopItem == null) {
            player.sendMessage("§cThis item cannot be sold to the shop!");
            return false;
        }
        
        // Check if player has enough items
        int playerAmount = countItem(player, material);
        if (playerAmount < amount) {
            player.sendMessage("§cYou don't have enough " + formatMaterialName(material) + 
                             "! You have §6" + playerAmount + "§c, need §6" + amount);
            return false;
        }
        
        double totalValue = calculateBulkPrice(shopItem.getCurrentSellPrice(), amount);
        
        // Process transaction
        storage.deposit(player.getUniqueId(), totalValue);
        
        // Remove items from player
        removeItems(player, material, amount);
        
        // Log transaction
        logger.logSell(player.getUniqueId(), player.getName(), totalValue, material.name());
        
        // Update demand
        updateDemand(material, -amount);
        
        player.sendMessage("§aSold §6" + amount + " " + formatMaterialName(material) + 
                         " §afor §6$" + decimalFormat.format(totalValue));
        
        return true;
    }
    
    private double calculateBulkPrice(double basePrice, int amount) {
        if (!bulkDiscounts || amount <= 1) {
            return basePrice * amount;
        }
        
        // Bulk discount: 5% off for 10+, 10% off for 32+, 15% off for 64+
        double discount = 0.0;
        if (amount >= 64) discount = 0.15;
        else if (amount >= 32) discount = 0.10;
        else if (amount >= 10) discount = 0.05;
        
        return basePrice * amount * (1.0 - discount);
    }
    
    private boolean hasInventorySpace(Player player, Material material, int amount) {
        ItemStack testItem = new ItemStack(material, amount);
        return player.getInventory().addItem(testItem).isEmpty();
    }
    
    private int countItem(Player player, Material material) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                count += item.getAmount();
            }
        }
        return count;
    }
    
    private void removeItems(Player player, Material material, int amount) {
        int remaining = amount;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material && remaining > 0) {
                int stackAmount = item.getAmount();
                if (stackAmount <= remaining) {
                    player.getInventory().removeItem(item);
                    remaining -= stackAmount;
                } else {
                    item.setAmount(stackAmount - remaining);
                    remaining = 0;
                }
            }
        }
    }
    
    private void updateDemand(Material material, int amount) {
        ShopItem item = shopItems.get(material.name());
        if (item != null) {
            item.addDemand(amount);
        }
    }
    
    private void addToServerRevenue(double amount) {
        // This would integrate with your server revenue system
        plugin.getLogger().info("Shop revenue: $" + decimalFormat.format(amount));
    }
    
    private String formatMaterialName(Material material) {
        String name = material.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();
        
        for (String word : words) {
            if (formatted.length() > 0) {
                formatted.append(" ");
            }
            formatted.append(word.substring(0, 1).toUpperCase() + word.substring(1));
        }
        
        return formatted.toString();
    }
    
    public void addShopItem(ShopItem item) {
        shopItems.put(item.getMaterial().name(), item);
    }
    
    public void removeShopItem(Material material) {
        shopItems.remove(material.name());
    }
    
    public ShopItem getShopItem(Material material) {
        return shopItems.get(material.name());
    }
    
    public Map<String, ShopItem> getAllShopItems() {
        return new HashMap<>(shopItems);
    }
    
    public void createPlayerShop(Player player, String shopName) {
        if (!allowPlayerShops) {
            player.sendMessage("§cPlayer shops are disabled!");
            return;
        }
        
        UUID playerId = player.getUniqueId();
        if (playerShops.containsKey(playerId)) {
            player.sendMessage("§cYou already have a shop!");
            return;
        }
        
        if (playerShops.size() >= maxPlayerShops) {
            player.sendMessage("§cMaximum number of player shops reached!");
            return;
        }
        
        PlayerShop shop = new PlayerShop(playerId, shopName);
        playerShops.put(playerId, shop);
        
        player.sendMessage("§aCreated player shop: §6" + shopName);
    }
    
    public PlayerShop getPlayerShop(UUID playerId) {
        return playerShops.get(playerId);
    }
    
    public ShoppingCart getShoppingCart(UUID playerId) {
        return shoppingCarts.computeIfAbsent(playerId, id -> new ShoppingCart());
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public Map<String, Double> getShopStatistics() {
        Map<String, Double> stats = new HashMap<>();
        stats.put("total_items", (double) shopItems.size());
        stats.put("player_shops", (double) playerShops.size());
        stats.put("shop_tax_rate", shopTaxRate);
        stats.put("dynamic_pricing", dynamicPricing ? 1.0 : 0.0);
        stats.put("bulk_discounts", bulkDiscounts ? 1.0 : 0.0);
        return stats;
    }
    
    public static class ShopItem {
        private final Material material;
        private final String description;
        private final double baseBuyPrice;
        private final double baseSellPrice;
        private double currentBuyPrice;
        private double currentSellPrice;
        private int demand;
        
        public ShopItem(Material material, double buyPrice, double sellPrice, String description) {
            this.material = material;
            this.baseBuyPrice = buyPrice;
            this.baseSellPrice = sellPrice;
            this.currentBuyPrice = buyPrice;
            this.currentSellPrice = sellPrice;
            this.description = description;
            this.demand = 0;
        }
        
        public Material getMaterial() { return material; }
        public String getDescription() { return description; }
        public double getBaseBuyPrice() { return baseBuyPrice; }
        public double getBaseSellPrice() { return baseSellPrice; }
        public double getCurrentBuyPrice() { return currentBuyPrice; }
        public double getCurrentSellPrice() { return currentSellPrice; }
        public int getDemand() { return demand; }
        
        public void setCurrentBuyPrice(double price) { this.currentBuyPrice = price; }
        public void setCurrentSellPrice(double price) { this.currentSellPrice = price; }
        public void addDemand(int amount) { this.demand += amount; }
    }
    
    public static class PlayerShop {
        private final UUID ownerId;
        private final String shopName;
        private final Map<Material, Double> items;
        private final long createdAt;
        
        public PlayerShop(UUID ownerId, String shopName) {
            this.ownerId = ownerId;
            this.shopName = shopName;
            this.items = new HashMap<>();
            this.createdAt = System.currentTimeMillis();
        }
        
        public UUID getOwnerId() { return ownerId; }
        public String getShopName() { return shopName; }
        public Map<Material, Double> getItems() { return items; }
        public long getCreatedAt() { return createdAt; }
        
        public void addItem(Material material, double price) {
            items.put(material, price);
        }
        
        public void removeItem(Material material) {
            items.remove(material);
        }
        
        public double getPrice(Material material) {
            return items.getOrDefault(material, 0.0);
        }
    }
    
    public static class ShoppingCart {
        private final Map<Material, Integer> items;
        private double totalPrice;
        
        public ShoppingCart() {
            this.items = new HashMap<>();
            this.totalPrice = 0.0;
        }
        
        public void addItem(Material material, int amount, double price) {
            items.put(material, items.getOrDefault(material, 0) + amount);
            totalPrice += price * amount;
        }
        
        public void removeItem(Material material, int amount) {
            int current = items.getOrDefault(material, 0);
            if (current <= amount) {
                items.remove(material);
            } else {
                items.put(material, current - amount);
            }
        }
        
        public void clear() {
            items.clear();
            totalPrice = 0.0;
        }
        
        public Map<Material, Integer> getItems() { return items; }
        public double getTotalPrice() { return totalPrice; }
        public int getItemCount() { return items.values().stream().mapToInt(Integer::intValue).sum(); }
    }
}
