package com.economy.plugin.utils;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.PriceManager;
import com.economy.plugin.orders.OrderManager;
import com.economy.plugin.orders.Order;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Utility class for auto-completion suggestions
 */
public class AutoCompleteUtils {
    
    private final EconomyPlugin plugin;
    private final PriceManager priceManager;
    private final OrderManager orderManager;
    
    public AutoCompleteUtils(EconomyPlugin plugin, PriceManager priceManager, OrderManager orderManager) {
        this.plugin = plugin;
        this.priceManager = priceManager;
        this.orderManager = orderManager;
    }
    
    /**
     * Get material suggestions based on input
     */
    public List<String> getMaterialSuggestions(String input, boolean onlyPriced) {
        List<Material> materials = onlyPriced ? 
            Arrays.stream(Material.values())
                .filter(m -> priceManager.hasPrice(m))
                .collect(Collectors.toList()) :
            Arrays.asList(Material.values());
        
        return materials.stream()
            .map(Material::name)
            .filter(name -> name.toLowerCase().startsWith(input.toLowerCase()))
            .sorted()
            .limit(20)
            .collect(Collectors.toList());
    }
    
    /**
     * Get player name suggestions
     */
    public List<String> getPlayerSuggestions(String input) {
        return plugin.getServer().getOnlinePlayers().stream()
            .map(Player::getName)
            .filter(name -> name.toLowerCase().startsWith(input.toLowerCase()))
            .sorted()
            .limit(20)
            .collect(Collectors.toList());
    }
    
    /**
     * Get order ID suggestions
     */
    public List<String> getOrderSuggestions(String input) {
        List<Order> orders = orderManager.getActiveOrders();
        
        return orders.stream()
            .map(Order::getOrderId)
            .filter(id -> id.toLowerCase().startsWith(input.toLowerCase()))
            .sorted()
            .limit(20)
            .collect(Collectors.toList());
    }
    
    /**
     * Get player's own order suggestions
     */
    public List<String> getPlayerOrderSuggestions(String input, Player player) {
        List<Order> orders = orderManager.getPlayerActiveOrders(player.getUniqueId());
        
        return orders.stream()
            .map(Order::getOrderId)
            .filter(id -> id.toLowerCase().startsWith(input.toLowerCase()))
            .sorted()
            .limit(20)
            .collect(Collectors.toList());
    }
    
    /**
     * Get number suggestions
     */
    public List<String> getNumberSuggestions(String input) {
        List<String> suggestions = new ArrayList<>();
        
        // Common amounts
        suggestions.addAll(Arrays.asList("1", "5", "10", "16", "32", "64"));
        
        // Price suggestions
        suggestions.addAll(Arrays.asList("1.0", "5.0", "10.0", "25.0", "50.0", "100.0", "500.0", "1000.0"));
        
        // VIP multiplier suggestions
        suggestions.addAll(Arrays.asList("1.5", "2.0", "2.5", "3.0"));
        
        return suggestions.stream()
            .filter(suggestion -> suggestion.startsWith(input))
            .sorted()
            .limit(10)
            .collect(Collectors.toList());
    }
    
    /**
     * Get command suggestions for main economy commands
     */
    public List<String> getCommandSuggestions(String input) {
        List<String> commands = Arrays.asList(
            "balance", "bal", "pay", "worth", "sell", "sellall", "sellgui",
            "buy", "shop", "order", "pricelore", "vip", "economy", "balancetop",
            "transactions", "auctionhouse", "ah", "setprice"
        );
        
        return commands.stream()
            .filter(cmd -> cmd.toLowerCase().startsWith(input.toLowerCase()))
            .sorted()
            .limit(20)
            .collect(Collectors.toList());
    }
    
