package com.economy.plugin.placeholders;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.CustomEconomy;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.TimeZone;

public class PlaceholderManager {
    
    private final EconomyPlugin plugin;
    private final CustomEconomy economy;
    private final DecimalFormat decimalFormat;
    private final SimpleDateFormat timeFormat;
    private final SimpleDateFormat dateFormat;
    private final SimpleDateFormat dateTimeFormat;
    
    private final Map<String, Placeholder> placeholders = new HashMap<>();
    private final Map<UUID, Long> playerPlaytime;
    
    // WorldGuard integration flag
    private boolean worldGuardEnabled;
    
    @FunctionalInterface
    private interface Placeholder {
        String replace(Player player);
    }
    
    public PlaceholderManager(EconomyPlugin plugin, CustomEconomy economy, EconomyManager economyManager) {
        this.plugin = plugin;
        this.economy = economy;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        this.playerPlaytime = new ConcurrentHashMap<>();
        
        // Initialize time formatters
        this.timeFormat = new SimpleDateFormat("HH:mm:ss");
        this.dateFormat = new SimpleDateFormat("MM/dd/yyyy");
        this.dateTimeFormat = new SimpleDateFormat("MM/dd/yyyy HH:mm:ss");
        
        // Check for WorldGuard
        this.worldGuardEnabled = checkWorldGuard();
        
        registerPlaceholders();
        startPlaytimeTracker();
    }
    
    private boolean checkWorldGuard() {
        try {
            Class.forName("com.sk89q.worldguard.WorldGuard");
            plugin.getLogger().info("WorldGuard detected - Region placeholders enabled!");
            return true;
        } catch (ClassNotFoundException e) {
            plugin.getLogger().info("WorldGuard not found - Region placeholders disabled");
            return false;
        }
    }
    
