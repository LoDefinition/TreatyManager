package com.hidefinition.treatymanager.managers;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.models.Treaty;
import com.hidefinition.treatymanager.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TreatyManager {
    
    private final TreatyManagerPlugin plugin;
    private final CoalitionManager coalitionManager;
    private final DatabaseManager database;
    private final Map<String, Treaty> treaties;
    private final Map<String, Set<String>> coalitionTreaties;
    
    public TreatyManager(TreatyManagerPlugin plugin, CoalitionManager coalitionManager, DatabaseManager database) {
        this.plugin = plugin;
        this.coalitionManager = coalitionManager;
        this.database = database;
        this.treaties = new ConcurrentHashMap<>();
        this.coalitionTreaties = new ConcurrentHashMap<>();
        
        loadData();
    }
    
    public void loadData() {
        database.loadAllTreaties().thenAccept(loadedTreaties -> {
            treaties.clear();
            coalitionTreaties.clear();
            
            for (Map.Entry<String, Treaty> entry : loadedTreaties.entrySet()) {
                Treaty treaty = entry.getValue();
                treaties.put(treaty.getId(), treaty);
                
                coalitionTreaties.computeIfAbsent(treaty.getProposerCoalitionId(), k -> new HashSet<>()).add(treaty.getId());
                coalitionTreaties.computeIfAbsent(treaty.getTargetCoalitionId(), k -> new HashSet<>()).add(treaty.getId());
            }
            
            plugin.getLogger().info("Loaded " + treaties.size() + " treaties from database");
        }).exceptionally(throwable -> {
            plugin.getLogger().severe("Failed to load treaties from database: " + throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
    }
    
    public void saveData() {
        // Save all treaties to database
        for (Treaty treaty : treaties.values()) {
            database.saveTreaty(treaty).exceptionally(throwable -> {
                plugin.getLogger().severe("Failed to save treaty " + treaty.getId() + ": " + throwable.getMessage());
                return null;
            });
        }
    }
    
    public void saveTreaty(Treaty treaty) {
        database.saveTreaty(treaty).exceptionally(throwable -> {
            plugin.getLogger().severe("Failed to save treaty " + treaty.getId() + ": " + throwable.getMessage());
            return null;
        });
    }
    
    public boolean proposeTreaty(String name, String proposerCoalitionId, String targetCoalitionId, UUID proposerId) {
        String sanitizedName = MessageUtils.sanitizeInput(name);
        
        if (!MessageUtils.isValidName(sanitizedName)) {
            return false;
        }
        
        Coalition proposer = coalitionManager.getCoalition(proposerCoalitionId);
        Coalition target = coalitionManager.getCoalition(targetCoalitionId);
        
        if (proposer == null || target == null) {
            return false;
        }
        
        if (!proposer.hasPermission(proposerId)) {
            return false;
        }
        
        if (proposerCoalitionId.equals(targetCoalitionId)) {
            return false;
        }
        
        String treatyId = UUID.randomUUID().toString().substring(0, 12);
        Treaty treaty = new Treaty(treatyId, sanitizedName, proposerCoalitionId, targetCoalitionId, proposerId);
        
        treaties.put(treatyId, treaty);
        coalitionTreaties.computeIfAbsent(proposerCoalitionId, k -> new HashSet<>()).add(treatyId);
        coalitionTreaties.computeIfAbsent(targetCoalitionId, k -> new HashSet<>()).add(treatyId);
        
        notifyCoalitionMembers(targetCoalitionId, "§b🤝 New treaty proposal: §f" + sanitizedName + " §7from §b" + proposer.getName());
        
        saveTreaty(treaty);
        return true;
    }
    
    public boolean acceptTreaty(String treatyId, UUID accepterId) {
        Treaty treaty = getTreaty(treatyId);
        if (treaty == null || treaty.getStatus() != Treaty.TreatyStatus.PROPOSED) {
            return false;
        }
        
        Coalition target = coalitionManager.getCoalition(treaty.getTargetCoalitionId());
        if (target == null || !target.hasPermission(accepterId)) {
            return false;
        }
        
        treaty.accept(accepterId);
        
        notifyCoalitionMembers(treaty.getProposerCoalitionId(), 
            "§a✓ Treaty §f" + treaty.getName() + " §ahas been accepted!");
        notifyCoalitionMembers(treaty.getTargetCoalitionId(), 
            "§a✓ You have accepted treaty §f" + treaty.getName());
        
        saveTreaty(treaty);
        return true;
    }
    
    public boolean declineTreaty(String treatyId, UUID declinerId) {
        Treaty treaty = getTreaty(treatyId);
        if (treaty == null || treaty.getStatus() != Treaty.TreatyStatus.PROPOSED) {
            return false;
        }
        
        Coalition target = coalitionManager.getCoalition(treaty.getTargetCoalitionId());
        if (target == null || !target.hasPermission(declinerId)) {
            return false;
        }
        
        treaty.decline();
        
        notifyCoalitionMembers(treaty.getProposerCoalitionId(), 
            "§c✖ Treaty §f" + treaty.getName() + " §chas been declined");
        
        saveTreaty(treaty);
        return true;
    }
    
    public boolean revokeTreaty(String treatyId, UUID revokerId) {
        Treaty treaty = getTreaty(treatyId);
        if (treaty == null || treaty.getStatus() != Treaty.TreatyStatus.ACTIVE) {
            return false;
        }
        
        Coalition proposer = coalitionManager.getCoalition(treaty.getProposerCoalitionId());
        Coalition target = coalitionManager.getCoalition(treaty.getTargetCoalitionId());
        
        boolean canRevoke = (proposer != null && proposer.hasPermission(revokerId)) ||
                           (target != null && target.hasPermission(revokerId));
        
        if (!canRevoke) {
            return false;
        }
        
        treaty.revoke();
        
        notifyCoalitionMembers(treaty.getProposerCoalitionId(), 
            "§c⚠ Treaty §f" + treaty.getName() + " §chas been revoked");
        notifyCoalitionMembers(treaty.getTargetCoalitionId(), 
            "§c⚠ Treaty §f" + treaty.getName() + " §chas been revoked");
        
        saveTreaty(treaty);
        return true;
    }
    
    public ItemStack createTreatyBook(String treatyId) {
        Treaty treaty = getTreaty(treatyId);
        if (treaty == null) {
            return null;
        }
        
        Coalition proposer = coalitionManager.getCoalition(treaty.getProposerCoalitionId());
        Coalition target = coalitionManager.getCoalition(treaty.getTargetCoalitionId());
        
        if (proposer == null || target == null) {
            return null;
        }
        
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        
        meta.setTitle("§b" + treaty.getName());
        meta.setAuthor("Treaty Manager");
        
        List<String> pages = new ArrayList<>();
        
        StringBuilder page1 = new StringBuilder();
        page1.append("§l§bTreaty Document\n\n");
        page1.append("§8").append(treaty.getType().getEmoji()).append(" ").append(treaty.getType().getDisplayName()).append("\n\n");
        page1.append("§0Name: §1").append(treaty.getName()).append("\n");
        page1.append("§0Status: ").append(getStatusFormatted(treaty)).append("\n\n");
        page1.append("§0Between:\n");
        page1.append("§1• ").append(proposer.getName()).append("\n");
        page1.append("§1• ").append(target.getName()).append("\n\n");
        page1.append("§0Proposed: §8").append(treaty.getProposedDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        
        pages.add(page1.toString());
        
        if (!treaty.getDescription().isEmpty()) {
            StringBuilder page2 = new StringBuilder();
            page2.append("§l§bDescription\n\n");
            page2.append("§0").append(treaty.getDescription());
            pages.add(page2.toString());
        }
        
        if (!treaty.getTerms().isEmpty()) {
            StringBuilder page3 = new StringBuilder();
            page3.append("§l§bTerms & Conditions\n\n");
            int termNumber = 1;
            for (String term : treaty.getTerms()) {
                page3.append("§0").append(termNumber++).append(". ").append(term).append("\n\n");
                
                if (page3.length() > 200) {
                    pages.add(page3.toString());
                    page3 = new StringBuilder();
                    page3.append("§l§bTerms (continued)\n\n");
                }
            }
            if (page3.length() > 25) {
                pages.add(page3.toString());
            }
        }
        
        StringBuilder lastPage = new StringBuilder();
        lastPage.append("§l§bTreaty Information\n\n");
        lastPage.append("§0ID: §8").append(treaty.getId()).append("\n");
        lastPage.append("§0Proposed by: §1").append(getPlayerName(treaty.getProposedBy())).append("\n");
        if (treaty.getAcceptedBy() != null) {
            lastPage.append("§0Accepted by: §1").append(getPlayerName(treaty.getAcceptedBy())).append("\n");
        }
        if (treaty.getExpiryDate() != null) {
            lastPage.append("§0Expires: §8").append(treaty.getExpiryDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        }
        
        pages.add(lastPage.toString());
        
        meta.setPages(pages);
        book.setItemMeta(meta);
        
        return book;
    }
    
    private String getStatusFormatted(Treaty treaty) {
        return switch (treaty.getStatus()) {
            case ACTIVE -> "§2Active";
            case PROPOSED -> "§6Pending";
            case DECLINED -> "§4Declined";
            case REVOKED -> "§4Revoked";
            case EXPIRED -> "§8Expired";
        };
    }
    
    private String getPlayerName(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        return player != null ? player.getName() : "Unknown";
    }
    
    private void notifyCoalitionMembers(String coalitionId, String message) {
        Coalition coalition = coalitionManager.getCoalition(coalitionId);
        if (coalition == null) return;
        
        for (UUID memberId : coalition.getMembers()) {
            Player player = Bukkit.getPlayer(memberId);
            if (player != null && player.isOnline()) {
                MessageUtils.sendInfo(player, message);
            }
        }
    }
    
    public Treaty getTreaty(String treatyId) {
        return treaties.get(treatyId);
    }
    
    public Collection<Treaty> getAllTreaties() {
        return new ArrayList<>(treaties.values());
    }
    
    public Collection<Treaty> getAllActiveTreaties() {
        return treaties.values().stream()
                .filter(Treaty::isActive)
                .toList();
    }
    
    public Collection<Treaty> getCoalitionTreaties(String coalitionId) {
        Set<String> treatyIds = coalitionTreaties.getOrDefault(coalitionId, new HashSet<>());
        return treatyIds.stream()
                .map(treaties::get)
                .filter(Objects::nonNull)
                .toList();
    }
    
    public Collection<Treaty> getActiveTreaties(String coalitionId) {
        return getCoalitionTreaties(coalitionId).stream()
                .filter(Treaty::isActive)
                .toList();
    }
    
    public Collection<Treaty> getPendingTreaties(String coalitionId) {
        return getCoalitionTreaties(coalitionId).stream()
                .filter(t -> t.getStatus() == Treaty.TreatyStatus.PROPOSED)
                .toList();
    }
    
    public boolean updateTreaty(String treatyId, String field, Object value, UUID editorId) {
        Treaty treaty = getTreaty(treatyId);
        if (treaty == null) {
            return false;
        }
        
        Coalition proposer = coalitionManager.getCoalition(treaty.getProposerCoalitionId());
        Coalition target = coalitionManager.getCoalition(treaty.getTargetCoalitionId());
        
        boolean canEdit = (proposer != null && proposer.hasPermission(editorId)) ||
                         (target != null && target.hasPermission(editorId));
        
        if (!canEdit || treaty.getStatus() == Treaty.TreatyStatus.ACTIVE) {
            return false;
        }
        
        try {
            switch (field.toLowerCase()) {
                case "name":
                    String newName = MessageUtils.sanitizeInput((String) value);
                    if (!MessageUtils.isValidName(newName)) {
                        return false;
                    }
                    treaty.setName(newName);
                    break;
                case "description":
                    String newDesc = MessageUtils.sanitizeInput((String) value);
                    if (!MessageUtils.isValidDescription(newDesc)) {
                        return false;
                    }
                    treaty.setDescription(newDesc);
                    break;
                case "type":
                    try {
                        Treaty.TreatyType newType = Treaty.TreatyType.valueOf(((String) value).toUpperCase());
                        treaty.setType(newType);
                    } catch (IllegalArgumentException e) {
                        return false;
                    }
                    break;
                case "expiry":
                    if (value instanceof LocalDateTime) {
                        treaty.setExpiryDate((LocalDateTime) value);
                    }
                    break;
                default:
                    return false;
            }
            saveTreaty(treaty);
            return true;
        } catch (ClassCastException e) {
            return false;
        }
    }
    
    public boolean addTreatyTerm(String treatyId, String term, UUID editorId) {
        Treaty treaty = getTreaty(treatyId);
        if (treaty == null || treaty.getStatus() == Treaty.TreatyStatus.ACTIVE) {
            return false;
        }
        
        Coalition proposer = coalitionManager.getCoalition(treaty.getProposerCoalitionId());
        if (proposer == null || !proposer.hasPermission(editorId)) {
            return false;
        }
        
        String sanitizedTerm = MessageUtils.sanitizeInput(term);
        if (sanitizedTerm.isEmpty() || sanitizedTerm.length() > 128) {
            return false;
        }
        
        treaty.addTerm(sanitizedTerm);
        saveTreaty(treaty);
        return true;
    }
    
    public boolean removeTreatyTerm(String treatyId, String term, UUID editorId) {
        Treaty treaty = getTreaty(treatyId);
        if (treaty == null || treaty.getStatus() == Treaty.TreatyStatus.ACTIVE) {
            return false;
        }
        
        Coalition proposer = coalitionManager.getCoalition(treaty.getProposerCoalitionId());
        if (proposer == null || !proposer.hasPermission(editorId)) {
            return false;
        }
        
        treaty.removeTerm(term);
        saveTreaty(treaty);
        return true;
    }
    
    public void cleanupExpiredTreaties() {
        LocalDateTime now = LocalDateTime.now();
        List<Treaty> expiredTreaties = treaties.values().stream()
                .filter(t -> t.getStatus() == Treaty.TreatyStatus.ACTIVE && 
                           t.getExpiryDate() != null && 
                           now.isAfter(t.getExpiryDate()))
                .toList();
        
        for (Treaty treaty : expiredTreaties) {
            treaty.expire();
            notifyCoalitionMembers(treaty.getProposerCoalitionId(), 
                "§e⏰ Treaty §f" + treaty.getName() + " §ehas expired");
            notifyCoalitionMembers(treaty.getTargetCoalitionId(), 
                "§e⏰ Treaty §f" + treaty.getName() + " §ehas expired");
        }
        
        if (!expiredTreaties.isEmpty()) {
            for (Treaty expiredTreaty : expiredTreaties) {
                saveTreaty(expiredTreaty);
            }
        }
    }
    
    public boolean areCoalitionsAllied(String coalition1Id, String coalition2Id) {
        if (coalition1Id.equals(coalition2Id)) {
            return true;
        }
        
        return getActiveTreaties(coalition1Id).stream()
                .anyMatch(treaty -> 
                    (treaty.getProposerCoalitionId().equals(coalition2Id) || 
                     treaty.getTargetCoalitionId().equals(coalition2Id)) &&
                    (treaty.getType() == Treaty.TreatyType.ALLIANCE || 
                     treaty.getType() == Treaty.TreatyType.NON_AGGRESSION)
                );
    }
    
    public void shareTreatyAsBook(Player player, String treatyId) {
        Treaty treaty = getTreaty(treatyId);
        if (treaty == null) {
            MessageUtils.sendError(player, "Treaty not found!");
            return;
        }
        
        Coalition playerCoalition = coalitionManager.getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null || 
            (!treaty.getProposerCoalitionId().equals(playerCoalition.getId()) && 
             !treaty.getTargetCoalitionId().equals(playerCoalition.getId()))) {
            MessageUtils.sendError(player, "You don't have access to this treaty!");
            return;
        }
        
        ItemStack treatyBook = createTreatyBook(treatyId);
        if (treatyBook != null) {
            if (player.getInventory().firstEmpty() != -1) {
                player.getInventory().addItem(treatyBook);
                MessageUtils.sendSuccess(player, "Treaty book has been added to your inventory!");
            } else {
                player.getWorld().dropItem(player.getLocation(), treatyBook);
                MessageUtils.sendSuccess(player, "Treaty book has been dropped at your feet!");
            }
        }
    }
}