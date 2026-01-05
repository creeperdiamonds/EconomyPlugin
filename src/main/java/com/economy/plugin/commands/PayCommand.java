package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.util.List;
import java.util.stream.Collectors;

public class PayCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final DecimalFormat decimalFormat;
    
    public PayCommand(EconomyPlugin plugin, EconomyManager economyManager) {
        this.plugin = plugin;
        this.economyManager = economyManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length != 2) {
            sender.sendMessage("§cUsage: /pay <player> <amount>");
            sender.sendMessage("§eExample: /pay Steve 100");
            return true;
        }
        
        String targetName = args[0];
        double amount;
        
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount! Please use a valid number.");
            return true;
        }
        
        if (amount <= 0) {
            sender.sendMessage("§cAmount must be greater than 0!");
            return true;
        }
        
        if (amount > 1000000) {
            sender.sendMessage("§cMaximum payment amount is $1,000,000!");
            return true;
        }
        
        // Check if player has enough money
        if (economyManager.getEconomy().getBalance(player) < amount) {
            sender.sendMessage("§cYou don't have enough money!");
            sender.sendMessage("§7Your balance: §6$" + decimalFormat.format(economyManager.getEconomy().getBalance(player)));
            return true;
        }
        
        // Check min balance limit
        if (economyManager.getEconomy().wouldGoBelowMinBalance(player, amount)) {
            double minAllowed = economyManager.getEconomy().getBalance(player) - economyManager.getEconomy().getMinBalance();
            sender.sendMessage("§cThis payment would go below your minimum balance! You can only pay §6$" + decimalFormat.format(minAllowed) + " §cmore.");
            return true;
        }
        
        // Find target player
        Player target = Bukkit.getPlayer(targetName);
        if (target == null) {
            sender.sendMessage("§cPlayer '" + targetName + "' is not online!");
            return true;
        }
        
        // Prevent self-payment
        if (target.equals(player)) {
            sender.sendMessage("§cYou cannot pay yourself!");
            return true;
        }
        
        // Check if target would exceed max balance
        if (economyManager.getEconomy().wouldExceedMaxBalance(target, amount)) {
            double maxAllowed = economyManager.getEconomy().getMaxBalance() - economyManager.getEconomy().getBalance(target);
            sender.sendMessage("§cThis payment would exceed " + target.getName() + "'s maximum balance! They can only receive §6$" + decimalFormat.format(maxAllowed) + " §cmore.");
            return true;
        }
        
        // Process payment
        boolean success = economyManager.getEconomy().withdrawPlayer(player, amount);
        if (!success) {
            sender.sendMessage("§cFailed to withdraw money from your account!");
            return true;
        }
        
        boolean depositSuccess = economyManager.getEconomy().depositPlayer(target, amount);
        if (!depositSuccess) {
            // Refund the money if deposit failed
            economyManager.getEconomy().depositPlayer(player, amount);
            sender.sendMessage("§cFailed to send money! Refunding...");
            return true;
        }
        
        // Log transaction
        plugin.getTransactionLogger().logTransaction(
            player.getUniqueId(),
            player.getName(),
            com.economy.plugin.logging.TransactionLogger.TransactionType.TRANSFER,
            amount,
            "Paid " + target.getName(),
            target.getUniqueId(),
            target.getName()
        );
        
        // Send messages
        sender.sendMessage("§aSuccessfully sent §6$" + decimalFormat.format(amount) + " §ato §6" + target.getName() + "§a!");
        sender.sendMessage("§7Your new balance: §6$" + decimalFormat.format(economyManager.getEconomy().getBalance(player)));
        
        target.sendMessage("§aYou received §6$" + decimalFormat.format(amount) + " §afrom §6" + player.getName() + "§a!");
        target.sendMessage("§7Your new balance: §6$" + decimalFormat.format(economyManager.getEconomy().getBalance(target)));
        
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return null;
    }
}
