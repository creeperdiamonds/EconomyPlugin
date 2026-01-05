package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.util.List;
import java.util.stream.Collectors;

public class BalanceCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyManager economyManager;
    private final DecimalFormat decimalFormat;
    
    public BalanceCommand(EconomyPlugin plugin, EconomyManager economyManager) {
        this.economyManager = economyManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Determine target player
        OfflinePlayer target;
        
        if (args.length == 0) {
            // No arguments, show sender's balance
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cConsole must specify a player: /balance <player>");
                return true;
            }
            target = (Player) sender;
        } else {
            // Check permission for viewing other players' balance
            if (!sender.hasPermission("economy.balance.others")) {
                sender.sendMessage("§cYou don't have permission to view other players' balances.");
                return true;
            }
            
            String playerName = args[0];
            @SuppressWarnings("deprecation")
            OfflinePlayer deprecatedTarget = Bukkit.getOfflinePlayer(playerName);
            target = deprecatedTarget;
            
            if (!target.hasPlayedBefore() && !target.isOnline()) {
                sender.sendMessage("§cPlayer '" + playerName + "' not found.");
                return true;
            }
        }
        
        // Get balance and status
        double balance = economyManager.getEconomy().getBalance(target);
        String balanceStatus = economyManager.getEconomy().getBalanceStatus(target);
        
        // Format and send message
        String message = "§6§lBalance: §a$" + decimalFormat.format(balance) + " " + balanceStatus;
        
        if (args.length == 0) {
            // Self balance - add additional info
            message += "\n§7Use §6/balance <player> §7to check others' balance.";
            
            // Show max/min balance info if admin
            if (sender.hasPermission("economy.admin")) {
                message += "\n§7Max: §6$" + decimalFormat.format(economyManager.getEconomy().getMaxBalance()) + 
                          " §7| Min: §6$" + decimalFormat.format(economyManager.getEconomy().getMinBalance());
            }
        } else {
            // Other player's balance
            message = "§6" + target.getName() + "'s " + message;
        }
        
        sender.sendMessage(message);
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("economy.balance.others")) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return null;
    }
}
