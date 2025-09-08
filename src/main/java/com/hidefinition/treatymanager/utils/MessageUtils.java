package com.hidefinition.treatymanager.utils;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MessageUtils {
    
    public static final String PREFIX = "§b✦ §fTreaty Manager §7» §f";
    public static final String ERROR_PREFIX = "§c✖ §fTreaty Manager §7» §c";
    public static final String SUCCESS_PREFIX = "§a✓ §fTreaty Manager §7» §a";
    public static final String INFO_PREFIX = "§b🛈 §fTreaty Manager §7» §b";
    
    public static String colorize(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
    
    public static void sendMessage(CommandSender sender, String message) {
        sender.sendMessage(colorize(PREFIX + message));
    }
    
    public static void sendError(CommandSender sender, String message) {
        sender.sendMessage(colorize(ERROR_PREFIX + message));
    }
    
    public static void sendSuccess(CommandSender sender, String message) {
        sender.sendMessage(colorize(SUCCESS_PREFIX + message));
    }
    
    public static void sendInfo(CommandSender sender, String message) {
        sender.sendMessage(colorize(INFO_PREFIX + message));
    }
    
    public static void sendConsoleMessage(String message) {
        Bukkit.getConsoleSender().sendMessage(colorize(message));
    }
    
    public static void sendTitle(Player player, String title, String subtitle) {
        player.sendTitle(colorize(title), colorize(subtitle), 10, 60, 10);
    }
    
    public static String formatPlayerName(String playerName) {
        return "§b" + playerName + "§f";
    }
    
    public static String formatCoalitionName(String coalitionName) {
        return "§b" + coalitionName + "§f";
    }
    
    public static String formatTreatyName(String treatyName) {
        return "§b" + treatyName + "§f";
    }
    
    public static String sanitizeInput(String input) {
        if (input == null) return "";
        
        return input.replaceAll("[§&]", "")
                   .replaceAll("[<>\"'`]", "")
                   .trim();
    }
    
    public static boolean isValidName(String name) {
        if (name == null || name.trim().isEmpty()) return false;
        
        String sanitized = sanitizeInput(name);
        return sanitized.length() >= 3 && 
               sanitized.length() <= 32 && 
               sanitized.matches("^[a-zA-Z0-9_\\-\\s]+$");
    }
    
    public static boolean isValidDescription(String description) {
        if (description == null) return true;
        
        String sanitized = sanitizeInput(description);
        return sanitized.length() <= 256;
    }
    
    public static String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 3) + "...";
    }
}