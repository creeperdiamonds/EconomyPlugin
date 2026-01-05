package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.ShopSystem;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.util.*;
import java.util.stream.Collectors;

public class ShopCommand implements CommandExecutor, TabCompleter {
    
    private final ShopSystem shopSystem;
    private final DecimalFormat decimalFormat;
    
    public ShopCommand(EconomyPlugin plugin, ShopSystem shopSystem) {
        this.shopSystem = shopSystem;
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
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "buy":
                handleBuy(player, args);
                break;
                
            case "sell":
                handleSell(player, args);
                break;
                
            case "list":
            case "browse":
                handleList(player, args);
                break;
                
            case "info":
                handleInfo(player, args);
                break;
                
            case "cart":
                handleCart(player, args);
                break;
                
            case "create":
                handleCreateShop(player, args);
                break;
                
            case "stats":
                handleStats(player);
                break;
                
            default:
                // Try to buy/sell directly with item name
                handleDirectCommand(player, subCommand, args);
                break;
        }
        
        return true;
    }
    
    private void handleBuy(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /shop buy <item> [amount]");
            return;
        }
        
        String itemName = args[1].toUpperCase();
        Material material;
        
        try {
            material = Material.valueOf(itemName);
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown item: §6" + itemName);
            return;
        }
        
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);
                if (amount <= 0) {
                    player.sendMessage("§cAmount must be positive!");
                    return;
                }
                if (amount > 64) {
                    player.sendMessage("§cMaximum amount is 64!");
                    return;
                }
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid amount!");
                return;
            }
        }
        
        shopSystem.buyItem(player, material, amount);
    }
    
    private void handleSell(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /shop sell <item> [amount]");
            return;
        }
        
        String itemName = args[1].toUpperCase();
        Material material;
        
        try {
            material = Material.valueOf(itemName);
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown item: §6" + itemName);
            return;
        }
        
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
        
        shopSystem.sellItem(player, material, amount);
    }
    
    private void handleList(Player player, String[] args) {
        int page = 1;
        int itemsPerPage = 10;
        
        if (args.length >= 2) {
            try {
                page = Integer.parseInt(args[1]);
                if (page < 1) page = 1;
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid page number!");
                return;
            }
        }
        
        Map<String, ShopSystem.ShopItem> allItems = shopSystem.getAllShopItems();
        List<ShopSystem.ShopItem> itemList = new ArrayList<>(allItems.values());
        
        int totalPages = (int) Math.ceil((double) itemList.size() / itemsPerPage);
        if (page > totalPages) page = totalPages;
        
        int startIndex = (page - 1) * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, itemList.size());
        
        player.sendMessage("§6§lShop Items §7(Page " + page + "/" + totalPages + ")");
        player.sendMessage("§7§m-------------------");
        
        for (int i = startIndex; i < endIndex; i++) {
            ShopSystem.ShopItem item = itemList.get(i);
            String line = "§6" + formatMaterialName(item.getMaterial()) + " §7- " +
                         "§aBuy: §6$" + decimalFormat.format(item.getCurrentBuyPrice()) + " §7| " +
                         "§cSell: §6$" + decimalFormat.format(item.getCurrentSellPrice());
            player.sendMessage(line);
        }
        
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§7Use §6/shop buy <item> [amount] §7or §6/shop sell <item> [amount]");
    }
    
    private void handleInfo(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /shop info <item>");
            return;
        }
        
        String itemName = args[1].toUpperCase();
        Material material;
        
        try {
            material = Material.valueOf(itemName);
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown item: §6" + itemName);
            return;
        }
        
        ShopSystem.ShopItem item = shopSystem.getShopItem(material);
        if (item == null) {
            player.sendMessage("§cThis item is not available in the shop!");
            return;
        }
        
        player.sendMessage("§6§l" + formatMaterialName(material));
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§7Description: §f" + item.getDescription());
        player.sendMessage("§7Buy Price: §a$" + decimalFormat.format(item.getCurrentBuyPrice()));
        player.sendMessage("§7Sell Price: §c$" + decimalFormat.format(item.getCurrentSellPrice()));
        player.sendMessage("§7Demand: §6" + item.getDemand());
        
        // Show bulk discounts
        player.sendMessage("§7Bulk Discounts:");
        player.sendMessage("§7  1x: §6$" + decimalFormat.format(item.getCurrentBuyPrice()));
        player.sendMessage("§7  10x: §6$" + decimalFormat.format(item.getCurrentBuyPrice() * 10 * 0.95));
        player.sendMessage("§7  32x: §6$" + decimalFormat.format(item.getCurrentBuyPrice() * 32 * 0.90));
        player.sendMessage("§7  64x: §6$" + decimalFormat.format(item.getCurrentBuyPrice() * 64 * 0.85));
        
        player.sendMessage("§7§m-------------------");
    }
    
    private void handleCart(Player player, String[] args) {
        if (args.length < 2) {
            showCart(player);
            return;
        }
        
        String cartAction = args[1].toLowerCase();
        switch (cartAction) {
            case "clear":
                clearCart(player);
                break;
            case "buy":
                buyCart(player);
                break;
            default:
                player.sendMessage("§cUsage: /shop cart [clear|buy]");
                break;
        }
    }
    
    private void handleCreateShop(Player player, String[] args) {
        if (!player.hasPermission("economy.shop.create")) {
            player.sendMessage("§cYou don't have permission to create a shop!");
            return;
        }
        
        if (args.length < 2) {
            player.sendMessage("§cUsage: /shop create <shop name>");
            return;
        }
        
        String shopName = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        shopSystem.createPlayerShop(player, shopName);
    }
    
    private void handleStats(Player player) {
        if (!player.hasPermission("economy.shop.stats")) {
            player.sendMessage("§cYou don't have permission to view shop statistics!");
            return;
        }
        
        Map<String, Double> stats = shopSystem.getShopStatistics();
        
        player.sendMessage("§6§lShop Statistics");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§7Total Items: §6" + stats.get("total_items").intValue());
        player.sendMessage("§7Player Shops: §6" + stats.get("player_shops").intValue());
        player.sendMessage("§7Shop Tax: §6" + (stats.get("shop_tax_rate") * 100) + "%");
        player.sendMessage("§7Dynamic Pricing: §6" + (stats.get("dynamic_pricing") == 1.0 ? "Enabled" : "Disabled"));
        player.sendMessage("§7Bulk Discounts: §6" + (stats.get("bulk_discounts") == 1.0 ? "Enabled" : "Disabled"));
        player.sendMessage("§7§m-------------------");
    }
    
    private void handleDirectCommand(Player player, String subCommand, String[] args) {
        // Try to interpret as item name for quick buy/sell
        try {
            Material.valueOf(subCommand.toUpperCase());
            
            if (args.length == 0) {
                // Show info about the item
                handleInfo(player, new String[]{"info", subCommand});
            } else if (args[0].equalsIgnoreCase("buy")) {
                handleBuy(player, new String[]{"buy", subCommand, args.length > 1 ? args[1] : "1"});
            } else if (args[0].equalsIgnoreCase("sell")) {
                handleSell(player, new String[]{"sell", subCommand, args.length > 1 ? args[1] : "1"});
            } else {
                // Assume it's an amount for buying
                handleBuy(player, new String[]{"buy", subCommand, args[0]});
            }
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown command or item: §6" + subCommand);
            sendHelpMessage(player);
        }
    }
    
    private void showCart(Player player) {
        ShopSystem.ShoppingCart cart = shopSystem.getShoppingCart(player.getUniqueId());
        
        if (cart.getItems().isEmpty()) {
            player.sendMessage("§7Your shopping cart is empty!");
            return;
        }
        
        player.sendMessage("§6§lShopping Cart");
        player.sendMessage("§7§m-------------------");
        
        for (Map.Entry<Material, Integer> entry : cart.getItems().entrySet()) {
            Material material = entry.getKey();
            int amount = entry.getValue();
            ShopSystem.ShopItem item = shopSystem.getShopItem(material);
            
            if (item != null) {
                double price = item.getCurrentBuyPrice() * amount;
                player.sendMessage("§6" + amount + "x " + formatMaterialName(material) + " §7- §6$" + 
                                 decimalFormat.format(price));
            }
        }
        
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§7Total: §6$" + decimalFormat.format(cart.getTotalPrice()));
        player.sendMessage("§7Items: §6" + cart.getItemCount());
        player.sendMessage("§7Use §6/shop cart buy §7to purchase all items");
        player.sendMessage("§7Use §6/shop cart clear §7to clear your cart");
    }
    
    private void clearCart(Player player) {
        ShopSystem.ShoppingCart cart = shopSystem.getShoppingCart(player.getUniqueId());
        cart.clear();
        player.sendMessage("§aShopping cart cleared!");
    }
    
    private void buyCart(Player player) {
        ShopSystem.ShoppingCart cart = shopSystem.getShoppingCart(player.getUniqueId());
        
        if (cart.getItems().isEmpty()) {
            player.sendMessage("§cYour shopping cart is empty!");
            return;
        }
        
        // Process each item in cart
        for (Map.Entry<Material, Integer> entry : cart.getItems().entrySet()) {
            shopSystem.buyItem(player, entry.getKey(), entry.getValue());
        }
        
        cart.clear();
        player.sendMessage("§aPurchased all items from your cart!");
    }
    
    private void sendHelpMessage(Player player) {
        player.sendMessage("§6§lShop Commands:");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§6/shop buy <item> [amount] §7- Buy items");
        player.sendMessage("§6/shop sell <item> [amount] §7- Sell items");
        player.sendMessage("§6/shop list [page] §7- Browse shop items");
        player.sendMessage("§6/shop info <item> §7- Get item details");
        player.sendMessage("§6/shop cart [clear|buy] §7- Manage shopping cart");
        player.sendMessage("§6/shop create <name> §7- Create player shop");
        player.sendMessage("§6/shop stats §7- View shop statistics");
        player.sendMessage("§7§m-------------------");
        player.sendMessage("§7Quick usage: §6/shop diamond 10 §7or §6/shop diamond buy 10");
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
            completions.addAll(Arrays.asList("buy", "sell", "list", "browse", "info", "cart", "create", "stats"));
            
            // Add item names for quick access
            for (Material material : Material.values()) {
                if (material.name().startsWith(args[0].toUpperCase())) {
                    completions.add(material.name().toLowerCase());
                }
            }
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            if (Arrays.asList("buy", "sell", "info").contains(subCommand)) {
                // Tab complete material names
                for (Material material : Material.values()) {
                    if (material.name().toLowerCase().startsWith(args[1].toLowerCase())) {
                        completions.add(material.name().toLowerCase());
                    }
                }
            } else if (subCommand.equals("list")) {
                // Suggest page numbers
                for (int i = 1; i <= 5; i++) {
                    completions.add(String.valueOf(i));
                }
            } else if (subCommand.equals("cart")) {
                completions.addAll(Arrays.asList("clear", "buy"));
            }
        } else if (args.length == 3) {
            String subCommand = args[0].toLowerCase();
            if (Arrays.asList("buy", "sell").contains(subCommand)) {
                // Suggest amounts
                completions.addAll(Arrays.asList("1", "5", "10", "32", "64"));
            }
        }
        
        String current = args[args.length - 1].toLowerCase();
        return completions.stream()
                .filter(completion -> completion.toLowerCase().startsWith(current))
                .collect(Collectors.toList());
    }
}
