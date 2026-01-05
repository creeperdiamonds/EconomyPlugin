package com.economy.plugin.auction;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class AuctionGUI {
    
    private final AuctionManager auctionManager;
    private final DecimalFormat decimalFormat;
    private final String inventoryTitle;
    private int currentPage;
    
    public AuctionGUI(AuctionManager auctionManager) {
        this.auctionManager = auctionManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        this.inventoryTitle = "§6§lAuction House";
        this.currentPage = 1;
    }
    
    public void openGUI(Player player) {
        openGUI(player, 1);
    }
    
    public void openGUI(Player player, int page) {
        this.currentPage = page;
        Inventory inventory = Bukkit.createInventory(null, 54, inventoryTitle + " §7(Page " + page + ")");
        
        List<Auction> auctions = auctionManager.getActiveAuctions();
        int startIndex = (page - 1) * 45;
        int endIndex = Math.min(startIndex + 45, auctions.size());
        
        // Add auction items
        for (int i = startIndex; i < endIndex; i++) {
            Auction auction = auctions.get(i);
            ItemStack displayItem = createAuctionItem(auction);
            inventory.setItem(i - startIndex, displayItem);
        }
        
        // Navigation buttons
        if (page > 1) {
            inventory.setItem(45, createPrevPageButton());
        }
        
        if (endIndex < auctions.size()) {
            inventory.setItem(53, createNextPageButton());
        }
        
        // Player auctions button
        inventory.setItem(49, createMyAuctionsButton());
        
        // Create auction button
        inventory.setItem(46, createCreateAuctionButton());
        
        // Info item
        inventory.setItem(48, createInfoItem());
        
        // Fill empty slots with glass
        ItemStack filler = createFillerItem();
        for (int i = endIndex - startIndex; i < 45; i++) {
            inventory.setItem(i, filler);
        }
        
        player.openInventory(inventory);
    }
    
    private ItemStack createAuctionItem(Auction auction) {
        ItemStack item = auction.getItem().clone();
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            String displayName = "§6" + formatItemName(item) + " §7(" + auction.getTimeRemainingFormatted() + ")";
            meta.setDisplayName(displayName);
            
            List<String> lore = new ArrayList<>();
            lore.add("§e§lAuction Info:");
            lore.add("§7Seller: §6" + auction.getSellerName());
            lore.add("§7Starting Bid: §a$" + decimalFormat.format(auction.getStartingBid()));
            lore.add("§7Current Bid: §a$" + decimalFormat.format(auction.getCurrentBid()));
            
            if (auction.hasBid()) {
                lore.add("§7Current Bidder: §6" + auction.getCurrentBidderName());
            } else {
                lore.add("§7Current Bidder: §cNo bids yet");
            }
            
            if (auction.hasBuyNow()) {
                lore.add("§7Buy Now: §6$" + decimalFormat.format(auction.getBuyNowPrice()));
                lore.add("");
                lore.add("§e§lLeft-Click to Buy Now");
                lore.add("§e§lRight-Click to Place Bid");
            } else {
                lore.add("");
                lore.add("§e§lClick to Place Bid");
            }
            
            lore.add("");
            lore.add("§7Auction ID: §8" + auction.getId());
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createPrevPageButton() {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lPrevious Page");
            List<String> lore = new ArrayList<>();
            lore.add("§7Go to page " + (currentPage - 1));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createNextPageButton() {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lNext Page");
            List<String> lore = new ArrayList<>();
            lore.add("§7Go to page " + (currentPage + 1));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createMyAuctionsButton() {
        ItemStack item = new ItemStack(Material.CHEST);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lMy Auctions");
            List<String> lore = new ArrayList<>();
            lore.add("§7View your active auctions");
            lore.add("§7and manage your listings");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createInfoItem() {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lHow to Use");
            List<String> lore = new ArrayList<>();
            lore.add("§7§lAuction House Commands:");
            lore.add("§6/ah §7- Open this GUI");
            lore.add("§6/auction create <item> <start> [buynow] [hours]");
            lore.add("§6/auction bid <id> <amount>");
            lore.add("§6/auction buynow <id>");
            lore.add("§6/auction my §7- View your auctions");
            lore.add("");
            lore.add("§7§lGUI Controls:");
            lore.add("§eLeft-Click: §7Buy Now (if available)");
            lore.add("§eRight-Click: §7Place Bid");
            lore.add("§eShift-Click: §7Quick bid (current + $100)");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createCreateAuctionButton() {
        ItemStack item = new ItemStack(Material.ANVIL);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lCreate Auction");
            List<String> lore = new ArrayList<>();
            lore.add("§7Create a new auction");
            lore.add("§7with the item in your hand");
            lore.add("");
            lore.add("§e§lClick to start creating!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    public void openCreateAuctionGUI(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 54, "§6§lCreate Auction");
        
        // Item display slot
        ItemStack itemDisplay = createItemDisplaySlot(player);
        inventory.setItem(13, itemDisplay);
        
        // Price setting buttons
        inventory.setItem(20, createSetStartPriceButton());
        inventory.setItem(22, createSetBuyNowButton());
        inventory.setItem(24, createSetDurationButton());
        
        // Action buttons
        inventory.setItem(40, createCreateButton());
        inventory.setItem(42, createCancelButton());
        
        // Info panel
        inventory.setItem(4, createCreateInfoItem());
        
        // Fill empty slots
        ItemStack filler = createFillerItem();
        for (int i = 0; i < 54; i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
        
        player.openInventory(inventory);
    }
    
    private ItemStack createItemDisplaySlot(Player player) {
        ItemStack handItem = player.getInventory().getItemInMainHand();
        if (handItem == null || handItem.getType().isAir()) {
            ItemStack item = new ItemStack(Material.BARRIER);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§cNo Item Selected");
                List<String> lore = new ArrayList<>();
                lore.add("§7Hold an item in your hand");
                lore.add("§7then click this button");
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            return item;
        }
        
        ItemStack display = handItem.clone();
        ItemMeta meta = display.getItemMeta();
        if (meta != null) {
            String displayName = "§6" + formatItemName(handItem);
            if (handItem.getAmount() > 1) {
                displayName += " §7x" + handItem.getAmount();
            }
            meta.setDisplayName(displayName);
            
            List<String> lore = new ArrayList<>();
            lore.add("§7This item will be auctioned");
            lore.add("§7Click to refresh display");
            meta.setLore(lore);
            display.setItemMeta(meta);
        }
        
        return display;
    }
    
    private ItemStack createSetStartPriceButton() {
        ItemStack item = new ItemStack(Material.GOLD_INGOT);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lSet Starting Price");
            List<String> lore = new ArrayList<>();
            lore.add("§7Click to set the starting bid");
            lore.add("§7Minimum: $1.00");
            lore.add("§7Type in chat: §e100 §7for $100");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createSetBuyNowButton() {
        ItemStack item = new ItemStack(Material.EMERALD);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lSet Buy Now Price");
            List<String> lore = new ArrayList<>();
            lore.add("§7Click to set buy now price");
            lore.add("§7Type 0 to disable");
            lore.add("§7Type in chat: §e500 §7for $500");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createSetDurationButton() {
        ItemStack item = new ItemStack(Material.CLOCK);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lSet Duration");
            List<String> lore = new ArrayList<>();
            lore.add("§7Click to set auction duration");
            lore.add("§7Range: 1-168 hours");
            lore.add("§7Type in chat: §e24 §7for 24 hours");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createCreateButton() {
        ItemStack item = new ItemStack(Material.GREEN_CONCRETE);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§a§lCreate Auction");
            List<String> lore = new ArrayList<>();
            lore.add("§7Click to create the auction");
            lore.add("§7with current settings");
            lore.add("");
            lore.add("§cMake sure all settings are configured!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createCancelButton() {
        ItemStack item = new ItemStack(Material.RED_CONCRETE);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§c§lCancel");
            List<String> lore = new ArrayList<>();
            lore.add("§7Return to auction house");
            lore.add("§7without creating an auction");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createCreateInfoItem() {
        ItemStack item = new ItemStack(Material.WRITTEN_BOOK);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lHow to Create Auction");
            List<String> lore = new ArrayList<>();
            lore.add("§7§lSteps:");
            lore.add("§61. §7Hold item in main hand");
            lore.add("§62. §7Set starting price");
            lore.add("§63. §7Set buy now price (optional)");
            lore.add("§64. §7Set duration");
            lore.add("§65. §7Click 'Create Auction'");
            lore.add("");
            lore.add("§7§lTips:");
            lore.add("§e• §7Type prices in chat");
            lore.add("§e• §7Use 0 to disable buy now");
            lore.add("§e• §7Longer duration = more exposure");
            lore.add("§e• §7Good buy now = faster sales");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createFillerItem() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§8");
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private String formatItemName(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return "Unknown";
        }
        
        String name = item.getType().name().toLowerCase().replace("_", " ");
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
    
    public String getInventoryTitle() {
        return inventoryTitle;
    }
    
    public int getCurrentPage() {
        return currentPage;
    }
}
