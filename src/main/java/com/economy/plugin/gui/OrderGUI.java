package com.economy.plugin.gui;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.orders.Order;
import com.economy.plugin.orders.OrderManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.DecimalFormat;
import java.util.List;

/**
 * GUI for viewing and filling orders
 */
public class OrderGUI {
    
    public static final String BROWSER_TITLE = "§6§lOrder Browser";
    public static final String DETAILS_TITLE_PREFIX = "§6§lOrder Details: ";
    
    private final EconomyPlugin plugin;
    private final OrderManager orderManager;
    private final DecimalFormat decimalFormat;
    
    public OrderGUI(EconomyPlugin plugin, OrderManager orderManager) {
        this.plugin = plugin;
        this.orderManager = orderManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
    }
    
    public OrderManager getOrderManager() {
        return orderManager;
    }
    
    /**
     * Open the order browser GUI
     */
    public void openOrderBrowser(Player player) {
        List<Order> activeOrders = orderManager.getActiveOrders();
        
        // Calculate inventory size (multiples of 9)
        int size = Math.min(54, Math.max(9, ((activeOrders.size() + 8) / 9) * 9));
        
        Inventory inventory = Bukkit.createInventory(null, size, BROWSER_TITLE);
        
        // Add border
        ItemStack border = createItem(Material.GRAY_STAINED_GLASS_PANE, "§r", "");
        for (int i = 0; i < size; i++) {
            if (i < 9 || i >= size - 9 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }
        
        // Add order items
        int slot = 10; // Start after border
        for (Order order : activeOrders) {
            if (slot >= size - 10) break; // Don't overwrite bottom border
            
            ItemStack orderItem = createOrderItem(order);
            inventory.setItem(slot, orderItem);
            slot++;
            
            // Skip border slots
            if (slot % 9 == 8) slot += 2;
        }
        
        // Add info items
        inventory.setItem(4, createInfoItem(activeOrders.size()));
        
        player.openInventory(inventory);
    }
    
    /**
     * Open a specific order details GUI
     */
    public void openOrderDetails(Player player, Order order) {
        Inventory inventory = Bukkit.createInventory(null, 54, DETAILS_TITLE_PREFIX + order.getOrderId());
        
        // Add border
        ItemStack border = createItem(Material.GRAY_STAINED_GLASS_PANE, "§r", "");
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }
        
        // Order information
        inventory.setItem(4, createOrderInfoItem(order));
        
        // Item preview
        inventory.setItem(13, order.getItemStack());
        
        // Action buttons
        if (order.getStatus() == Order.OrderStatus.PENDING && 
            !order.getRequesterUuid().equals(player.getUniqueId())) {
            inventory.setItem(29, createFillButton(order));
        }
        
        if (order.getRequesterUuid().equals(player.getUniqueId()) && 
            order.getStatus() == Order.OrderStatus.PENDING) {
            inventory.setItem(33, createCancelButton(order));
        }
        
        // Status indicator
        inventory.setItem(49, createStatusItem(order.getStatus()));
        
        player.openInventory(inventory);
    }
    
