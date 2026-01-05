package com.economy.plugin.placeholders;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.CustomEconomy;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TabScoreboardManager {
    
    private final EconomyPlugin plugin;
    private final SimplePlaceholderManager placeholderManager;
    private final Map<Player, Scoreboard> customScoreboards;
    private final Map<String, Map<String, Object>> scoreboardConfigs;
    
    // Pattern for hex colors: <#RRGGBB>
    private static final Pattern HEX_PATTERN = Pattern.compile("<#[0-9A-Fa-f]{6}>");
    // Pattern for double percentage placeholders: %%placeholder%%
    private static final Pattern DOUBLE_PERCENT_PATTERN = Pattern.compile("%%([a-zA-Z0-9_]+)%%");
    
    public TabScoreboardManager(EconomyPlugin plugin, CustomEconomy economy, EconomyManager economyManager) {
        this.plugin = plugin;
        this.placeholderManager = plugin.getPlaceholderManager();
        this.customScoreboards = new java.util.concurrent.ConcurrentHashMap<>();
        this.scoreboardConfigs = new HashMap<>();
        loadScoreboardConfigs();
    }
    
    /**
     * Load scoreboard configurations from config
     */
    private void loadScoreboardConfigs() {
        if (plugin.getConfig().contains("scoreboards")) {
            Map<String, Object> scoreboards = plugin.getConfig().getConfigurationSection("scoreboards").getValues(false);
            for (Map.Entry<String, Object> entry : scoreboards.entrySet()) {
                if (entry.getValue() instanceof Map) {
                    scoreboardConfigs.put(entry.getKey(), (Map<String, Object>) entry.getValue());
                }
            }
        }
    }
    
    /**
     * Replace placeholders for tab list (using SimplePlaceholderManager)
     */
    public String replaceTabPlaceholders(Player player, String text) {
        return placeholderManager.replacePlaceholders(player, text);
    }
    
    /**
     * Replace placeholders for scoreboard with support for double percentage and hex colors
     */
    public String replaceScoreboardPlaceholders(Player player, String text) {
        // Debug: Log original text
        plugin.getLogger().info("Original text: '" + text + "'");
        
        // First replace standard placeholders
        text = placeholderManager.replacePlaceholders(player, text);
        
        // Then replace double percentage placeholders
        Matcher matcher = DOUBLE_PERCENT_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();
        
        while (matcher.find()) {
            String placeholder = matcher.group(1);
            String replacement = getCustomPlaceholder(player, placeholder);
            matcher.appendReplacement(sb, replacement);
            
            // Debug: Log each replacement
            plugin.getLogger().info("Replacing %%" + placeholder + "%% with '" + replacement + "'");
        }
        matcher.appendTail(sb);
        
        String result = sb.toString();
        plugin.getLogger().info("Final result: '" + result + "'");
        
        return result;
    }
    
    /**
     * Handle custom double percentage placeholders
     */
    private String getCustomPlaceholder(Player player, String placeholder) {
        switch (placeholder.toLowerCase()) {
            case "tokens":
                return String.valueOf(getTokens(player));
            case "kills":
                return String.valueOf(getKills(player));
            case "deaths":
                return String.valueOf(getDeaths(player));
            case "timer":
                return getTimer();
            case "ping":
                return String.valueOf(getPing(player));
            default:
                return "%%" + placeholder + "%%"; // Return original if not found
        }
    }
    
    /**
     * Convert hex color codes to Bukkit color codes
     */
    public String formatColors(String text) {
        // Convert hex colors <#RRGGBB> to §x§R§R§G§G§B§B format
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();
        
        while (matcher.find()) {
            String hex = matcher.group().substring(2, 8); // Remove <# and >
            String bukkitHex = "§x§" + hex.charAt(0) + "§" + hex.charAt(1) + 
                              "§" + hex.charAt(2) + "§" + hex.charAt(3) + 
                              "§" + hex.charAt(4) + "§" + hex.charAt(5);
            matcher.appendReplacement(sb, bukkitHex);
        }
        matcher.appendTail(sb);
        
        // Convert standard color codes
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', sb.toString());
    }
    
    /**
     * Update player's tab list with placeholders
     */
    public void updatePlayerTab(Player player) {
        String header = plugin.getConfig().getString("tab.header", "&6Economy Server &7| &f%online% online");
        String footer = plugin.getConfig().getString("tab.footer", "&7Your balance: &6%balance%");
        
        // Replace placeholders
        header = replaceTabPlaceholders(player, header);
        footer = replaceTabPlaceholders(player, footer);
        
        // Apply colors and send to player
        header = formatColors(header);
        footer = formatColors(footer);
        
        player.setPlayerListHeaderFooter(header, footer);
        
        // Update player's display name in tab
        String tabFormat = plugin.getConfig().getString("tab.format", "&7[%balance%] &f%player_name%");
        tabFormat = replaceTabPlaceholders(player, tabFormat);
        tabFormat = formatColors(tabFormat);
        player.setPlayerListName(tabFormat);
    }
    
    /**
     * Create or update player's scoreboard with economy information
     */
    public void updatePlayerScoreboard(Player player) {
        // Determine which scoreboard to show
        String scoreboardType = determineScoreboardType(player);
        
        if (!plugin.getConfig().getBoolean("scoreboard.enabled", true) && scoreboardType == null) {
            return;
        }
        
        Scoreboard scoreboard = player.getScoreboard();
        if (scoreboard == null) {
            scoreboard = plugin.getServer().getScoreboardManager().getNewScoreboard();
        }
        
        // Remove old objective if exists
        Objective oldObjective = scoreboard.getObjective("economy");
        if (oldObjective != null) {
            oldObjective.unregister();
        }
        
        Map<String, Object> config = scoreboardConfigs.get(scoreboardType);
        if (config == null) {
            // Fallback to default config
            updateDefaultScoreboard(player, scoreboard);
            return;
        }
        
        // Create new objective
        String title = config.containsKey("title") ? config.get("title").toString() : "&6&lEconomy Stats";
        title = formatColors(title);
        
        Objective objective = scoreboard.registerNewObjective("economy", "dummy", title);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        
        // Get lines from config
        @SuppressWarnings("unchecked")
        java.util.List<String> lines = config.containsKey("lines") ? 
            (java.util.List<String>) config.get("lines") : java.util.Arrays.asList("&fBalance: &6%balance%");
        
        if (lines == null || lines.isEmpty()) {
            lines = java.util.Arrays.asList("&fBalance: &6%balance%");
        }
        
        // Debug: Log the lines being processed
        plugin.getLogger().info("Processing scoreboard lines for " + player.getName() + ": " + lines);
        
        // Add lines to scoreboard (reverse order for proper display)
        int score = lines.size();
        for (String line : lines) {
            String originalLine = line;
            line = replaceScoreboardPlaceholders(player, line);
            line = formatColors(line);
            
            // Debug: Log the line after processing
            plugin.getLogger().info("Line: '" + originalLine + "' -> '" + line + "'");
            
            // Ensure line is unique and within length limits
            String uniqueLine = getUniqueScoreboardLine(line, scoreboard);
            Score scoreObj = objective.getScore(uniqueLine);
            scoreObj.setScore(score--);
        }
        
        player.setScoreboard(scoreboard);
        customScoreboards.put(player, scoreboard);
    }
    
    /**
     * Fallback to default scoreboard configuration
     */
    private void updateDefaultScoreboard(Player player, Scoreboard scoreboard) {
        // Remove old objective if exists
        Objective oldObjective = scoreboard.getObjective("economy");
        if (oldObjective != null) {
            oldObjective.unregister();
        }
        
        // Create new objective
        String title = plugin.getConfig().getString("scoreboard.title", "&6&lEconomy Stats");
        title = formatColors(title);
        
        Objective objective = scoreboard.registerNewObjective("economy", "dummy", title);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        
        // Add scoreboard lines from config
        java.util.List<String> lines = plugin.getConfig().getStringList("scoreboard.lines");
        if (lines.isEmpty()) {
            // Default lines if not configured
            lines = java.util.Arrays.asList(
                "&7&m------------------",
                "&fBalance: &6%balance%",
                "&fPlayers: &a%online%",
                "&fTime: &e%server_time%",
                "&7&m------------------"
            );
        }
        
        // Add lines to scoreboard (reverse order for proper display)
        int score = lines.size();
        for (String line : lines) {
            line = replaceScoreboardPlaceholders(player, line);
            line = formatColors(line);
            
            // Ensure line is unique and within length limits
            String uniqueLine = getUniqueScoreboardLine(line, scoreboard);
            Score scoreObj = objective.getScore(uniqueLine);
            scoreObj.setScore(score--);
        }
        
        player.setScoreboard(scoreboard);
        customScoreboards.put(player, scoreboard);
    }
    
    /**
     * Determine which scoreboard type to show for a player
     */
    private String determineScoreboardType(Player player) {
        // This can be enhanced with permissions, teams, etc.
        // For now, return the first available scoreboard type
        if (scoreboardConfigs.containsKey("not-in-team")) {
            return "not-in-team";
        }
        return scoreboardConfigs.keySet().iterator().hasNext() ? 
            scoreboardConfigs.keySet().iterator().next() : null;
    }
    
    /**
     * Get a unique line for scoreboard to avoid duplicates
     */
    private String getUniqueScoreboardLine(String original, Scoreboard scoreboard) {
        String line = original;
        int counter = 0;
        
        while (scoreboard.getEntries().contains(line)) {
            counter++;
            // Use invisible color codes to make lines unique without visible characters
            line = original + "§" + counter + "§r";
        }
        
        return line;
    }
    
    /**
     * Update all online players' tabs and scoreboards
     */
    public void updateAllPlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            updatePlayerTab(player);
            updatePlayerScoreboard(player);
        }
    }
    
    /**
     * Start automatic updates for tabs and scoreboards
     */
    public void startAutoUpdate() {
        // Update every 5 seconds
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::updateAllPlayers, 20L * 5, 20L * 5);
        
        plugin.getLogger().info("Tab and scoreboard auto-update started (5 second interval)");
    }
    
    /**
     * Clear custom scoreboard for a player
     */
    public void clearPlayerScoreboard(Player player) {
        if (customScoreboards.containsKey(player)) {
            Scoreboard mainScoreboard = plugin.getServer().getScoreboardManager().getMainScoreboard();
            player.setScoreboard(mainScoreboard);
            customScoreboards.remove(player);
        }
    }
    
    /**
     * Get available tab placeholders (delegated to SimplePlaceholderManager)
     */
    public String[] getTabPlaceholders() {
        return placeholderManager.getAvailablePlaceholders();
    }
    
    /**
     * Get available scoreboard placeholders (delegated to SimplePlaceholderManager)
     */
    public String[] getScoreboardPlaceholders() {
        return placeholderManager.getAvailablePlaceholders();
    }
    
    // Custom placeholder methods - these can be enhanced with actual data sources
    
    private int getTokens(Player player) {
        // This should integrate with your token system
        // For now, return a placeholder value
        return 0;
    }
    
    private int getKills(Player player) {
        // This should integrate with your statistics system
        if (player.hasMetadata("kills")) {
            return player.getMetadata("kills").get(0).asInt();
        }
        return 0;
    }
    
    private int getDeaths(Player player) {
        // This should integrate with your statistics system
        if (player.hasMetadata("deaths")) {
            return player.getMetadata("deaths").get(0).asInt();
        }
        return 0;
    }
    
    private String getTimer() {
        // This should integrate with your timer system
        // For now, return a placeholder
        return "00:00";
    }
    
    private int getPing(Player player) {
        // Get player's ping
        try {
            Object entityPlayer = player.getClass().getMethod("getHandle").invoke(player);
            return (int) entityPlayer.getClass().getField("ping").get(entityPlayer);
        } catch (Exception e) {
            return -1;
        }
    }
}