    /**
     * Get subcommand suggestions for specific commands
     */
    public List<String> getSubCommandSuggestions(String command, String input) {
        switch (command.toLowerCase()) {
            case "balance":
            case "bal":
                return Arrays.asList("top", "help");
                
            case "sell":
                return Arrays.asList("hand", "all", "inventory", "gui");
                
            case "sellall":
                return getMaterialSuggestions(input, true);
                
            case "buy":
                return getMaterialSuggestions(input, true);
                
            case "shop":
                return Arrays.asList("buy", "sell", "info", "help");
                
            case "order":
                return Arrays.asList("create", "fill", "cancel", "list", "my", "info", "help");
                
            case "pricelore":
                return Arrays.asList("toggle", "status", "update", "config", "reload", "help");
                
            case "vip":
                return Arrays.asList("add", "remove", "list", "info", "enable", "disable", "setdefault", "reload", "help");
                
            case "economy":
                return Arrays.asList("balance", "give", "take", "set", "reset", "reload", "stats", "help");
                
            case "balancetop":
                return Arrays.asList("1", "2", "3", "5", "10", "help");
                
            case "transactions":
                return Arrays.asList("view", "clear", "toggle", "stats", "help");
                
            case "setprice":
                return Arrays.asList("buy", "sell", "help");
                
            default:
                return new ArrayList<>();
        }
    }
    
    /**
     * Get boolean suggestions (true/false)
     */
    public List<String> getBooleanSuggestions(String input) {
        return Arrays.asList("true", "false").stream()
            .filter(bool -> bool.startsWith(input.toLowerCase()))
            .collect(Collectors.toList());
    }
    
    /**
     * Get time suggestions (for durations)
     */
    public List<String> getTimeSuggestions(String input) {
        return Arrays.asList("1h", "2h", "6h", "12h", "24h", "1d", "7d", "30d").stream()
            .filter(time -> time.startsWith(input.toLowerCase()))
            .collect(Collectors.toList());
    }
    
    /**
     * Get permission suggestions
     */
    public List<String> getPermissionSuggestions(String input) {
        return Arrays.asList(
            "economy.*", "economy.admin", "economy.vip.admin", "economy.order",
            "economy.balance", "economy.pay", "economy.sell", "economy.buy",
            "economy.worth", "economy.pricelore", "economy.transactions"
        ).stream()
            .filter(perm -> perm.toLowerCase().startsWith(input.toLowerCase()))
            .collect(Collectors.toList());
    }
    
    /**
     * Get UUID suggestions (for admin commands)
     */
    public List<String> getUuidSuggestions(String input) {
        return plugin.getServer().getOnlinePlayers().stream()
            .map(p -> p.getUniqueId().toString())
            .filter(uuid -> uuid.toLowerCase().startsWith(input.toLowerCase()))
            .limit(20)
            .collect(Collectors.toList());
    }
    
    /**
     * Get world suggestions
     */
    public List<String> getWorldSuggestions(String input) {
        return plugin.getServer().getWorlds().stream()
            .map(world -> world.getName())
            .filter(name -> name.toLowerCase().startsWith(input.toLowerCase()))
            .collect(Collectors.toList());
    }
    
    /**
     * Get help suggestions
     */
    public List<String> getHelpSuggestions(String input) {
        return Arrays.asList("help", "?").stream()
            .filter(help -> help.startsWith(input.toLowerCase()))
            .collect(Collectors.toList());
    }
    
    /**
     * Generic suggestion method that tries to find the best match
     */
    public List<String> getSuggestions(String type, String input, Player player) {
        switch (type.toLowerCase()) {
            case "material":
                return getMaterialSuggestions(input, false);
            case "priced_material":
                return getMaterialSuggestions(input, true);
            case "player":
                return getPlayerSuggestions(input);
            case "order":
                return getOrderSuggestions(input);
            case "player_order":
                return getPlayerOrderSuggestions(input, player);
            case "number":
                return getNumberSuggestions(input);
            case "command":
                return getCommandSuggestions(input);
            case "boolean":
                return getBooleanSuggestions(input);
            case "time":
                return getTimeSuggestions(input);
            case "permission":
                return getPermissionSuggestions(input);
            case "uuid":
                return getUuidSuggestions(input);
            case "world":
                return getWorldSuggestions(input);
            case "help":
                return getHelpSuggestions(input);
            default:
                return new ArrayList<>();
        }
    }
}
