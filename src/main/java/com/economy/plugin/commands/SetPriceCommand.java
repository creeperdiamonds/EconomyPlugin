package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.PriceManager;
import com.economy.plugin.utils.AutoCompleteUtils;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Command to set item prices
 */
public class SetPriceCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final PriceManager priceManager;
    private final AutoCompleteUtils autoCompleteUtils;
    private final DecimalFormat decimalFormat;
    
    public SetPriceCommand(EconomyPlugin plugin, PriceManager priceManager, AutoCompleteUtils autoCompleteUtils) {
        this.plugin = plugin;
        this.priceManager = priceManager;
        this.autoCompleteUtils = autoCompleteUtils;
        this.decimalFormat = new DecimalFormat("#,##0.00");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("economy.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command!");
            return true;
        }
        
        if (args.length < 3) {
            sendHelpMessage(sender);
            return true;
        }
        
        String priceType = args[0].toLowerCase();
        String itemName = args[1];
        double price;
        
        try {
            price = Double.parseDouble(args[2]);
            if (price < 0) {
                sender.sendMessage("§cPrice cannot be negative!");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid price! Please use a number like 10.5 or 25.0");
            return true;
        }
        
        Material material;
        try {
            material = Material.valueOf(itemName.toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§cUnknown item: §6" + itemName + "§c!");
            return true;
        }
        
        boolean isBuyPrice = priceType.equals("buy");
        boolean isSellPrice = priceType.equals("sell");
        
        if (!isBuyPrice && !isSellPrice) {
            sender.sendMessage("§cPrice type must be 'buy' or 'sell'!");
            return true;
        }
        
        // Check if item already has a price
        boolean hasExistingPrice = isBuyPrice ? 
            priceManager.hasBuyPrice(material) : 
            priceManager.hasSellPrice(material);
        
        double oldPrice = isBuyPrice ? 
            priceManager.getBuyPrice(material) : 
            priceManager.getSellPrice(material);
        
        // Set the new price
        if (isBuyPrice) {
            priceManager.setBuyPrice(material, price);
        } else {
            priceManager.setSellPrice(material, price);
        }
        
        // Save the prices
        priceManager.savePrices();
        
        // Send confirmation message
        String action = hasExistingPrice ? "updated" : "set";
        String priceTypeName = isBuyPrice ? "buy" : "sell";
        
        sender.sendMessage("§aSuccessfully " + action + " " + priceTypeName + " price for §6" + 
                         material.name().toLowerCase().replace("_", " ") + " §7to §6$" + 
                         decimalFormat.format(price));
        
        if (hasExistingPrice) {
            sender.sendMessage("§7Previous price: §6$" + decimalFormat.format(oldPrice));
        }
        
        return true;
    }
    
    private void sendHelpMessage(CommandSender sender) {
        sender.sendMessage("§6=== Set Price Commands ===");
        sender.sendMessage("§7/setprice buy <item> <price> §7- Set buy price");
        sender.sendMessage("§7/setprice sell <item> <price> §7- Set sell price");
        sender.sendMessage("");
        sender.sendMessage("§6Examples:");
        sender.sendMessage("§7/setprice buy DIAMOND 100.0");
        sender.sendMessage("§7/setprice sell DIAMOND 80.0");
        sender.sendMessage("");
        sender.sendMessage("§7If item exists: Updates the price");
        sender.sendMessage("§7If item doesn't exist: Creates new price entry");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (!sender.hasPermission("economy.admin")) {
            return completions;
        }
        
        if (args.length == 1) {
            // Tab complete price types
            completions.addAll(Arrays.asList("buy", "sell"));
        } else if (args.length == 2) {
            // Tab complete materials using AutoCompleteUtils
            completions.addAll(autoCompleteUtils.getSuggestions("material", args[1], null));
        } else if (args.length == 3) {
            // Tab complete prices using AutoCompleteUtils
            completions.addAll(autoCompleteUtils.getSuggestions("number", args[2], null));
        } else if (args.length == 4) {
            // Tab complete help
            completions.addAll(Arrays.asList("help"));
        }
        
        return completions;
    }
}
