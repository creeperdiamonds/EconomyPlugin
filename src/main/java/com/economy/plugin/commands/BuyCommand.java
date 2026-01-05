package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import com.economy.plugin.economy.PriceManager;
import com.economy.plugin.utils.AutoCompleteUtils;
import com.economy.plugin.utils.ItemLoreManager;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BuyCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final PriceManager priceManager;
    private final ItemLoreManager itemLoreManager;
    private final AutoCompleteUtils autoCompleteUtils;
    private final DecimalFormat decimalFormat;
    
    public BuyCommand(EconomyPlugin plugin, EconomyManager economyManager, PriceManager priceManager, ItemLoreManager itemLoreManager, AutoCompleteUtils autoCompleteUtils) {
        this.plugin = plugin;
        this.economyManager = economyManager;
        this.priceManager = priceManager;
        this.itemLoreManager = itemLoreManager;
        this.autoCompleteUtils = autoCompleteUtils;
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
            sendHelpMessage(player);
            return true;
        }
        
        String itemName = args[0].toUpperCase();
        int amount = 1;
        
        // Parse amount if provided
        if (args.length >= 2) {
            try {
                amount = Integer.parseInt(args[1]);
                if (amount <= 0) {
                    player.sendMessage("§cAmount must be positive!");
                    return true;
                }
                if (amount > 64) {
                    player.sendMessage("§cMaximum amount is 64!");
                    return true;
                }
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid amount! Please use a number.");
                return true;
            }
        }
        
        // Validate item name
        if (itemName == null || itemName.trim().isEmpty()) {
            player.sendMessage("§cInvalid item name!");
            return true;
        }
        
        Material material;
        try {
            material = Material.valueOf(itemName);
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown item: §6" + itemName + "§c. Use §e/buy list §cfor available items.");
            return true;
        }
        
        // Check if item can be bought
        if (!priceManager.isBuyable(material)) {
            player.sendMessage("§cThis item cannot be bought from the shop!");
            return true;
        }
        
        double totalPrice = priceManager.getBuyPrice(material, amount);
        
        // Check if player has enough money
        if (!economyManager.getEconomy().has(player, totalPrice)) {
            player.sendMessage("§cYou don't have enough money! Need: §6$" + decimalFormat.format(totalPrice) + 
                             "§c, you have: §6$" + decimalFormat.format(economyManager.getEconomy().getBalance(player)));
            return true;
        }
        
        // Check inventory space
        ItemStack item = new ItemStack(material, amount);
        ItemStack itemWithLore = itemLoreManager.addPriceLore(item);
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(itemWithLore);
        if (!leftover.isEmpty()) {
            player.sendMessage("§cNot enough inventory space!");
            return true;
        }
        
        try {
            // Process transaction
            economyManager.getEconomy().withdrawPlayer(player, totalPrice);
            player.sendMessage("§aPurchased §6" + amount + " " + formatMaterialName(material) + 
                             " §7for §6$" + decimalFormat.format(totalPrice));
            
            // Show bulk discount if applicable
            if (amount > 1) {
                double basePrice = priceManager.getBuyPrice(material);
                double expectedCost = basePrice * amount;
                if (totalPrice < expectedCost) {
                    double discount = (expectedCost - totalPrice) / expectedCost * 100;
                    player.sendMessage("§7Bulk discount: §a" + decimalFormat.format(discount) + "%");
                }
            }
            
            // Show remaining balance
            double newBalance = economyManager.getEconomy().getBalance(player);
            player.sendMessage("§7New balance: §6$" + decimalFormat.format(newBalance));
            
        } catch (Exception e) {
            plugin.getLogger().severe("Error during buy transaction for player " + player.getName() + ": " + e.getMessage());
            player.sendMessage("§cAn error occurred during the transaction. Please contact an administrator.");
            // Refund money if transaction failed after withdrawal
            try {
                economyManager.getEconomy().depositPlayer(player, totalPrice);
            } catch (Exception refundException) {
                plugin.getLogger().severe("Failed to refund money to " + player.getName() + ": " + refundException.getMessage());
            }
        }
        
        return true;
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
    
    private void sendHelpMessage(Player player) {
        player.sendMessage("§6§lBuy Command Help");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§6/buy <item> [amount] §7- Purchase items from shop");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§6Examples:");
        player.sendMessage("§7  §6/buy diamond 10 §7- Buy 10 diamonds");
        player.sendMessage("§7  §6/buy iron_ingot §7- Buy 1 iron ingot");
        player.sendMessage("§7  §6/buy gold_ingot 64 §7- Buy full stack");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§7Shop prices are higher than sell prices!");
        player.sendMessage("§7Bulk discounts available for 10+, 32+, 64+ items");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (!(sender instanceof Player)) {
            return completions;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 1) {
            // Tab complete buyable materials using AutoCompleteUtils
            completions.addAll(autoCompleteUtils.getSuggestions("priced_material", args[0], player));
        } else if (args.length == 2) {
            // Tab complete amounts using AutoCompleteUtils
            completions.addAll(autoCompleteUtils.getSuggestions("number", args[1], player));
        } else if (args.length == 3) {
            // Tab complete help
            completions.addAll(autoCompleteUtils.getSuggestions("help", args[2], player));
        }
        
        return completions;
    }
}