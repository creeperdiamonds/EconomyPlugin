package com.economy.plugin.orders;

import com.economy.plugin.EconomyPlugin;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Manages player orders
 */
public class OrderManager {
    
    private final EconomyPlugin plugin;
    private final Map<String, Order> orders;
    private final File ordersFile;
    private final DecimalFormat decimalFormat;
    private long orderExpiryTime;
    private int maxOrdersPerPlayer;
    private double minOrderPrice;
    
    public OrderManager(EconomyPlugin plugin) {
        this.plugin = plugin;
        this.orders = new ConcurrentHashMap<>();
        this.ordersFile = new File(plugin.getDataFolder(), "orders.yml");
        this.decimalFormat = new DecimalFormat("#,##0.00");
        loadConfig();
        loadOrders();
    }
    
    private void loadConfig() {
        FileConfiguration config = plugin.getConfig();
        ConfigurationSection orderSection = config.getConfigurationSection("orders");
        
        if (orderSection != null) {
            this.orderExpiryTime = orderSection.getLong("expiry_hours", 24) * 60 * 60 * 1000; // Convert to milliseconds
            this.maxOrdersPerPlayer = orderSection.getInt("max_orders_per_player", 5);
            this.minOrderPrice = orderSection.getDouble("min_order_price", 10.0);
        } else {
            this.orderExpiryTime = 24 * 60 * 60 * 1000; // 24 hours
            this.maxOrdersPerPlayer = 5;
            this.minOrderPrice = 10.0;
        }
    }
    
    /**
     * Create a new order
     */
    public String createOrder(Player player, Material item, int amount, double pricePerItem, String notes) {
        // Validate inputs
        if (amount <= 0 || amount > 64) {
            player.sendMessage("§cAmount must be between 1 and 64!");
            return null;
        }
        
        if (pricePerItem < minOrderPrice) {
            player.sendMessage("§cPrice per item must be at least §6$" + decimalFormat.format(minOrderPrice) + "§c!");
            return null;
        }
        
        double totalPrice = pricePerItem * amount;
        
        // Check if player has enough money
        if (!plugin.getEconomyManager().getEconomy().has(player, totalPrice)) {
            player.sendMessage("§cYou don't have enough money! Need: §6$" + decimalFormat.format(totalPrice) + 
                             "§c, you have: §6$" + decimalFormat.format(plugin.getEconomyManager().getEconomy().getBalance(player)));
            return null;
        }
        
        // Check player's order limit
        long activeOrders = getPlayerActiveOrders(player.getUniqueId()).size();
        if (activeOrders >= maxOrdersPerPlayer) {
            player.sendMessage("§cYou have reached the maximum number of active orders (" + maxOrdersPerPlayer + ")!");
            return null;
        }
        
        // Generate unique order ID
        String orderId = generateOrderId();
        
        // Create and store order
        Order order = new Order(orderId, player.getUniqueId(), player.getName(), item, amount, pricePerItem, notes);
        orders.put(orderId, order);
        
        // Hold the money
        plugin.getEconomyManager().getEconomy().withdrawPlayer(player, totalPrice);
        
        // Save orders
        saveOrders();
        
        player.sendMessage("§aOrder created successfully!");
        player.sendMessage("§7Order ID: §6" + orderId);
        player.sendMessage("§7Item: §6" + amount + " " + formatMaterialName(item));
        player.sendMessage("§7Total Price: §6$" + decimalFormat.format(totalPrice));
        player.sendMessage("§7Money held until order is filled or cancelled.");
        
        return orderId;
    }
    
