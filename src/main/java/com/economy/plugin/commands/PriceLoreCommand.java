package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.utils.ItemLoreManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PriceLoreCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final ItemLoreManager itemLoreManager;
    
    public PriceLoreCommand(EconomyPlugin plugin, ItemLoreManager itemLoreManager) {
        this.plugin = plugin;
        this.itemLoreManager = itemLoreManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("economy.pricelore")) {
            sender.sendMessage("§cYou don't have permission to use this command.");
            return true;
        }
        
        if (args.length == 0) {
            sendHelpMessage(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "toggle":
                handleToggle(sender);
                break;
                
            case "enable":
                handleEnable(sender);
                break;
                
            case "disable":
                handleDisable(sender);
                break;
                
            case "status":
                handleStatus(sender);
                break;
                
            case "update":
                handleUpdate(sender);
                break;
                
            case "reload":
                handleReload(sender);
                break;
                
            case "config":
                handleConfig(sender, args);
                break;
                
            default:
                sendHelpMessage(sender);
                break;
        }
        
        return true;
    }
    
    private void handleToggle(CommandSender sender) {
        boolean newState = !itemLoreManager.isEnabled();
        itemLoreManager.setEnabled(newState);
        
        if (newState) {
            sender.sendMessage("§aPrice display on items has been §2enabled§a!");
        } else {
            sender.sendMessage("§cPrice display on items has been §4disabled§c!");
        }
    }
    
    private void handleEnable(CommandSender sender) {
        if (itemLoreManager.isEnabled()) {
            sender.sendMessage("§7Price display is already enabled.");
            return;
        }
        
        itemLoreManager.setEnabled(true);
        sender.sendMessage("§aPrice display on items has been §2enabled§a!");
    }
    
    private void handleDisable(CommandSender sender) {
        if (!itemLoreManager.isEnabled()) {
            sender.sendMessage("§7Price display is already disabled.");
            return;
        }
        
        itemLoreManager.setEnabled(false);
        sender.sendMessage("§cPrice display on items has been §4disabled§c!");
    }
    
    private void handleStatus(CommandSender sender) {
        sender.sendMessage("§6§lPrice Lore Status");
        sender.sendMessage("§7§m----------------------------");
        sender.sendMessage("§7Enabled: " + (itemLoreManager.isEnabled() ? "§2Yes" : "§4No"));
        sender.sendMessage("§7Show Sell Price: " + (itemLoreManager.isShowSellPrice() ? "§2Yes" : "§4No"));
        sender.sendMessage("§7Show Buy Price: " + (itemLoreManager.isShowBuyPrice() ? "§2Yes" : "§4No"));
        sender.sendMessage("§7Price Format: §f" + itemLoreManager.getPriceFormat());
        sender.sendMessage("§7Sell Color: " + itemLoreManager.getSellColor() + "Example");
        sender.sendMessage("§7Buy Color: " + itemLoreManager.getBuyColor() + "Example");
        sender.sendMessage("§7§m----------------------------");
    }
    
    private void handleUpdate(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return;
        }
        
        Player player = (Player) sender;
        if (!itemLoreManager.isEnabled()) {
            player.sendMessage("§cPrice display is disabled. Enable it first with §6/pricelore enable§c.");
            return;
        }
        
        itemLoreManager.updateInventoryPriceLore(player);
        player.sendMessage("§aUpdated price lore for all items in your inventory!");
    }
    
    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("economy.pricelore.admin")) {
            sender.sendMessage("§cYou don't have permission to reload the configuration.");
            return;
        }
        
        itemLoreManager.reloadConfig();
        sender.sendMessage("§aPrice lore configuration has been reloaded!");
    }
    
    private void handleConfig(CommandSender sender, String[] args) {
        if (!sender.hasPermission("economy.pricelore.admin")) {
            sender.sendMessage("§cYou don't have permission to change configuration.");
            return;
        }
        
        if (args.length < 3) {
            sender.sendMessage("§cUsage: §6/pricelore config <setting> <value>");
            sender.sendMessage("§7Available settings: §fsell_color, buy_color, price_format, show_sell_price, show_buy_price");
            return;
        }
        
        String setting = args[1].toLowerCase();
        String value = args[2];
        
        switch (setting) {
            case "sell_color":
                itemLoreManager.setSellColor(value);
                sender.sendMessage("§aSell color set to: " + value + "Example");
                break;
                
            case "buy_color":
                itemLoreManager.setBuyColor(value);
                sender.sendMessage("§aBuy color set to: " + value + "Example");
                break;
                
            case "price_format":
                itemLoreManager.setPriceFormat(value);
                sender.sendMessage("§aPrice format set to: " + value);
                break;
                
            case "show_sell_price":
                boolean showSell = Boolean.parseBoolean(value);
                itemLoreManager.setShowSellPrice(showSell);
                sender.sendMessage("§aShow sell price set to: " + (showSell ? "§2Yes" : "§4No"));
                break;
                
            case "show_buy_price":
                boolean showBuy = Boolean.parseBoolean(value);
                itemLoreManager.setShowBuyPrice(showBuy);
                sender.sendMessage("§aShow buy price set to: " + (showBuy ? "§2Yes" : "§4No"));
                break;
                
            default:
                sender.sendMessage("§cUnknown setting: " + setting);
                break;
        }
    }
    
    private void sendHelpMessage(CommandSender sender) {
        sender.sendMessage("§6§lPrice Lore Command Help");
        sender.sendMessage("§7§m----------------------------");
        sender.sendMessage("§6/pricelore toggle §7- Toggle price display on/off");
        sender.sendMessage("§6/pricelore enable §7- Enable price display");
        sender.sendMessage("§6/pricelore disable §7- Disable price display");
        sender.sendMessage("§6/pricelore status §7- Show current settings");
        sender.sendMessage("§6/pricelore update §7- Update price lore in inventory");
        sender.sendMessage("§6/pricelore reload §7- Reload configuration");
        sender.sendMessage("§6/pricelore config <setting> <value> §7- Change settings");
        sender.sendMessage("§7§m----------------------------");
        sender.sendMessage("§7§oShows item prices directly on items!");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("economy.pricelore")) {
            return Arrays.asList();
        }
        
        if (args.length == 1) {
            List<String> completions = Arrays.asList("toggle", "enable", "disable", "status", "update", "reload", "config");
            return filterCompletions(completions, args[0]);
        }
        
        if (args.length == 2 && args[0].equalsIgnoreCase("config")) {
            List<String> completions = Arrays.asList("sell_color", "buy_color", "price_format", "show_sell_price", "show_buy_price");
            return filterCompletions(completions, args[1]);
        }
        
        return Arrays.asList();
    }
    
    private List<String> filterCompletions(List<String> completions, String input) {
        List<String> filtered = new ArrayList<>();
        String lowerInput = input.toLowerCase();
        
        for (String completion : completions) {
            if (completion.toLowerCase().startsWith(lowerInput)) {
                filtered.add(completion);
            }
        }
        
        return filtered;
    }
}