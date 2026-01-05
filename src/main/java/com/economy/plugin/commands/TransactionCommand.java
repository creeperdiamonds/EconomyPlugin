package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.logging.TransactionLogger;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;
import java.util.Date;

public class TransactionCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final TransactionLogger logger;
    
    public TransactionCommand(EconomyPlugin plugin, TransactionLogger logger) {
        this.plugin = plugin;
        this.logger = logger;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("economy.transactions")) {
            sender.sendMessage("§cYou don't have permission to use this command.");
            return true;
        }
        
        if (args.length == 0) {
            sendHelpMessage(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "history":
            case "h":
                handleHistory(sender, args);
                break;
                
            case "recent":
            case "r":
                handleRecent(sender, args);
                break;
                
            case "type":
            case "t":
                handleType(sender, args);
                break;
                
            case "clear":
                handleClear(sender);
                break;
                
            case "toggle":
                handleToggle(sender);
                break;
                
            case "stats":
                handleStats(sender);
                break;
                
            default:
                sendHelpMessage(sender);
                break;
        }
        
        return true;
    }
    
    private void handleHistory(CommandSender sender, String[] args) {
        Player player = null;
        int limit = 10;
        
        if (sender instanceof Player) {
            player = (Player) sender;
        }
        
        if (args.length >= 2) {
            if (sender.hasPermission("economy.transactions.others")) {
                player = plugin.getServer().getPlayerExact(args[1]);
                if (player == null) {
                    sender.sendMessage("§cPlayer '" + args[1] + "' not found or not online.");
                    return;
                }
            } else {
                sender.sendMessage("§cYou don't have permission to view other players' transaction history.");
                return;
            }
        }
        
        if (args.length >= 3) {
            try {
                limit = Integer.parseInt(args[2]);
                if (limit < 1) limit = 1;
                if (limit > 50) limit = 50;
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid limit! Use 1-50.");
                return;
            }
        }
        
        if (player == null) {
            sender.sendMessage("§cPlease specify a player or use this command as a player.");
            return;
        }
        
        List<Map<String, Object>> transactions = logger.getPlayerTransactions(player.getUniqueId(), limit);
        
        if (transactions.isEmpty()) {
            sender.sendMessage("§7No transactions found for §6" + player.getName());
            return;
        }
        
        sender.sendMessage("§6§lTransaction History for " + player.getName() + " §7(Last " + transactions.size() + ")");
        sender.sendMessage("§7§m----------------------------");
        
        for (Map<String, Object> transaction : transactions) {
            String timestamp = formatTimestamp((Long) transaction.get("timestamp"));
            String type = (String) transaction.get("type");
            double amount = (Double) transaction.get("amount");
            String reason = (String) transaction.get("reason");
            
            sender.sendMessage("§7" + timestamp + " §6" + type + " §7- §6$" + String.format("%.2f", amount) + " §7- " + reason);
        }
        
        sender.sendMessage("§7§m----------------------------");
        sender.sendMessage("§7Use §6/transactions history [player] [limit] §7for more options");
    }
    
    private void handleRecent(CommandSender sender, String[] args) {
        int limit = 10;
        
        if (args.length >= 2) {
            try {
                limit = Integer.parseInt(args[1]);
                if (limit < 1) limit = 1;
                if (limit > 100) limit = 100;
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid limit! Use 1-100.");
                return;
            }
        }
        
        List<Map<String, Object>> transactions = logger.getRecentTransactions(limit);
        
        if (transactions.isEmpty()) {
            sender.sendMessage("§7No recent transactions found.");
            return;
        }
        
        sender.sendMessage("§6§lRecent Transactions §7(Last " + transactions.size() + ")");
        sender.sendMessage("§7§m----------------------------");
        
        for (Map<String, Object> transaction : transactions) {
            String timestamp = formatTimestamp((Long) transaction.get("timestamp"));
            double amount = (Double) transaction.get("amount");
            String playerName = (String) transaction.get("player_name");
            String reason = (String) transaction.get("reason");
            String targetName = (String) transaction.get("target_name");
            
            String line = "§7" + timestamp + " §8- $" + String.format("%.2f", amount) + " §8- §6" + playerName + " §8- §f" + reason;
            
            if (targetName != null) {
                line += " §8→ §6" + targetName;
            }
            
            sender.sendMessage(line);
        }
        
        sender.sendMessage("§7§m----------------------------");
    }
    
    private void handleType(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /transactions type <type> [limit]");
            return;
        }
        
        TransactionLogger.TransactionType type;
        try {
            type = TransactionLogger.TransactionType.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§cInvalid transaction type! Available types:");
            for (TransactionLogger.TransactionType t : TransactionLogger.TransactionType.values()) {
                sender.sendMessage("§7- §6" + t.name().toLowerCase());
            }
            return;
        }
        
        int limit = 10;
        if (args.length >= 3) {
            try {
                limit = Integer.parseInt(args[2]);
                if (limit < 1) limit = 1;
                if (limit > 50) limit = 50;
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid limit! Use 1-50.");
                return;
            }
        }
        
        List<Map<String, Object>> transactions = logger.getTransactionsByType(type, limit);
        
        if (transactions.isEmpty()) {
            sender.sendMessage("§7No " + type.name().toLowerCase() + " transactions found.");
            return;
        }
        
        sender.sendMessage("§6§l" + type.name() + " Transactions §7(Last " + transactions.size() + ")");
        sender.sendMessage("§7§m----------------------------");
        
        for (Map<String, Object> transaction : transactions) {
            String timestamp = formatTimestamp((Long) transaction.get("timestamp"));
            double amount = (Double) transaction.get("amount");
            String playerName = (String) transaction.get("player_name");
            String reason = (String) transaction.get("reason");
            String targetName = (String) transaction.get("target_name");
            
            String line = "§7" + timestamp + " §8- $" + String.format("%.2f", amount) + " §8- §6" + playerName + " §8- §f" + reason;
            
            if (targetName != null) {
                line += " §8→ §6" + targetName;
            }
            
            sender.sendMessage(line);
        }
        
        sender.sendMessage("§7§m----------------------------");
    }
    
    private void handleClear(CommandSender sender) {
        if (!sender.hasPermission("economy.transactions.clear")) {
            sender.sendMessage("§cYou don't have permission to clear transaction logs.");
            return;
        }
        
        logger.clearTransactions();
        sender.sendMessage("§aTransaction logs have been cleared!");
    }
    
    private void handleToggle(CommandSender sender) {
        if (!sender.hasPermission("economy.transactions.toggle")) {
            sender.sendMessage("§cYou don't have permission to toggle transaction logging.");
            return;
        }
        
        boolean newState = !logger.isEnabled();
        logger.setEnabled(newState);
        
        if (newState) {
            sender.sendMessage("§aTransaction logging has been §6enabled§a!");
        } else {
            sender.sendMessage("§cTransaction logging has been §6disabled§c!");
        }
    }
    
    private void handleStats(CommandSender sender) {
        sender.sendMessage("§6§lTransaction Statistics:");
        sender.sendMessage("§7§m-------------------");
        sender.sendMessage("§7Total Transactions: §6" + logger.getTransactionCount());
        sender.sendMessage("§7Logging Status: §6" + (logger.isEnabled() ? "§aEnabled" : "§cDisabled"));
        sender.sendMessage("§7§m-------------------");
        
        if (logger.isEnabled()) {
            sender.sendMessage("§7Transaction Types:");
            for (TransactionLogger.TransactionType type : TransactionLogger.TransactionType.values()) {
                int count = logger.getTransactionsByType(type, 1000).size();
                if (count > 0) {
                    sender.sendMessage("§7- §6" + type.name().toLowerCase() + "§7: §6" + count);
                }
            }
        }
    }
    
    private void sendHelpMessage(CommandSender sender) {
        sender.sendMessage("§6§lTransaction Commands:");
        sender.sendMessage("§7§m-------------------");
        sender.sendMessage("§6/transactions history [player] [limit] §7- View transaction history");
        sender.sendMessage("§6/transactions recent [limit] §7- View recent transactions");
        sender.sendMessage("§6/transactions type <type> [limit] §7- View transactions by type");
        sender.sendMessage("§6/transactions stats §7- View transaction statistics");
        
        if (sender.hasPermission("economy.transactions.toggle")) {
            sender.sendMessage("§6/transactions toggle §7- Toggle transaction logging");
        }
        
        if (sender.hasPermission("economy.transactions.clear")) {
            sender.sendMessage("§6/transactions clear §7- Clear all transaction logs");
        }
        
        sender.sendMessage("§7§m-------------------");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            completions.addAll(Arrays.asList("history", "recent", "type", "stats", "toggle", "clear"));
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            if (subCommand.equals("type")) {
                for (TransactionLogger.TransactionType type : TransactionLogger.TransactionType.values()) {
                    completions.add(type.name().toLowerCase());
                }
            } else if (subCommand.equals("history") && sender.hasPermission("economy.transactions.others")) {
                completions.addAll(plugin.getServer().getOnlinePlayers().stream()
                        .map(Player::getName)
                        .collect(Collectors.toList()));
            }
        } else if (args.length == 3) {
            String subCommand = args[0].toLowerCase();
            if (Arrays.asList("history", "recent", "type").contains(subCommand)) {
                completions.addAll(Arrays.asList("5", "10", "20", "50"));
            }
        }
        
        String current = args[args.length - 1].toLowerCase();
        return completions.stream()
                .filter(completion -> completion.toLowerCase().startsWith(current))
                .collect(Collectors.toList());
    }
    
    private String formatTimestamp(Long timestamp) {
        if (timestamp == null) return "Unknown";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return sdf.format(new Date(timestamp));
    }
}