    /**
     * Fill an order
     */
    public boolean fillOrder(Player filler, String orderId) {
        Order order = orders.get(orderId);
        
        if (order == null) {
            filler.sendMessage("§cOrder not found!");
            return false;
        }
        
        if (order.getStatus() != Order.OrderStatus.PENDING) {
            filler.sendMessage("§cThis order is no longer available!");
            return false;
        }
        
        // Check if filler is the requester
        if (order.getRequesterUuid().equals(filler.getUniqueId())) {
            filler.sendMessage("§cYou cannot fill your own order!");
            return false;
        }
        
        // Check if filler has the required items
        ItemStack requiredItem = order.getItemStack();
        if (!filler.getInventory().containsAtLeast(requiredItem, requiredItem.getAmount())) {
            filler.sendMessage("§cYou don't have enough items to fill this order!");
            filler.sendMessage("§7Need: §6" + requiredItem.getAmount() + " " + formatMaterialName(requiredItem.getType()));
            return false;
        }
        
        // Check if order is expired
        if (System.currentTimeMillis() - order.getTimestamp() > orderExpiryTime) {
            order.setStatus(Order.OrderStatus.EXPIRED);
            refundOrder(order);
            filler.sendMessage("§cThis order has expired!");
            return false;
        }
        
        try {
            // Remove items from filler
            filler.getInventory().removeItem(requiredItem);
            
            // Give money to filler
            plugin.getEconomyManager().getEconomy().depositPlayer(filler, order.getTotalPrice());
            
            // Give items to requester (if online)
            Player requester = plugin.getServer().getPlayer(order.getRequesterUuid());
            if (requester != null) {
                Map<Integer, ItemStack> remaining = requester.getInventory().addItem(requiredItem);
                if (remaining.isEmpty()) {
                    requester.sendMessage("§aYour order has been filled!");
                    requester.sendMessage("§7Received: §6" + requiredItem.getAmount() + " " + formatMaterialName(requiredItem.getType()));
                } else {
                    // If requester has no space, drop items at their location
                    requester.getWorld().dropItemNaturally(requester.getLocation(), requiredItem);
                    requester.sendMessage("§aYour order has been filled! Items dropped on the ground (inventory full).");
                }
            } else {
                // If requester is offline, store items for later
                storeOfflineItems(order.getRequesterUuid(), requiredItem);
            }
            
            // Update order status
            order.setStatus(Order.OrderStatus.FILLED);
            order.setFiller(filler.getUniqueId(), filler.getName());
            
            // Save orders
            saveOrders();
            
            // Notify filler
            filler.sendMessage("§aOrder filled successfully!");
            filler.sendMessage("§7Received: §6$" + decimalFormat.format(order.getTotalPrice()));
            filler.sendMessage("§7Order ID: §6" + orderId);
            
            return true;
            
        } catch (Exception e) {
            plugin.getLogger().severe("Error filling order " + orderId + ": " + e.getMessage());
            filler.sendMessage("§cAn error occurred while filling the order. Please contact an administrator.");
            return false;
        }
    }
    
    /**
     * Cancel an order
     */
    public boolean cancelOrder(Player player, String orderId) {
        Order order = orders.get(orderId);
        
        if (order == null) {
            player.sendMessage("§cOrder not found!");
            return false;
        }
        
        // Only the requester can cancel their own order
        if (!order.getRequesterUuid().equals(player.getUniqueId()) && !player.hasPermission("economy.orders.admin")) {
            player.sendMessage("§cYou can only cancel your own orders!");
            return false;
        }
        
        if (order.getStatus() != Order.OrderStatus.PENDING) {
            player.sendMessage("§cThis order cannot be cancelled!");
            return false;
        }
        
        // Refund the money
        refundOrder(order);
        
        // Update order status
        order.setStatus(Order.OrderStatus.CANCELLED);
        
        // Save orders
        saveOrders();
        
        player.sendMessage("§aOrder cancelled successfully!");
        player.sendMessage("§7Refunded: §6$" + decimalFormat.format(order.getTotalPrice()));
        
        return true;
    }
    
    /**
     * Get all active orders
     */
    public List<Order> getActiveOrders() {
        return orders.values().stream()
                .filter(order -> order.getStatus() == Order.OrderStatus.PENDING)
                .filter(order -> System.currentTimeMillis() - order.getTimestamp() <= orderExpiryTime)
                .collect(Collectors.toList());
    }
    
