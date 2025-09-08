package com.hidefinition.treatymanager.utils;

import org.bukkit.entity.Player;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class SecurityManager {
    
    private static final ConcurrentHashMap<String, Long> rateLimitMap = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Integer> attemptCountMap = new ConcurrentHashMap<>();
    private static final long RATE_LIMIT_WINDOW = TimeUnit.SECONDS.toMillis(2);
    private static final long COOLDOWN_PERIOD = TimeUnit.MINUTES.toMillis(5);
    private static final int MAX_ATTEMPTS = 5;
    
    public static boolean isRateLimited(Player player, String action) {
        String key = player.getUniqueId().toString() + ":" + action;
        long currentTime = System.currentTimeMillis();
        
        Long lastAction = rateLimitMap.get(key);
        if (lastAction != null && (currentTime - lastAction) < RATE_LIMIT_WINDOW) {
            incrementAttemptCount(key, currentTime);
            return true;
        }
        
        rateLimitMap.put(key, currentTime);
        attemptCountMap.remove(key);
        return false;
    }
    
    private static void incrementAttemptCount(String key, long currentTime) {
        Integer attempts = attemptCountMap.getOrDefault(key, 0);
        attemptCountMap.put(key, attempts + 1);
        
        if (attempts >= MAX_ATTEMPTS) {
            rateLimitMap.put(key, currentTime + COOLDOWN_PERIOD);
        }
    }
    
    public static boolean isSuspiciousActivity(Player player, String input) {
        if (input == null || player == null) return true;
        
        if (ValidationUtils.containsProfanity(input)) {
            return true;
        }
        
        if (ValidationUtils.isSpam(input)) {
            return true;
        }
        
        if (input.length() > 500) {
            return true;
        }
        
        if (input.chars().filter(ch -> !Character.isLetterOrDigit(ch) && ch != ' ').count() > input.length() * 0.4) {
            return true;
        }
        
        String[] suspiciousPatterns = {
            "\\$\\{", "<%", "#\\{", "javascript:", "vbscript:", "data:", "file:",
            "eval\\(", "exec\\(", "system\\(", "Runtime\\.getRuntime",
            "ProcessBuilder", "cmd\\.exe", "/bin/", "chmod", "rm -rf",
            "DROP TABLE", "DELETE FROM", "INSERT INTO", "UPDATE SET"
        };
        
        String lowercased = input.toLowerCase();
        for (String pattern : suspiciousPatterns) {
            if (lowercased.contains(pattern.toLowerCase().replace("\\", ""))) {
                return true;
            }
        }
        
        return false;
    }
    
    public static String sanitizeUserInput(String input, int maxLength) {
        if (input == null) return "";
        
        String sanitized = input.trim()
                               .replaceAll("[\r\n\t]", " ")
                               .replaceAll("\\s+", " ")
                               .replaceAll("[§&][0-9a-fk-or]", "")
                               .replaceAll("[<>\"'`\\\\]", "");
        
        if (sanitized.length() > maxLength) {
            sanitized = sanitized.substring(0, maxLength);
        }
        
        return sanitized;
    }
    
    public static boolean validatePlayerInteraction(Player actor, Player target) {
        if (actor == null || target == null) return false;
        if (actor.equals(target)) return false;
        
        return actor.getWorld().equals(target.getWorld()) || 
               actor.hasPermission("treatymanager.admin");
    }
    
    public static boolean isValidCoalitionSize(int currentSize, int maxSize) {
        return currentSize < maxSize && currentSize >= 0;
    }
    
    public static boolean hasReachedActionLimit(Player player, String actionType, int limit) {
        String key = player.getUniqueId().toString() + ":" + actionType + ":daily";
        long currentTime = System.currentTimeMillis();
        long dayStart = currentTime - (currentTime % TimeUnit.DAYS.toMillis(1));
        
        Integer todayCount = attemptCountMap.getOrDefault(key, 0);
        return todayCount >= limit;
    }
    
    public static void incrementDailyAction(Player player, String actionType) {
        String key = player.getUniqueId().toString() + ":" + actionType + ":daily";
        Integer current = attemptCountMap.getOrDefault(key, 0);
        attemptCountMap.put(key, current + 1);
    }
    
    public static void cleanupOldEntries() {
        long currentTime = System.currentTimeMillis();
        
        rateLimitMap.entrySet().removeIf(entry -> 
            (currentTime - entry.getValue()) > TimeUnit.HOURS.toMillis(1));
        
        attemptCountMap.entrySet().removeIf(entry -> {
            if (entry.getKey().endsWith(":daily")) {
                return (currentTime % TimeUnit.DAYS.toMillis(1)) < TimeUnit.HOURS.toMillis(1);
            }
            return (currentTime - rateLimitMap.getOrDefault(entry.getKey().split(":")[0] + ":" + entry.getKey().split(":")[1], 0L)) > TimeUnit.MINUTES.toMillis(30);
        });
    }
    
    public static boolean isValidUUID(String uuid) {
        if (uuid == null || uuid.trim().isEmpty()) return false;
        
        try {
            java.util.UUID.fromString(uuid);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
    
    public static boolean isValidPlayerName(String playerName) {
        if (playerName == null || playerName.trim().isEmpty()) return false;
        
        String trimmed = playerName.trim();
        return trimmed.length() >= 3 && 
               trimmed.length() <= 16 && 
               trimmed.matches("^[a-zA-Z0-9_]+$");
    }
}