package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SellAllCommand implements CommandExecutor {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    
    public SellAllCommand(EconomyPlugin plugin, EconomyManager economyManager) {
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
            economyManager.sellAllItems(player);
            return true;
        }
        
        try {
            Material material = Material.valueOf(args[0].toUpperCase());
            economyManager.sellSpecificItem(player, material);
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cInvalid item: " + args[0]);
            player.sendMessage("§eUsage: /sellall [item]");
        }
        
        return true;
    }
}
