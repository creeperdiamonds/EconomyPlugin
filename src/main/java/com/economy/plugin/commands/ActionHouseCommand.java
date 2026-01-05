package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ActionHouseCommand implements CommandExecutor {
    
    private final EconomyPlugin plugin;
    private final EconomyManager economyManager;
    
    public ActionHouseCommand(EconomyPlugin plugin, EconomyManager economyManager) {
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
        
        player.sendMessage("§6§lAuction House");
        player.sendMessage("§eAuction House feature is coming soon!");
        player.sendMessage("§7This will allow players to list items");
        player.sendMessage("§7for other players to purchase.");
        player.sendMessage("§eCurrent economy commands:");
        player.sendMessage("§7/worth [item] - Check item worth");
        player.sendMessage("§7/sell [hand|all|item] - Sell items");
        player.sendMessage("§7/sellall [item] - Sell all items");
        player.sendMessage("§7/sellgui - Open sell GUI");
        player.sendMessage("§7/buy <item> [amount] - Buy items");
        
        return true;
    }
}