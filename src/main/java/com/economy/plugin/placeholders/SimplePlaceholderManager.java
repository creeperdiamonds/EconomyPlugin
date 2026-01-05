package com.economy.plugin.placeholders;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.CustomEconomy;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;

public class SimplePlaceholderManager {
    
    private final EconomyPlugin plugin;
    private final CustomEconomy economy;
    private final DecimalFormat decimalFormat;
    private final Map<String, Placeholder> placeholders;
    
    @FunctionalInterface
    private interface Placeholder {
        String replace(Player player);
    }
    
    public SimplePlaceholderManager(EconomyPlugin plugin, CustomEconomy economy, EconomyManager economyManager) {
        this.plugin = plugin;
        this.economy = economy;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        this.placeholders = new HashMap<>();
        
        registerPlaceholders();
    }
    
    private void registerPlaceholders() {
        // Basic economy placeholders
        placeholders.put("balance", player -> formatMoney(economy.getBalance(player)));
        placeholders.put("balance_formatted", player -> formatMoney(economy.getBalance(player)));
        placeholders.put("balance_short", this::getBalanceShort);
        placeholders.put("balance_comma", this::getBalanceComma);
        
        // Player info placeholders
        placeholders.put("player_name", Player::getName);
        placeholders.put("player_displayname", Player::getDisplayName);
        
        // Server info placeholders
        placeholders.put("server_online", player -> String.valueOf(plugin.getServer().getOnlinePlayers().size()));
        placeholders.put("online", player -> String.valueOf(plugin.getServer().getOnlinePlayers().size()));
        placeholders.put("online_players", player -> String.valueOf(plugin.getServer().getOnlinePlayers().size()));
        
        // Time placeholders
        placeholders.put("current_time", player -> new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date()));
        placeholders.put("current_date", player -> new java.text.SimpleDateFormat("MM/dd/yyyy").format(new java.util.Date()));
        placeholders.put("server_time", player -> new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date()));
        placeholders.put("time", player -> new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date()));
        placeholders.put("playtime", this::getPlaytimeFormatted);
        
        // Rank placeholder
        placeholders.put("rank", this::getPlayerRank);
        
        // Special placeholders for scoreboard/tab
        placeholders.put("scoreboard_balance", player -> formatMoney(economy.getBalance(player)));
        placeholders.put("tab_balance", player -> getBalanceShort(player));
        placeholders.put("tab_prefix", player -> "[$" + getBalanceShort(player) + "] ");
        
        // Additional aliases
        placeholders.put("bal", player -> getBalanceShort(player));
        placeholders.put("money", player -> formatMoney(economy.getBalance(player)));
        placeholders.put("cash", player -> formatMoney(economy.getBalance(player)));
    }
    
    public String replacePlaceholders(Player player, String text) {
        for (Map.Entry<String, Placeholder> entry : placeholders.entrySet()) {
            String placeholder = "%" + entry.getKey() + "%";
            if (text.contains(placeholder)) {
                String replacement = entry.getValue().replace(player);
                text = text.replace(placeholder, replacement);
            }
        }
        return text;
    }
    
    private String formatMoney(double amount) {
        return "$" + decimalFormat.format(amount);
    }
    
    private String getBalanceShort(Player player) {
        double balance = economy.getBalance(player);
        if (balance >= 1000000) {
            return String.format("%.1fM", balance / 1000000);
        } else if (balance >= 1000) {
            return String.format("%.1fK", balance / 1000);
        }
        return String.format("%.0f", balance);
    }
    
    private String getBalanceComma(Player player) {
        return String.format("%,.0f", economy.getBalance(player));
    }
    
    private String getPlayerRank(Player player) {
        // Simple rank based on balance - could be enhanced with actual ranking system
        double balance = economy.getBalance(player);
        if (balance >= 1000000) return "§6Millionaire";
        if (balance >= 100000) return "§eWealthy";
        if (balance >= 10000) return "§2Rich";
        if (balance >= 1000) return "§aComfortable";
        return "§7Starter";
    }
    
    private String getPlaytimeFormatted(Player player) {
        // Get player's total playtime in ticks
        long ticks = player.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE);
        long minutes = ticks / (20 * 60);
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours % 24, minutes % 60);
        } else if (hours > 0) {
            return String.format("%dh %dm", hours, minutes % 60);
        } else {
            return String.format("%dm", minutes);
        }
    }
    
    public String[] getAvailablePlaceholders() {
        return placeholders.keySet().stream()
                .map(name -> "%" + name + "%")
                .toArray(String[]::new);
    }
}