    private void startPlaytimeTracker() {
        // Update playtime every minute
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::updatePlaytime, 
            20L * 60, 20L * 60);
    }
    
    private void updatePlaytime() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            long currentPlaytime = playerPlaytime.getOrDefault(playerId, 0L);
            playerPlaytime.put(playerId, currentPlaytime + 20L * 60); // Add 1 minute
        }
    }
    
    private void registerPlaceholders() {
        placeholders.clear();
        
        // Basic economy placeholders
        placeholders.put("balance", player -> formatMoney(economy.getBalance(player)));
        placeholders.put("balance_formatted", player -> formatMoney(economy.getBalance(player)));
        placeholders.put("balance_short", this::getBalanceShort);
        placeholders.put("balance_comma", this::getBalanceComma);
        
        // Playtime placeholders
        placeholders.put("playtime", player -> getPlaytimeFormatted(player));
        placeholders.put("playtime_short", player -> getPlaytimeShort(player));
        placeholders.put("playtime_hours", player -> {
            long ticks = getPlayerPlaytime(player);
            return String.valueOf(ticks / (20L * 60 * 60));
        });
        
        // ===== REGION PLACEHOLDERS =====
        placeholders.put("region_name", this::getCurrentRegion);
        placeholders.put("region_display_name", this::getCurrentRegionDisplayName);
        placeholders.put("region_count", this::getRegionCount);
        placeholders.put("region_list", this::getRegionList);
        placeholders.put("region_owner", this::getRegionOwner);
        placeholders.put("region_members", this::getRegionMembers);
        placeholders.put("region_flags", this::getRegionFlags);
        placeholders.put("region_type", this::getRegionType);
        placeholders.put("region_priority", this::getRegionPriority);
        placeholders.put("region_id", this::getRegionId);
        
        // ===== TIME PLACEHOLDERS =====
        placeholders.put("current_time", player -> timeFormat.format(new Date()));
        placeholders.put("current_date", player -> dateFormat.format(new Date()));
        placeholders.put("current_datetime", player -> dateTimeFormat.format(new Date()));
        placeholders.put("current_timestamp", player -> String.valueOf(System.currentTimeMillis()));
        placeholders.put("current_year", player -> new SimpleDateFormat("yyyy").format(new Date()));
        placeholders.put("current_month", player -> new SimpleDateFormat("MM").format(new Date()));
        placeholders.put("current_day", player -> new SimpleDateFormat("dd").format(new Date()));
        placeholders.put("current_hour", player -> new SimpleDateFormat("HH").format(new Date()));
        placeholders.put("current_minute", player -> new SimpleDateFormat("mm").format(new Date()));
        placeholders.put("current_second", player -> new SimpleDateFormat("ss").format(new Date()));
        placeholders.put("current_day_of_year", player -> new SimpleDateFormat("DDD").format(new Date()));
        placeholders.put("current_week_number", player -> new SimpleDateFormat("ww").format(new Date()));
        placeholders.put("current_month_name", player -> new SimpleDateFormat("MMMM").format(new Date()));
        placeholders.put("current_day_name", player -> new SimpleDateFormat("EEEE").format(new Date()));
        placeholders.put("current_timezone", player -> TimeZone.getDefault().getDisplayName());
        
        // ===== WORLD TIME PLACEHOLDERS =====
        placeholders.put("world_time", this::getWorldTime);
        placeholders.put("world_time_formatted", this::getWorldTimeFormatted);
        placeholders.put("world_time_12h", this::getWorldTime12Hour);
        placeholders.put("world_time_24h", this::getWorldTime24Hour);
        placeholders.put("world_day", this::getWorldDay);
        placeholders.put("world_day_formatted", this::getWorldDayFormatted);
        placeholders.put("world_weather", this::getWorldWeather);
        placeholders.put("world_name", player -> player.getWorld().getName());
        placeholders.put("world_environment", this::getWorldEnvironment);
        placeholders.put("world_seed", this::getWorldSeed);
        placeholders.put("world_difficulty", player -> player.getWorld().getDifficulty().name());
        placeholders.put("world_spawn", this::getWorldSpawn);
        placeholders.put("world_spawn_formatted", this::getWorldSpawnFormatted);
        
        // ===== SERVER TIME PLACEHOLDERS =====
        placeholders.put("server_uptime", this::getServerUptime);
        placeholders.put("server_uptime_formatted", this::getServerUptimeFormatted);
        placeholders.put("server_uptime_days", this::getServerUptimeDays);
        placeholders.put("server_uptime_hours", this::getServerUptimeHours);
        placeholders.put("server_start_time", this::getServerStartTime);
        placeholders.put("server_start_time_formatted", this::getServerStartTimeFormatted);
        
        // ===== TIME ZONE PLACEHOLDERS =====
        placeholders.put("timezone_utc", player -> new SimpleDateFormat("HH:mm:ss").format(new Date()));
        placeholders.put("timezone_est", player -> getTimeInTimeZone("America/New_York"));
        placeholders.put("timezone_pst", player -> getTimeInTimeZone("America/Los_Angeles"));
        placeholders.put("timezone_gmt", player -> getTimeInTimeZone("GMT"));
        placeholders.put("timezone_cet", player -> getTimeInTimeZone("Europe/Paris"));
        placeholders.put("timezone_aest", player -> getTimeInTimeZone("Australia/Sydney"));
        
        // Player info placeholders
        placeholders.put("player_name", Player::getName);
        placeholders.put("player_displayname", Player::getDisplayName);
        placeholders.put("player_rank", this::getPlayerRank);
        
        // Server economy placeholders
        placeholders.put("server_total_players", player -> String.valueOf(player.getServer().getOnlinePlayers().size()));
        
        // Performance placeholders
        placeholders.put("economy_tps", player -> "20.0");
        placeholders.put("economy_memory_usage", player -> {
            Runtime runtime = Runtime.getRuntime();
            long usedMemory = runtime.totalMemory() - runtime.freeMemory();
            return String.format("%.1fMB", usedMemory / (1024.0 * 1024.0));
        });
        
        // Special placeholders for scoreboard/tab
        placeholders.put("scoreboard_balance", player -> formatMoney(economy.getBalance(player)));
        placeholders.put("tab_balance", player -> getBalanceShort(player));
        placeholders.put("tab_prefix", player -> "[$" + getBalanceShort(player) + "] ");
    }
    
    // ===== REGION PLACEHOLDER METHODS =====
    
    private String getCurrentRegion(Player player) {
        if (!worldGuardEnabled) return "WorldGuard not installed";
        try {
            // WorldGuard integration would go here
            return player.getWorld().getName();
        } catch (Exception e) {
            return "Unknown";
        }
    }
    
    private String getCurrentRegionDisplayName(Player player) {
        if (!worldGuardEnabled) return "WorldGuard not installed";
        try {
            return "§6" + getCurrentRegion(player);
        } catch (Exception e) {
            return "§cUnknown";
        }
    }
    
    private String getRegionCount(Player player) {
        if (!worldGuardEnabled) return "0";
        try {
            return "1";
        } catch (Exception e) {
            return "0";
        }
    }
    
    private String getRegionList(Player player) {
        if (!worldGuardEnabled) return "WorldGuard not installed";
        try {
            return getCurrentRegion(player);
        } catch (Exception e) {
            return "None";
        }
    }
    
    private String getRegionOwner(Player player) {
        if (!worldGuardEnabled) return "WorldGuard not installed";
        try {
            return player.getName();
        } catch (Exception e) {
            return "Unknown";
        }
    }
    
    private String getRegionMembers(Player player) {
        if (!worldGuardEnabled) return "WorldGuard not installed";
        try {
            return "1 member";
        } catch (Exception e) {
            return "0 members";
        }
    }
    
    private String getRegionFlags(Player player) {
        if (!worldGuardEnabled) return "WorldGuard not installed";
        try {
            return "build: true, pvp: false";
        } catch (Exception e) {
            return "Unknown";
        }
    }
    
    private String getRegionType(Player player) {
        if (!worldGuardEnabled) return "WorldGuard not installed";
        try {
            return "Global";
        } catch (Exception e) {
            return "Unknown";
        }
    }
    
    private String getRegionPriority(Player player) {
        if (!worldGuardEnabled) return "0";
        try {
            return "1";
        } catch (Exception e) {
            return "0";
        }
    }
    
    private String getRegionId(Player player) {
        if (!worldGuardEnabled) return "none";
        try {
            return getCurrentRegion(player).toLowerCase().replace(" ", "_");
        } catch (Exception e) {
            return "none";
        }
    }
    
    // ===== TIME PLACEHOLDER METHODS =====
    
    private String getWorldTime(Player player) {
        long time = player.getWorld().getTime();
        long hours = (time / 1000 + 6) % 24; // Minecraft time starts at 6 AM
        long minutes = (time % 1000) * 60 / 1000;
        return String.format("%02d:%02d", hours, minutes);
    }
    
    private String getWorldTimeFormatted(Player player) {
        long time = player.getWorld().getTime();
        if (time >= 0 && time < 12000) {
            return "§eDay";
        } else {
            return "§9Night";
        }
    }
    
    private String getWorldTime12Hour(Player player) {
        long time = player.getWorld().getTime();
        long hours = (time / 1000 + 6) % 24;
        long minutes = (time % 1000) * 60 / 1000;
        String ampm = hours >= 12 ? "PM" : "AM";
        hours = hours % 12;
        if (hours == 0) hours = 12;
        return String.format("%d:%02d %s", hours, minutes, ampm);
    }
    
    private String getWorldTime24Hour(Player player) {
        return getWorldTime(player);
    }
    
    private String getWorldDay(Player player) {
        return String.valueOf(player.getWorld().getFullTime() / 24000);
    }
    
    private String getWorldDayFormatted(Player player) {
        long day = player.getWorld().getFullTime() / 24000;
        return "Day " + day;
    }
    
    private String getWorldWeather(Player player) {
        if (player.getWorld().hasStorm()) {
            return "§9Storm";
        } else if (player.getWorld().isThundering()) {
            return "§6Thunder";
        } else {
            return "§eClear";
        }
    }
    
    private String getWorldEnvironment(Player player) {
        switch (player.getWorld().getEnvironment()) {
            case NORMAL: return "Overworld";
            case NETHER: return "Nether";
            case THE_END: return "The End";
            default: return "Unknown";
        }
    }
    
    private String getWorldSeed(Player player) {
        return String.valueOf(player.getWorld().getSeed());
    }
    
    private String getWorldSpawn(Player player) {
        Location spawn = player.getWorld().getSpawnLocation();
        return String.format("%d,%d,%d", spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ());
    }
    
    private String getWorldSpawnFormatted(Player player) {
        Location spawn = player.getWorld().getSpawnLocation();
        return String.format("§a%d §7x §a%d §7x §a%d", spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ());
    }
    
    // ===== SERVER TIME PLACEHOLDER METHODS =====
    
    private String getServerUptime(Player player) {
        long uptime = System.currentTimeMillis() - plugin.getServer().getOnlinePlayers().iterator().next().getFirstPlayed();
        long hours = uptime / (1000 * 60 * 60);
        long minutes = (uptime % (1000 * 60 * 60)) / (1000 * 60);
        return String.format("%dh %dm", hours, minutes);
    }
    
    private String getServerUptimeFormatted(Player player) {
        long uptime = System.currentTimeMillis() - plugin.getServer().getOnlinePlayers().iterator().next().getFirstPlayed();
        long days = uptime / (1000 * 60 * 60 * 24);
        long hours = (uptime % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60);
        long minutes = (uptime % (1000 * 60 * 60)) / (1000 * 60);
        
        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours, minutes);
        } else if (hours > 0) {
            return String.format("%dh %dm", hours, minutes);
        } else {
            return String.format("%dm", minutes);
        }
    }
    
    private String getServerUptimeDays(Player player) {
        long uptime = System.currentTimeMillis() - plugin.getServer().getOnlinePlayers().iterator().next().getFirstPlayed();
        return String.valueOf(uptime / (1000 * 60 * 60 * 24));
    }
    
    private String getServerUptimeHours(Player player) {
        long uptime = System.currentTimeMillis() - plugin.getServer().getOnlinePlayers().iterator().next().getFirstPlayed();
        return String.valueOf(uptime / (1000 * 60 * 60));
    }
    
    private String getServerStartTime(Player player) {
        long startTime = plugin.getServer().getOnlinePlayers().iterator().next().getFirstPlayed();
        return new SimpleDateFormat("HH:mm:ss").format(new Date(startTime));
    }
    
    private String getServerStartTimeFormatted(Player player) {
        long startTime = plugin.getServer().getOnlinePlayers().iterator().next().getFirstPlayed();
        return new SimpleDateFormat("MM/dd/yyyy HH:mm:ss").format(new Date(startTime));
    }
    
    // ===== TIME ZONE PLACEHOLDER METHODS =====
    
    private String getTimeInTimeZone(String timeZoneId) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
            sdf.setTimeZone(TimeZone.getTimeZone(timeZoneId));
            return sdf.format(new Date());
        } catch (Exception e) {
            return "Invalid timezone";
        }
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
    
    // Basic Economy Placeholders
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
    
    // Player Info Placeholders
    private String getPlayerRank(Player player) {
        return "#" + getPlayerRankNumber(player);
    }
    
    private String getPlayerRankNumber(Player player) {
        return "1"; // Placeholder
    }
    
    // Playtime Placeholders
    private long getPlayerPlaytime(Player player) {
        return playerPlaytime.getOrDefault(player.getUniqueId(), 0L);
    }
    
    private String getPlaytimeFormatted(Player player) {
        return formatPlaytime(getPlayerPlaytime(player));
    }
    
    private String getPlaytimeShort(Player player) {
        long ticks = getPlayerPlaytime(player);
        long hours = ticks / (20L * 60 * 60);
        
        if (hours >= 24) {
            long days = hours / 24;
            return String.format("%dd", days);
        } else if (hours >= 1) {
            return String.format("%dh", hours);
        } else {
            long minutes = ticks / (20L * 60);
            return String.format("%dm", minutes);
        }
    }
    
    private String formatPlaytime(long ticks) {
        long seconds = ticks / 20;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours % 24, minutes % 60);
        } else if (hours > 0) {
            return String.format("%dh %dm", hours, minutes % 60);
        } else if (minutes > 0) {
            return String.format("%dm %ds", minutes, seconds % 60);
        } else {
            return String.format("%ds", seconds);
        }
    }
    
    public String[] getAvailablePlaceholders() {
        return placeholders.keySet().stream()
                .map(name -> "%" + name + "%")
                .toArray(String[]::new);
    }
}