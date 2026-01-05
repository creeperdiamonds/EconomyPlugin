package com.economy.plugin.auction;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class AuctionManager {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final DecimalFormat decimalFormat;
    private final Map<String, Auction> auctions;
    private final Map<UUID, List<String>> playerAuctions;
    private final int maxAuctionsPerPlayer;
    private final double listingFee;
    private final double saleFee;
    
    public AuctionManager(EconomyPlugin plugin, EconomyManager economyManager) {
        this.plugin = plugin;
        this.economyManager = economyManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        this.auctions = new ConcurrentHashMap<>();
        this.playerAuctions = new ConcurrentHashMap<>();
        
        // Load config values
        FileConfiguration config = plugin.getConfig();
        this.maxAuctionsPerPlayer = config.getInt("auction_house.max_auctions_per_player", 10);
        this.listingFee = config.getDouble("auction_house.listing_fee", 50.0);
        this.saleFee = config.getDouble("auction_house.sale_fee", 0.05);
        
        loadAuctions();
        startExpirationTask();
    }
    
    public String createAuction(Player player, ItemStack item, double startingBid, double buyNowPrice, long durationHours) {
        // Check permissions
        if (!player.hasPermission("economy.auctionhouse.create")) {
            player.sendMessage("§cYou don't have permission to create auctions!");
            return null;
        }
        
        // Check player's auction limit
        List<String> playerAuctionList = playerAuctions.getOrDefault(player.getUniqueId(), new ArrayList<>());
        long activeCount = playerAuctionList.stream()
                .mapToLong(id -> {
                    Auction auction = auctions.get(id);
                    return (auction != null && auction.isActive()) ? 1 : 0;
                })
                .sum();
        
        if (activeCount >= maxAuctionsPerPlayer) {
            player.sendMessage("§cYou have reached the maximum number of active auctions (" + maxAuctionsPerPlayer + ")!");
            return null;
        }
        
        // Check listing fee
        if (economyManager.getEconomy().getBalance(player) < listingFee) {
            player.sendMessage("§cYou don't have enough money for the listing fee! Need: $" + decimalFormat.format(listingFee));
            return null;
        }
        
        // Check minimum bid
        if (startingBid < 1.0) {
            player.sendMessage("§cStarting bid must be at least $1.00!");
            return null;
        }
        
        // Generate unique ID
        String auctionId = generateAuctionId();
        
        // Create auction
        Auction auction = new Auction(auctionId, player.getUniqueId(), player.getName(), 
                                    item, startingBid, buyNowPrice, durationHours);
        
        // Charge listing fee
        if (listingFee > 0) {
            boolean success = economyManager.getEconomy().withdrawPlayer(player, listingFee);
            if (!success) {
                player.sendMessage("§cFailed to charge listing fee!");
                return null;
            }
            player.sendMessage("§7Listing fee of $" + decimalFormat.format(listingFee) + " charged.");
        }
        
        // Store auction
        auctions.put(auctionId, auction);
        playerAuctionList.add(auctionId);
        playerAuctions.put(player.getUniqueId(), playerAuctionList);
        
        saveAuctions();
        
        player.sendMessage("§aAuction created successfully!");
        player.sendMessage("§7Auction ID: §6" + auctionId);
        player.sendMessage("§7Item: §6" + formatItemName(item));
        player.sendMessage("§7Starting bid: §6$" + decimalFormat.format(startingBid));
        if (buyNowPrice > 0) {
            player.sendMessage("§7Buy now price: §6$" + decimalFormat.format(buyNowPrice));
        }
        player.sendMessage("§7Duration: §6" + (durationHours) + " hours");
        
        return auctionId;
    }
    
    public boolean placeBid(Player player, String auctionId, double bidAmount) {
        // Check permissions
        if (!player.hasPermission("economy.auctionhouse.bid")) {
            player.sendMessage("§cYou don't have permission to bid on auctions!");
            return false;
        }
        
        Auction auction = auctions.get(auctionId);
        if (auction == null) {
            player.sendMessage("§cAuction not found!");
            return false;
        }
        
        if (!auction.canBid(player, bidAmount)) {
            if (auction.isExpired()) {
                player.sendMessage("§cThis auction has ended!");
            } else if (!auction.isActive()) {
                player.sendMessage("§cThis auction is no longer active!");
            } else if (player.getUniqueId().equals(auction.getSellerId())) {
                player.sendMessage("§cYou cannot bid on your own auction!");
            } else if (bidAmount <= auction.getCurrentBid()) {
                player.sendMessage("§cYour bid must be higher than the current bid!");
                player.sendMessage("§7Current bid: §6$" + decimalFormat.format(auction.getCurrentBid()));
                player.sendMessage("§7Minimum bid: §6$" + decimalFormat.format(auction.getCurrentBid() + 0.01));
            }
            return false;
        }
        
        // Check if player has enough money
        if (economyManager.getEconomy().getBalance(player) < bidAmount) {
            player.sendMessage("§cYou don't have enough money to place this bid!");
            return false;
        }
        
        // Refund previous bid if exists
        if (auction.hasBid()) {
            Player previousBidder = Bukkit.getPlayer(auction.getCurrentBidderId());
            if (previousBidder != null) {
                economyManager.getEconomy().depositPlayer(previousBidder, auction.getCurrentBid());
                previousBidder.sendMessage("§aYour bid was outbid! §6$" + decimalFormat.format(auction.getCurrentBid()) + " §ahas been refunded.");
            }
        }
        
        // Charge new bid
        boolean success = economyManager.getEconomy().withdrawPlayer(player, bidAmount);
        if (!success) {
            player.sendMessage("§cFailed to place bid!");
            return false;
        }
        
        // Update auction
        auction.setCurrentBid(player.getUniqueId(), player.getName(), bidAmount);
        
        saveAuctions();
        
        player.sendMessage("§aBid placed successfully!");
        player.sendMessage("§7Amount: §6$" + decimalFormat.format(bidAmount));
        player.sendMessage("§7Auction: §6" + formatItemName(auction.getItem()));
        
        // Notify seller
        Player seller = Bukkit.getPlayer(auction.getSellerId());
        if (seller != null) {
            seller.sendMessage("§aYour auction received a new bid!");
            seller.sendMessage("§7Bidder: §6" + player.getName());
            seller.sendMessage("§7Amount: §6$" + decimalFormat.format(bidAmount));
        }
        
        return true;
    }
    
    public boolean buyNow(Player player, String auctionId) {
        Auction auction = auctions.get(auctionId);
        if (auction == null) {
            player.sendMessage("§cAuction not found!");
            return false;
        }
        
        if (!auction.canBuyNow(player)) {
            if (!auction.hasBuyNow()) {
                player.sendMessage("§cThis auction doesn't have a buy now option!");
            } else if (auction.isExpired()) {
                player.sendMessage("§cThis auction has ended!");
            } else if (!auction.isActive()) {
                player.sendMessage("§cThis auction is no longer active!");
            } else if (player.getUniqueId().equals(auction.getSellerId())) {
                player.sendMessage("§cYou cannot buy your own auction!");
            }
            return false;
        }
        
        double price = auction.getBuyNowPrice();
        
        // Check if player has enough money
        if (economyManager.getEconomy().getBalance(player) < price) {
            player.sendMessage("§cYou don't have enough money for buy now!");
            return false;
        }
        
        // Charge buyer
        boolean success = economyManager.getEconomy().withdrawPlayer(player, price);
        if (!success) {
            player.sendMessage("§cFailed to process payment!");
            return false;
        }
        
        // Calculate fees and payout
        double feeAmount = price * saleFee;
        double payoutAmount = price - feeAmount;
        
        // Refund current bid if exists
        if (auction.hasBid()) {
            Player currentBidder = Bukkit.getPlayer(auction.getCurrentBidderId());
            if (currentBidder != null) {
                economyManager.getEconomy().depositPlayer(currentBidder, auction.getCurrentBid());
                currentBidder.sendMessage("§aYour bid was refunded! §6$" + decimalFormat.format(auction.getCurrentBid()) + " §ahas been refunded.");
            }
        }
        
        // Pay seller
        Player seller = Bukkit.getPlayer(auction.getSellerId());
        if (seller != null) {
            economyManager.getEconomy().depositPlayer(seller, payoutAmount);
            seller.sendMessage("§aYour item was sold via buy now!");
            seller.sendMessage("§7Buyer: §6" + player.getName());
            seller.sendMessage("§7Price: §6$" + decimalFormat.format(price));
            seller.sendMessage("§7Fee: §6$" + decimalFormat.format(feeAmount));
            seller.sendMessage("§7You received: §6$" + decimalFormat.format(payoutAmount));
        } else {
            // Handle offline seller - store pending payout
            // This would require a pending payments system
        }
        
        // Give item to buyer
        player.getInventory().addItem(auction.getItem());
        player.sendMessage("§aItem purchased successfully!");
        player.sendMessage("§7Item: §6" + formatItemName(auction.getItem()));
        player.sendMessage("§7Price: §6$" + decimalFormat.format(price));
        
        // End auction
        auction.setActive(false);
        saveAuctions();
        
        return true;
    }
    
    public List<Auction> getActiveAuctions() {
        return auctions.values().stream()
                .filter(Auction::isActive)
                .filter(auction -> !auction.isExpired())
                .sorted((a1, a2) -> Long.compare(a1.getEndTime(), a2.getEndTime()))
                .collect(Collectors.toList());
    }
    
    public List<Auction> getPlayerAuctions(UUID playerId) {
        return playerAuctions.getOrDefault(playerId, new ArrayList<>()).stream()
                .map(auctions::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }
    
    public Auction getAuction(String id) {
        return auctions.get(id);
    }
    
    private String generateAuctionId() {
        return UUID.randomUUID().toString().substring(0, 8);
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
    
    private void loadAuctions() {
        File file = new File(plugin.getDataFolder(), "auctions.yml");
        if (!file.exists()) return;
        
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        
        if (config.contains("auctions")) {
            // Load auction data
            // This would require proper serialization
            // For now, start with empty auctions
        }
    }
    
    private void saveAuctions() {
        File file = new File(plugin.getDataFolder(), "auctions.yml");
        FileConfiguration config = new YamlConfiguration();
        
        // Save active auctions
        for (Map.Entry<String, Auction> entry : auctions.entrySet()) {
            Auction auction = entry.getValue();
            if (auction.isActive()) {
                String path = "auctions." + entry.getKey();
                config.set(path + ".sellerId", auction.getSellerId().toString());
                config.set(path + ".sellerName", auction.getSellerName());
                config.set(path + ".startingBid", auction.getStartingBid());
                config.set(path + ".currentBid", auction.getCurrentBid());
                config.set(path + ".buyNowPrice", auction.getBuyNowPrice());
                config.set(path + ".endTime", auction.getEndTime());
                config.set(path + ".createdTime", auction.getCreatedTime());
                config.set(path + ".isActive", auction.isActive());
                
                if (auction.hasBid()) {
                    config.set(path + ".currentBidderId", auction.getCurrentBidderId().toString());
                    config.set(path + ".currentBidderName", auction.getCurrentBidderName());
                }
                
                // Save item data (simplified)
                config.set(path + ".item.type", auction.getItem().getType().name());
                config.set(path + ".item.amount", auction.getItem().getAmount());
            }
        }
        
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save auctions: " + e.getMessage());
        }
    }
    
    private void startExpirationTask() {
        // Check for expired auctions every minute
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            List<String> expiredAuctions = new ArrayList<>();
            
            for (Map.Entry<String, Auction> entry : auctions.entrySet()) {
                Auction auction = entry.getValue();
                if (auction.isActive() && auction.isExpired()) {
                    expiredAuctions.add(entry.getKey());
                    handleExpiredAuction(auction);
                }
            }
            
            // Remove expired auctions
            for (String id : expiredAuctions) {
                auctions.remove(id);
            }
            
            if (!expiredAuctions.isEmpty()) {
                saveAuctions();
            }
        }, 20L * 60, 20L * 60); // Every minute
    }
    
    private void handleExpiredAuction(Auction auction) {
        if (auction.hasBid()) {
            // Award to highest bidder
            Player winner = Bukkit.getPlayer(auction.getCurrentBidderId());
            Player seller = Bukkit.getPlayer(auction.getSellerId());
            
            double feeAmount = auction.getCurrentBid() * saleFee;
            double payoutAmount = auction.getCurrentBid() - feeAmount;
            
            if (winner != null) {
                winner.getInventory().addItem(auction.getItem());
                winner.sendMessage("§aYou won the auction!");
                winner.sendMessage("§7Item: §6" + formatItemName(auction.getItem()));
                winner.sendMessage("§7Price: §6$" + decimalFormat.format(auction.getCurrentBid()));
            }
            
            if (seller != null) {
                economyManager.getEconomy().depositPlayer(seller, payoutAmount);
                seller.sendMessage("§aYour auction ended!");
                seller.sendMessage("§7Winner: §6" + auction.getCurrentBidderName());
                seller.sendMessage("§7Final price: §6$" + decimalFormat.format(auction.getCurrentBid()));
                seller.sendMessage("§7Fee: §6$" + decimalFormat.format(feeAmount));
                seller.sendMessage("§7You received: §6$" + decimalFormat.format(payoutAmount));
            }
        } else {
            // No bids - return item to seller
            Player seller = Bukkit.getPlayer(auction.getSellerId());
            if (seller != null) {
                seller.getInventory().addItem(auction.getItem());
                seller.sendMessage("§eYour auction ended with no bids.");
                seller.sendMessage("§7Item returned to your inventory.");
            }
        }
    }
}
