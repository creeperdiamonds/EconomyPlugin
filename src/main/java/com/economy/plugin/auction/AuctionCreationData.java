package com.economy.plugin.auction;

import org.bukkit.inventory.ItemStack;

public class AuctionCreationData {
    private ItemStack item;
    private double startPrice;
    private double buyNowPrice;
    private long durationHours;
    private boolean startPriceSet;
    private boolean buyNowPriceSet;
    private boolean durationSet;
    
    public AuctionCreationData() {
        this.startPrice = 0.0;
        this.buyNowPrice = 0.0;
        this.durationHours = 24; // Default 24 hours
        this.startPriceSet = false;
        this.buyNowPriceSet = false;
        this.durationSet = false;
    }
    
    public ItemStack getItem() {
        return item;
    }
    
    public void setItem(ItemStack item) {
        this.item = item;
    }
    
    public double getStartPrice() {
        return startPrice;
    }
    
    public void setStartPrice(double startPrice) {
        this.startPrice = startPrice;
        this.startPriceSet = true;
    }
    
    public double getBuyNowPrice() {
        return buyNowPrice;
    }
    
    public void setBuyNowPrice(double buyNowPrice) {
        this.buyNowPrice = buyNowPrice;
        this.buyNowPriceSet = true;
    }
    
    public long getDurationHours() {
        return durationHours;
    }
    
    public void setDurationHours(long durationHours) {
        this.durationHours = durationHours;
        this.durationSet = true;
    }
    
    public boolean isStartPriceSet() {
        return startPriceSet;
    }
    
    public boolean isBuyNowPriceSet() {
        return buyNowPriceSet;
    }
    
    public boolean isDurationSet() {
        return durationSet;
    }
    
    public boolean isComplete() {
        return item != null && !item.getType().isAir() && startPriceSet && startPrice >= 1.0;
    }
    
    public void reset() {
        this.item = null;
        this.startPrice = 0.0;
        this.buyNowPrice = 0.0;
        this.durationHours = 24;
        this.startPriceSet = false;
        this.buyNowPriceSet = false;
        this.durationSet = false;
    }
}