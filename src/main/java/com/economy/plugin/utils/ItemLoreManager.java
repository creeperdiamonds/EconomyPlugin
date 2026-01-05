package com.economy.plugin.utils;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.PriceManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class ItemLoreManager {
    
    private final EconomyPlugin plugin;
    private final PriceManager priceManager;
    private final DecimalFormat decimalFormat;
    private boolean enabled;
    private boolean showSellPrice;
    private boolean showBuyPrice;
    private String priceFormat;
    private String sellColor;
    private String buyColor;
    
    public ItemLoreManager(EconomyPlugin plugin, PriceManager priceManager) {
        this.plugin = plugin;
        this.priceManager = priceManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        this.enabled = true;
        this.showSellPrice = true;
        this.showBuyPrice = true;
        this.priceFormat = "${price}";
        this.sellColor = "§a";
        this.buyColor = "§6";
        
        loadConfig();
    }
    
    private void loadConfig() {
        // Load configuration from plugin config
        this.enabled = plugin.getConfig().getBoolean("item_lore.enabled", true);
        this.showSellPrice = plugin.getConfig().getBoolean("item_lore.show_sell_price", true);
        this.showBuyPrice = plugin.getConfig().getBoolean("item_lore.show_buy_price", true);
        this.priceFormat = plugin.getConfig().getString("item_lore.price_format", "${price}");
        this.sellColor = plugin.getConfig().getString("item_lore.sell_color", "§a");
        this.buyColor = plugin.getConfig().getString("item_lore.buy_color", "§6");
    }
    
    /**
     * Checks if item already has price lore
     */
    private boolean hasPriceLore(ItemMeta meta) {
        if (!meta.hasLore()) {
            return false;
        }
        
        List<String> lore = meta.getLore();
        for (String line : lore) {
            // Check for price indicators
            if (line.contains("(Sell Price)") || line.contains("(Buy Price)") || 
                line.contains("Profit:") || line.contains("Loss:")) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Removes existing price lore from item
     */
    private ItemStack removePriceLore(ItemStack item) {
        if (!enabled || item == null || item.getType() == Material.AIR) {
            return item;
        }
        
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore()) {
            return item;
        }
        
        List<String> lore = meta.getLore();
        List<String> newLore = new ArrayList<>();
        
        for (String line : lore) {
            // Keep lines that are not price lore
            if (!line.contains("(Sell Price)") && !line.contains("(Buy Price)") && 
                !line.contains("Profit:") && !line.contains("Loss:")) {
                newLore.add(line);
            }
        }
        
        if (newLore.isEmpty()) {
            meta.setLore(null);
        } else {
            meta.setLore(newLore);
        }
        
        item.setItemMeta(meta);
        return item;
    }
    
    /**
     * Adds price information to item lore (prevents duplicates)
     */
    public ItemStack addPriceLore(ItemStack item) {
        if (!enabled || item == null || item.getType() == Material.AIR) {
            return item;
        }
        
        ItemStack newItem = item.clone();
        ItemMeta meta = newItem.getItemMeta();
        
        if (meta == null) {
            return newItem;
        }
        
        // Remove existing price lore first to prevent duplicates
        if (hasPriceLore(meta)) {
            newItem = removePriceLore(newItem);
            meta = newItem.getItemMeta();
            if (meta == null) {
                return newItem;
            }
        }
        
        List<String> lore = new ArrayList<>();
        
        // Add existing lore if it exists
        if (meta.hasLore()) {
            lore.addAll(meta.getLore());
        }
        
        // Add price information
        Material material = newItem.getType();
        
        if (showSellPrice && priceManager.isSellable(material)) {
            double sellPrice = priceManager.getSellPrice(material);
            String formattedSellPrice = formatPrice(sellPrice, sellColor);
            lore.add(formattedSellPrice + " §7(Sell Price)");
        }
        
        if (showBuyPrice && priceManager.hasBuyPrice(material)) {
            double buyPrice = priceManager.getBuyPrice(material);
            String formattedBuyPrice = formatPrice(buyPrice, buyColor);
            lore.add(formattedBuyPrice + " §7(Buy Price)");
        }
        
        // Add profit/loss information if both prices are available
        if (showSellPrice && showBuyPrice && 
            priceManager.isSellable(material) && priceManager.hasBuyPrice(material)) {
            double sellPrice = priceManager.getSellPrice(material);
            double buyPrice = priceManager.getBuyPrice(material);
            double profit = sellPrice - buyPrice;
            
            if (profit > 0) {
                lore.add("§aProfit: §6+" + decimalFormat.format(profit));
            } else if (profit < 0) {
                lore.add("§cLoss: §6" + decimalFormat.format(profit));
            }
        }
        
        meta.setLore(lore);
        newItem.setItemMeta(meta);
        
        return newItem;
    }
    
    /**
     * Updates price lore for all items in player's inventory
     */
    public void updateInventoryPriceLore(Player player) {
        if (!enabled) return;
        
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() != Material.AIR) {
                ItemStack updatedItem = addPriceLore(item);
                if (!updatedItem.equals(item)) {
                    // Replace item in inventory
                    int slot = player.getInventory().first(item);
                    if (slot != -1) {
                        player.getInventory().setItem(slot, updatedItem);
                    }
                }
            }
        }
        
        player.sendMessage("§aPrice lore updated for all items in inventory!");
    }
    
    /**
     * Adds price lore to items when they are given to a player
     */
    public void addItemWithPriceLore(Player player, ItemStack item) {
        if (!enabled) {
            player.getInventory().addItem(item);
            return;
        }
        
        ItemStack itemWithLore = addPriceLore(item);
        player.getInventory().addItem(itemWithLore);
    }
    
    /**
     * Formats price according to configuration
     */
    private String formatPrice(double price, String color) {
        String formattedPrice = decimalFormat.format(price);
        String result = priceFormat.replace("${price}", formattedPrice);
        return color + result;
    }
    
    /**
     * Gets price information for an item as a string
     */
    public String getPriceInfo(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return "§cNo price information available";
        }
        
        Material material = item.getType();
        StringBuilder info = new StringBuilder();
        
        if (showSellPrice && priceManager.isSellable(material)) {
            double sellPrice = priceManager.getSellPrice(material);
            info.append("§aSell: ").append(formatPrice(sellPrice, sellColor));
        }
        
        if (showBuyPrice && priceManager.hasBuyPrice(material)) {
            double buyPrice = priceManager.getBuyPrice(material);
            if (info.length() > 0) info.append(" §7| ");
            info.append("§6Buy: ").append(formatPrice(buyPrice, buyColor));
        }
        
        if (info.length() == 0) {
            return "§cThis item is not available in the shop";
        }
        
        return info.toString();
    }
    
    /**
     * Toggles price lore feature
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        plugin.getConfig().set("item_lore.enabled", enabled);
        plugin.saveConfig();
    }
    
    /**
     * Reloads configuration
     */
    public void reloadConfig() {
        loadConfig();
    }
    
    // Getters
    public boolean isEnabled() {
        return enabled;
    }
    
    public boolean isShowSellPrice() {
        return showSellPrice;
    }
    
    public boolean isShowBuyPrice() {
        return showBuyPrice;
    }
    
    public String getPriceFormat() {
        return priceFormat;
    }
    
    public String getSellColor() {
        return sellColor;
    }
    
    public String getBuyColor() {
        return buyColor;
    }
    
    // Setters
    public void setShowSellPrice(boolean showSellPrice) {
        this.showSellPrice = showSellPrice;
        plugin.getConfig().set("item_lore.show_sell_price", showSellPrice);
        plugin.saveConfig();
    }
    
    public void setShowBuyPrice(boolean showBuyPrice) {
        this.showBuyPrice = showBuyPrice;
        plugin.getConfig().set("item_lore.show_buy_price", showBuyPrice);
        plugin.saveConfig();
    }
    
    public void setPriceFormat(String priceFormat) {
        this.priceFormat = priceFormat;
        plugin.getConfig().set("item_lore.price_format", priceFormat);
        plugin.saveConfig();
    }
    
    public void setSellColor(String sellColor) {
        this.sellColor = sellColor;
        plugin.getConfig().set("item_lore.sell_color", sellColor);
        plugin.saveConfig();
    }
    
    public void setBuyColor(String buyColor) {
        this.buyColor = buyColor;
        plugin.getConfig().set("item_lore.buy_color", buyColor);
        plugin.saveConfig();
    }
}