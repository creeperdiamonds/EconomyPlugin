package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import com.economy.plugin.storage.EconomyStorage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.util.*;
import java.util.stream.Collectors;

public class BalanceTopCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final EconomyStorage storage;
    private final DecimalFormat decimalFormat;
    
    public BalanceTopCommand(EconomyPlugin plugin, EconomyStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.economyManager = plugin.getEconomyManager();
        this.decimalFormat = new DecimalFormat("#,##0.00");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        int page = 1;
        int pageSize = 10;
        
        if (args.length > 0) {
            try {
                page = Integer.parseInt(args[0]);
                if (page < 1) page = 1;
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid page number!");
                return true;
            }
        }
        
        if (args.length > 1) {
            try {
                pageSize = Integer.parseInt(args[1]);
                if (pageSize < 5) pageSize = 5;
                if (pageSize > 20) pageSize = 20;
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid page size! Use 5-20.");
                return true;
            }
        }
        
        Map<UUID, Double> topBalances = new HashMap<>();
        
        // Get all players from storage and sync with economy manager
        for (UUID uuid : storage.getAllPlayerUUIDs()) {
            double balance = economyManager.getEconomy().getBalance(plugin.getServer().getOfflinePlayer(uuid));
            
            // Only include players with valid names (not "Unknown" or empty)
            String playerName = storage.getPlayerName(uuid);
            if (playerName != null && !playerName.equals("Unknown") && 
                !playerName.trim().isEmpty() && !playerName.endsWith("...")) {
                topBalances.put(uuid, balance);
            }
        }
        
        // Sort by balance
        topBalances = topBalances.entrySet().stream()
                .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed())
                .limit(page * pageSize)
                .collect(LinkedHashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), LinkedHashMap::putAll);
        
        int startIndex = (page - 1) * pageSize;
        int endIndex = Math.min(startIndex + pageSize, topBalances.size());
        
        if (startIndex >= topBalances.size()) {
            sender.sendMessage("§cPage " + page + " doesn't exist!");
            return true;
        }
        
        sender.sendMessage("§6§lTop Balances §7(Page " + page + ")");
        sender.sendMessage("§7§m-------------------");
        
        List<Map.Entry<UUID, Double>> entries = new ArrayList<>(topBalances.entrySet());
        
        for (int i = startIndex; i < endIndex; i++) {
            Map.Entry<UUID, Double> entry = entries.get(i);
            String playerName = storage.getPlayerName(entry.getKey());
            double balance = entry.getValue();
            int rank = i + 1;
            
            String medal = "";
            if (rank == 1) medal = "§6§l🥇 ";
            else if (rank == 2) medal = "§7§l🥈 ";
            else if (rank == 3) medal = "§e§l🥉 ";
            else medal = "§" + rank + ". ";
            
            sender.sendMessage(medal + "§6" + playerName + " §7- §a$" + decimalFormat.format(balance));
        }
        
        sender.sendMessage("§7§m-------------------");
        
        int totalPages = (int) Math.ceil((double) topBalances.size() / pageSize);
        sender.sendMessage("§7Showing §6" + (startIndex + 1) + "-" + endIndex + " §7of §6" + topBalances.size() + 
                         " §7players §7(Page §6" + page + "§7/§6" + totalPages + "§7)");
        
        if (sender instanceof Player) {
            sender.sendMessage("§7Use: §6/baltop [page] [size]");
        }
        
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Suggest page numbers
            for (int i = 1; i <= 5; i++) {
                completions.add(String.valueOf(i));
            }
        } else if (args.length == 2) {
            // Suggest page sizes
            completions.addAll(Arrays.asList("5", "10", "15", "20"));
        }
        
        String current = args[args.length - 1].toLowerCase();
        return completions.stream()
                .filter(completion -> completion.toLowerCase().startsWith(current))
                .collect(Collectors.toList());
    }
}
