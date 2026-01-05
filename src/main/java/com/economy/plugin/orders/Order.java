package com.economy.plugin.orders;

import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Represents a player order
 */
public class Order {
    
    private final String orderId;
    private final UUID requesterUuid;
    private final String requesterName;
    private final Material item;
    private final int amount;
    private final double pricePerItem;
    private final double totalPrice;
    private long timestamp;
    private OrderStatus status;
    private UUID fillerUuid;
    private String fillerName;
    private String notes;
    
    public Order(String orderId, UUID requesterUuid, String requesterName, Material item, int amount, double pricePerItem, String notes) {
        this.orderId = orderId;
        this.requesterUuid = requesterUuid;
        this.requesterName = requesterName;
        this.item = item;
        this.amount = amount;
        this.pricePerItem = pricePerItem;
        this.totalPrice = pricePerItem * amount;
        this.timestamp = System.currentTimeMillis();
        this.status = OrderStatus.PENDING;
        this.notes = notes;
    }
    
    // Getters
    public String getOrderId() { return orderId; }
    public UUID getRequesterUuid() { return requesterUuid; }
    public String getRequesterName() { return requesterName; }
    public Material getItem() { return item; }
    public int getAmount() { return amount; }
    public double getPricePerItem() { return pricePerItem; }
    public double getTotalPrice() { return totalPrice; }
    public long getTimestamp() { return timestamp; }
    public OrderStatus getStatus() { return status; }
    public UUID getFillerUuid() { return fillerUuid; }
    public String getFillerName() { return fillerName; }
    public String getNotes() { return notes; }
    
    // Setters
    public void setStatus(OrderStatus status) { this.status = status; }
    public void setFiller(UUID fillerUuid, String fillerName) {
        this.fillerUuid = fillerUuid;
        this.fillerName = fillerName;
    }
    
    public ItemStack getItemStack() {
        return new ItemStack(item, amount);
    }
    
    public Map<String, Object> serialize() {
        Map<String, Object> data = new HashMap<>();
        data.put("orderId", orderId);
        data.put("requesterUuid", requesterUuid.toString());
        data.put("requesterName", requesterName);
        data.put("item", item.name());
        data.put("amount", amount);
        data.put("pricePerItem", pricePerItem);
        data.put("totalPrice", totalPrice);
        data.put("timestamp", timestamp);
        data.put("status", status.name());
        data.put("notes", notes);
        
        if (fillerUuid != null) {
            data.put("fillerUuid", fillerUuid.toString());
            data.put("fillerName", fillerName);
        }
        
        return data;
    }
    
    public static Order deserialize(Map<String, Object> data) {
        String orderId = (String) data.get("orderId");
        UUID requesterUuid = UUID.fromString((String) data.get("requesterUuid"));
        String requesterName = (String) data.get("requesterName");
        Material item = Material.valueOf((String) data.get("item"));
        int amount = (Integer) data.get("amount");
        double pricePerItem = ((Number) data.get("pricePerItem")).doubleValue();
        String notes = (String) data.getOrDefault("notes", "");
        
        Order order = new Order(orderId, requesterUuid, requesterName, item, amount, pricePerItem, notes);
        order.timestamp = ((Number) data.get("timestamp")).longValue();
        order.status = OrderStatus.valueOf((String) data.get("status"));
        
        if (data.containsKey("fillerUuid")) {
            order.fillerUuid = UUID.fromString((String) data.get("fillerUuid"));
            order.fillerName = (String) data.get("fillerName");
        }
        
        return order;
    }
    
    public enum OrderStatus {
        PENDING("§ePending", "Waiting for someone to fill this order"),
        FILLED("§aFilled", "Order has been completed"),
        CANCELLED("§cCancelled", "Order was cancelled"),
        EXPIRED("§7Expired", "Order expired");
        
        private final String display;
        private final String description;
        
        OrderStatus(String display, String description) {
            this.display = display;
            this.description = description;
        }
        
        public String getDisplay() { return display; }
        public String getDescription() { return description; }
    }
}
