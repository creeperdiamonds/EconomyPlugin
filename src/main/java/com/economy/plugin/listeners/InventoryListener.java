package com.economy.plugin.listeners;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.gui.OrderGUI;
import com.economy.plugin.gui.SellGUI;
import com.economy.plugin.orders.Order;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

public class InventoryListener implements Listener {
    
    private final SellGUI sellGUI;
    private final OrderGUI orderGUI;
    
    public InventoryListener(EconomyPlugin plugin, SellGUI sellGUI) {
        this.sellGUI = sellGUI;
        this.orderGUI = new OrderGUI(plugin, plugin.getOrderManager());
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        String inventoryTitle = event.getView().getTitle();
        
        // Handle SellGUI
        if (inventoryTitle.equals(sellGUI.getInventoryTitle())) {
            handleSellGUIClick(event, player);
            return;
        }
        
        // Handle OrderGUI
        if (inventoryTitle.equals(OrderGUI.BROWSER_TITLE) || inventoryTitle.startsWith(OrderGUI.DETAILS_TITLE_PREFIX)) {
            handleOrderGUIClick(event, player, inventoryTitle);
            return;
        }
    }
    
    /**
     * Handle SellGUI click events
     */
    private void handleSellGUIClick(InventoryClickEvent event, Player player) {
        int slot = event.getRawSlot();
        
        // Handle clicks in the main area (slots 0-44) - allow item movement
        if (slot >= 0 && slot < 45) {
            // Allow normal item movement in the main area
            return; // Don't cancel these events
        }
        
        // Handle clicks in the border area (slots 45-53) - block interaction
        if (slot >= 45 && slot < 54) {
            event.setCancelled(true);
            
            if (slot == 49) {
                // Sell button
                sellGUI.processSell(player, event.getInventory());
            } else if (slot == 53) {
                // Info button
                player.closeInventory();
                player.sendMessage("§eHow to use Sell GUI:");
                player.sendMessage("§71. Place items in the empty slots above");
                player.sendMessage("§72. Click the green emerald block to sell all items");
                player.sendMessage("§73. Non-sellable items will be returned to your inventory");
                player.sendMessage("§74. Use /worth to check item prices");
            }
            // Border items (45-48, 50-52) are just decorative - do nothing
        }
        
        // Block clicks outside the inventory
        if (slot == -999) {
            event.setCancelled(true);
        }
    }
    
    /**
     * Handle OrderGUI click events
     */
    private void handleOrderGUIClick(InventoryClickEvent event, Player player, String inventoryTitle) {
        int slot = event.getRawSlot();
        
        // Block all item movement in OrderGUI
        event.setCancelled(true);
        
        // Handle Order Browser clicks
        if (inventoryTitle.equals(OrderGUI.BROWSER_TITLE)) {
            handleOrderBrowserClick(event, player, slot);
        }
        // Handle Order Details clicks
        else if (inventoryTitle.startsWith(OrderGUI.DETAILS_TITLE_PREFIX)) {
            handleOrderDetailsClick(event, player, slot);
        }
        
        // Block clicks outside the inventory
        if (slot == -999) {
            event.setCancelled(true);
        }
    }
    
    /**
     * Handle clicks in the Order Browser GUI
     */
    private void handleOrderBrowserClick(InventoryClickEvent event, Player player, int slot) {
        // Only process clicks in the main area (not borders)
        if (slot < 9 || slot >= event.getInventory().getSize() - 9 || slot % 9 == 0 || slot % 9 == 8) {
            return; // Border click, do nothing
        }
        
        ItemStack clickedItem = event.getInventory().getItem(slot);
        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return; // Empty slot
        }
        
        // Extract order ID from item lore
        if (clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasLore()) {
            for (String line : clickedItem.getItemMeta().getLore()) {
                if (line.startsWith("§7Order ID: §f")) {
                    String orderId = line.substring("§7Order ID: §f".length());
                    Order order = orderGUI.getOrderManager().getOrder(orderId);
                    if (order != null) {
                        orderGUI.openOrderDetails(player, order);
                    }
                    break;
                }
            }
        }
    }
    
    /**
     * Handle clicks in the Order Details GUI
     */
    private void handleOrderDetailsClick(InventoryClickEvent event, Player player, int slot) {
        // Extract order ID from inventory title
        String orderId = event.getView().getTitle().substring(OrderGUI.DETAILS_TITLE_PREFIX.length());
        Order order = orderGUI.getOrderManager().getOrder(orderId);
        
        if (order == null) {
            player.sendMessage("§cOrder not found!");
            player.closeInventory();
            return;
        }
        
        switch (slot) {
            case 29: // Fill Order button
                if (order.getStatus() == Order.OrderStatus.PENDING && 
                    !order.getRequesterUuid().equals(player.getUniqueId())) {
                    orderGUI.getOrderManager().fillOrder(player, orderId);
                }
                break;
                
            case 33: // Cancel Order button
                if (order.getRequesterUuid().equals(player.getUniqueId()) && 
                    order.getStatus() == Order.OrderStatus.PENDING) {
                    orderGUI.getOrderManager().cancelOrder(player, orderId);
                }
                break;
                
            default:
                // All other slots are either borders or display items - do nothing
                break;
        }
    }
    
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getPlayer();
        String inventoryTitle = event.getView().getTitle();
        
        // Handle SellGUI close
        if (inventoryTitle.equals(sellGUI.getInventoryTitle())) {
            // Return all items from the main area (slots 0-44) to player's inventory
            for (int i = 0; i < 45; i++) {
                ItemStack item = event.getInventory().getItem(i);
                if (item != null && item.getType() != Material.AIR) {
                    player.getInventory().addItem(item);
                }
            }
        }
        
        // OrderGUI doesn't need special handling on close since items are not movable
    }
}
