package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.auction.AuctionGUI;
import com.economy.plugin.auction.AuctionManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AuctionHouseCommand implements CommandExecutor {
    
    private final AuctionGUI auctionGUI;
    
    public AuctionHouseCommand(EconomyPlugin plugin, AuctionManager auctionManager) {
        this.auctionGUI = new AuctionGUI(auctionManager);
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }
        
        Player player = (Player) sender;
        
        // Open auction GUI
        auctionGUI.openGUI(player);
        
        return true;
    }
}
