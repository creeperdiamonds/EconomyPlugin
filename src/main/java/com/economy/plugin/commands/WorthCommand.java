package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class WorthCommand implements CommandExecutor {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    
    public WorthCommand(EconomyPlugin plugin, EconomyManager economyManager) {
        this.plugin = plugin;
        this.economyManager = economyManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            economyManager.showHandWorth(player);
            return true;
        }
        
        String itemName = args[0].toUpperCase();
        
        if (itemName.equals("HAND")) {
            economyManager.showHandWorth(player);
            return true;
        }
        
        try {
            Material material = Material.valueOf(itemName);
            economyManager.showItemWorth(player, material);
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cInvalid item: " + args[0]);
            player.sendMessage("§eUsage: /worth [item|hand]");
        }
        
        return true;
    }
}
