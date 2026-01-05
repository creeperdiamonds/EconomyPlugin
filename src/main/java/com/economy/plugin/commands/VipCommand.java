package com.economy.plugin.commands;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.VipBuffManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Command to manage VIP economy buffs
 */
public class VipCommand implements CommandExecutor, TabCompleter {
    
    private final EconomyPlugin plugin;
    private final VipBuffManager vipBuffManager;
    
    public VipCommand(EconomyPlugin plugin, VipBuffManager vipBuffManager) {
        this.plugin = plugin;
        this.vipBuffManager = vipBuffManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("economy.vip.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command!");
            return true;
        }
        
        if (args.length == 0) {
            sendHelpMessage(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "add":
                handleAdd(sender, args);
                break;
                
            case "remove":
                handleRemove(sender, args);
                break;
                
            case "list":
                handleList(sender);
                break;
                
            case "info":
                handleInfo(sender, args);
                break;
                
            case "reload":
                handleReload(sender);
                break;
                
            case "enable":
            case "disable":
                handleToggle(sender, subCommand.equals("enable"));
                break;
                
            case "setdefault":
                handleSetDefault(sender, args);
                break;
                
            default:
                sendHelpMessage(sender);
                break;
        }
        
        return true;
    }
    
    private void handleAdd(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /vip add <player|uuid> <multiplier>");
            return;
        }
        
        String identifier = args[1];
        double multiplier;
        
        try {
            multiplier = Double.parseDouble(args[2]);
            if (multiplier < 1.0) {
                sender.sendMessage("§cMultiplier must be at least 1.0!");
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid multiplier! Use a number like 1.5, 2.0, etc.");
            return;
        }
        
        // Validate if it's a player name
        if (!identifier.contains("-")) { // Likely a username, not UUID
            Player target = Bukkit.getPlayer(identifier);
            if (target == null) {
                sender.sendMessage("§cPlayer '" + identifier + "' is not online!");
                sender.sendMessage("§7Tip: Use UUID for offline players or exact username.");
                return;
            }
            identifier = target.getName();
        }
        
        vipBuffManager.addVipPlayer(identifier, multiplier);
        
        double bonusPercent = (multiplier - 1.0) * 100;
        sender.sendMessage("§aAdded VIP: §6" + identifier + " §7(§e+" + String.format("%.1f", bonusPercent) + "%§7 bonus)");
    }
    
    private void handleRemove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vip remove <player|uuid>");
            return;
        }
        
        String identifier = args[1];
        
        if (vipBuffManager.removeVipPlayer(identifier)) {
            sender.sendMessage("§aRemoved VIP: §6" + identifier);
        } else {
            sender.sendMessage("§cVIP player '" + identifier + "' not found!");
        }
    }
    
    private void handleList(CommandSender sender) {
        Map<String, Double> vipPlayers = vipBuffManager.getVipPlayers();
        
        if (vipPlayers.isEmpty()) {
            sender.sendMessage("§7No VIP players configured.");
            return;
        }
        
        sender.sendMessage("§6=== VIP Players ===");
        for (Map.Entry<String, Double> entry : vipPlayers.entrySet()) {
            double bonusPercent = (entry.getValue() - 1.0) * 100;
            sender.sendMessage("§7• §6" + entry.getKey() + " §7(§e+" + String.format("%.1f", bonusPercent) + "%§7)");
        }
        
        sender.sendMessage("§7Total: §6" + vipPlayers.size() + " §7VIP players");
    }
    
    private void handleInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            if (sender instanceof Player) {
                Player player = (Player) sender;
                sender.sendMessage(vipBuffManager.getVipInfo(player));
            } else {
                sender.sendMessage("§cUsage: /vip info <player>");
            }
            return;
        }
        
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§cPlayer '" + args[1] + "' not found!");
            return;
        }
        
        sender.sendMessage("§6VIP Info for §7" + target.getName() + ":");
        sender.sendMessage(vipBuffManager.getVipInfo(target));
    }
    
    private void handleReload(CommandSender sender) {
        vipBuffManager.reloadConfig();
        sender.sendMessage("§aVIP configuration reloaded!");
    }
    
    private void handleToggle(CommandSender sender, boolean enable) {
        vipBuffManager.setEnabled(enable);
        sender.sendMessage("§aVIP system " + (enable ? "§aenabled" : "§cdisabled") + "!");
    }
    
    private void handleSetDefault(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vip setdefault <multiplier>");
            return;
        }
        
        double multiplier;
        try {
            multiplier = Double.parseDouble(args[1]);
            if (multiplier < 1.0) {
                sender.sendMessage("§cMultiplier must be at least 1.0!");
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid multiplier! Use a number like 1.5, 2.0, etc.");
            return;
        }
        
        vipBuffManager.setDefaultMultiplier(multiplier);
        double bonusPercent = (multiplier - 1.0) * 100;
        sender.sendMessage("§aDefault VIP multiplier set to §6" + multiplier + " §7(§e+" + String.format("%.1f", bonusPercent) + "%§7)");
    }
    
    private void sendHelpMessage(CommandSender sender) {
        sender.sendMessage("§6=== VIP Buff Commands ===");
        sender.sendMessage("§7/vip add <player|uuid> <multiplier> §7- Add VIP with bonus");
        sender.sendMessage("§7/vip remove <player|uuid> §7- Remove VIP status");
        sender.sendMessage("§7/vip list §7- Show all VIP players");
        sender.sendMessage("§7/vip info [player] §7- Check VIP status");
        sender.sendMessage("§7/vip enable/disable §7- Toggle VIP system");
        sender.sendMessage("§7/vip setdefault <multiplier> §7- Set default multiplier");
        sender.sendMessage("§7/vip reload §7- Reload configuration");
        sender.sendMessage("§7");
        sender.sendMessage("§6Multipliers: §71.5 = 50% bonus, §72.0 = 100% bonus, §73.0 = 200% bonus");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("economy.vip.admin")) {
            return new ArrayList<>();
        }
        
        if (args.length == 1) {
            return Arrays.asList("add", "remove", "list", "info", "enable", "disable", "setdefault", "reload");
        }
        
        if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            if (subCommand.equals("add") || subCommand.equals("remove") || subCommand.equals("info")) {
                // Return online player names
                return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
            }
        }
        
        if (args.length == 3 && args[0].equalsIgnoreCase("add")) {
            return Arrays.asList("1.5", "2.0", "2.5", "3.0");
        }
        
        if (args.length == 2 && args[0].equalsIgnoreCase("setdefault")) {
            return Arrays.asList("1.5", "2.0", "2.5", "3.0");
        }
        
        return new ArrayList<>();
    }
}
