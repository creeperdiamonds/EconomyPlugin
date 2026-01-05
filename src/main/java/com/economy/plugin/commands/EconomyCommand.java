package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import com.economy.plugin.storage.EconomyStorage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.text.DecimalFormat;
import java.util.*;
import java.util.stream.Collectors;

public class EconomyCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final EconomyStorage storage;
    private final DecimalFormat decimalFormat;
    
    public EconomyCommand(EconomyPlugin plugin, EconomyManager economyManager, EconomyStorage storage) {
        this.plugin = plugin;
        this.economyManager = economyManager;
        this.storage = storage;
        this.decimalFormat = new DecimalFormat("#,##0.00");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("economy.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command.");
            return true;
        }
        
        if (args.length == 0) {
            sendHelpMessage(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "balance":
            case "bal":
                handleBalance(sender, args);
                break;
                
            case "set":
                handleSet(sender, args);
                break;
                
            case "give":
                handleGive(sender, args);
                break;
                
            case "take":
                handleTake(sender, args);
                break;
                
            case "reset":
                handleReset(sender, args);
                break;
                
            case "top":
            case "balancetop":
            case "baltop":
                handleBalanceTop(sender);
                break;
                
            case "stats":
                handleStats(sender);
                break;
                
            case "save":
                handleSave(sender);
                break;
                
            case "reload":
                handleReload(sender);
                break;
                
            default:
                sendHelpMessage(sender);
                break;
        }
        
        return true;
    }
    
    private void handleBalance(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /economy balance <player>");
            return;
        }
        
        String playerName = args[1];
        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);
        
        if (!storage.hasAccount(target.getUniqueId())) {
            sender.sendMessage("§cPlayer '" + playerName + "' not found or has no economy account.");
            return;
        }
        
        double balance = storage.getBalance(target.getUniqueId());
        String balanceStatus = economyManager.getEconomy().getBalanceStatus(target);
        sender.sendMessage("§6" + target.getName() + "'s balance: §a$" + decimalFormat.format(balance) + " " + balanceStatus);
    }
    
    private void handleSet(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /economy set <player> <amount>");
            return;
        }
        
        String playerName = args[1];
        double amount;
        
        try {
            amount = Double.parseDouble(args[2]);
            if (amount < 0) {
                sender.sendMessage("§cAmount must be positive!");
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount!");
            return;
        }
        
        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);
        
        if (!storage.hasAccount(target.getUniqueId())) {
            storage.createAccount(target.getUniqueId(), playerName);
        }
        
        double oldBalance = storage.getBalance(target.getUniqueId());
        storage.setBalance(target.getUniqueId(), amount);
        
        sender.sendMessage("§aSet " + target.getName() + "'s balance from §6$" + 
                         decimalFormat.format(oldBalance) + " §ato §6$" + decimalFormat.format(amount));
        
        if (target.isOnline()) {
            target.getPlayer().sendMessage("§6Your balance has been set to §a$" + decimalFormat.format(amount));
        }
    }
    
    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /economy give <player> <amount>");
            return;
        }
        
        String playerName = args[1];
        double amount;
        
        try {
            amount = Double.parseDouble(args[2]);
            if (amount <= 0) {
                sender.sendMessage("§cAmount must be positive!");
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount!");
            return;
        }
        
        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);
        
        if (!storage.hasAccount(target.getUniqueId())) {
            storage.createAccount(target.getUniqueId(), playerName);
        }
        
        double oldBalance = storage.getBalance(target.getUniqueId());
        storage.deposit(target.getUniqueId(), amount);
        double newBalance = storage.getBalance(target.getUniqueId());
        
        sender.sendMessage("§aGave §6" + target.getName() + " §a$" + decimalFormat.format(amount) + 
                         " §7(§6$" + decimalFormat.format(oldBalance) + " §7→ §6$" + decimalFormat.format(newBalance) + "§7)");
        
        if (target.isOnline()) {
            target.getPlayer().sendMessage("§aYou received §6$" + decimalFormat.format(amount) + 
                                         " §afrom §6" + sender.getName());
        }
    }
    
    private void handleTake(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /economy take <player> <amount>");
            return;
        }
        
        String playerName = args[1];
        double amount;
        
        try {
            amount = Double.parseDouble(args[2]);
            if (amount <= 0) {
                sender.sendMessage("§cAmount must be positive!");
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount!");
            return;
        }
        
        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);
        
        if (!storage.hasAccount(target.getUniqueId())) {
            sender.sendMessage("§cPlayer '" + playerName + "' not found or has no economy account.");
            return;
        }
        
        double oldBalance = storage.getBalance(target.getUniqueId());
        
        if (!storage.withdraw(target.getUniqueId(), amount)) {
            sender.sendMessage("§c" + target.getName() + " doesn't have enough money! They only have §6$" + 
                             decimalFormat.format(oldBalance));
            return;
        }
        
        double newBalance = storage.getBalance(target.getUniqueId());
        
        sender.sendMessage("§aTook §6$" + decimalFormat.format(amount) + " §afrom §6" + target.getName() + 
                         " §7(§6$" + decimalFormat.format(oldBalance) + " §7→ §6$" + decimalFormat.format(newBalance) + "§7)");
        
        if (target.isOnline()) {
            target.getPlayer().sendMessage("§c$" + decimalFormat.format(amount) + 
                                         " §cwas taken from your account by §6" + sender.getName());
        }
    }
    
    private void handleReset(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /economy reset <player>");
            return;
        }
        
        String playerName = args[1];
        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);
        
        if (!storage.hasAccount(target.getUniqueId())) {
            sender.sendMessage("§cPlayer '" + playerName + "' not found or has no economy account.");
            return;
        }
        
        double oldBalance = storage.getBalance(target.getUniqueId());
        storage.setBalance(target.getUniqueId(), 1000.0);
        
        sender.sendMessage("§aReset " + target.getName() + "'s balance from §6$" + 
                         decimalFormat.format(oldBalance) + " §ato §6$1,000.00");
        
        if (target.isOnline()) {
            target.getPlayer().sendMessage("§cYour balance has been reset to §6$1,000.00");
        }
    }
    
    private void handleBalanceTop(CommandSender sender) {
        Map<UUID, Double> topBalances = storage.getTopBalances(10);
        
        sender.sendMessage("§6§lTop 10 Balances:");
        sender.sendMessage("§7§m-------------------");
        
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : topBalances.entrySet()) {
            String playerName = storage.getPlayerName(entry.getKey());
            double balance = entry.getValue();
            
            String medal = "";
            if (rank == 1) medal = "§6§l🥇 ";
            else if (rank == 2) medal = "§7§l🥈 ";
            else if (rank == 3) medal = "§e§l🥉 ";
            else medal = "§" + rank + ". ";
            
            sender.sendMessage(medal + "§6" + playerName + " §7- §a$" + decimalFormat.format(balance));
            rank++;
        }
        
        sender.sendMessage("§7§m-------------------");
        sender.sendMessage("§7Total players: §6" + storage.getTotalPlayers() + 
                         " §7| Total money: §6$" + decimalFormat.format(storage.getTotalMoney()));
    }
    
    private void handleStats(CommandSender sender) {
        sender.sendMessage("§6§lEconomy Statistics:");
        sender.sendMessage("§7§m-------------------");
        sender.sendMessage("§7Total Players: §6" + storage.getTotalPlayers());
        sender.sendMessage("§7Total Money: §6$" + decimalFormat.format(storage.getTotalMoney()));
        sender.sendMessage("§7Average Balance: §6$" + decimalFormat.format(storage.getTotalMoney() / Math.max(1, storage.getTotalPlayers())));
        sender.sendMessage("§7Auto-save: §6" + (storage.isAutoSave() ? "Enabled" : "Disabled"));
        sender.sendMessage("§7Last Save: §6" + new Date(storage.getLastSaveTime()).toString());
        sender.sendMessage("§7§m-------------------");
    }
    
    private void handleSave(CommandSender sender) {
        storage.saveData();
        sender.sendMessage("§aEconomy data saved manually!");
    }
    
    private void handleReload(CommandSender sender) {
        storage.loadData();
        sender.sendMessage("§aEconomy data reloaded from storage!");
    }
    
    private void sendHelpMessage(CommandSender sender) {
        sender.sendMessage("§6§lEconomy Admin Commands:");
        sender.sendMessage("§7§m-------------------");
        sender.sendMessage("§6/economy balance <player> §7- Check player's balance");
        sender.sendMessage("§6/economy set <player> <amount> §7- Set player's balance");
        sender.sendMessage("§6/economy give <player> <amount> §7- Give money to player");
        sender.sendMessage("§6/economy take <player> <amount> §7- Take money from player");
        sender.sendMessage("§6/economy reset <player> §7- Reset player's balance to $1000");
        sender.sendMessage("§6/economy top §7- Show top 10 balances");
        sender.sendMessage("§6/economy stats §7- Show economy statistics");
        sender.sendMessage("§6/economy save §7- Manually save economy data");
        sender.sendMessage("§6/economy reload §7- Reload economy data from storage");
        sender.sendMessage("§7§m-------------------");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("economy.admin")) {
            return Collections.emptyList();
        }
        
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            completions.addAll(Arrays.asList("balance", "set", "give", "take", "reset", "top", "stats", "save", "reload"));
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            if (Arrays.asList("balance", "set", "give", "take", "reset").contains(subCommand)) {
                // Tab complete player names
                OfflinePlayer[] offlinePlayers = Bukkit.getOfflinePlayers();
                completions.addAll(Arrays.stream(offlinePlayers)
                        .map(OfflinePlayer::getName)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList()));
            }
        }
        
        String current = args[args.length - 1].toLowerCase();
        return completions.stream()
                .filter(completion -> completion.toLowerCase().startsWith(current))
                .collect(Collectors.toList());
    }
}