    /**
     * Create order item for browser
     */
    private ItemStack createOrderItem(Order order) {
        ItemStack item = new ItemStack(order.getItem());
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            String timeAgo = getTimeAgo(order.getTimestamp());
            
            meta.setDisplayName("§6" + order.getAmount() + " " + formatMaterialName(order.getItem()));
            
            List<String> lore = new java.util.ArrayList<>();
            lore.add("§7Order ID: §f" + order.getOrderId());
            lore.add("§7Requester: §f" + order.getRequesterName());
            lore.add("§7Price per item: §a$" + decimalFormat.format(order.getPricePerItem()));
            lore.add("§7Total price: §a$" + decimalFormat.format(order.getTotalPrice()));
            lore.add("§7Posted: §f" + timeAgo);
            
            if (order.getNotes() != null && !order.getNotes().isEmpty()) {
                lore.add("§7Notes: §f" + order.getNotes());
            }
            
            lore.add("");
            lore.add("§eClick to view details");
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    /**
     * Create info item showing order count
     */
    private ItemStack createInfoItem(int orderCount) {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§6§lOrder Information");
            
            List<String> lore = new java.util.ArrayList<>();
            lore.add("§7Active Orders: §a" + orderCount);
            lore.add("§7Max per player: §f" + orderManager.getMaxOrdersPerPlayer());
            lore.add("§7Min order price: §f$" + decimalFormat.format(orderManager.getMinOrderPrice()));
            lore.add("");
            lore.add("§eClick orders to view details");
            lore.add("§eFill orders to earn money!");
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    /**
     * Create detailed order info item
     */
    private ItemStack createOrderInfoItem(Order order) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§6§lOrder Information");
            
            List<String> lore = new java.util.ArrayList<>();
            lore.add("§7Order ID: §f" + order.getOrderId());
            lore.add("§7Status: " + order.getStatus().getDisplay());
            lore.add("§7Requester: §f" + order.getRequesterName());
            lore.add("§7Item: §f" + order.getAmount() + " " + formatMaterialName(order.getItem()));
            lore.add("§7Price per item: §a$" + decimalFormat.format(order.getPricePerItem()));
            lore.add("§7Total price: §a$" + decimalFormat.format(order.getTotalPrice()));
            lore.add("§7Posted: §f" + getTimeAgo(order.getTimestamp()));
            
            if (order.getFillerName() != null) {
                lore.add("§7Filled by: §f" + order.getFillerName());
            }
            
            if (order.getNotes() != null && !order.getNotes().isEmpty()) {
                lore.add("§7Notes: §f" + order.getNotes());
            }
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    /**
     * Create fill button
     */
    private ItemStack createFillButton(Order order) {
        ItemStack item = new ItemStack(Material.GREEN_WOOL);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§a§lFill Order");
            
            List<String> lore = new java.util.ArrayList<>();
            lore.add("§7Fill this order to earn:");
            lore.add("§a$" + decimalFormat.format(order.getTotalPrice()));
            lore.add("");
            lore.add("§7You need: §f" + order.getAmount() + " " + formatMaterialName(order.getItem()));
            lore.add("");
            lore.add("§eClick to fill this order");
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    /**
     * Create cancel button
     */
    private ItemStack createCancelButton(Order order) {
        ItemStack item = new ItemStack(Material.RED_WOOL);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§c§lCancel Order");
            
            List<String> lore = new java.util.ArrayList<>();
            lore.add("§7Cancel this order to get:");
            lore.add("§a$" + decimalFormat.format(order.getTotalPrice()) + " §7refund");
            lore.add("");
            lore.add("§cClick to cancel this order");
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    /**
     * Create status indicator item
     */
    private ItemStack createStatusItem(Order.OrderStatus status) {
        Material material;
        String color;
        
        switch (status) {
            case PENDING:
                material = Material.YELLOW_WOOL;
                color = "§e";
                break;
            case FILLED:
                material = Material.GREEN_WOOL;
                color = "§a";
                break;
            case CANCELLED:
                material = Material.RED_WOOL;
                color = "§c";
                break;
            case EXPIRED:
                material = Material.GRAY_WOOL;
                color = "§7";
                break;
            default:
                material = Material.WHITE_WOOL;
                color = "§f";
        }
        
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName(color + "§lStatus: " + status.getDisplay());
            
            List<String> lore = new java.util.ArrayList<>();
            lore.add("§7" + status.getDescription());
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    /**
     * Create a simple item with name and lore
     */
    private ItemStack createItem(Material material, String name, String lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName(name);
            if (!lore.isEmpty()) {
                meta.setLore(java.util.Arrays.asList(lore.split("\n")));
            }
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    /**
     * Format material name
     */
    private String formatMaterialName(Material material) {
        return material.name().toLowerCase().replace("_", " ");
    }
    
    /**
     * Get time ago string
     */
    private String getTimeAgo(long timestamp) {
        long diff = System.currentTimeMillis() - timestamp;
        
        if (diff < 60000) { // Less than 1 minute
            return "Just now";
        } else if (diff < 3600000) { // Less than 1 hour
            long minutes = diff / 60000;
            return minutes + " minute" + (minutes == 1 ? "" : "s") + " ago";
        } else if (diff < 86400000) { // Less than 1 day
            long hours = diff / 3600000;
            return hours + " hour" + (hours == 1 ? "" : "s") + " ago";
        } else {
            long days = diff / 86400000;
            return days + " day" + (days == 1 ? "" : "s") + " ago";
        }
    }
}
