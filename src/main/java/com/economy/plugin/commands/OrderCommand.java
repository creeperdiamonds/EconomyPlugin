package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.gui.OrderGUI;
import com.economy.plugin.orders.Order;
import com.economy.plugin.orders.OrderManager;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Order command for managing player orders
 */
public class OrderCommand implements CommandExecutor, TabCompleter {
    
    private final OrderManager orderManager;
    private final OrderGUI orderGUI;
    
    public OrderCommand(EconomyPlugin plugin, OrderManager orderManager) {
        this.orderManager = orderManager;
        this.orderGUI = new OrderGUI(plugin, orderManager);
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            openOrderBrowser(player);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "create":
                handleCreate(player, args);
                break;
                
            case "fill":
                handleFill(player, args);
                break;
                
            case "cancel":
                handleCancel(player, args);
                break;
                
            case "list":
                handleList(player);
                break;
                
            case "my":
                handleMyOrders(player);
                break;
                
            case "info":
                handleInfo(player, args);
                break;
                
            default:
                sendHelpMessage(player);
                break;
        }
        
        return true;
    }
    
    private void handleCreate(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage("§cUsage: /order create <item> <amount> <price_per_item> [notes]");
            return;
        }
        
        String itemName = args[1];
        int amount;
        double pricePerItem;
        
        try {
            amount = Integer.parseInt(args[2]);
            if (amount <= 0 || amount > 64) {
                player.sendMessage("§cAmount must be between 1 and 64!");
                return;
            }
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid amount! Please use a number.");
            return;
        }
        
        try {
            pricePerItem = Double.parseDouble(args[3]);
            if (pricePerItem < orderManager.getMinOrderPrice()) {
                player.sendMessage("§cPrice per item must be at least §6$" + String.format("%.2f", orderManager.getMinOrderPrice()) + "§c!");
                return;
            }
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid price! Please use a number.");
            return;
        }
        
        Material material;
        try {
            material = Material.valueOf(itemName.toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown item: §6" + itemName + "§c!");
            return;
        }
        
        String notes = "";
        if (args.length > 4) {
            notes = String.join(" ", Arrays.copyOfRange(args, 4, args.length));
        }
        
        String orderId = orderManager.createOrder(player, material, amount, pricePerItem, notes);
        
        if (orderId != null) {
            player.sendMessage("§aOrder created! Use §e/order list §ato view all orders.");
        }
    }
    
    private void handleFill(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /order fill <order_id>");
            return;
        }
        
        String orderId = args[1];
        orderManager.fillOrder(player, orderId);
    }
    
    private void handleCancel(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /order cancel <order_id>");
            return;
        }
        
        String orderId = args[1];
        orderManager.cancelOrder(player, orderId);
    }
    
    private void handleList(Player player) {
        openOrderBrowser(player);
    }
    
    private void handleMyOrders(Player player) {
        List<Order> myOrders = orderManager.getPlayerActiveOrders(player.getUniqueId());
        
        if (myOrders.isEmpty()) {
            player.sendMessage("§7You have no active orders.");
            return;
        }
        
        player.sendMessage("§6=== Your Orders ===");
        for (Order order : myOrders) {
            player.sendMessage("§7• §6" + order.getOrderId() + " §7- §f" + order.getAmount() + " " + 
                             order.getItem().name().toLowerCase().replace("_", " ") + 
                             " §7for §a$" + String.format("%.2f", order.getTotalPrice()));
        }
        
        player.sendMessage("§7Total: §6" + myOrders.size() + " §7active orders");
    }
    
    private void handleInfo(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /order info <order_id>");
            return;
        }
        
        String orderId = args[1];
        Order order = orderManager.getOrder(orderId);
        
        if (order == null) {
            player.sendMessage("§cOrder not found!");
            return;
        }
        
        orderGUI.openOrderDetails(player, order);
    }
    
    private void openOrderBrowser(Player player) {
        orderGUI.openOrderBrowser(player);
    }
    
    private void sendHelpMessage(Player player) {
        player.sendMessage("§6=== Order Commands ===");
        player.sendMessage("§7/order §7- Open order browser");
        player.sendMessage("§7/order create <item> <amount> <price> [notes] §7- Create order");
        player.sendMessage("§7/order fill <order_id> §7- Fill an order");
        player.sendMessage("§7/order cancel <order_id> §7- Cancel your order");
        player.sendMessage("§7/order list §7- View all orders");
        player.sendMessage("§7/order my §7- View your orders");
        player.sendMessage("§7/order info <order_id> §7- Order details");
        player.sendMessage("");
        player.sendMessage("§6Examples:");
        player.sendMessage("§7/order create DIAMOND 10 50.0");
        player.sendMessage("§7/order fill ORD-1234567890-123");
        player.sendMessage("§7/order cancel ORD-1234567890-123");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player)) {
            return new ArrayList<>();
        }
        
        if (args.length == 1) {
            return Arrays.asList("create", "fill", "cancel", "list", "my", "info");
        }
        
        if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            if (subCommand.equals("create")) {
                // Tab complete material names
                return Arrays.stream(Material.values())
                    .map(Material::name)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .limit(20)
                    .collect(Collectors.toList());
            } else if (subCommand.equals("fill") || subCommand.equals("cancel") || subCommand.equals("info")) {
                // Tab complete order IDs
                List<Order> activeOrders = orderManager.getActiveOrders();
                return activeOrders.stream()
                    .map(Order::getOrderId)
                    .filter(id -> id.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
            }
        }
        
        if (args.length == 3 && args[0].equalsIgnoreCase("create")) {
            // Tab complete amounts
            return Arrays.asList("1", "5", "10", "16", "32", "64");
        }
        
        if (args.length == 4 && args[0].equalsIgnoreCase("create")) {
            // Tab complete prices
            return Arrays.asList("10.0", "25.0", "50.0", "100.0", "500.0");
        }
        
        return new ArrayList<>();
    }
}
