package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import com.economy.plugin.economy.PriceManager;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.DecimalFormat;
import java.util.*;

public class SellCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final PriceManager priceManager;
    private final DecimalFormat decimalFormat;
    
    public SellCommand(EconomyPlugin plugin, EconomyManager economyManager, PriceManager priceManager) {
        this.plugin = plugin;
        this.economyManager = economyManager;
        this.priceManager = priceManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            // Sell item in hand
            ItemStack handItem = player.getInventory().getItem(0);
            if (handItem == null || handItem.getType() == Material.AIR) {
                player.sendMessage("§cYou are not holding any item.");
                return true;
            }
            
            double earned = economyManager.sellItem(player, handItem);
            if (earned == 0) {
                player.sendMessage("§cThis item is not sellable.");
            }
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "all":
                handleSellAll(player, args);
                break;
                
            case "hand":
                handleSellHand(player);
                break;
                
            default:
                // Try to sell specific item
                handleSellItem(player, args);
                break;
        }
        
        return true;
    }
    
    private void handleSellAll(Player player, String[] args) {
        String targetItem = null;
        int amount = 0;
        
        if (args.length >= 2) {
            targetItem = args[1].toUpperCase();
            if (args.length >= 3) {
                try {
                    amount = Integer.parseInt(args[2]);
                    if (amount <= 0) {
                        player.sendMessage("§cAmount must be positive!");
                        return;
                    }
                } catch (NumberFormatException e) {
                    player.sendMessage("§cInvalid amount!");
                    return;
                }
            }
        }
        
        double totalEarned = 0.0;
        Map<Material, Integer> soldItems = new HashMap<>();
        
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            
            Material material = item.getType();
            int stackAmount = item.getAmount();
            
            // Check if this is the target item (if specified)
            if (targetItem != null && !material.name().equals(targetItem)) {
                continue;
            }
            
            // Check if item is sellable
            if (!priceManager.isSellable(material)) {
                continue;
            }
            
            // Check amount limit (if specified)
            if (amount > 0 && stackAmount > amount) {
                stackAmount = amount;
            }
            
            double worth = priceManager.getSellPrice(material, stackAmount);
            if (worth > 0) {
                totalEarned += worth;
                soldItems.merge(material, stackAmount, (oldValue, newValue) -> oldValue + newValue);
                player.getInventory().removeItem(item);
            }
        }
        
        if (totalEarned > 0) {
            economyManager.getEconomy().depositPlayer(player, totalEarned);
            
            player.sendMessage("§aSold items for §6$" + decimalFormat.format(totalEarned));
            
            // Show breakdown of sold items
            for (Map.Entry<Material, Integer> entry : soldItems.entrySet()) {
                Material material = entry.getKey();
                int count = entry.getValue();
                double itemWorth = priceManager.getSellPrice(material, count);
                player.sendMessage("§7  §6" + count + "x " + formatMaterialName(material) + " §7- §6$" + decimalFormat.format(itemWorth));
            }
            
            // Show market vs shop price comparison
            if (soldItems.size() == 1) {
                Material material = soldItems.keySet().iterator().next();
                double shopPrice = priceManager.getBuyPrice(material);
                double marketPrice = priceManager.getSellPrice(material);
                double profit = shopPrice - marketPrice;
                
                if (profit > 0) {
                    player.sendMessage("§7§mYou saved §6$" + decimalFormat.format(profit) + " §7by buying from market instead of shop!");
                }
            }
            
        } else {
            if (targetItem != null) {
                player.sendMessage("§cNo sellable " + targetItem + " found in your inventory!");
            } else {
                player.sendMessage("§cNo sellable items found in your inventory!");
            }
        }
    }
    
    private void handleSellHand(Player player) {
        ItemStack handItem = player.getInventory().getItem(0);
        if (handItem == null || handItem.getType() == Material.AIR) {
            player.sendMessage("§cYou are not holding any item.");
            return;
        }
        
        double earned = economyManager.sellItem(player, handItem);
        if (earned == 0) {
            player.sendMessage("§cThis item is not sellable.");
            return;
        }
        
        // Show market vs shop price comparison
        Material material = handItem.getType();
        double shopPrice = priceManager.getBuyPrice(material);
        double marketPrice = priceManager.getSellPrice(material);
        double profit = shopPrice - marketPrice;
        
        if (profit > 0) {
            player.sendMessage("§7§mYou saved §6$" + decimalFormat.format(profit) + " §7by selling to market instead of shop!");
        }
    }
    
    private void handleSellItem(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /sell <item> [amount]");
            return;
        }
        
        String itemName = args[1].toUpperCase();
        int amount = 1;
        
        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);
                if (amount <= 0) {
                    player.sendMessage("§cAmount must be positive!");
                    return;
                }
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid amount!");
                return;
            }
        }
        
        Material material;
        try {
            material = Material.valueOf(itemName);
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown item: §6" + itemName);
            return;
        }
        
        // Check if item is sellable
        if (!priceManager.isSellable(material)) {
            player.sendMessage("§cThis item is not sellable!");
            return;
        }
        
        // Count items in inventory
        int playerAmount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                playerAmount += item.getAmount();
            }
        }
        
        if (playerAmount == 0) {
            player.sendMessage("§cYou don't have any " + formatMaterialName(material) + "!");
            return;
        }
        
        int sellAmount = Math.min(amount, playerAmount);
        double totalWorth = priceManager.getSellPrice(material, sellAmount);
        
        if (totalWorth > 0) {
            // Remove items from inventory
            int remaining = sellAmount;
            for (ItemStack item : player.getInventory().getContents()) {
                if (item != null && item.getType() == material && remaining > 0) {
                    int stackAmount = item.getAmount();
                    if (stackAmount <= remaining) {
                        player.getInventory().removeItem(item);
                        remaining -= stackAmount;
                    } else {
                        item.setAmount(stackAmount - remaining);
                        remaining = 0;
                    }
                }
            }
            
            // Give money to player
            economyManager.getEconomy().depositPlayer(player, totalWorth);
            
            player.sendMessage("§aSold §6" + sellAmount + " " + formatMaterialName(material) + " §7for §6$" + decimalFormat.format(totalWorth));
            
            // Show market vs shop price comparison
            double shopPrice = priceManager.getBuyPrice(material);
            double profit = shopPrice - priceManager.getSellPrice(material);
            
            if (profit > 0) {
                player.sendMessage("§7§mYou saved §6$" + decimalFormat.format(profit) + " §7by selling to market instead of shop!");
            }
            
        } else {
            player.sendMessage("§cThis item has no market value!");
        }
    }
    
    private String formatMaterialName(Material material) {
        String name = material.name().toLowerCase().replace("_", " ");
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
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            String subCommand = args[0].toLowerCase();
            
            if (subCommand.equals("all") || subCommand.equals("hand")) {
                // No further completion needed
                return completions;
            }
            
            // Tab complete sellable materials
            for (Material material : Material.values()) {
                if (priceManager.isSellable(material)) {
                    String materialName = material.name().toLowerCase();
                    if (materialName.startsWith(subCommand)) {
                        completions.add(materialName);
                    }
                }
            }
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            
            if (!subCommand.equals("all") && !subCommand.equals("hand")) {
                // Tab complete amounts for specific item
                completions.addAll(Arrays.asList("1", "5", "10", "32", "64"));
            }
        } else if (args.length == 3) {
            String subCommand = args[0].toLowerCase();
            
            if (!subCommand.equals("all") && !subCommand.equals("hand")) {
                // Tab complete amounts for specific item
                completions.addAll(Arrays.asList("1", "5", "10", "32", "64"));
            }
        }
        
        return completions;
    }
}