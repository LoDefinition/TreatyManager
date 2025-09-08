package com.hidefinition.treatymanager.models;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDateTime;
import java.util.*;

@SerializableAs("Treaty")
public class Treaty implements ConfigurationSerializable {
    
    public enum TreatyType {
        NON_AGGRESSION("Non-Aggression Pact", "☪"),
        TRADE("Trade Agreement", "⚡"),
        ALLIANCE("Military Alliance", "⚔"),
        PEACE("Peace Treaty", "☯"),
        CUSTOM("Custom Agreement", "▣");
        
        private final String displayName;
        private final String emoji;
        
        TreatyType(String displayName, String emoji) {
            this.displayName = displayName;
            this.emoji = emoji;
        }
        
        public String getDisplayName() { return displayName; }
        public String getEmoji() { return emoji; }
    }
    
    public enum TreatyStatus {
        PROPOSED, ACTIVE, EXPIRED, REVOKED, DECLINED
    }
    
    private final String id;
    private String name;
    private String description;
    private final String proposerCoalitionId;
    private final String targetCoalitionId;
    private final LocalDateTime proposedDate;
    private LocalDateTime acceptedDate;
    private LocalDateTime expiryDate;
    private TreatyType type;
    private TreatyStatus status;
    private final List<String> terms;
    private final Map<String, Object> conditions;
    private UUID proposedBy;
    private UUID acceptedBy;
    
    public Treaty(String id, String name, String proposerCoalitionId, String targetCoalitionId, UUID proposedBy) {
        this.id = id;
        this.name = name;
        this.proposerCoalitionId = proposerCoalitionId;
        this.targetCoalitionId = targetCoalitionId;
        this.proposedBy = proposedBy;
        this.proposedDate = LocalDateTime.now();
        this.type = TreatyType.CUSTOM;
        this.status = TreatyStatus.PROPOSED;
        this.terms = new ArrayList<>();
        this.conditions = new HashMap<>();
        this.description = "";
    }
    
    public Treaty(Map<String, Object> map) {
        this.id = (String) map.get("id");
        this.name = (String) map.get("name");
        this.description = (String) map.getOrDefault("description", "");
        this.proposerCoalitionId = (String) map.get("proposerCoalitionId");
        this.targetCoalitionId = (String) map.get("targetCoalitionId");
        this.proposedBy = UUID.fromString((String) map.get("proposedBy"));
        
        String acceptedByStr = (String) map.get("acceptedBy");
        this.acceptedBy = acceptedByStr != null ? UUID.fromString(acceptedByStr) : null;
        
        this.proposedDate = LocalDateTime.parse((String) map.get("proposedDate"));
        
        String acceptedDateStr = (String) map.get("acceptedDate");
        this.acceptedDate = acceptedDateStr != null ? LocalDateTime.parse(acceptedDateStr) : null;
        
        String expiryDateStr = (String) map.get("expiryDate");
        this.expiryDate = expiryDateStr != null ? LocalDateTime.parse(expiryDateStr) : null;
        
        this.type = TreatyType.valueOf((String) map.getOrDefault("type", "CUSTOM"));
        this.status = TreatyStatus.valueOf((String) map.getOrDefault("status", "PROPOSED"));
        
        this.terms = new ArrayList<>((List<String>) map.getOrDefault("terms", new ArrayList<>()));
        this.conditions = new HashMap<>((Map<String, Object>) map.getOrDefault("conditions", new HashMap<>()));
    }
    
    @Override
    public @NotNull Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("name", name);
        map.put("description", description);
        map.put("proposerCoalitionId", proposerCoalitionId);
        map.put("targetCoalitionId", targetCoalitionId);
        map.put("proposedBy", proposedBy.toString());
        map.put("proposedDate", proposedDate.toString());
        map.put("type", type.name());
        map.put("status", status.name());
        map.put("terms", terms);
        map.put("conditions", conditions);
        
        if (acceptedBy != null) {
            map.put("acceptedBy", acceptedBy.toString());
        }
        if (acceptedDate != null) {
            map.put("acceptedDate", acceptedDate.toString());
        }
        if (expiryDate != null) {
            map.put("expiryDate", expiryDate.toString());
        }
        
        return map;
    }
    
    public void accept(UUID acceptedBy) {
        this.acceptedBy = acceptedBy;
        this.acceptedDate = LocalDateTime.now();
        this.status = TreatyStatus.ACTIVE;
    }
    
    public void decline() {
        this.status = TreatyStatus.DECLINED;
    }
    
    public void revoke() {
        this.status = TreatyStatus.REVOKED;
    }
    
    public void expire() {
        this.status = TreatyStatus.EXPIRED;
    }
    
    public boolean isActive() {
        return status == TreatyStatus.ACTIVE && 
               (expiryDate == null || LocalDateTime.now().isBefore(expiryDate));
    }
    
    public void addTerm(String term) {
        terms.add(term);
    }
    
    public void removeTerm(String term) {
        terms.remove(term);
    }
    
    public void addCondition(String key, Object value) {
        conditions.put(key, value);
    }
    
    public void removeCondition(String key) {
        conditions.remove(key);
    }
    
    // Getters
    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getProposerCoalitionId() { return proposerCoalitionId; }
    public String getTargetCoalitionId() { return targetCoalitionId; }
    public LocalDateTime getProposedDate() { return proposedDate; }
    public LocalDateTime getAcceptedDate() { return acceptedDate; }
    public LocalDateTime getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDateTime expiryDate) { this.expiryDate = expiryDate; }
    public TreatyType getType() { return type; }
    public void setType(TreatyType type) { this.type = type; }
    public TreatyStatus getStatus() { return status; }
    public List<String> getTerms() { return new ArrayList<>(terms); }
    public Map<String, Object> getConditions() { return new HashMap<>(conditions); }
    public UUID getProposedBy() { return proposedBy; }
    public UUID getAcceptedBy() { return acceptedBy; }
    
    public String getFormattedInfo() {
        StringBuilder info = new StringBuilder();
        info.append("§b").append(type.getEmoji()).append(" ").append(name).append("\n");
        info.append("§7Type: §f").append(type.getDisplayName()).append("\n");
        info.append("§7Status: ").append(getStatusColor()).append(status.name()).append("\n");
        if (!description.isEmpty()) {
            info.append("§7Description: §f").append(description).append("\n");
        }
        if (!terms.isEmpty()) {
            info.append("§7Terms:\n");
            for (String term : terms) {
                info.append("§7  • §f").append(term).append("\n");
            }
        }
        return info.toString().trim();
    }
    
    private String getStatusColor() {
        return switch (status) {
            case ACTIVE -> "§a";
            case PROPOSED -> "§e";
            case DECLINED, REVOKED -> "§c";
            case EXPIRED -> "§7";
        };
    }
}