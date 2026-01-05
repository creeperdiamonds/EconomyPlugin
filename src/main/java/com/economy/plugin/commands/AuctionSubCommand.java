package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.auction.AuctionManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class AuctionSubCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final AuctionManager auctionManager;
    private final DecimalFormat decimalFormat;
    
    public AuctionSubCommand(EconomyPlugin plugin, AuctionManager auctionManager) {
        this.plugin = plugin;
        this.auctionManager = auctionManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            showHelp(player);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "create":
                handleCreate(player, args);
                break;
                
            case "bid":
                handleBid(player, args);
                break;
                
            case "buynow":
                handleBuyNow(player, args);
                break;
                
            case "my":
                handleMyAuctions(player);
                break;
                
            case "cancel":
                handleCancel(player, args);
                break;
                
            case "info":
                handleInfo(player, args);
                break;
                
            default:
                showHelp(player);
                break;
        }
        
        return true;
    }
    
    private void handleCreate(Player player, String[] args) {
        if (!player.hasPermission("economy.auctionhouse.create")) {
            player.sendMessage("§cYou don't have permission to create auctions!");
            return;
        }
        
        if (args.length < 3) {
            player.sendMessage("§cUsage: /auction create <start_price> <item_in_hand> [buy_now_price] [duration_hours]");
            player.sendMessage("§eExample: /auction create 100 hand 500 24");
            return;
        }
        
        double startPrice;
        try {
            startPrice = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid starting price!");
            return;
        }
        
        if (startPrice < 1.0) {
            player.sendMessage("§cStarting price must be at least $1.00!");
            return;
        }
        
        ItemStack item;
        if (args[2].equalsIgnoreCase("hand")) {
            item = player.getInventory().getItemInMainHand();
            if (item == null || item.getType().isAir()) {
                player.sendMessage("§cYou must hold an item in your hand!");
                return;
            }
        } else {
            player.sendMessage("§cCurrently only 'hand' is supported for item selection!");
            return;
        }
        
        double buyNowPrice = 0.0;
        if (args.length >= 4) {
            try {
                buyNowPrice = Double.parseDouble(args[3]);
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid buy now price!");
                return;
            }
        }
        
        long duration = 24; // Default 24 hours
        if (args.length >= 5) {
            try {
                duration = Long.parseLong(args[4]);
                if (duration < 1 || duration > 168) { // Max 1 week
                    player.sendMessage("§cDuration must be between 1 and 168 hours!");
                    return;
                }
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid duration!");
                return;
            }
        }
        
        String auctionId = auctionManager.createAuction(player, item, startPrice, buyNowPrice, duration);
        if (auctionId != null) {
            // Remove one item from hand (since it was put in auction)
            player.getInventory().setItemInMainHand(null);
        }
    }
    
    private void handleBid(Player player, String[] args) {
        if (!player.hasPermission("economy.auctionhouse.bid")) {
            player.sendMessage("§cYou don't have permission to bid!");
            return;
        }
        
        if (args.length < 3) {
            player.sendMessage("§cUsage: /auction bid <auction_id> <amount>");
            player.sendMessage("§eExample: /auction bid abc123 150");
            return;
        }
        
        String auctionId = args[1];
        double bidAmount;
        
        try {
            bidAmount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid bid amount!");
            return;
        }
        
        if (bidAmount <= 0) {
            player.sendMessage("§cBid amount must be greater than 0!");
            return;
        }
        
        auctionManager.placeBid(player, auctionId, bidAmount);
    }
    
    private void handleBuyNow(Player player, String[] args) {
        if (!player.hasPermission("economy.auctionhouse.bid")) {
            player.sendMessage("§cYou don't have permission to buy!");
            return;
        }
        
        if (args.length < 2) {
            player.sendMessage("§cUsage: /auction buynow <auction_id>");
            return;
        }
        
        String auctionId = args[1];
        auctionManager.buyNow(player, auctionId);
    }
    
    private void handleMyAuctions(Player player) {
        if (!player.hasPermission("economy.auctionhouse.view")) {
            player.sendMessage("§cYou don't have permission to view auctions!");
            return;
        }
        
        var auctions = auctionManager.getPlayerAuctions(player.getUniqueId());
        if (auctions.isEmpty()) {
            player.sendMessage("§eYou don't have any active auctions!");
            return;
        }
        
        player.sendMessage("§6§lYour Active Auctions:");
        player.sendMessage("§7§m-------------------");
        
        for (var auction : auctions) {
            if (auction.isActive()) {
                player.sendMessage("§6" + formatItemName(auction.getItem()) + " §7- §a$" + 
                    decimalFormat.format(auction.getCurrentBid()) + " §7(" + auction.getTimeRemainingFormatted() + ")");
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
    
    private void handleCancel(Player player, String[] args) {
        if (!player.hasPermission("economy.auctionhouse.cancel")) {
            player.sendMessage("§cYou don't have permission to cancel auctions!");
            return;
        }
        
        if (args.length < 2) {
            player.sendMessage("§cUsage: /auction cancel <auction_id>");
            return;
        }
        
        String auctionId = args[1];
        var auction = auctionManager.getAuction(auctionId);
        
        if (auction == null) {
            player.sendMessage("§cAuction not found!");
            return;
        }
        
        if (!auction.getSellerId().equals(player.getUniqueId())) {
            player.sendMessage("§cYou can only cancel your own auctions!");
            return;
        }
        
        if (!auction.isActive()) {
            player.sendMessage("§cThis auction is already ended!");
            return;
        }
        
        if (auction.hasBid()) {
            player.sendMessage("§cYou cannot cancel an auction that has bids!");
            return;
        }
        
        // Return item to player
        player.getInventory().addItem(auction.getItem());
        player.sendMessage("§aAuction cancelled! Item returned to your inventory.");
        
        // Mark auction as inactive
        auction.setActive(false);
        // Note: In a full implementation, we'd also remove it from the manager
    }
    
    private void handleInfo(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /auction info <auction_id>");
            return;
        }
        
        String auctionId = args[1];
        var auction = auctionManager.getAuction(auctionId);
        
        if (auction == null) {
            player.sendMessage("§cAuction not found!");
            return;
        }
        
        player.sendMessage("§6§lAuction Information:");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§6ID: §7" + auction.getId());
        player.sendMessage("§6Seller: §7" + auction.getSellerName());
        player.sendMessage("§6Item: §7" + formatItemName(auction.getItem()));
        player.sendMessage("§6Starting Bid: §a$" + decimalFormat.format(auction.getStartingBid()));
        player.sendMessage("§6Current Bid: §a$" + decimalFormat.format(auction.getCurrentBid()));
        
        if (auction.hasBid()) {
            player.sendMessage("§6Current Bidder: §7" + auction.getCurrentBidderName());
        } else {
            player.sendMessage("§6Current Bidder: §cNo bids yet");
        }
        
        if (auction.hasBuyNow()) {
            player.sendMessage("§6Buy Now Price: §a$" + decimalFormat.format(auction.getBuyNowPrice()));
        } else {
            player.sendMessage("§6Buy Now Price: §cNot available");
        }
        
        player.sendMessage("§6Time Remaining: §7" + auction.getTimeRemainingFormatted());
        player.sendMessage("§6Status: §7" + (auction.isActive() ? "§aActive" : "§cEnded"));
        player.sendMessage("§7§m-------------------");
    }
    
    private void showHelp(Player player) {
        player.sendMessage("§6§lAuction Commands:");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§6/auction create <start> <item> [buynow] [hours]");
        player.sendMessage("§7  §eCreate a new auction");
        player.sendMessage("§6/auction bid <id> <amount>");
        player.sendMessage("§7  §ePlace a bid on an auction");
        player.sendMessage("§6/auction buynow <id>");
        player.sendMessage("§7  §eBuy an auction immediately");
        player.sendMessage("§6/auction my");
        player.sendMessage("§7  §eView your auctions");
        player.sendMessage("§6/auction cancel <id>");
        player.sendMessage("§7  §eCancel your auction");
        player.sendMessage("§6/auction info <id>");
        player.sendMessage("§7  §eGet auction information");
        player.sendMessage("§6/ah");
        player.sendMessage("§7  §eOpen auction house GUI");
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
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("create", "bid", "buynow", "my", "cancel", "info")
                    .stream()
                    .filter(cmd -> cmd.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return null;
    }
}
