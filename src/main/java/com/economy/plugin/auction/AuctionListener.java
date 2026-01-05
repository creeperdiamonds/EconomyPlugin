package com.economy.plugin.auction;

import com.economy.plugin.EconomyPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class AuctionListener implements Listener {
    
    private final EconomyPlugin plugin;
    private final AuctionManager auctionManager;
    private final AuctionGUI auctionGUI;
    
    // Store auction creation data
    private final java.util.Map<Player, AuctionCreationData> creationData = new java.util.HashMap<>();
    
    public AuctionListener(EconomyPlugin plugin, AuctionManager auctionManager, AuctionGUI auctionGUI) {
        this.plugin = plugin;
        this.auctionManager = auctionManager;
        this.auctionGUI = auctionGUI;
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        String title = event.getView().getTitle();
        
        // Handle create auction GUI
        if (title.equals("§6§lCreate Auction")) {
            handleCreateAuctionClick(event, player);
            return;
        }
        
        if (!title.startsWith(auctionGUI.getInventoryTitle())) {
            return;
        }
        
        event.setCancelled(true);
        
        int slot = event.getRawSlot();
        int currentPage = auctionGUI.getCurrentPage();
        
        // Handle navigation buttons
        if (slot == 45) { // Previous page
            if (currentPage > 1) {
                auctionGUI.openGUI(player, currentPage - 1);
            }
            return;
        }
        
        if (slot == 53) { // Next page
            auctionGUI.openGUI(player, currentPage + 1);
            return;
        }
        
        if (slot == 49) { // My auctions
            showPlayerAuctions(player);
            return;
        }
        
        if (slot == 46) { // Create auction
            handleCreateAuction(player);
            return;
        }
        
        if (slot == 48) { // Info
            player.closeInventory();
            showAuctionHelp(player);
            return;
        }
        
        // Handle auction item clicks (slots 0-44)
        if (slot >= 0 && slot < 45) {
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem == null || clickedItem.getType().isAir()) {
                return;
            }
            
            // Get auction ID from item lore
            if (clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasLore()) {
                List<String> lore = clickedItem.getItemMeta().getLore();
                String auctionId = null;
                
                for (String line : lore) {
                    if (line.contains("Auction ID:")) {
                        auctionId = line.replace("§7Auction ID: §8", "");
                        break;
                    }
                }
                
                if (auctionId != null) {
                    Auction auction = auctionManager.getAuction(auctionId);
                    if (auction != null) {
                        if (event.isLeftClick()) {
                            // Left click - buy now or bid
                            if (auction.hasBuyNow() && event.isShiftClick()) {
                                // Shift+Left click - buy now
                                handleBuyNow(player, auctionId);
                            } else {
                                // Left click - place bid
                                handleBid(player, auctionId);
                            }
                        } else if (event.isRightClick()) {
                            // Right click - place bid
                            handleBid(player, auctionId);
                        }
                    }
                }
            }
        }
    }
    
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        
        if (!event.getView().getTitle().startsWith(auctionGUI.getInventoryTitle())) {
            return;
        }
        
        // No special handling needed on close
    }
    
    private void handleBid(Player player, String auctionId) {
        // For now, just show a message - in a full implementation, this would open a bid input GUI
        player.sendMessage("§ePlease use: §6/auction bid " + auctionId + " <amount>");
        player.closeInventory();
    }
    
    private void handleBuyNow(Player player, String auctionId) {
        if (auctionManager.buyNow(player, auctionId)) {
            player.closeInventory();
        }
    }
    
    private void showPlayerAuctions(Player player) {
        player.closeInventory();
        
        java.util.List<Auction> auctions = auctionManager.getPlayerAuctions(player.getUniqueId());
        if (auctions.isEmpty()) {
            player.sendMessage("§eYou don't have any active auctions!");
            return;
        }
        
        player.sendMessage("§6§lYour Active Auctions:");
        player.sendMessage("§7§m-------------------");
        
        for (Auction auction : auctions) {
            if (auction.isActive()) {
                player.sendMessage("§6" + formatItemName(auction.getItem()) + " §7- §a$" + 
                    String.format("%.2f", auction.getCurrentBid()) + " §7(" + auction.getTimeRemainingFormatted() + ")");
                player.sendMessage("§8  ID: " + auction.getId());
                
                if (auction.hasBid()) {
                    player.sendMessage("§8  Bidder: " + auction.getCurrentBidderName());
                } else {
                    player.sendMessage("§8  No bids yet");
                }
                player.sendMessage("");
            }
        }
        
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§eUse §6/auction cancel <id> §eto cancel an auction");
    }
    
    private void showAuctionHelp(Player player) {
        player.sendMessage("§6§lAuction House Help:");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§6/ah §7- Open auction house");
        player.sendMessage("§6/auction create <item> <start> [buynow] [hours]");
        player.sendMessage("§7  §eCreate a new auction");
        player.sendMessage("§6/auction bid <id> <amount>");
        player.sendMessage("§7  §ePlace a bid on an auction");
        player.sendMessage("§6/auction buynow <id>");
        player.sendMessage("§7  §eBuy an auction immediately");
        player.sendMessage("§6/auction my §7- View your auctions");
        player.sendMessage("§6/auction cancel <id>");
        player.sendMessage("§7  §eCancel your auction");
        player.sendMessage("§7§m-------------------");
    }
    
    private String formatItemName(ItemStack item) {
        if (item == null || item.getType().isAir()) {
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
    
    private void handleCreateAuction(Player player) {
        // Initialize creation data for this player
        creationData.put(player, new AuctionCreationData());
        auctionGUI.openCreateAuctionGUI(player);
    }
    
    private void handleCreateAuctionClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        AuctionCreationData data = creationData.get(player);
        
        if (data == null) {
            player.closeInventory();
            return;
        }
        
        // Update item display
        if (slot == 13) {
            ItemStack handItem = player.getInventory().getItemInMainHand();
            if (handItem != null && !handItem.getType().isAir()) {
                data.setItem(handItem.clone());
                auctionGUI.openCreateAuctionGUI(player); // Refresh GUI
            } else {
                player.sendMessage("§cYou must hold an item in your hand!");
            }
            return;
        }
        
        // Set starting price
        if (slot == 20) {
            player.closeInventory();
            player.sendMessage("§eType the starting price in chat (e.g., 100 for $100):");
            player.sendMessage("§7Minimum: $1.00");
            // In a full implementation, you'd use a chat listener here
            return;
        }
        
        // Set buy now price
        if (slot == 22) {
            player.closeInventory();
            player.sendMessage("§eType the buy now price in chat (e.g., 500 for $500):");
            player.sendMessage("§7Type 0 to disable buy now");
            // In a full implementation, you'd use a chat listener here
            return;
        }
        
        // Set duration
        if (slot == 24) {
            player.closeInventory();
            player.sendMessage("§eType the duration in hours (1-168):");
            player.sendMessage("§7Default: 24 hours");
            // In a full implementation, you'd use a chat listener here
            return;
        }
        
        // Create auction
        if (slot == 40) {
            if (!data.isComplete()) {
                player.sendMessage("§cPlease complete all required settings!");
                if (data.getItem() == null) {
                    player.sendMessage("§c• Hold an item in your hand");
                }
                if (!data.isStartPriceSet()) {
                    player.sendMessage("§c• Set a starting price");
                }
                return;
            }
            
            // Create the auction
            String auctionId = auctionManager.createAuction(
                player, 
                data.getItem(), 
                data.getStartPrice(), 
                data.getBuyNowPrice(), 
                data.getDurationHours()
            );
            
            if (auctionId != null) {
                // Remove item from player's hand
                player.getInventory().setItemInMainHand(null);
                player.sendMessage("§aAuction created successfully!");
                player.sendMessage("§7Auction ID: §8" + auctionId);
                creationData.remove(player);
                player.closeInventory();
            }
            return;
        }
        
        // Cancel
        if (slot == 42) {
            creationData.remove(player);
            auctionGUI.openGUI(player);
            return;
        }
    }
}
