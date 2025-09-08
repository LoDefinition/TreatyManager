package com.hidefinition.treatymanager.utils;

import java.util.*;
import java.util.regex.Pattern;

public class ValidationUtils {
    
    private static final Pattern SAFE_STRING_PATTERN = Pattern.compile("^[a-zA-Z0-9_\\-\\s]+$");
    private static final Pattern COMMAND_INJECTION_PATTERN = Pattern.compile("[;&|`$(){}\\[\\]<>\"']");
    private static final Pattern XSS_PATTERN = Pattern.compile("(?i)<script|javascript:|on\\w+\\s*=|<iframe|<object|<embed");
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile("(?i)(union|select|insert|update|delete|drop|create|alter|exec|execute|script|javascript)\\s*(\\(|\\s)");
    
    public static boolean isSafeInput(String input) {
        if (input == null || input.trim().isEmpty()) {
            return false;
        }
        
        String trimmed = input.trim();
        
        if (trimmed.length() > 1000) {
            return false;
        }
        
        if (COMMAND_INJECTION_PATTERN.matcher(trimmed).find()) {
            return false;
        }
        
        if (XSS_PATTERN.matcher(trimmed).find()) {
            return false;
        }
        
        if (SQL_INJECTION_PATTERN.matcher(trimmed).find()) {
            return false;
        }
        
        long specialCharCount = trimmed.chars()
                .filter(ch -> !Character.isLetterOrDigit(ch) && ch != ' ' && ch != '_' && ch != '-')
                .count();
        
        if (specialCharCount > trimmed.length() * 0.3) {
            return false;
        }
        
        return true;
    }
    
    public static boolean isValidCoalitionName(String name) {
        if (!isSafeInput(name)) {
            return false;
        }
        
        String trimmed = name.trim();
        return trimmed.length() >= 3 && 
               trimmed.length() <= 32 && 
               SAFE_STRING_PATTERN.matcher(trimmed).matches();
    }
    
    public static boolean isValidTreatyName(String name) {
        return isValidCoalitionName(name);
    }
    
    public static boolean isValidDescription(String description) {
        if (description == null || description.trim().isEmpty()) {
            return true;
        }
        
        return isSafeInput(description) && description.trim().length() <= 256;
    }
    
    public static boolean isValidTag(String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            return true;
        }
        
        String trimmed = tag.trim();
        return trimmed.length() <= 6 && 
               SAFE_STRING_PATTERN.matcher(trimmed).matches();
    }
    
    public static boolean isValidTerm(String term) {
        if (!isSafeInput(term)) {
            return false;
        }
        
        String trimmed = term.trim();
        return trimmed.length() >= 5 && 
               trimmed.length() <= 128;
    }
    
    public static String sanitizeForDisplay(String input) {
        if (input == null) return "";
        
        return input.replaceAll("&", "&amp;")
                   .replaceAll("<", "&lt;")
                   .replaceAll(">", "&gt;")
                   .replaceAll("\"", "&quot;")
                   .replaceAll("'", "&#39;")
                   .replaceAll("§[0-9a-fk-or]", "");
    }
    
    public static String sanitizeForStorage(String input) {
        if (input == null) return "";
        
        return input.trim()
                   .replaceAll("[§&][0-9a-fk-or]", "")
                   .replaceAll("[<>\"'`]", "")
                   .substring(0, Math.min(input.length(), 500));
    }
    
    public static boolean containsProfanity(String input) {
        if (input == null) return false;
        
        String[] profanityList = {
            "fuck", "shit", "damn", "bitch", "asshole", "bastard", 
            "crap", "hell", "piss", "whore", "slut", "fag"
        };
        
        String lowercased = input.toLowerCase();
        for (String word : profanityList) {
            if (lowercased.contains(word)) {
                return true;
            }
        }
        
        return false;
    }
    
    public static boolean isSpam(String input) {
        if (input == null) return false;
        
        if (input.length() < 3) return false;
        
        long uniqueChars = input.chars().distinct().count();
        if (uniqueChars < input.length() * 0.3) {
            return true;
        }
        
        String[] words = input.split("\\s+");
        if (words.length > 1) {
            Set<String> uniqueWords = new HashSet<>();
            for (String word : words) {
                uniqueWords.add(word.toLowerCase());
            }
            return uniqueWords.size() < words.length * 0.5;
        }
        
        return false;
    }
    
    public static boolean isRateLimited(String playerId, long lastActionTime) {
        long currentTime = System.currentTimeMillis();
        return (currentTime - lastActionTime) < 1000;
    }
}