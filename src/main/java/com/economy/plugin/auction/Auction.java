package com.economy.plugin.auction;

import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.Player;

import java.util.UUID;

public class Auction {
    private final String id;
    private final UUID sellerId;
    private final String sellerName;
    private final ItemStack item;
    private final double startingBid;
    private final double buyNowPrice;
    private final long endTime;
    private final long createdTime;
    
    private UUID currentBidderId;
    private String currentBidderName;
    private double currentBid;
    private boolean isActive;
    
    public Auction(String id, UUID sellerId, String sellerName, ItemStack item, 
                double startingBid, double buyNowPrice, long durationHours) {
        this.id = id;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.item = item.clone();
        this.startingBid = startingBid;
        this.currentBid = startingBid;
        this.buyNowPrice = buyNowPrice;
        this.createdTime = System.currentTimeMillis();
        this.endTime = createdTime + (durationHours * 60 * 60 * 1000);
        this.isActive = true;
    }
    
    // Getters
    public String getId() { return id; }
    public UUID getSellerId() { return sellerId; }
    public String getSellerName() { return sellerName; }
    public ItemStack getItem() { return item.clone(); }
    public double getStartingBid() { return startingBid; }
    public double getCurrentBid() { return currentBid; }
    public double getBuyNowPrice() { return buyNowPrice; }
    public long getEndTime() { return endTime; }
    public long getCreatedTime() { return createdTime; }
    public UUID getCurrentBidderId() { return currentBidderId; }
    public String getCurrentBidderName() { return currentBidderName; }
    public boolean isActive() { return isActive; }
    public long getTimeRemaining() { return Math.max(0, endTime - System.currentTimeMillis()); }
    
    // Setters
    public void setCurrentBid(UUID bidderId, String bidderName, double amount) {
        this.currentBidderId = bidderId;
        this.currentBidderName = bidderName;
        this.currentBid = amount;
    }
    
    public void setActive(boolean active) {
        this.isActive = active;
    }
    
    // Utility methods
    public boolean hasBid() {
        return currentBidderId != null;
    }
    
    public boolean hasBuyNow() {
        return buyNowPrice > 0;
    }
    
    public boolean isExpired() {
        return System.currentTimeMillis() > endTime;
    }
    
    public String getTimeRemainingFormatted() {
        long remaining = getTimeRemaining();
        if (remaining <= 0) return "Ended";
        
        long hours = remaining / (1000 * 60 * 60);
        long minutes = (remaining % (1000 * 60 * 60)) / (1000 * 60);
        long seconds = (remaining % (1000 * 60)) / 1000;
        
        if (hours > 0) {
            return String.format("%dh %dm %ds", hours, minutes, seconds);
        } else if (minutes > 0) {
            return String.format("%dm %ds", minutes, seconds);
        } else {
            return String.format("%ds", seconds);
        }
    }
    
    public boolean canBid(Player player, double amount) {
        if (!isActive) return false;
        if (isExpired()) return false;
        if (player.getUniqueId().equals(sellerId)) return false;
        if (amount <= currentBid) return false;
        return true;
    }
    
    public boolean canBuyNow(Player player) {
        if (!hasBuyNow()) return false;
        if (!isActive) return false;
        if (isExpired()) return false;
        if (player.getUniqueId().equals(sellerId)) return false;
        return true;
    }
}