    /**
     * Get player's active orders
     */
    public List<Order> getPlayerActiveOrders(UUID playerUuid) {
        return orders.values().stream()
                .filter(order -> order.getRequesterUuid().equals(playerUuid))
                .filter(order -> order.getStatus() == Order.OrderStatus.PENDING)
                .collect(Collectors.toList());
    }
    
    /**
     * Get order by ID
     */
    public Order getOrder(String orderId) {
        return orders.get(orderId);
    }
    
    /**
     * Clean up expired orders
     */
    public void cleanupExpiredOrders() {
        long currentTime = System.currentTimeMillis();
        List<Order> expiredOrders = orders.values().stream()
                .filter(order -> order.getStatus() == Order.OrderStatus.PENDING)
                .filter(order -> currentTime - order.getTimestamp() > orderExpiryTime)
                .collect(Collectors.toList());
        
        for (Order order : expiredOrders) {
            order.setStatus(Order.OrderStatus.EXPIRED);
            refundOrder(order);
        }
        
        if (!expiredOrders.isEmpty()) {
            saveOrders();
            plugin.getLogger().info("Cleaned up " + expiredOrders.size() + " expired orders");
        }
    }
    
    /**
     * Refund money for cancelled/expired orders
     */
    private void refundOrder(Order order) {
        Player requester = plugin.getServer().getPlayer(order.getRequesterUuid());
        if (requester != null) {
            plugin.getEconomyManager().getEconomy().depositPlayer(requester, order.getTotalPrice());
            requester.sendMessage("§aYou have been refunded §6$" + decimalFormat.format(order.getTotalPrice()) + " §afor order " + order.getOrderId());
        }
        // Note: For offline players, the refund will be processed when they come online
    }
    
    /**
     * Store items for offline players (simplified - would need proper implementation)
     */
    private void storeOfflineItems(UUID playerUuid, ItemStack item) {
        // This would need a proper offline inventory system
        // For now, we'll just log it
        plugin.getLogger().info("Items for offline player " + playerUuid + " need to be stored: " + item);
    }
    
    /**
     * Generate unique order ID
     */
    private String generateOrderId() {
        return "ORD-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 1000);
    }
    
    /**
     * Format material name
     */
    private String formatMaterialName(Material material) {
        return material.name().toLowerCase().replace("_", " ");
    }
    
    /**
     * Load orders from file
     */
    private void loadOrders() {
        if (!ordersFile.exists()) {
            return;
        }
        
        try {
            FileConfiguration config = YamlConfiguration.loadConfiguration(ordersFile);
            ConfigurationSection ordersSection = config.getConfigurationSection("orders");
            
            if (ordersSection != null) {
                for (String orderId : ordersSection.getKeys(false)) {
                    Map<String, Object> orderData = ordersSection.getConfigurationSection(orderId).getValues(false);
                    Order order = Order.deserialize(orderData);
                    orders.put(orderId, order);
                }
            }
            
            plugin.getLogger().info("Loaded " + orders.size() + " orders");
            
        } catch (Exception e) {
            plugin.getLogger().severe("Error loading orders: " + e.getMessage());
        }
        
        // Clean up expired orders on startup
        cleanupExpiredOrders();
    }
    
    /**
     * Save orders to file
     */
    private void saveOrders() {
        try {
            FileConfiguration config = new YamlConfiguration();
            ConfigurationSection ordersSection = config.createSection("orders");
            
            for (Order order : orders.values()) {
                ordersSection.createSection(order.getOrderId(), order.serialize());
            }
            
            config.save(ordersFile);
            
        } catch (Exception e) {
            plugin.getLogger().severe("Error saving orders: " + e.getMessage());
        }
    }
    
    // Getters
    public int getMaxOrdersPerPlayer() { return maxOrdersPerPlayer; }
    public double getMinOrderPrice() { return minOrderPrice; }
}
