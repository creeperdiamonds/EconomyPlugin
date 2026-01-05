package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.VipBuffManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Debug command to test VIP system
 */
public class DebugVipCommand implements CommandExecutor {
    
    private final EconomyPlugin plugin;
    private final VipBuffManager vipBuffManager;
    
    public DebugVipCommand(EconomyPlugin plugin, VipBuffManager vipBuffManager) {
        this.plugin = plugin;
        this.vipBuffManager = vipBuffManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("economy.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command!");
            return true;
        }
        
        sender.sendMessage("§6=== VIP System Debug ===");
        
        // Check if VIP system is enabled
        sender.sendMessage("§7VIP System Enabled: " + (vipBuffManager.isEnabled() ? "§aYes" : "§cNo"));
        
        // Check current VIP players
        sender.sendMessage("§7Current VIP Players: " + vipBuffManager.getVipPlayers().size());
        
        if (sender instanceof Player) {
            Player player = (Player) sender;
            sender.sendMessage("§7Your VIP Status: " + vipBuffManager.getVipInfo(player));
            sender.sendMessage("§7Your Multiplier: " + vipBuffManager.getSellMultiplier(player));
        }
        
        // Test adding a VIP
        if (args.length > 0 && args[0].equalsIgnoreCase("test")) {
            String testName = sender.getName();
            double testMultiplier = 2.0;
            
            sender.sendMessage("§eTesting VIP addition...");
            vipBuffManager.addVipPlayer(testName, testMultiplier);
            sender.sendMessage("§aTest completed. Check logs for details.");
            
            // Check if it was added
            double multiplier = vipBuffManager.getVipMultiplier(testName);
            sender.sendMessage("§7Retrieved multiplier for " + testName + ": " + multiplier);
            
            // List all VIPs
            sender.sendMessage("§7All VIP players:");
            vipBuffManager.getVipPlayers().forEach((name, mult) -> 
                sender.sendMessage("§7  " + name + ": " + mult)
            );
        }
        
        // Test config saving
        if (args.length > 0 && args[0].equalsIgnoreCase("config")) {
            sender.sendMessage("§eTesting config save...");
            vipBuffManager.reloadConfig();
            sender.sendMessage("§aConfig reloaded. Check if VIPs persist.");
            
            // Check if VIPs still exist after reload
            sender.sendMessage("§7VIPs after reload: " + vipBuffManager.getVipPlayers().size());
        }
        
        return true;
    }
}