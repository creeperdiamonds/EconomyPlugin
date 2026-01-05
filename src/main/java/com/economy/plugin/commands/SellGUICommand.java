package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.gui.SellGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SellGUICommand implements CommandExecutor {
    
    private final EconomyPlugin plugin;
    private final SellGUI sellGUI;
    
    public SellGUICommand(EconomyPlugin plugin, SellGUI sellGUI) {
        this.plugin = plugin;
        this.sellGUI = sellGUI;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }
        
        Player player = (Player) sender;
        sellGUI.openGUI(player);
        
        return true;
    }
}
