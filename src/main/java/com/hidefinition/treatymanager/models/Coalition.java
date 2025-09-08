package com.hidefinition.treatymanager.models;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@SerializableAs("Coalition")
public class Coalition implements ConfigurationSerializable {
    
    private final String id;
    private String name;
    private String description;
    private UUID leader;
    private final Set<UUID> members;
    private final Set<UUID> moderators;
    private final LocalDateTime createdDate;
    private String tag;
    private boolean isPublic;
    private final Set<String> conditions;
    private final Set<String> alliedCoalitions;
    
    public Coalition(String id, String name, UUID leader) {
        this.id = id;
        this.name = name;
        this.leader = leader;
        this.members = new HashSet<>();
        this.moderators = new HashSet<>();
        this.createdDate = LocalDateTime.now();
        this.description = "";
        this.tag = "";
        this.isPublic = true;
        this.conditions = new HashSet<>();
        this.alliedCoalitions = new HashSet<>();
        
        this.members.add(leader);
    }
    
    public Coalition(Map<String, Object> map) {
        this.id = (String) map.get("id");
        this.name = (String) map.get("name");
        this.description = (String) map.getOrDefault("description", "");
        this.leader = UUID.fromString((String) map.get("leader"));
        this.tag = (String) map.getOrDefault("tag", "");
        this.isPublic = (Boolean) map.getOrDefault("isPublic", true);
        
        this.members = new HashSet<>();
        List<String> membersList = (List<String>) map.getOrDefault("members", new ArrayList<>());
        for (String memberStr : membersList) {
            this.members.add(UUID.fromString(memberStr));
        }
        
        this.moderators = new HashSet<>();
        List<String> modsList = (List<String>) map.getOrDefault("moderators", new ArrayList<>());
        for (String modStr : modsList) {
            this.moderators.add(UUID.fromString(modStr));
        }
        
        this.conditions = new HashSet<>((List<String>) map.getOrDefault("conditions", new ArrayList<>()));
        this.alliedCoalitions = new HashSet<>((List<String>) map.getOrDefault("alliedCoalitions", new ArrayList<>()));
        
        String dateStr = (String) map.get("createdDate");
        this.createdDate = dateStr != null ? LocalDateTime.parse(dateStr) : LocalDateTime.now();
    }
    
    @Override
    public @NotNull Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("name", name);
        map.put("description", description);
        map.put("leader", leader.toString());
        map.put("tag", tag);
        map.put("isPublic", isPublic);
        map.put("createdDate", createdDate.toString());
        
        List<String> membersList = new ArrayList<>();
        for (UUID member : members) {
            membersList.add(member.toString());
        }
        map.put("members", membersList);
        
        List<String> modsList = new ArrayList<>();
        for (UUID mod : moderators) {
            modsList.add(mod.toString());
        }
        map.put("moderators", modsList);
        
        map.put("conditions", new ArrayList<>(conditions));
        map.put("alliedCoalitions", new ArrayList<>(alliedCoalitions));
        
        return map;
    }
    
    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public UUID getLeader() { return leader; }
    public void setLeader(UUID leader) { this.leader = leader; }
    public Set<UUID> getMembers() { return new HashSet<>(members); }
    public Set<UUID> getModerators() { return new HashSet<>(moderators); }
    public LocalDateTime getCreatedDate() { return createdDate; }
    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }
    public boolean isPublic() { return isPublic; }
    public void setPublic(boolean isPublic) { this.isPublic = isPublic; }
    public Set<String> getConditions() { return new HashSet<>(conditions); }
    public Set<String> getAlliedCoalitions() { return new HashSet<>(alliedCoalitions); }
    
    public boolean addMember(UUID playerId) {
        return members.add(playerId);
    }
    
    public boolean removeMember(UUID playerId) {
        moderators.remove(playerId);
        return members.remove(playerId);
    }
    
    public boolean addModerator(UUID playerId) {
        if (members.contains(playerId)) {
            return moderators.add(playerId);
        }
        return false;
    }
    
    public boolean removeModerator(UUID playerId) {
        return moderators.remove(playerId);
    }
    
    public boolean isMember(UUID playerId) {
        return members.contains(playerId);
    }
    
    public boolean isModerator(UUID playerId) {
        return moderators.contains(playerId);
    }
    
    public boolean isLeader(UUID playerId) {
        return leader.equals(playerId);
    }
    
    public boolean hasPermission(UUID playerId) {
        return isLeader(playerId) || isModerator(playerId);
    }
    
    public void addCondition(String condition) {
        conditions.add(condition);
    }
    
    public void removeCondition(String condition) {
        conditions.remove(condition);
    }
    
    public boolean addAlly(String coalitionId) {
        return alliedCoalitions.add(coalitionId);
    }
    
    public boolean removeAlly(String coalitionId) {
        return alliedCoalitions.remove(coalitionId);
    }
    
    public boolean isAlly(String coalitionId) {
        return alliedCoalitions.contains(coalitionId);
    }
    
    public String getFormattedInfo() {
        StringBuilder info = new StringBuilder();
        info.append("§b").append(name);
        if (!tag.isEmpty()) {
            info.append(" §7[§b").append(tag).append("§7]");
        }
        info.append("\n§7Members: §f").append(members.size());
        if (!description.isEmpty()) {
            info.append("\n§7Description: §f").append(description);
        }
        return info.toString();
    }
}