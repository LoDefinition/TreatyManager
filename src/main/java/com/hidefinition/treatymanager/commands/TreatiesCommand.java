package com.hidefinition.treatymanager.commands;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.models.Treaty;
import com.hidefinition.treatymanager.utils.MessageUtils;
import com.hidefinition.treatymanager.utils.PermissionUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Collectors;

public class TreatiesCommand implements CommandExecutor, TabCompleter {
    
    private final TreatyManagerPlugin plugin;
    
    public TreatiesCommand(TreatyManagerPlugin plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, 
                           @NotNull String label, @NotNull String[] args) {
        
        if (!PermissionUtils.canViewTreaties(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "view treaties");
            return true;
        }
        
        if (args.length == 0) {
            return handleList(sender, false);
        }
        
        String subcommand = args[0].toLowerCase();
        
        return switch (subcommand) {
            case "all" -> handleList(sender, true);
            case "active" -> handleActiveList(sender);
            case "pending" -> handlePendingList(sender);
            case "expired" -> handleExpiredList(sender);
            case "help" -> { sendHelpMessage(sender); yield true; }
            default -> handleList(sender, false);
        };
    }
    
    private boolean handleList(CommandSender sender, boolean showAll) {
        if (!(sender instanceof Player player)) {
            if (showAll || PermissionUtils.isAdmin(sender)) {
                return handleAdminList(sender);
            } else {
                PermissionUtils.sendPlayerOnlyMessage(sender);
                return true;
            }
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (!showAll && playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition! Use §f/treaties all §cto view all server treaties.");
            return true;
        }
        
        Collection<Treaty> treaties;
        String title;
        
        if (showAll && PermissionUtils.isAdmin(sender)) {
            treaties = plugin.getTreatyManager().getAllTreaties();
            title = "🌍 All Server Treaties";
        } else if (playerCoalition != null) {
            treaties = plugin.getTreatyManager().getCoalitionTreaties(playerCoalition.getId());
            title = "📜 " + playerCoalition.getName() + " Treaties";
        } else {
            treaties = plugin.getTreatyManager().getAllTreaties().stream()
                .filter(t -> t.getStatus() == Treaty.TreatyStatus.ACTIVE)
                .toList();
            title = "🌍 Public Active Treaties";
        }
        
        if (treaties.isEmpty()) {
            MessageUtils.sendInfo(sender, title + " - No treaties found.");
            return true;
        }
        
        MessageUtils.sendInfo(sender, title + " (" + treaties.size() + "):");
        
        for (Treaty treaty : treaties) {
            Coalition proposer = plugin.getCoalitionManager().getCoalition(treaty.getProposerCoalitionId());
            Coalition target = plugin.getCoalitionManager().getCoalition(treaty.getTargetCoalitionId());
            
            String proposerName = proposer != null ? proposer.getName() : "Unknown";
            String targetName = target != null ? target.getName() : "Unknown";
            String statusColor = getStatusColor(treaty.getStatus());
            
            MessageUtils.sendMessage(sender, "§b• " + treaty.getType().getEmoji() + " " + treaty.getName() + 
                " §7(" + proposerName + " ↔ " + targetName + ") " + 
                statusColor + "[" + treaty.getStatus().name() + "]");
        }
        
        return true;
    }
    
    private boolean handleActiveList(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        Collection<Treaty> activeTreaties = plugin.getTreatyManager().getActiveTreaties(playerCoalition.getId());
        
        if (activeTreaties.isEmpty()) {
            MessageUtils.sendInfo(sender, "✅ Active Treaties - No active treaties found.");
            return true;
        }
        
        MessageUtils.sendInfo(sender, "✅ Active Treaties (" + activeTreaties.size() + "):");
        
        for (Treaty treaty : activeTreaties) {
            Coalition other = getOtherCoalition(treaty, playerCoalition.getId());
            String partnerName = other != null ? other.getName() : "Unknown";
            
            MessageUtils.sendMessage(sender, "§a• " + treaty.getType().getEmoji() + " " + treaty.getName() + 
                " §7with §f" + partnerName);
        }
        
        return true;
    }
    
    private boolean handlePendingList(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        Collection<Treaty> pendingTreaties = plugin.getTreatyManager().getPendingTreaties(playerCoalition.getId());
        
        if (pendingTreaties.isEmpty()) {
            MessageUtils.sendInfo(sender, "⏳ Pending Treaties - No pending treaties found.");
            return true;
        }
        
        MessageUtils.sendInfo(sender, "⏳ Pending Treaties (" + pendingTreaties.size() + "):");
        
        for (Treaty treaty : pendingTreaties) {
            Coalition other = getOtherCoalition(treaty, playerCoalition.getId());
            String partnerName = other != null ? other.getName() : "Unknown";
            
            boolean isIncoming = treaty.getTargetCoalitionId().equals(playerCoalition.getId());
            String direction = isIncoming ? "from" : "to";
            
            MessageUtils.sendMessage(sender, "§e• " + treaty.getType().getEmoji() + " " + treaty.getName() + 
                " §7" + direction + " §f" + partnerName);
        }
        
        return true;
    }
    
    private boolean handleExpiredList(CommandSender sender) {
        if (!PermissionUtils.isAdmin(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "view expired treaties");
            return true;
        }
        
        Collection<Treaty> expiredTreaties = plugin.getTreatyManager().getAllTreaties().stream()
            .filter(t -> t.getStatus() == Treaty.TreatyStatus.EXPIRED || t.getStatus() == Treaty.TreatyStatus.REVOKED)
            .toList();
        
        if (expiredTreaties.isEmpty()) {
            MessageUtils.sendInfo(sender, "💀 Expired Treaties - No expired treaties found.");
            return true;
        }
        
        MessageUtils.sendInfo(sender, "💀 Expired Treaties (" + expiredTreaties.size() + "):");
        
        for (Treaty treaty : expiredTreaties) {
            Coalition proposer = plugin.getCoalitionManager().getCoalition(treaty.getProposerCoalitionId());
            Coalition target = plugin.getCoalitionManager().getCoalition(treaty.getTargetCoalitionId());
            
            String proposerName = proposer != null ? proposer.getName() : "Unknown";
            String targetName = target != null ? target.getName() : "Unknown";
            
            MessageUtils.sendMessage(sender, "§7• " + treaty.getType().getEmoji() + " " + treaty.getName() + 
                " §7(" + proposerName + " ↔ " + targetName + ") §8[" + treaty.getStatus().name() + "]");
        }
        
        return true;
    }
    
    private boolean handleAdminList(CommandSender sender) {
        Collection<Treaty> allTreaties = plugin.getTreatyManager().getAllTreaties();
        
        if (allTreaties.isEmpty()) {
            MessageUtils.sendInfo(sender, "🌍 All Server Treaties - No treaties found.");
            return true;
        }
        
        Map<Treaty.TreatyStatus, List<Treaty>> treatiesByStatus = allTreaties.stream()
            .collect(Collectors.groupingBy(Treaty::getStatus));
        
        MessageUtils.sendInfo(sender, "🌍 All Server Treaties (" + allTreaties.size() + "):");
        
        for (Treaty.TreatyStatus status : Treaty.TreatyStatus.values()) {
            List<Treaty> statusTreaties = treatiesByStatus.getOrDefault(status, Collections.emptyList());
            if (!statusTreaties.isEmpty()) {
                String statusColor = getStatusColor(status);
                MessageUtils.sendMessage(sender, statusColor + "■ " + status.name() + " (" + statusTreaties.size() + ")");
                
                for (Treaty treaty : statusTreaties.stream().limit(5).toList()) {
                    Coalition proposer = plugin.getCoalitionManager().getCoalition(treaty.getProposerCoalitionId());
                    Coalition target = plugin.getCoalitionManager().getCoalition(treaty.getTargetCoalitionId());
                    
                    String proposerName = proposer != null ? proposer.getName() : "Unknown";
                    String targetName = target != null ? target.getName() : "Unknown";
                    
                    MessageUtils.sendMessage(sender, "  §7• " + treaty.getType().getEmoji() + " " + treaty.getName() + 
                        " §7(" + proposerName + " ↔ " + targetName + ")");
                }
                
                if (statusTreaties.size() > 5) {
                    MessageUtils.sendMessage(sender, "    §7... and " + (statusTreaties.size() - 5) + " more");
                }
            }
        }
        
        return true;
    }
    
    private Coalition getOtherCoalition(Treaty treaty, String currentCoalitionId) {
        String otherId = treaty.getProposerCoalitionId().equals(currentCoalitionId) 
            ? treaty.getTargetCoalitionId() 
            : treaty.getProposerCoalitionId();
        
        return plugin.getCoalitionManager().getCoalition(otherId);
    }
    
    private String getStatusColor(Treaty.TreatyStatus status) {
        return switch (status) {
            case ACTIVE -> "§a";
            case PROPOSED -> "§e";
            case DECLINED, REVOKED -> "§c";
            case EXPIRED -> "§7";
        };
    }
    
    private void sendHelpMessage(CommandSender sender) {
        MessageUtils.sendInfo(sender, "📜 Treaties Command Help:");
        MessageUtils.sendMessage(sender, "§b/treaties §7- View your coalition's treaties");
        MessageUtils.sendMessage(sender, "§b/treaties active §7- View active treaties");
        MessageUtils.sendMessage(sender, "§b/treaties pending §7- View pending proposals");
        MessageUtils.sendMessage(sender, "§b/treaties all §7- View all server treaties (admin)");
        MessageUtils.sendMessage(sender, "§b/treaties expired §7- View expired treaties (admin)");
    }
    
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, 
                                                @NotNull String alias, @NotNull String[] args) {
        
        if (args.length == 1) {
            List<String> completions = new ArrayList<>(Arrays.asList("active", "pending", "help"));
            
            if (PermissionUtils.isAdmin(sender)) {
                completions.addAll(Arrays.asList("all", "expired"));
            }
            
            return completions.stream()
                .filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        
        return null;
    }
}